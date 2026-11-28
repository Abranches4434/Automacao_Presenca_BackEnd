-- Migração V4: Tabela de Turma (F3 / §5.4 / §9.2)

CREATE TABLE turma (
    id UUID PRIMARY KEY,
    disciplina_id UUID NOT NULL REFERENCES disciplina (id),
    periodo_letivo_id UUID NOT NULL REFERENCES periodo_letivo (id),
    professor_id UUID NOT NULL REFERENCES professor (id),
    codigo VARCHAR(10) NOT NULL,
    vagas INTEGER NOT NULL,
    situacao VARCHAR(20) NOT NULL DEFAULT 'ABERTA',
    encerrada_em TIMESTAMP(6),
    versao BIGINT DEFAULT 0,
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6),
    CONSTRAINT uk_turma_disciplina_periodo_codigo UNIQUE (disciplina_id, periodo_letivo_id, codigo),
    CONSTRAINT ck_turma_vagas CHECK (vagas > 0)
);

CREATE INDEX idx_turma_periodo ON turma (periodo_letivo_id);
CREATE INDEX idx_turma_professor_periodo ON turma (professor_id, periodo_letivo_id);
CREATE INDEX idx_turma_disciplina ON turma (disciplina_id);
