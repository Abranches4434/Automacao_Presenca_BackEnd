package com.automacao.backend.application.infrastructure.security;

import com.automacao.backend.config.SecurityProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final JwtDecoder jwtDecoder;
    private final Clock clock;
    private final long accessTokenExpirationSeconds;

    public JwtService(SecurityProperties properties, Clock clock) {
        String secret = properties.getJwt().getSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("seguranca.jwt.secret deve ter pelo menos 256 bits (32 bytes).");
        }
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.jwtEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        // Valida exp/nbf com o Clock da aplicação (e não o relógio do sistema) — determinístico em testes.
        JwtTimestampValidator timestampValidator = new JwtTimestampValidator();
        timestampValidator.setClock(clock);
        decoder.setJwtValidator(timestampValidator);
        this.jwtDecoder = decoder;
        this.clock = clock;
        this.accessTokenExpirationSeconds = properties.getJwt().getAccessTokenExpirationMinutes() * 60L;
    }

    public String gerarAccessToken(AuthenticatedUser user) {
        Instant agora = clock.instant();
        Instant expira = agora.plusSeconds(accessTokenExpirationSeconds);

        List<String> roles = user.getAuthorities().stream()
                .map(role -> role.getAuthority())
                .toList();

        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getUsuarioId().toString())
                .issuedAt(agora)
                .expiresAt(expira)
                .claim("email", user.getEmail())
                .claim("roles", roles);
        if (user.isSenhaTemporaria()) {
            claims.claim("senhaTemporaria", true);
        }

        if (user.getEstudanteId() != null) {
            claims.claim("estudanteId", user.getEstudanteId().toString());
        }
        if (user.getProfessorId() != null) {
            claims.claim("professorId", user.getProfessorId().toString());
        }

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }

    public Jwt validar(String token) {
        return jwtDecoder.decode(token);
    }

    public AuthenticatedUser toAuthenticatedUser(Jwt jwt) {
        UUID usuarioId = UUID.fromString(jwt.getSubject());
        String email = jwt.getClaimAsString("email");
        List<String> roles = jwt.getClaimAsStringList("roles");
        List<SimpleGrantedAuthority> authorities = roles == null
                ? List.of()
                : roles.stream().map(SimpleGrantedAuthority::new).toList();

        String estudanteClaim = jwt.getClaimAsString("estudanteId");
        String professorClaim = jwt.getClaimAsString("professorId");

        return new AuthenticatedUser(
                usuarioId,
                email,
                "",
                true,
                false,
                estudanteClaim != null ? UUID.fromString(estudanteClaim) : null,
                professorClaim != null ? UUID.fromString(professorClaim) : null,
                authorities,
                Boolean.TRUE.equals(jwt.getClaimAsBoolean("senhaTemporaria")));
    }

    public long getAccessTokenExpirationSeconds() {
        return accessTokenExpirationSeconds;
    }
}
