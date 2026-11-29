package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.infrastructure.security.AuthenticatedUser;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.support.IntegrationTestBase;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetMeUseCaseIntegracaoTest extends IntegrationTestBase {

    @Autowired private EntityManager entityManager;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private GetMeUseCase getMeUseCase;
    @Autowired private CurrentUser currentUser;

    @AfterEach
    void limpaSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deveCarregarEstudanteComRelacoesLazyForaDaTransacao() {
        String sufixo = UUID.randomUUID().toString().replace("-", "").substring(0, 10);

        UUID usuarioId = new TransactionTemplate(transactionManager).execute(status -> {
            Usuario usuario = usuario("Ana " + sufixo, "ana." + sufixo + "@teste.edu.br", sufixo);
            Curso curso = curso(sufixo);
            entityManager.persist(usuario);
            entityManager.persist(curso);

            Estudante estudante = new Estudante();
            estudante.setUsuario(usuario);
            estudante.setCurso(curso);
            estudante.setRegistroAcademico("RA" + sufixo);
            estudante.setDataIngresso(LocalDate.of(2026, 1, 1));
            estudante.setStatus(true);
            entityManager.persist(estudante);
            return usuario.getId();
        });

        autentica(usuarioId, null);

        var resposta = getMeUseCase.execute();

        assertEquals("Ana " + sufixo, resposta.usuario().nome());
        assertTrue(resposta.perfis().contains("ESTUDANTE"));
        assertNotNull(resposta.estudante());
        assertEquals("Curso " + sufixo, resposta.estudante().curso().nome());
    }

    @Test
    void deveCarregarProfessorComRelacaoLazyForaDaTransacao() {
        String sufixo = UUID.randomUUID().toString().replace("-", "").substring(0, 10);

        UUID usuarioId = new TransactionTemplate(transactionManager).execute(status -> {
            Usuario usuario = usuario("Carlos " + sufixo, "carlos." + sufixo + "@teste.edu.br", sufixo);
            entityManager.persist(usuario);

            Professor professor = new Professor();
            professor.setUsuario(usuario);
            professor.setRegistro("PROF" + sufixo);
            professor.setDepartamento("Exatas");
            professor.setDataContratacao(LocalDate.of(2026, 1, 1));
            professor.setStatus(true);
            entityManager.persist(professor);
            return usuario.getId();
        });

        autentica(usuarioId, null);

        var resposta = getMeUseCase.execute();

        assertEquals("Carlos " + sufixo, resposta.usuario().nome());
        assertTrue(resposta.perfis().contains("PROFESSOR"));
        assertNotNull(resposta.professor());
        assertEquals("Carlos " + sufixo, resposta.professor().nome());
        assertFalse(resposta.perfis().contains("ESTUDANTE"));
    }

    private Usuario usuario(String nome, String email, String sufixo) {
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenha("Senha1234");
        usuario.setCpf(sufixo.substring(0, 8) + "123");
        usuario.setAdministrador(false);
        usuario.setSenhaTemporaria(false);
        usuario.setTentativasFalhas(0);
        usuario.setStatus(true);
        return usuario;
    }

    private Curso curso(String sufixo) {
        Curso curso = new Curso();
        curso.setCodigo("C" + sufixo);
        curso.setNome("Curso " + sufixo);
        curso.setDescricao("Fixture de integração");
        curso.setDuracaoSemestres(8);
        curso.setStatus(true);
        return curso;
    }

    private void autentica(UUID usuarioId, UUID estudanteId) {
        AuthenticatedUser autenticado = new AuthenticatedUser(
            usuarioId,
            "auth@teste.edu.br",
            "Senha1234",
            true,
            false,
            estudanteId,
            null,
            List.<GrantedAuthority>of()
        );
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(autenticado, null, autenticado.getAuthorities())
        );
    }
}
