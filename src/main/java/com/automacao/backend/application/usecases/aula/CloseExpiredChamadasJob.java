package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.domain.service.ChamadaService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * RN-PRE-06: a expiração do código não encerra a chamada sozinha — este job encerra as chamadas expiradas há mais de
 * {@code academico.chamada.encerramento-automatico-apos-minutos}, gerando as faltas automáticas.
 * Com mais de uma instância da aplicação, usar lock distribuído (ex.: ShedLock) — o lock pessimista da aula
 * já impede encerramento duplo, mas não trabalho repetido.
 */
@Slf4j
@AllArgsConstructor
@Component
@ConditionalOnProperty(prefix = "academico.chamada", name = "encerramento-automatico-habilitado", havingValue = "true", matchIfMissing = true)
public class CloseExpiredChamadasJob {

    private final ChamadaService chamadaService;

    @Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT1M")
    public void executar() {
        for (UUID aulaId : chamadaService.idsChamadasExpiradas()) {
            try {
                chamadaService.encerrarExpirada(aulaId);
                log.info("Chamada da aula {} encerrada automaticamente.", aulaId);
            } catch (RuntimeException ex) {
                log.error("Falha ao encerrar automaticamente a chamada da aula {}", aulaId, ex);
            }
        }
    }
}
