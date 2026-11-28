package com.automacao.backend.application.dto.ble;

import java.time.LocalDateTime;
import java.util.UUID;

public record TokenBleResponse(UUID identificador, LocalDateTime expiraEm) { }
