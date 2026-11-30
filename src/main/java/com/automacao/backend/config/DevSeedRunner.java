package com.automacao.backend.config;

import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.AulaTipo;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.CursoRepository;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Dados de teste para desenvolvimento local e teste manual do app — nunca executado fora do profile dev. */
@Slf4j
@AllArgsConstructor
@Component
@Profile("dev")
@Order(1)
public class DevSeedRunner implements CommandLineRunner {

    static final String SENHA_TESTE = "Senha1234";
    static final String EMAIL_PROFESSOR = "prof.dev@instituicao.edu.br";
    static final String EMAIL_ALUNO_1 = "aluno1.dev@instituicao.edu.br";
    static final String EMAIL_ALUNO_2 = "aluno2.dev@instituicao.edu.br";

    private final UsuarioRepository usuarioRepository;
    private final CursoRepository cursoRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final PeriodoLetivoRepository periodoLetivoRepository;
    private final ProfessorRepository professorRepository;
    private final EstudanteRepository estudanteRepository;
    private final TurmaRepository turmaRepository;
    private final HorarioAulaRepository horarioAulaRepository;
    private final MatriculaRepository matriculaRepository;
    private final AulaRepository aulaRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Override
    @Transactional
    public void run(String... args) {
        if (System.getenv("RENDER") != null || System.getenv("RENDER_SERVICE_ID") != null) {
            log.info("Seed de desenvolvimento desativado no Render.");
            return;
        }
        if (usuarioRepository.existsByEmail(EMAIL_PROFESSOR)
            || usuarioRepository.existsByEmail(EMAIL_ALUNO_1)
            || usuarioRepository.existsByEmail(EMAIL_ALUNO_2)) {
            log.info("Seed de desenvolvimento já aplicado.");
            return;
        }

        LocalDate hoje = LocalDate.now(clock);
        LocalTime inicio = LocalTime.of(18, 0);
        LocalTime fim = LocalTime.of(18, 40);

        Usuario usuarioProfessor = usuario("Professor Dev", EMAIL_PROFESSOR, "90000000001");
        Usuario usuarioAluno1 = usuario("Aluno Um Dev", EMAIL_ALUNO_1, "90000000002");
        Usuario usuarioAluno2 = usuario("Aluno Dois Dev", EMAIL_ALUNO_2, "90000000003");
        usuarioRepository.saveAll(java.util.List.of(usuarioProfessor, usuarioAluno1, usuarioAluno2));

        Curso curso = new Curso();
        curso.setCodigo("ENG-COMP-DEV");
        curso.setNome("Engenharia de Computação DEV");
        curso.setDescricao("Curso do seed de desenvolvimento.");
        curso.setDuracaoSemestres(8);
        curso.setStatus(true);
        cursoRepository.save(curso);

        Disciplina disciplina = new Disciplina();
        disciplina.setCodigo("TC-CD-DEV");
        disciplina.setNome("Tecnologia de Comunicação de Dados");
        disciplina.setEmenta("Seed de desenvolvimento para teste do app mobile.");
        disciplina.setCargaHoraria(80);
        disciplina.setStatus(true);
        disciplinaRepository.save(disciplina);

        PeriodoLetivo periodo = new PeriodoLetivo();
        periodo.setNome("2026.2-DEV");
        periodo.setDataInicio(hoje.minusDays(1));
        periodo.setDataFim(hoje.plusDays(30));
        periodo.setSituacao(PeriodoSituacao.EM_ANDAMENTO);
        periodo.setStatus(true);
        periodoLetivoRepository.save(periodo);

        Professor professor = new Professor();
        professor.setUsuario(usuarioProfessor);
        professor.setRegistro("PROF-DEV-01");
        professor.setDepartamento("Computação");
        professor.setDataContratacao(hoje.minusMonths(1));
        professor.setStatus(true);
        professorRepository.save(professor);

        Estudante aluno1 = estudante(usuarioAluno1, curso, "RA-DEV-001", hoje);
        Estudante aluno2 = estudante(usuarioAluno2, curso, "RA-DEV-002", hoje);
        estudanteRepository.saveAll(java.util.List.of(aluno1, aluno2));

        Turma turma = new Turma();
        turma.setDisciplina(disciplina);
        turma.setPeriodoLetivo(periodo);
        turma.setProfessor(professor);
        turma.setCodigo("T01-DEV");
        turma.setVagas(30);
        turma.setSituacao(TurmaSituacao.EM_ANDAMENTO);
        turmaRepository.save(turma);

        HorarioAula horario = new HorarioAula();
        horario.setTurma(turma);
        horario.setDiaSemana(hoje.getDayOfWeek());
        horario.setHoraInicio(inicio);
        horario.setHoraFim(fim);
        horario.setSala("S1-DEV");
        horario.setStatus(true);
        horarioAulaRepository.save(horario);

        Matricula matricula1 = matricula(turma, aluno1, hoje);
        Matricula matricula2 = matricula(turma, aluno2, hoje);
        matriculaRepository.saveAll(java.util.List.of(matricula1, matricula2));

        Aula aula = new Aula();
        aula.setTurma(turma);
        aula.setHorarioAula(null);
        aula.setData(hoje);
        aula.setHoraInicio(inicio);
        aula.setHoraFim(fim);
        aula.setDuracaoMinutos(40);
        aula.setSala("S1-DEV");
        aula.setTipo(AulaTipo.EXTRA);
        aula.setStatus(AulaStatus.AGENDADA);
        aulaRepository.save(aula);

        log.info("Seed de desenvolvimento criado: professor {}, alunos {} e {}, turma T01-DEV com aula em {}.",
            EMAIL_PROFESSOR, EMAIL_ALUNO_1, EMAIL_ALUNO_2, hoje);
    }

    private Usuario usuario(String nome, String email, String cpf) {
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenha(passwordEncoder.encode(SENHA_TESTE));
        usuario.setCpf(cpf);
        usuario.setAdministrador(false);
        usuario.setSenhaTemporaria(false);
        usuario.setTentativasFalhas(0);
        usuario.setStatus(true);
        return usuario;
    }

    private Estudante estudante(Usuario usuario, Curso curso, String registroAcademico, LocalDate hoje) {
        Estudante estudante = new Estudante();
        estudante.setUsuario(usuario);
        estudante.setCurso(curso);
        estudante.setRegistroAcademico(registroAcademico);
        estudante.setDataIngresso(hoje.minusDays(1));
        estudante.setStatus(true);
        return estudante;
    }

    private Matricula matricula(Turma turma, Estudante estudante, LocalDate hoje) {
        Matricula matricula = new Matricula();
        matricula.setTurma(turma);
        matricula.setEstudante(estudante);
        matricula.setSituacao(MatriculaSituacao.ATIVA);
        matricula.setMatriculadaEm(hoje.minusDays(1).atTime(8, 0));
        matricula.setExtracurricular(false);
        return matricula;
    }
}
