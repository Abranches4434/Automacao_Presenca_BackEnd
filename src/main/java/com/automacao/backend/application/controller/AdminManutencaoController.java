package com.automacao.backend.application.controller;

import com.automacao.backend.application.infrastructure.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/admin/manutencao")
@PreAuthorize("hasRole('ADMIN')")
public class AdminManutencaoController {

    private final JdbcTemplate jdbcTemplate;
    private final CurrentUser currentUser;

    @GetMapping("/diagnostico")
    public ResponseEntity<Map<String, Object>> diagnostico() {
        return ResponseEntity.ok(Map.of(
            "render", System.getenv("RENDER") != null,
            "renderServiceId", System.getenv("RENDER_SERVICE_ID") != null
        ));
    }

    @PostMapping("/limpar-dados")
    @Transactional
    public ResponseEntity<Map<String, Object>> limparDados(
        @RequestHeader("X-Confirmacao") String confirmacao
    ) {
        if (!"LIMPAR-DADOS".equals(confirmacao)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", "Confirmação inválida."));
        }

        UUID adminId = currentUser.usuarioId();
        List<String> tabelas = jdbcTemplate.queryForList(
            """
                SELECT quote_ident(tablename)
                FROM pg_tables
                WHERE schemaname = 'public'
                  AND tablename NOT IN ('usuario', 'flyway_schema_history')
                ORDER BY tablename
                """,
            String.class
        );

        if (!tabelas.isEmpty()) {
            jdbcTemplate.execute(
                "TRUNCATE TABLE " + String.join(", ", tabelas) + " RESTART IDENTITY CASCADE"
            );
        }

        int usuariosRemovidos = jdbcTemplate.update(
            "DELETE FROM usuario WHERE id <> ?",
            adminId
        );

        return ResponseEntity.ok(Map.of(
            "usuariosRemovidos", usuariosRemovidos,
            "tabelasLimpas", tabelas.size()
        ));
    }
}
