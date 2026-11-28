package com.automacao.backend.application.usecases.estudante;

import com.automacao.backend.application.dto.estudante.EstudanteRequest;
import com.automacao.backend.application.dto.estudante.EstudanteShortResponse;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.enums.SituacaoAcademica;
import com.automacao.backend.domain.repository.CursoRepository;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
public class AddEstudanteUseCase {
    private final EstudanteRepository estudanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final CursoRepository cursoRepository;

    @Transactional
    public EstudanteShortResponse execute(EstudanteRequest request) {
        Usuario usuario = usuarioRepository.findById(request.usuarioId())
            .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        Curso curso = cursoRepository.findById(request.cursoId())
            .orElseThrow(() -> new NotFoundException("Curso não encontrado."));

        validate(usuario, curso);

        Estudante estudante = new Estudante();
        estudante.setUsuario(usuario);
        estudante.setCurso(curso);
        estudante.setDataIngresso(request.dataIngresso());
        estudante.setSituacaoAcademica(SituacaoAcademica.ATIVO);
        estudante.setRegistroAcademico(gerarRegistroAcademico(request.dataIngresso().getYear()));

        estudanteRepository.save(estudante);
        return EstudanteShortResponse.fromEntity(estudante);
    }

    private void validate(Usuario usuario, Curso curso) {
        if (!Boolean.TRUE.equals(usuario.getStatus())) {
            throw new InvalidDataException("Não é possível vincular um usuário desativado.");
        }
        if (!Boolean.TRUE.equals(curso.getStatus())) {
            throw new InvalidDataException("Não é possível vincular um curso desativado.");
        }
        if (estudanteRepository.existsByUsuario(usuario)) {
            throw new DataAlreadyRegistered("O usuário informado já possui cadastro de estudante.");
        }
    }

    private String gerarRegistroAcademico(int ano) {
        String prefix = String.valueOf(ano);
        int proximoSeq = estudanteRepository.findMaxRegistroAcademicoByPrefix(prefix)
            .filter(max -> max.length() > prefix.length())
            .map(max -> Integer.parseInt(max.substring(prefix.length())) + 1)
            .orElse(1);
        return String.format("%s%06d", prefix, proximoSeq);
    }
}
