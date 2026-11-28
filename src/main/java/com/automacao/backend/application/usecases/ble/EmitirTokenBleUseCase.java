package com.automacao.backend.application.usecases.ble;

import com.automacao.backend.application.dto.ble.TokenBleResponse;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.RateLimitService;
import com.automacao.backend.application.infrastructure.security.TokenBleHashService;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.TokenBeacon;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.TokenBeaconRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

@AllArgsConstructor
@Service
public class EmitirTokenBleUseCase {

    private final TokenBeaconRepository tokenBeaconRepository;
    private final EstudanteRepository estudanteRepository;
    private final CurrentUser currentUser;
    private final RateLimitService rateLimitService;
    private final TokenBleHashService hashService;
    private final AcademicoProperties properties;
    private final Clock clock;

    @Transactional
    public TokenBleResponse execute() {
        UUID estudanteId = currentUser.estudanteId()
            .orElseThrow(() -> new ForbiddenOperationException("O usuário não possui perfil de estudante ativo."));

        rateLimitService.checkAndConsume(
            "ble-emissao:" + estudanteId,
            properties.getBle().getMaxEmissoesPorMinuto(),
            60
        );

        LocalDateTime agora = LocalDateTime.now(clock);
        tokenBeaconRepository.deleteByEstudanteIdAndExpiraEmBefore(estudanteId, agora);

        UUID identificador = UUID.randomUUID();
        LocalDateTime expiraEm = agora.plusMinutes(properties.getBle().getValidadeTokenMinutos());

        TokenBeacon token = new TokenBeacon();
        token.setTokenHash(hashService.hash(identificador));
        Estudante estudante = estudanteRepository.getReferenceById(estudanteId);
        token.setEstudante(estudante);
        token.setCriadoEm(agora);
        token.setExpiraEm(expiraEm);
        tokenBeaconRepository.save(token);

        return new TokenBleResponse(identificador, expiraEm);
    }
}
