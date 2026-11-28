package com.automacao.backend.application.infrastructure.security;

import com.automacao.backend.config.ClockConfig;
import com.automacao.backend.config.SecurityProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        SecurityProperties props = new SecurityProperties();
        props.getJwt().setSecret("segredo-de-teste-com-pelo-menos-256-bits-de-comprimento-2026");
        props.getJwt().setAccessTokenExpirationMinutes(15);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-03-23T12:00:00Z"), ClockConfig.ZONA_PADRAO);
        jwtService = new JwtService(props, fixedClock);
    }

    @Test
    void deveGerarEValidarTokenComClaims() {
        UUID usuarioId = UUID.randomUUID();
        UUID estudanteId = UUID.randomUUID();

        AuthenticatedUser user = new AuthenticatedUser(
            usuarioId,
            "aluno@instituicao.edu.br",
            "hash",
            true,
            false,
            estudanteId,
            null,
            List.of(new SimpleGrantedAuthority("ROLE_ESTUDANTE"))
        );

        String token = jwtService.gerarAccessToken(user);
        Jwt jwt = jwtService.validar(token);
        AuthenticatedUser decoded = jwtService.toAuthenticatedUser(jwt);

        assertEquals(usuarioId, decoded.getUsuarioId());
        assertEquals("aluno@instituicao.edu.br", decoded.getEmail());
        assertEquals(estudanteId, decoded.getEstudanteId());
        assertTrue(decoded.getAuthorities().stream().anyMatch(a -> "ROLE_ESTUDANTE".equals(a.getAuthority())));
    }

    @Test
    void deveRejeitarTokenAdulterado() {
        assertThrows(JwtException.class, () -> jwtService.validar("token.invalido.aqui"));
    }

    @Test
    void sec02_senhaTemporariaViajaNoToken() {
        AuthenticatedUser comSenhaTemporaria = new AuthenticatedUser(UUID.randomUUID(), "admin@inst.edu.br", "", true, false,
            null, null, java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")), true);
        AuthenticatedUser normal = new AuthenticatedUser(UUID.randomUUID(), "ana@inst.edu.br", "", true, false,
            null, null, java.util.List.of());

        org.junit.jupiter.api.Assertions.assertTrue(
            jwtService.toAuthenticatedUser(jwtService.validar(jwtService.gerarAccessToken(comSenhaTemporaria))).isSenhaTemporaria());
        org.junit.jupiter.api.Assertions.assertFalse(
            jwtService.toAuthenticatedUser(jwtService.validar(jwtService.gerarAccessToken(normal))).isSenhaTemporaria());
    }
}
