package com.automacao.backend.application.infrastructure.export;

import java.util.List;

/**
 * Relatório tabular neutro de formato, renderizado em CSV ou PDF.
 *
 * @param titulo     título do documento (PDF) / nome base do arquivo
 * @param cabecalho  linhas informativas exibidas acima da tabela (ex.: turma, período)
 * @param colunas    nomes das colunas
 * @param linhas     valores já formatados; {@code null} vira célula vazia
 */
public record Tabela(String titulo, List<String> cabecalho, List<String> colunas, List<List<String>> linhas) { }
