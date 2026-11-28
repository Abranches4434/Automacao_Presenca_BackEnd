package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.auditoria.LogAuditoriaFilter;
import com.automacao.backend.application.dto.auditoria.LogAuditoriaResponse;
import com.automacao.backend.application.usecases.auditoria.GetLogsAuditoriaUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AllArgsConstructor
@RestController
@RequestMapping("/auditoria")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Auditoria", description = "Trilha de alterações sensíveis (somente leitura)")
public class AuditoriaController {

    private final GetLogsAuditoriaUseCase getLogsAuditoriaUseCase;

    @GetMapping
    @Operation(summary = "Consulta o log de auditoria", description = "Filtros: entidade, entidadeId, usuarioId, acao, de, ate.")
    public ResponseEntity<Page<LogAuditoriaResponse>> consultar(
        @ParameterObject LogAuditoriaFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getLogsAuditoriaUseCase.execute(filter, pageable));
    }
}
