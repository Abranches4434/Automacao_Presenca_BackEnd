package com.automacao.backend.application.usecases.professor;

import com.automacao.backend.application.dto.professor.ProfessorRequest;
import com.automacao.backend.application.dto.professor.ProfessorShortResponse;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
public class AddProfessorUseCase {
    private final ProfessorRepository professorRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public ProfessorShortResponse execute(ProfessorRequest request) {
        Usuario usuario = usuarioRepository.findById(request.usuarioId())
            .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        validate(usuario, request.registro().trim());

        Professor professor = new Professor();
        professor.setUsuario(usuario);
        professor.setRegistro(request.registro().trim());
        professor.setDepartamento(request.departamento().trim());
        professor.setTitulacao(request.titulacao());
        professor.setDataContratacao(request.dataContratacao());

        professorRepository.save(professor);
        return ProfessorShortResponse.fromEntity(professor);
    }

    private void validate(Usuario usuario, String registro) {
        if (!Boolean.TRUE.equals(usuario.getStatus())) {
            throw new InvalidDataException("Não é possível vincular um usuário desativado.");
        }
        if (professorRepository.existsByUsuario(usuario)) {
            throw new DataAlreadyRegistered("O usuário informado já possui cadastro de professor.");
        }
        if (professorRepository.existsByRegistro(registro)) {
            throw new DataAlreadyRegistered("Já existe um professor cadastrado com esse registro.");
        }
    }
}
