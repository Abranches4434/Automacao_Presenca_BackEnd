package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.dto.auth.LoginRequest;
import com.automacao.backend.application.dto.auth.TokenResponse;
import com.automacao.backend.application.infrastructure.security.AuthenticatedUser;
import com.automacao.backend.application.infrastructure.security.JwtService;
import com.automacao.backend.application.infrastructure.security.RateLimitService;
import com.automacao.backend.application.infrastructure.security.UsuarioDetailsService;
import com.automacao.backend.config.ClockConfig;
import com.automacao.backend.config.SecurityProperties;
import com.automacao.backend.domain.RefreshToken;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.RefreshTokenRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginUseCaseTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private UsuarioDetailsService usuarioDetailsService;
    @Mock
    private JwtService jwtService;
    @Mock
    private PasswordEncoder passwordEncoder;

    private Clock fixedClock;
    private LoginUseCase loginUseCase;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(Instant.parse("2026-03-23T12:00:00Z"), ClockConfig.ZONA_PADRAO);
        SecurityProperties props = new SecurityProperties();
        props.getJwt().setRefreshTokenExpirationDays(7);
        loginUseCase = new LoginUseCase(
            usuarioRepository,
            refreshTokenRepository,
            usuarioDetailsService,
            jwtService,
            passwordEncoder,
            new RateLimitService(fixedClock),
            props,
            fixedClock
        );
    }

    @Test
    void deveAutenticarComSucessoEZerarTentativas() {
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setEmail("admin@instituicao.edu.br");
        usuario.setSenha("$2a$12$hash");
        usuario.setStatus(true);
        usuario.setTentativasFalhas(2);
        usuario.setAdministrador(true);

        AuthenticatedUser authUser = new AuthenticatedUser(
            usuario.getId(), usuario.getEmail(), usuario.getSenha(), true, false, null, null,
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );

        when(usuarioRepository.findByEmail("admin@instituicao.edu.br")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("Senha123", "$2a$12$hash")).thenReturn(true);
        when(usuarioDetailsService.buildAuthenticatedUser(usuario)).thenReturn(authUser);
        when(jwtService.gerarAccessToken(authUser)).thenReturn("jwt-access-token");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        TokenResponse response = loginUseCase.execute(
            new LoginRequest("admin@instituicao.edu.br", "Senha123"), "127.0.0.1", "JUnit"
        );

        assertEquals("jwt-access-token", response.accessToken());
        assertNotNull(response.refreshToken());
        assertEquals(0, usuario.getTentativasFalhas());
        assertNull(usuario.getBloqueadoAte());
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void deveBloquearApos5TentativasFalhas() {
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setEmail("user@instituicao.edu.br");
        usuario.setSenha("$2a$12$hash");
        usuario.setStatus(true);
        usuario.setTentativasFalhas(4);

        when(usuarioRepository.findByEmail("user@instituicao.edu.br")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("errada", "$2a$12$hash")).thenReturn(false);

        assertThrows(BadCredentialsException.class,
            () -> loginUseCase.execute(new LoginRequest("user@instituicao.edu.br", "errada"), "127.0.0.1", "JUnit"));

        assertEquals(5, usuario.getTentativasFalhas());
        assertEquals(LocalDateTime.now(fixedClock).plusMinutes(15), usuario.getBloqueadoAte());
    }

    @Test
    void deveRejeitarUsuarioBloqueado() {
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setEmail("user@instituicao.edu.br");
        usuario.setStatus(true);
        usuario.setBloqueadoAte(LocalDateTime.now(fixedClock).plusMinutes(5));

        when(usuarioRepository.findByEmail("user@instituicao.edu.br")).thenReturn(Optional.of(usuario));

        assertThrows(BadCredentialsException.class,
            () -> loginUseCase.execute(new LoginRequest("user@instituicao.edu.br", "Senha123"), "127.0.0.1", "JUnit"));
    }
}
