package com.automacao.backend.application.infrastructure.export;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** PDF tabular simples (OpenPDF). Tabelas com muitas colunas (diário) saem em paisagem. */
public final class PdfExporter {

    private static final DateTimeFormatter EMITIDO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color CINZA = new Color(230, 230, 230);

    private PdfExporter() { }

    public static byte[] exportar(Tabela tabela, LocalDateTime emitidoEm) {
        boolean paisagem = tabela.colunas().size() > 8;
        Document documento = new Document(paisagem ? PageSize.A4.rotate() : PageSize.A4, 28, 28, 28, 28);
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        PdfWriter.getInstance(documento, saida);
        documento.open();

        documento.add(new Paragraph(tabela.titulo(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14)));
        Font info = FontFactory.getFont(FontFactory.HELVETICA, 9);
        for (String linha : tabela.cabecalho()) {
            documento.add(new Paragraph(linha, info));
        }
        documento.add(new Paragraph("Emitido em " + EMITIDO.format(emitidoEm), FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8)));
        documento.add(new Paragraph(" "));

        int colunas = Math.max(tabela.colunas().size(), 1);
        float tamanho = colunas > 20 ? 6 : colunas > 10 ? 7 : 9;
        PdfPTable pdfTable = new PdfPTable(colunas);
        pdfTable.setWidthPercentage(100);
        pdfTable.setHeaderRows(1);

        Font fonteCabecalho = FontFactory.getFont(FontFactory.HELVETICA_BOLD, tamanho);
        for (String coluna : tabela.colunas()) {
            PdfPCell cell = new PdfPCell(new Phrase(coluna, fonteCabecalho));
            cell.setBackgroundColor(CINZA);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            pdfTable.addCell(cell);
        }
        Font fonte = FontFactory.getFont(FontFactory.HELVETICA, tamanho);
        for (List<String> linha : tabela.linhas()) {
            for (int i = 0; i < colunas; i++) {
                String valor = i < linha.size() && linha.get(i) != null ? linha.get(i) : "";
                PdfPCell cell = new PdfPCell(new Phrase(valor, fonte));
                cell.setHorizontalAlignment(i == 0 ? Element.ALIGN_LEFT : Element.ALIGN_CENTER);
                pdfTable.addCell(cell);
            }
        }
        documento.add(pdfTable);
        documento.close();
        return saida.toByteArray();
    }
}
