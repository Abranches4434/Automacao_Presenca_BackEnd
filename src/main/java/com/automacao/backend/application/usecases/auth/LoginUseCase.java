package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.dto.auth.LoginRequest;
import com.automacao.backend.application.dto.auth.TokenResponse;
import com.automacao.backend.application.infrastructure.security.AuthenticatedUser;
import com.automacao.backend.application.infrastructure.security.JwtService;
import com.automacao.backend.application.infrastructure.security.RateLimitService;
import com.automacao.backend.application.infrastructure.security.TokenHashSupport;
import com.automacao.backend.application.infrastructure.security.UsuarioDetailsService;
import com.automacao.backend.config.SecurityProperties;
import com.automacao.backend.domain.RefreshToken;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.RefreshTokenRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import lombok.AllArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@AllArgsConstructor
@Service
public class LoginUseCase {

    private static final int MAX_TENTATIVAS = 5;
    private static final long BLOQUEIO_MINUTOS = 15;
    private static final String DUMMY_HASH = "$2a$12$7EqJtq98hPqEX7fNZaFWoOHi7mN0G4lY1r9pP6rP7cD1dP1dP1dP2";

    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UsuarioDetailsService usuarioDetailsService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final RateLimitService rateLimitService;
    private final SecurityProperties securityProperties;
    private final Clock clock;

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public TokenResponse execute(LoginRequest request, String ipOrigem, String userAgent) {
        String email = request.email().trim().toLowerCase();
        rateLimitService.checkAndConsume("login:" + ipOrigem + ":" + email, 20, 300);

        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
        if (usuario == null || !Boolean.TRUE.equals(usuario.getStatus())) {
            passwordEncoder.matches(request.senha(), DUMMY_HASH);
            throw new BadCredentialsException("Credenciais inválidas.");
        }

        LocalDateTime agora = LocalDateTime.now(clock);
        if (usuario.getBloqueadoAte() != null && usuario.getBloqueadoAte().isAfter(agora)) {
            throw new BadCredentialsException("Usuário temporariamente bloqueado. Tente novamente mais tarde.");
        }

        if (!passwordEncoder.matches(request.senha(), usuario.getSenha())) {
            int tentativas = (usuario.getTentativasFalhas() == null ? 0 : usuario.getTentativasFalhas()) + 1;
            usuario.setTentativasFalhas(tentativas);
            if (tentativas >= MAX_TENTATIVAS) {
                usuario.setBloqueadoAte(agora.plusMinutes(BLOQUEIO_MINUTOS));
            }
            usuarioRepository.save(usuario);
            throw new BadCredentialsException("Credenciais inválidas.");
        }

        usuario.setTentativasFalhas(0);
        usuario.setBloqueadoAte(null);
        usuario.setUltimoLoginEm(agora);
        usuarioRepository.save(usuario);

        AuthenticatedUser authUser = usuarioDetailsService.buildAuthenticatedUser(usuario);
        String accessToken = jwtService.gerarAccessToken(authUser);
        String rawRefreshToken = TokenHashSupport.generateOpaqueToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUsuario(usuario);
        refreshToken.setTokenHash(TokenHashSupport.sha256Hex(rawRefreshToken));
        refreshToken.setExpiraEm(agora.plusDays(securityProperties.getJwt().getRefreshTokenExpirationDays()));
        refreshToken.setIpOrigem(ipOrigem);
        refreshToken.setUserAgent(userAgent != null && userAgent.length() > 255 ? userAgent.substring(0, 255) : userAgent);
        refreshTokenRepository.save(refreshToken);

        return new TokenResponse(
            accessToken,
            rawRefreshToken,
            jwtService.getAccessTokenExpirationSeconds(),
            Boolean.TRUE.equals(usuario.getSenhaTemporaria())
        );
    }
}
