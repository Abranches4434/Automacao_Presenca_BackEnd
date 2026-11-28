-- Migração V6: Aulas datadas (F4 / §5.7 / §9.2)

CREATE TABLE aula (
    id UUID PRIMARY KEY,
    turma_id UUID NOT NULL REFERENCES turma (id),
    horario_aula_id UUID REFERENCES horario_aula (id),
    data DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fim TIME NOT NULL,
    duracao_minutos INTEGER NOT NULL,
    sala VARCHAR(50),
    tipo VARCHAR(20) NOT NULL DEFAULT 'REGULAR',
    status VARCHAR(20) NOT NULL DEFAULT 'AGENDADA',
    conteudo VARCHAR(1000),
    motivo_cancelamento VARCHAR(300),
    chamada_aberta_em TIMESTAMP(6),
    chamada_expira_em TIMESTAMP(6),
    codigo_chamada VARCHAR(10),
    versao BIGINT DEFAULT 0,
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6),
    CONSTRAINT ck_aula_duracao CHECK (duracao_minutos > 0),
    CONSTRAINT ck_aula_hora_fim CHECK (hora_fim > hora_inicio),
    -- Aula REGULAR sempre nasce de um horário; REPOSICAO/EXTRA nunca têm horário
    CONSTRAINT ck_aula_tipo_horario CHECK ((tipo = 'REGULAR') = (horario_aula_id IS NOT NULL)),
    -- RN-AUL-07: cancelamento exige motivo
    CONSTRAINT ck_aula_cancelamento CHECK (status <> 'CANCELADA' OR motivo_cancelamento IS NOT NULL)
);

-- RN-AUL-03: geração idempotente (um horário gera no máximo uma aula por data)
CREATE UNIQUE INDEX uk_aula_horario_data ON aula (horario_aula_id, data) WHERE horario_aula_id IS NOT NULL;

CREATE INDEX idx_aula_turma_data ON aula (turma_id, data);
CREATE INDEX idx_aula_data ON aula (data);
CREATE INDEX idx_aula_turma_status ON aula (turma_id, status);
