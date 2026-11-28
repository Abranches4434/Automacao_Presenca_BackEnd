package com.automacao.backend.domain.service;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.PreRequisito;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.enums.SituacaoAcademica;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.MatrizCurricularRepository;
import com.automacao.backend.domain.repository.PreRequisitoRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Regras de negócio da matrícula (RN-MAT-01…07), compartilhadas por matricular e destrancar. */
@AllArgsConstructor
@Service
public class RegrasMatriculaService {

    private final MatriculaRepository matriculaRepository;
    private final HorarioAulaRepository horarioAulaRepository;
    private final AcademicoProperties academicoProperties;
    private final PreRequisitoRepository preRequisitoRepository;
    private final MatrizCurricularRepository matrizCurricularRepository;

    /** RN-MAT-08: o estudante precisa ter sido APROVADO em todos os pré-requisitos da disciplina. */
    public void validarPreRequisitos(UUID estudanteId, Turma turma) {
        List<String> pendentes = preRequisitoRepository.findByDisciplinaId(turma.getDisciplina().getId()).stream()
            .map(PreRequisito::getPreRequisito)
            .filter(pre -> !matriculaRepository.existsByEstudanteIdAndTurmaDisciplinaIdAndSituacao(
                estudanteId, pre.getId(), MatriculaSituacao.APROVADO))
            .map(Disciplina::getCodigo)
            .sorted()
            .toList();
        if (!pendentes.isEmpty()) {
            throw new BusinessRuleException("Pré-requisitos não cumpridos: " + String.join(", ", pendentes) + ".");
        }
    }

    /**
     * RN-MAT-09: a disciplina deve constar na matriz do curso do estudante, salvo matrícula extracurricular (D-12).
     * Só é aplicada a cursos que já têm matriz cadastrada — assim cursos ainda sem matriz não ficam bloqueados.
     */
    public void validarMatriz(Estudante estudante, Turma turma, boolean extracurricular) {
        if (extracurricular) {
            return;
        }
        UUID cursoId = estudante.getCurso().getId();
        if (matrizCurricularRepository.existsByCursoId(cursoId)
            && !matrizCurricularRepository.existsByCursoIdAndDisciplinaId(cursoId, turma.getDisciplina().getId())) {
            throw new BusinessRuleException(
                "A disciplina não consta na matriz do curso do estudante; informe extracurricular=true para liberar.");
        }
    }

    /** RN-MAT-01: usuário, estudante e situação acadêmica ativos. */
    public void validarEstudanteApto(Estudante estudante) {
        if (!Boolean.TRUE.equals(estudante.getStatus()) || !Boolean.TRUE.equals(estudante.getUsuario().getStatus())) {
            throw new BusinessRuleException("O estudante está desativado e não pode ser matriculado.");
        }
        if (estudante.getSituacaoAcademica() != SituacaoAcademica.ATIVO) {
            throw new BusinessRuleException(String.format(
                "Estudante com situação acadêmica '%s' não pode ser matriculado.", estudante.getSituacaoAcademica()));
        }
    }

    /**
     * RN-MAT-02: turma ABERTA, ou EM_ANDAMENTO até {@code periodo.dataInicio + prazo-apos-inicio-dias};
     * período não pode estar encerrado.
     */
    public void validarPrazoMatricula(Turma turma, LocalDate hoje) {
        PeriodoLetivo periodo = turma.getPeriodoLetivo();
        if (periodo.getSituacao() == PeriodoSituacao.ENCERRADO) {
            throw new BusinessRuleException("O período letivo da turma está encerrado.");
        }
        if (turma.getSituacao() == TurmaSituacao.ABERTA) {
            return;
        }
        if (turma.getSituacao() == TurmaSituacao.EM_ANDAMENTO) {
            if (!hoje.isAfter(prazoLimite(periodo))) {
                return;
            }
            throw new BusinessRuleException(String.format(
                "O prazo de matrícula tardia terminou em %s.", prazoLimite(periodo)));
        }
        throw new BusinessRuleException(String.format(
            "A turma com situação '%s' não aceita matrículas.", turma.getSituacao()));
    }

    /** D-11: trancamento permitido até o mesmo prazo da matrícula tardia. */
    public void validarPrazoTrancamento(Turma turma, LocalDate hoje) {
        if (hoje.isAfter(prazoLimite(turma.getPeriodoLetivo()))) {
            throw new BusinessRuleException(String.format(
                "O prazo de trancamento terminou em %s.", prazoLimite(turma.getPeriodoLetivo())));
        }
    }

    /** RN-MAT-03: ocupação (ATIVA) abaixo do total de vagas. Chamar com a turma travada (lock pessimista). */
    public void validarVaga(Turma turma) {
        long ocupadas = matriculaRepository.countByTurmaIdAndSituacao(turma.getId(), MatriculaSituacao.ATIVA);
        if (ocupadas >= turma.getVagas()) {
            throw new BusinessRuleException("Não há vagas disponíveis nesta turma.");
        }
    }

    /** RN-MAT-06 e RN-MAT-07. */
    public void validarDisciplina(UUID estudanteId, Turma turma) {
        UUID disciplinaId = turma.getDisciplina().getId();
        if (matriculaRepository.existsByEstudanteIdAndTurmaDisciplinaIdAndTurmaPeriodoLetivoIdAndSituacaoIn(
            estudanteId, disciplinaId, turma.getPeriodoLetivo().getId(), MatriculaSituacao.emCurso())) {
            throw new BusinessRuleException("O estudante já está matriculado em outra turma desta disciplina neste período.");
        }
        if (academicoProperties.getMatricula().isBloquearDisciplinaAprovada()
            && matriculaRepository.existsByEstudanteIdAndTurmaDisciplinaIdAndSituacao(estudanteId, disciplinaId, MatriculaSituacao.APROVADO)) {
            throw new BusinessRuleException("O estudante já foi aprovado nesta disciplina.");
        }
    }

    /** RN-MAT-05: nenhum horário da turma pode sobrepor horários das turmas em que o estudante está ATIVA no período. */
    public void validarConflitoHorario(UUID estudanteId, Turma turma) {
        List<HorarioAula> horariosTurma =
            horarioAulaRepository.findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(turma.getId());
        if (horariosTurma.isEmpty()) {
            return;
        }
        List<HorarioAula> grade = horarioAulaRepository.findHorariosAtivosDoEstudante(
            estudanteId, turma.getPeriodoLetivo().getId(), TurmaSituacao.ativas());

        for (HorarioAula novo : horariosTurma) {
            for (HorarioAula existente : grade) {
                if (existente.getTurma().getId().equals(turma.getId())) {
                    continue;
                }
                if (existente.getDiaSemana() == novo.getDiaSemana() && existente.toTimeRange().overlaps(novo.toTimeRange())) {
                    throw new BusinessRuleException(String.format(
                        "Conflito de horário com a turma %s (%s %s–%s).",
                        existente.getTurma().getCodigo(), existente.getDiaSemana(),
                        existente.getHoraInicio(), existente.getHoraFim()));
                }
            }
        }
    }

    private LocalDate prazoLimite(PeriodoLetivo periodo) {
        return periodo.getDataInicio().plusDays(academicoProperties.getMatricula().getPrazoAposInicioDias());
    }
}
