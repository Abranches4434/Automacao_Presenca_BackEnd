package com.automacao.backend.application.usecases;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.export.CsvExporter;
import com.automacao.backend.application.infrastructure.export.PdfExporter;
import com.automacao.backend.application.infrastructure.export.Tabela;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.PreRequisito;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.MatrizCurricularRepository;
import com.automacao.backend.domain.repository.PreRequisitoRepository;
import com.automacao.backend.domain.service.CalculoAcademicoService;
import com.automacao.backend.domain.service.GrafoPreRequisitos;
import com.automacao.backend.domain.service.GrafoPreRequisitos.Aresta;
import com.automacao.backend.domain.service.RegrasMatriculaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/** F9: pré-requisitos, matriz curricular, CR e exportação. */
@ExtendWith(MockitoExtension.class)
class ComplementosRegrasTest {

    @Mock private MatriculaRepository matriculaRepository;
    @Mock private HorarioAulaRepository horarioAulaRepository;
    @Mock private PreRequisitoRepository preRequisitoRepository;
    @Mock private MatrizCurricularRepository matrizCurricularRepository;

    private RegrasMatriculaService regras;
    private Estudante estudante;
    private Turma turma;
    private Disciplina calculo2;

    @BeforeEach
    void setUp() {
        regras = new RegrasMatriculaService(matriculaRepository, horarioAulaRepository, new AcademicoProperties(),
            preRequisitoRepository, matrizCurricularRepository);
        Curso curso = new Curso();
        curso.setId(UUID.randomUUID());
        estudante = new Estudante();
        estudante.setId(UUID.randomUUID());
        estudante.setCurso(curso);
        calculo2 = disciplina("MAT102");
        turma = new Turma();
        turma.setDisciplina(calculo2);
    }

    // ---------- RN-PRQ-01 ----------

    @Test
    void rnPrq01_detectaAutorreferenciaECiclosIndiretos() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        GrafoPreRequisitos grafo = new GrafoPreRequisitos(List.of(new Aresta(a, b), new Aresta(b, c))); // A exige B, B exige C

        assertTrue(grafo.criariaCiclo(a, a));
        assertTrue(grafo.criariaCiclo(c, a), "C → A fecharia o ciclo A → B → C → A");
        assertFalse(grafo.criariaCiclo(a, c), "A → C é redundante, mas não é ciclo");
    }

    // ---------- RN-MAT-08 ----------

    @Test
    void rnMat08_preRequisitoNaoCumpridoBloqueiaMatricula() {
        Disciplina calculo1 = disciplina("MAT101");
        PreRequisito pr = new PreRequisito();
        pr.setDisciplina(calculo2);
        pr.setPreRequisito(calculo1);
        when(preRequisitoRepository.findByDisciplinaId(calculo2.getId())).thenReturn(List.of(pr));
        when(matriculaRepository.existsByEstudanteIdAndTurmaDisciplinaIdAndSituacao(estudante.getId(), calculo1.getId(), MatriculaSituacao.APROVADO))
            .thenReturn(false);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> regras.validarPreRequisitos(estudante.getId(), turma));
        assertTrue(ex.getMessage().contains("MAT101"));
    }

    @Test
    void rnMat08_preRequisitoAprovadoLibera() {
        Disciplina calculo1 = disciplina("MAT101");
        PreRequisito pr = new PreRequisito();
        pr.setPreRequisito(calculo1);
        when(preRequisitoRepository.findByDisciplinaId(calculo2.getId())).thenReturn(List.of(pr));
        when(matriculaRepository.existsByEstudanteIdAndTurmaDisciplinaIdAndSituacao(estudante.getId(), calculo1.getId(), MatriculaSituacao.APROVADO))
            .thenReturn(true);

        assertDoesNotThrow(() -> regras.validarPreRequisitos(estudante.getId(), turma));
    }

    // ---------- RN-MAT-09 / D-12 ----------

    @Test
    void rnMat09_disciplinaForaDaMatrizSoComExtracurricular() {
        UUID cursoId = estudante.getCurso().getId();
        when(matrizCurricularRepository.existsByCursoId(cursoId)).thenReturn(true);
        when(matrizCurricularRepository.existsByCursoIdAndDisciplinaId(cursoId, calculo2.getId())).thenReturn(false);

        assertThrows(BusinessRuleException.class, () -> regras.validarMatriz(estudante, turma, false));
        assertDoesNotThrow(() -> regras.validarMatriz(estudante, turma, true));
    }

    @Test
    void rnMat09_cursoSemMatrizCadastradaNaoBloqueia() {
        when(matrizCurricularRepository.existsByCursoId(estudante.getCurso().getId())).thenReturn(false);

        assertDoesNotThrow(() -> regras.validarMatriz(estudante, turma, false));
    }

    // ---------- D-20: CR ----------

    @Test
    void d20_crEhMediaPonderadaPelaCargaHoraria() {
        CalculoAcademicoService calculo = new CalculoAcademicoService(new AcademicoProperties());

        BigDecimal cr = calculo.coeficienteRendimento(List.of(
            new CalculoAcademicoService.DisciplinaCursada(new BigDecimal("8.00"), 60),
            new CalculoAcademicoService.DisciplinaCursada(new BigDecimal("5.00"), 30)));

        assertEquals(new BigDecimal("7.00"), cr); // (480 + 150) / 90
        assertNull(calculo.coeficienteRendimento(List.of()));
    }

    // ---------- Exportação ----------

    @Test
    void csvUsaPontoEVirgulaBomEEscapaFormulas() {
        byte[] csv = CsvExporter.exportar(new Tabela("t", List.of(),
            List.of("Estudante", "Nota"),
            List.of(List.of("=CMD()", "7,50"), java.util.Arrays.asList("Ana; Maria", null))));
        String texto = new String(csv, StandardCharsets.UTF_8);

        assertTrue(texto.startsWith("﻿Estudante;Nota\r\n"));
        assertTrue(texto.contains("'=CMD();7,50"), "Fórmula neutralizada");
        assertTrue(texto.contains("\"Ana; Maria\";"), "Separador dentro do valor vai entre aspas");
    }

    @Test
    void pdfEhGeradoComCabecalhoValido() {
        byte[] pdf = PdfExporter.exportar(new Tabela("Pauta", List.of("Turma A"), List.of("Estudante", "Média"),
            List.of(List.of("Ana", "7,60"))), LocalDateTime.of(2026, 11, 28, 10, 0));

        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
    }

    @Test
    void exportacaoAceitaCelulasVaziasQuandoAindaNaoHaDados() {
        var getDiario = org.mockito.Mockito.mock(com.automacao.backend.application.usecases.relatorio.GetDiarioClasseUseCase.class);
        UUID turmaId = UUID.randomUUID();
        var aluno = new com.automacao.backend.application.dto.relatorio.DiarioClasseResponse.LinhaAluno(
            UUID.randomUUID(), new com.automacao.backend.application.dto.estudante.EstudanteResumoResponse(UUID.randomUUID(), "Ana", "2026000001"),
            MatriculaSituacao.ATIVA, java.util.Arrays.asList((String) null), 0, 0, null);
        when(getDiario.execute(turmaId)).thenReturn(new com.automacao.backend.application.dto.relatorio.DiarioClasseResponse(
            turmaId, "Cálculo I", List.of(new com.automacao.backend.application.dto.relatorio.DiarioClasseResponse.ColunaAula(
                UUID.randomUUID(), java.time.LocalDate.of(2026, 11, 28), java.time.LocalTime.of(8, 0), java.time.LocalTime.of(9, 0),
                60, com.automacao.backend.domain.enums.AulaStatus.AGENDADA, null)), List.of(aluno)));

        var export = new com.automacao.backend.application.usecases.relatorio.ExportarRelatoriosUseCase(getDiario, null, null,
            java.time.Clock.systemUTC());

        String csv = new String(export.diario(turmaId, com.automacao.backend.application.usecases.relatorio.ExportarRelatoriosUseCase.Formato.CSV)
            .conteudo(), StandardCharsets.UTF_8);
        assertTrue(csv.contains("Ana;2026000001;;0;0;"), csv);
        assertEquals("%PDF", new String(export.diario(turmaId,
            com.automacao.backend.application.usecases.relatorio.ExportarRelatoriosUseCase.Formato.PDF).conteudo(), 0, 4, StandardCharsets.US_ASCII));
    }

    private Disciplina disciplina(String codigo) {
        Disciplina d = new Disciplina();
        d.setId(UUID.randomUUID());
        d.setCodigo(codigo);
        return d;
    }
}
