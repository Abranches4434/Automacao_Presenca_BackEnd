-- Migração V11: Matriz curricular e pré-requisitos (F9 / §5.8 / §9.2)

CREATE TABLE matriz_curricular (
    id UUID PRIMARY KEY,
    curso_id UUID NOT NULL REFERENCES curso (id),
    disciplina_id UUID NOT NULL REFERENCES disciplina (id),
    periodo_sugerido INTEGER NOT NULL,
    obrigatoria BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6),
    CONSTRAINT uk_matriz_curso_disciplina UNIQUE (curso_id, disciplina_id),
    CONSTRAINT ck_matriz_periodo CHECK (periodo_sugerido > 0)
);

CREATE INDEX idx_matriz_curso ON matriz_curricular (curso_id);

CREATE TABLE pre_requisito (
    id UUID PRIMARY KEY,
    disciplina_id UUID NOT NULL REFERENCES disciplina (id),
    pre_requisito_id UUID NOT NULL REFERENCES disciplina (id),
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6),
    CONSTRAINT uk_pre_requisito UNIQUE (disciplina_id, pre_requisito_id),
    -- RN-PRQ-01: sem autorreferência (ciclos maiores são rejeitados no use case)
    CONSTRAINT ck_pre_requisito_diferente CHECK (disciplina_id <> pre_requisito_id)
);

CREATE INDEX idx_pre_requisito_disciplina ON pre_requisito (disciplina_id);

-- D-12: matrícula fora da matriz do curso do estudante, liberada explicitamente pelo ADMIN
ALTER TABLE matricula ADD COLUMN extracurricular BOOLEAN NOT NULL DEFAULT FALSE;
