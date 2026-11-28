package com.automacao.backend.application.usecases.ble;

import com.automacao.backend.application.dto.ble.TokenBleResponse;
import com.automacao.backend.application.infrastructure.security.AuthenticatedUser;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.RateLimitService;
import com.automacao.backend.application.infrastructure.security.TokenBleHashService;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.TokenBeacon;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.CursoRepository;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.TokenBeaconRepository;
import com.automacao.backend.support.IntegrationTestBase;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Transactional
class EmitirTokenBleIntegracaoTest extends IntegrationTestBase {

    @Autowired private EntityManager entityManager;
    @Autowired private TokenBeaconRepository tokenBeaconRepository;
    @Autowired private EstudanteRepository estudanteRepository;
    @Autowired private CursoRepository cursoRepository;
    @Autowired private CurrentUser currentUser;
    @Autowired private RateLimitService rateLimitService;
    @Autowired private TokenBleHashService hashService;
    @Autowired private AcademicoProperties properties;
    @Autowired private Clock clock;

    @Test
    void emiteTokenComPersistenciaReal() {
        String sufixo = UUID.randomUUID().toString().replace("-", "").substring(0, 10);

        Usuario usuario = new Usuario();
        usuario.setNome("Ana BLE");
        usuario.setEmail("ana.ble." + sufixo + "@teste.edu.br");
        usuario.setSenha("Senha1234");
        usuario.setCpf(String.valueOf(ThreadLocalRandom.current().nextLong(10_000_000_000L, 99_999_999_999L)));
        usuario.setAdministrador(false);
        usuario.setSenhaTemporaria(false);
        usuario.setTentativasFalhas(0);
        usuario.setStatus(true);
        entityManager.persist(usuario);

        Curso curso = new Curso();
        curso.setCodigo("CBLE" + sufixo);
        curso.setNome("Curso BLE " + sufixo);
        curso.setDescricao("Fixture de integração BLE");
        curso.setDuracaoSemestres(8);
        curso.setStatus(true);
        entityManager.persist(curso);

        Estudante estudante = new Estudante();
        estudante.setUsuario(usuario);
        estudante.setCurso(curso);
        estudante.setRegistroAcademico("RA" + sufixo);
        estudante.setDataIngresso(LocalDate.of(2026, 1, 1));
        estudante.setStatus(true);
        entityManager.persist(estudante);
        entityManager.flush();

        AuthenticatedUser autenticado = new AuthenticatedUser(
            usuario.getId(),
            usuario.getEmail(),
            usuario.getSenha(),
            true,
            false,
            estudante.getId(),
            null,
            List.<GrantedAuthority>of()
        );
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(autenticado, null, autenticado.getAuthorities())
        );

        try {
            EmitirTokenBleUseCase useCase = new EmitirTokenBleUseCase(
                tokenBeaconRepository,
                estudanteRepository,
                currentUser,
                rateLimitService,
                hashService,
                properties,
                clock
            );

            TokenBleResponse resposta = useCase.execute();
            entityManager.flush();
            entityManager.clear();

            TokenBeacon salvo = tokenBeaconRepository
                .findByTokenHash(hashService.hash(resposta.identificador()))
                .orElseThrow();

            assertNotNull(salvo.getId());
            assertEquals(estudante.getId(), salvo.getEstudante().getId());
            assertEquals(resposta.expiraEm(), salvo.getExpiraEm());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
