package com.automacao.backend.application.dto.aula;

import com.automacao.backend.domain.service.SincronizacaoAulasService.ResultadoSincronizacao;

/**
 * Resultado de {@code POST /turmas/{id}/gerar-aulas}.
 *
 * @param criadas                aulas novas
 * @param ignoradas              (horário, data) que já tinham aula — reexecução é segura
 * @param puladasPorDiaNaoLetivo datas puladas por feriado/recesso/evento
 * @param removidas              aulas futuras agendadas removidas por não constarem mais na grade
 * @param canceladas             aulas futuras com conteúdo já registrado, canceladas em vez de removidas
 * @param atualizadas            aulas futuras cujo horário/sala foi atualizado a partir do slot
 */
public record GeracaoAulasResponse(
    int criadas,
    int ignoradas,
    int puladasPorDiaNaoLetivo,
    int removidas,
    int canceladas,
    int atualizadas
) {
    public static GeracaoAulasResponse fromResultado(ResultadoSincronizacao r) {
        return new GeracaoAulasResponse(
            r.criadas(), r.ignoradas(), r.puladasPorDiaNaoLetivo(), r.removidas(), r.canceladas(), r.atualizadas()
        );
    }
}
