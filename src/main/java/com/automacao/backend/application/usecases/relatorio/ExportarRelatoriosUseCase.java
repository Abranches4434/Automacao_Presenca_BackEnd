package com.automacao.backend.application.usecases.relatorio;

import com.automacao.backend.application.dto.nota.PautaResponse;
import com.automacao.backend.application.dto.relatorio.BoletimResponse;
import com.automacao.backend.application.dto.relatorio.DiarioClasseResponse;
import com.automacao.backend.application.infrastructure.export.CsvExporter;
import com.automacao.backend.application.infrastructure.export.PdfExporter;
import com.automacao.backend.application.infrastructure.export.Tabela;
import com.automacao.backend.application.usecases.nota.GetPautaUseCase;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Exportação CSV/PDF dos relatórios (F9). Reaproveita os use cases de consulta — as mesmas regras de acesso
 * (professor da turma, próprio estudante, ADMIN) valem para a exportação.
 */
@AllArgsConstructor
@Service
public class ExportarRelatoriosUseCase {

    public enum Formato { CSV, PDF }

    private static final DateTimeFormatter DIA_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final GetDiarioClasseUseCase getDiarioClasseUseCase;
    private final GetPautaUseCase getPautaUseCase;
    private final GetBoletimUseCase getBoletimUseCase;
    private final Clock clock;

    public ArquivoExportado diario(UUID turmaId, Formato formato) {
        DiarioClasseResponse d = getDiarioClasseUseCase.execute(turmaId);
        List<String> colunas = new ArrayList<>(List.of("Estudante", "RA"));
        d.aulas().forEach(a -> colunas.add(DIA_HORA.format(a.data().atTime(a.horaInicio()))));
        colunas.addAll(List.of("Min. presentes", "Min. falta", "Freq. parcial (%)"));

        List<List<String>> linhas = d.alunos().stream().map(l -> {
            List<String> linha = new ArrayList<>(List.of(l.estudante().nome(), l.estudante().registroAcademico()));
            linha.addAll(l.marcas());
            linha.addAll(Arrays.asList(String.valueOf(l.minutosPresentes()), String.valueOf(l.minutosDeFalta()), numero(l.frequenciaParcial())));
            return linha;
        }).toList();

        Tabela tabela = new Tabela("Diário de classe — " + d.disciplinaNome(),
            List.of("Turma: " + turmaId, "Legenda: P = presente, F = falta, J = justificada"), colunas, linhas);
        return gerar(tabela, formato, "diario-" + turmaId);
    }

    public ArquivoExportado pauta(UUID turmaId, Formato formato) {
        PautaResponse p = getPautaUseCase.execute(turmaId);
        List<String> colunas = new ArrayList<>(List.of("Estudante", "RA"));
        p.avaliacoes().forEach(a -> colunas.add(a.nome() + " (" + numero(a.peso()) + "%)"));
        colunas.addAll(List.of("Média parcial", "Média final"));

        List<List<String>> linhas = p.alunos().stream().map(l -> {
            List<String> linha = new ArrayList<>(List.of(l.estudante().nome(), l.estudante().registroAcademico()));
            l.notas().forEach(n -> linha.add(numero(n)));
            linha.addAll(Arrays.asList(numero(l.mediaParcial()), numero(l.mediaFinal())));
            return linha;
        }).toList();

        Tabela tabela = new Tabela("Pauta de notas", List.of("Turma: " + turmaId, "Soma dos pesos: " + numero(p.somaPesos()) + "%"),
            colunas, linhas);
        return gerar(tabela, formato, "pauta-" + turmaId);
    }

    public ArquivoExportado boletim(UUID estudanteId, UUID periodoLetivoId, Formato formato) {
        BoletimResponse b = getBoletimUseCase.execute(estudanteId, periodoLetivoId);
        List<List<String>> linhas = b.disciplinas().stream()
            .map(i -> Arrays.asList(i.disciplinaCodigo() + " — " + i.disciplinaNome(), i.turmaCodigo(), i.situacao().name(),
                numero(i.mediaParcial()), numero(i.mediaFinal()), numero(i.frequenciaParcial()), numero(i.frequenciaFinal())))
            .toList();
        Tabela tabela = new Tabela("Boletim — " + b.periodo().nome(),
            List.of("Estudante: " + b.estudante().nome() + " (RA " + b.estudante().registroAcademico() + ")"),
            List.of("Disciplina", "Turma", "Situação", "Média parcial", "Média final", "Freq. parcial (%)", "Freq. final (%)"),
            linhas);
        return gerar(tabela, formato, "boletim-" + b.estudante().registroAcademico() + "-" + b.periodo().nome());
    }

    private ArquivoExportado gerar(Tabela tabela, Formato formato, String nomeBase) {
        String nome = nomeBase.replaceAll("[^A-Za-z0-9._-]", "_");
        return formato == Formato.PDF
            ? new ArquivoExportado(nome + ".pdf", "application/pdf", PdfExporter.exportar(tabela, LocalDateTime.now(clock)))
            : new ArquivoExportado(nome + ".csv", "text/csv; charset=UTF-8", CsvExporter.exportar(tabela));
    }

    /** Decimal com vírgula (pt-BR); nulo vira célula vazia. */
    private static String numero(BigDecimal valor) {
        return valor == null ? null : valor.toPlainString().replace('.', ',');
    }

    public record ArquivoExportado(String nome, String contentType, byte[] conteudo) { }
}
