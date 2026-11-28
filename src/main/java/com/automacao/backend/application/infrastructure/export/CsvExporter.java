package com.automacao.backend.application.infrastructure.export;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/**
 * CSV compatível com Excel em pt-BR: separador ';', UTF-8 com BOM e aspas quando necessário (RFC 4180).
 * Valores que começam com =, +, - ou @ recebem um apóstrofo para evitar injeção de fórmulas.
 */
public final class CsvExporter {

    private static final String BOM = "﻿";
    private static final char SEPARADOR = ';';

    private CsvExporter() { }

    public static byte[] exportar(Tabela tabela) {
        StringBuilder sb = new StringBuilder(BOM);
        sb.append(linha(tabela.colunas()));
        for (List<String> l : tabela.linhas()) {
            sb.append(linha(l));
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String linha(List<String> valores) {
        return valores.stream().map(CsvExporter::celula).collect(Collectors.joining(String.valueOf(SEPARADOR))) + "\r\n";
    }

    static String celula(String valor) {
        if (valor == null) {
            return "";
        }
        String v = valor;
        if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0 && !v.matches("-?\\d+([.,]\\d+)?")) {
            v = "'" + v;
        }
        if (v.indexOf(SEPARADOR) >= 0 || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
