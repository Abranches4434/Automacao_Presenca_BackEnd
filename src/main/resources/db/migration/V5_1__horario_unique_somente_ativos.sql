-- Migração V5.1: a unicidade (turma, dia, início) passa a valer apenas para horários ATIVOS.
-- Antes, um horário desativado impedia recadastrar o mesmo slot (409 por violação de constraint).

ALTER TABLE horario_aula DROP CONSTRAINT uk_horario_turma_dia_inicio;

CREATE UNIQUE INDEX uk_horario_turma_dia_inicio_ativo
    ON horario_aula (turma_id, dia_semana, hora_inicio)
    WHERE status = TRUE;
