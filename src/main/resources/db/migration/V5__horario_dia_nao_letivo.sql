-- Migração V5: Horários de Aula e Dias Não Letivos (F3 / §5.5 / §5.6 / §9.2)

CREATE TABLE horario_aula (
    id UUID PRIMARY KEY,
    turma_id UUID NOT NULL REFERENCES turma (id),
    dia_semana VARCHAR(20) NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fim TIME NOT NULL,
    sala VARCHAR(50),
    status BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6),
    CONSTRAINT uk_horario_turma_dia_inicio UNIQUE (turma_id, dia_semana, hora_inicio),
    CONSTRAINT ck_horario_hora_fim CHECK (hora_fim > hora_inicio)
);

CREATE INDEX idx_horario_turma ON horario_aula (turma_id);
CREATE INDEX idx_horario_dia_inicio ON horario_aula (dia_semana, hora_inicio);

CREATE TABLE dia_nao_letivo (
    id UUID PRIMARY KEY,
    data DATE NOT NULL,
    descricao VARCHAR(150) NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    periodo_letivo_id UUID REFERENCES periodo_letivo (id),
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6),
    CONSTRAINT uk_dia_nao_letivo_periodo UNIQUE (data, periodo_letivo_id)
);

-- Índice único parcial para dias não letivos globais (onde periodo_letivo_id IS NULL)
CREATE UNIQUE INDEX uk_dia_nao_letivo_global ON dia_nao_letivo (data) WHERE periodo_letivo_id IS NULL;
CREATE INDEX idx_dia_nao_letivo_data ON dia_nao_letivo (data);
