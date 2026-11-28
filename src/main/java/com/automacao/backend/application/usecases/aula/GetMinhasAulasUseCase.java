package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.usecases.grade.GetMinhaGradeSemanalUseCase.Perfil;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * GET /me/aulas?data= (§8 — aulas do dia): aulas do usuário logado na data (padrão: hoje), com status — o app usa
 * {@code status = CHAMADA_ABERTA} para mostrar o botão de check-in. O código da chamada nunca é exposto.
 */
@AllArgsConstructor
@Service
public class GetMinhasAulasUseCase {

    private final AulaRepository aulaRepository;
    private final CurrentUser currentUser;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<AulaResponse> execute(LocalDate data, Perfil perfil) {
        LocalDate dia = data != null ? data : LocalDate.now(clock);
        Optional<UUID> estudanteId = currentUser.estudanteId();
        Optional<UUID> professorId = currentUser.professorId();

        Specification<Aula> doUsuario;
        if (perfil == Perfil.PROFESSOR || (perfil == null && estudanteId.isEmpty())) {
            UUID id = professorId.orElseThrow(() -> new BusinessRuleException("O usuário não possui perfil de professor ativo."));
            doUsuario = (root, query, cb) -> cb.equal(root.get("turma").get("professor").get("id"), id);
        } else {
            UUID id = estudanteId.orElseThrow(() -> new BusinessRuleException("O usuário não possui perfil de estudante ativo."));
            doUsuario = turmasDoEstudante(id);
        }

        Specification<Aula> doDia = (root, query, cb) -> cb.equal(root.get("data"), dia);
        return aulaRepository.findAll(doUsuario.and(doDia), Sort.by("horaInicio")).stream()
            .map(AulaResponse::fromEntity)
            .toList();
    }

    private Specification<Aula> turmasDoEstudante(UUID estudanteId) {
        return (root, query, cb) -> {
            Subquery<UUID> sub = query.subquery(UUID.class);
            Root<Matricula> m = sub.from(Matricula.class);
            sub.select(m.get("turma").get("id")).where(
                cb.equal(m.get("estudante").get("id"), estudanteId),
                cb.equal(m.get("situacao"), MatriculaSituacao.ATIVA));
            return root.get("turma").get("id").in(sub);
        };
    }
}
