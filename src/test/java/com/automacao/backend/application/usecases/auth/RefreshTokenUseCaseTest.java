package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.dto.auth.RefreshRequest;
import com.automacao.backend.application.dto.auth.TokenResponse;
import com.automacao.backend.application.infrastructure.security.AuthenticatedUser;
import com.automacao.backend.application.infrastructure.security.JwtService;
import com.automacao.backend.application.infrastructure.security.TokenHashSupport;
import com.automacao.backend.application.infrastructure.security.UsuarioDetailsService;
import com.automacao.backend.config.ClockConfig;
import com.automacao.backend.config.SecurityProperties;
import com.automacao.backend.domain.RefreshToken;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenUseCaseTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private UsuarioDetailsService usuarioDetailsService;
    @Mock
    private JwtService jwtService;

    private Clock fixedClock;
    private RefreshTokenUseCase useCase;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(Instant.parse("2026-03-23T12:00:00Z"), ClockConfig.ZONA_PADRAO);
        SecurityProperties props = new SecurityProperties();
        props.getJwt().setRefreshTokenExpirationDays(7);
        useCase = new RefreshTokenUseCase(refreshTokenRepository, usuarioDetailsService, jwtService, props, fixedClock);
    }

    @Test
    void deveRotacionarRefreshTokenValido() {
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setEmail("user@instituicao.edu.br");
        usuario.setStatus(true);

        String raw = "token-valido";
        RefreshToken token = new RefreshToken();
        token.setId(UUID.randomUUID());
        token.setUsuario(usuario);
        token.setTokenHash(TokenHashSupport.sha256Hex(raw));
        token.setExpiraEm(LocalDateTime.now(fixedClock).plusDays(5));

        AuthenticatedUser authUser = new AuthenticatedUser(
            usuario.getId(), usuario.getEmail(), "", true, false, null, null, List.of()
        );

        when(refreshTokenRepository.findByTokenHash(token.getTokenHash())).thenReturn(Optional.of(token));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> {
            RefreshToken rt = inv.getArgument(0);
            if (rt.getId() == null) {
                rt.setId(UUID.randomUUID());
            }
            return rt;
        });
        when(usuarioDetailsService.buildAuthenticatedUser(usuario)).thenReturn(authUser);
        when(jwtService.gerarAccessToken(authUser)).thenReturn("novo-jwt");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        TokenResponse response = useCase.execute(new RefreshRequest(raw), "127.0.0.1", "JUnit");

        assertEquals("novo-jwt", response.accessToken());
        assertNotNull(token.getRevogadoEm());
        assertNotNull(token.getSubstituidoPor());
    }

    @Test
    void deveRevogarTodaACadeiaQuandoDetectarReusoDeTokenRevogado() {
        UUID usuarioId = UUID.randomUUID();
        Usuario usuario = new Usuario();
        usuario.setId(usuarioId);
        usuario.setStatus(true);

        String raw = "token-reutilizado";
        RefreshToken token = new RefreshToken();
        token.setId(UUID.randomUUID());
        token.setUsuario(usuario);
        token.setTokenHash(TokenHashSupport.sha256Hex(raw));
        token.setExpiraEm(LocalDateTime.now(fixedClock).plusDays(5));
        token.setRevogadoEm(LocalDateTime.now(fixedClock).minusMinutes(10));

        when(refreshTokenRepository.findByTokenHash(token.getTokenHash())).thenReturn(Optional.of(token));

        assertThrows(BadCredentialsException.class,
            () -> useCase.execute(new RefreshRequest(raw), "127.0.0.1", "JUnit"));

        verify(refreshTokenRepository).revogarTodosDoUsuario(eq(usuarioId), any(LocalDateTime.class));
    }
}
