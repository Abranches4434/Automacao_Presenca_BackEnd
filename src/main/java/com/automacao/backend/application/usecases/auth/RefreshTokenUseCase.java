package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.dto.auth.RefreshRequest;
import com.automacao.backend.application.dto.auth.TokenResponse;
import com.automacao.backend.application.infrastructure.security.AuthenticatedUser;
import com.automacao.backend.application.infrastructure.security.JwtService;
import com.automacao.backend.application.infrastructure.security.TokenHashSupport;
import com.automacao.backend.application.infrastructure.security.UsuarioDetailsService;
import com.automacao.backend.config.SecurityProperties;
import com.automacao.backend.domain.RefreshToken;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.RefreshTokenRepository;
import lombok.AllArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@AllArgsConstructor
@Service
public class RefreshTokenUseCase {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UsuarioDetailsService usuarioDetailsService;
    private final JwtService jwtService;
    private final SecurityProperties securityProperties;
    private final Clock clock;

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public TokenResponse execute(RefreshRequest request, String ipOrigem, String userAgent) {
        String hash = TokenHashSupport.sha256Hex(request.refreshToken());
        RefreshToken tokenAtual = refreshTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> new BadCredentialsException("Refresh token inválido."));

        LocalDateTime agora = LocalDateTime.now(clock);
        Usuario usuario = tokenAtual.getUsuario();

        if (tokenAtual.isRevogado()) {
            // Detecção de reuso: revoga toda a cadeia do usuário
            refreshTokenRepository.revogarTodosDoUsuario(usuario.getId(), agora);
            throw new BadCredentialsException("Refresh token já utilizado. Todas as sessões foram revogadas.");
        }

        if (tokenAtual.isExpirado(agora) || !Boolean.TRUE.equals(usuario.getStatus())) {
            throw new BadCredentialsException("Refresh token expirado ou usuário inativo.");
        }

        String novoRawToken = TokenHashSupport.generateOpaqueToken();
        RefreshToken novoToken = new RefreshToken();
        novoToken.setUsuario(usuario);
        novoToken.setTokenHash(TokenHashSupport.sha256Hex(novoRawToken));
        novoToken.setExpiraEm(agora.plusDays(securityProperties.getJwt().getRefreshTokenExpirationDays()));
        novoToken.setIpOrigem(ipOrigem);
        novoToken.setUserAgent(userAgent != null && userAgent.length() > 255 ? userAgent.substring(0, 255) : userAgent);
        refreshTokenRepository.save(novoToken);

        tokenAtual.setRevogadoEm(agora);
        tokenAtual.setSubstituidoPor(novoToken.getId());
        refreshTokenRepository.save(tokenAtual);

        AuthenticatedUser authUser = usuarioDetailsService.buildAuthenticatedUser(usuario);
        String accessToken = jwtService.gerarAccessToken(authUser);

        return new TokenResponse(
            accessToken,
            novoRawToken,
            jwtService.getAccessTokenExpirationSeconds(),
            Boolean.TRUE.equals(usuario.getSenhaTemporaria())
        );
    }
}
