package com.automacao.backend.application.infrastructure.security;

import com.automacao.backend.application.infrastructure.exception.TooManyRequestsException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limit simples em memória (janela deslizante por chave).
 * Adequado para uma única instância; com múltiplas instâncias, substituir por solução distribuída.
 */
@RequiredArgsConstructor
@Service
public class RateLimitService {

    /** Acima deste número de chaves, as janelas vazias/expiradas são removidas para não vazar memória. */
    private static final int LIMITE_CHAVES_PARA_LIMPEZA = 10_000;

    private final Clock clock;
    private final Map<String, Deque<Instant>> buckets = new ConcurrentHashMap<>();

    public void checkAndConsume(String key, int maxAttempts, long windowSeconds) {
        Instant agora = clock.instant();
        Instant cutoff = agora.minusSeconds(windowSeconds);

        if (buckets.size() > LIMITE_CHAVES_PARA_LIMPEZA) {
            limparExpirados(cutoff);
        }

        Deque<Instant> timestamps = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxAttempts) {
                throw new TooManyRequestsException("Muitas tentativas em sequência. Aguarde alguns minutos e tente novamente.");
            }
            timestamps.addLast(agora);
        }
    }

    private void limparExpirados(Instant cutoff) {
        buckets.entrySet().removeIf(entry -> {
            Deque<Instant> timestamps = entry.getValue();
            synchronized (timestamps) {
                return timestamps.isEmpty() || timestamps.peekLast().isBefore(cutoff);
            }
        });
    }
}
