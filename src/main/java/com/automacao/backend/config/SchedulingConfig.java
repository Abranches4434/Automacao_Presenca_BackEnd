package com.automacao.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Habilita jobs agendados (ex.: encerramento automático de chamadas expiradas — RN-PRE-06). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
