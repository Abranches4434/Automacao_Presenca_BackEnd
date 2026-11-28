package com.automacao.backend.application.controller;

import com.automacao.backend.application.usecases.relatorio.ExportarRelatoriosUseCase.ArquivoExportado;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/** Resposta de download (Content-Disposition: attachment) para os relatórios exportados. */
final class ArquivoResponse {

    private ArquivoResponse() { }

    static ResponseEntity<byte[]> de(ArquivoExportado arquivo) {
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(arquivo.nome(), StandardCharsets.UTF_8).build().toString())
            .contentType(MediaType.parseMediaType(arquivo.contentType()))
            .body(arquivo.conteudo());
    }
}
