package com.automacao.backend.application.usecases;

import com.automacao.backend.application.dto.curso.CursoRequest;
import com.automacao.backend.application.dto.estudante.EstudanteRequest;
import com.automacao.backend.application.dto.estudante.EstudanteShortResponse;
import com.automacao.backend.application.dto.professor.ProfessorRequest;
import com.automacao.backend.application.dto.professor.ProfessorUpdateRequest;
import com.automacao.backend.application.dto.usuario.UsuarioUpdateRequest;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.usecases.curso.AddCursoUseCase;
import com.automacao.backend.application.usecases.curso.DisableCursoUseCase;
import com.automacao.backend.application.usecases.estudante.AddEstudanteUseCase;
import com.automacao.backend.application.usecases.estudante.EnableEstudanteUseCase;
import com.automacao.backend.application.usecases.professor.AddProfessorUseCase;
import com.automacao.backend.application.usecases.professor.UpdateProfessorUseCase;
import com.automacao.backend.application.usecases.usuario.DisableUsuarioUseCase;
import com.automacao.backend.application.usecases.usuario.UpdateUsuarioUseCase;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.CursoRepository;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CorrecoesRegressaoTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private EstudanteRepository estudanteRepository;
    @Mock
    private ProfessorRepository professorRepository;
    @Mock
    private CursoRepository cursoRepository;

    @Test
    void c01_devePermitirAtualizarUsuarioMantendoProprioEmail() {
        UUID id = UUID.randomUUID();
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setEmail("joao@instituicao.edu.br");
        usuario.setNome("João");

        when(usuarioRepository.findById(id)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.existsByEmailAndIdNot("joao@instituicao.edu.br", id)).thenReturn(false);

        var useCase = new UpdateUsuarioUseCase(usuarioRepository);
        assertDoesNotThrow(
                () -> useCase.execute(id, new UsuarioUpdateRequest("João Silva", "  JOAO@instituicao.edu.br ")));

        assertEquals("joao@instituicao.edu.br", usuario.getEmail());
        assertEquals("João Silva", usuario.getNome());
    }

    @Test
    void c02_deveRejeitarCursoComNomeOuCodigoDuplicado() {
        var useCase = new AddCursoUseCase(cursoRepository);
        when(cursoRepository.existsByCodigo("CC01")).thenReturn(true);

        assertThrows(DataAlreadyRegistered.class,
                () -> useCase.execute(new CursoRequest("cc01", "Ciência da Computação", "Desc", 8)));
    }

    @Test
    void c05_deveRejeitarProfessorComRegistroDuplicadoNoUpdate() {
        UUID id = UUID.randomUUID();
        Professor professor = new Professor();
        professor.setId(id);
        professor.setRegistro("PROF-01");

        when(professorRepository.findById(id)).thenReturn(Optional.of(professor));
        when(professorRepository.existsByRegistroAndIdNot("PROF-02", id)).thenReturn(true);

        var useCase = new UpdateProfessorUseCase(professorRepository);
        assertThrows(DataAlreadyRegistered.class,
                () -> useCase.execute(id, new ProfessorUpdateRequest("PROF-02", "Computação", null, null)));
    }

    @Test
    void c08_deveRejeitarUsuarioOuCursoDesabilitadoAoCriarEstudanteEProfessor() {
        UUID usuarioId = UUID.randomUUID();
        UUID cursoId = UUID.randomUUID();

        Usuario usuarioInativo = new Usuario();
        usuarioInativo.setId(usuarioId);
        usuarioInativo.setStatus(false);

        Curso cursoAtivo = new Curso();
        cursoAtivo.setId(cursoId);
        cursoAtivo.setStatus(true);

        when(usuarioRepository.findById(usuarioId)).thenReturn(Optional.of(usuarioInativo));
        when(cursoRepository.findById(cursoId)).thenReturn(Optional.of(cursoAtivo));

        var addEstudante = new AddEstudanteUseCase(estudanteRepository, usuarioRepository, cursoRepository);
        assertThrows(InvalidDataException.class,
                () -> addEstudante.execute(new EstudanteRequest(usuarioId, cursoId, LocalDate.of(2026, 2, 1))));

        var addProfessor = new AddProfessorUseCase(professorRepository, usuarioRepository);
        assertThrows(InvalidDataException.class,
                () -> addProfessor.execute(new ProfessorRequest(usuarioId, "REG-1", "Exatas", null, null)));
    }

    @Test
    void c09_estudanteShortResponseDeveSerNullSafe() {
        Estudante estudante = new Estudante();
        estudante.setId(UUID.randomUUID());
        estudante.setStatus(true);

        EstudanteShortResponse dto = EstudanteShortResponse.fromEntity(estudante);
        assertNull(dto.usuarioId());
        assertNull(dto.curso());
    }

    @Test
    void d13_deveGerarRegistroAcademicoSequencialPorAno() {
        UUID usuarioId = UUID.randomUUID();
        UUID cursoId = UUID.randomUUID();

        Usuario usuario = new Usuario();
        usuario.setId(usuarioId);
        usuario.setNome("Maria");
        usuario.setStatus(true);

        Curso curso = new Curso();
        curso.setId(cursoId);
        curso.setCodigo("SI");
        curso.setNome("Sistemas");
        curso.setDescricao("Desc");
        curso.setDuracaoSemestres(8);
        curso.setStatus(true);

        when(usuarioRepository.findById(usuarioId)).thenReturn(Optional.of(usuario));
        when(cursoRepository.findById(cursoId)).thenReturn(Optional.of(curso));
        when(estudanteRepository.existsByUsuario(usuario)).thenReturn(false);
        when(estudanteRepository.findMaxRegistroAcademicoByPrefix("2026")).thenReturn(Optional.of("2026000004"));
        when(estudanteRepository.save(any(Estudante.class))).thenAnswer(inv -> inv.getArgument(0));

        var useCase = new AddEstudanteUseCase(estudanteRepository, usuarioRepository, cursoRepository);
        EstudanteShortResponse response = useCase
                .execute(new EstudanteRequest(usuarioId, cursoId, LocalDate.of(2026, 3, 1)));

        assertEquals("2026000005", response.registroAcademico());
    }

    @Test
    void rnDes01_naoDeveDesativarUltimoAdminOuUsuarioComEstudanteAtivo() {
        UUID adminId = UUID.randomUUID();
        Usuario admin = new Usuario();
        admin.setId(adminId);
        admin.setStatus(true);
        admin.setAdministrador(true);

        when(usuarioRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(usuarioRepository.countByAdministradorTrueAndStatusTrue()).thenReturn(1L);

        var useCase = DisableUsuarioUseCase.builder()
                .repository(usuarioRepository)
                .professorRepository(professorRepository)
                .estudanteRepository(estudanteRepository)
                .build();

        assertThrows(BusinessRuleException.class, () -> useCase.execute(adminId));
    }

    @Test
    void rnDes04_naoDeveDesativarCursoComEstudanteAtivo() {
        UUID cursoId = UUID.randomUUID();
        Curso curso = new Curso();
        curso.setId(cursoId);
        curso.setStatus(true);

        when(cursoRepository.findById(cursoId)).thenReturn(Optional.of(curso));
        when(estudanteRepository.existsByCursoIdAndStatusTrue(cursoId)).thenReturn(true);

        var useCase = new DisableCursoUseCase(cursoRepository, estudanteRepository);
        assertThrows(BusinessRuleException.class, () -> useCase.execute(cursoId));
    }

    @Test
    void rnDes07_naoDeveReativarEstudanteComUsuarioDesativado() {
        UUID estId = UUID.randomUUID();
        Usuario usuario = new Usuario();
        usuario.setStatus(false);
        Curso curso = new Curso();
        curso.setStatus(true);

        Estudante est = new Estudante();
        est.setId(estId);
        est.setStatus(false);
        est.setUsuario(usuario);
        est.setCurso(curso);

        when(estudanteRepository.findById(estId)).thenReturn(Optional.of(est));

        var useCase = new EnableEstudanteUseCase(estudanteRepository);
        assertThrows(BusinessRuleException.class, () -> useCase.execute(estId));
    }

    @Test
    void rnDes08_desativarUsuarioJaDesativadoDeveSerIdempotente() {
        UUID id = UUID.randomUUID();
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setStatus(false);

        when(usuarioRepository.findById(id)).thenReturn(Optional.of(usuario));

        var useCase = DisableUsuarioUseCase.builder()
                .repository(usuarioRepository)
                .professorRepository(professorRepository)
                .estudanteRepository(estudanteRepository)
                .build();

        assertDoesNotThrow(() -> useCase.execute(id));
        verify(usuarioRepository).findById(id);
    }
}
