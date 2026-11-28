-- Ajustes de cadastros existentes (F1 / §2.3 / §5.3)

ALTER TABLE usuario
    ADD COLUMN administrador BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN senha_temporaria BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN tentativas_falhas INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN bloqueado_ate TIMESTAMP(6),
    ADD COLUMN ultimo_login_em TIMESTAMP(6),
    ADD COLUMN atualizado_em TIMESTAMP(6);

ALTER TABLE curso
    ADD COLUMN codigo VARCHAR(20),
    ADD COLUMN duracao_semestres INTEGER,
    ADD COLUMN atualizado_em TIMESTAMP(6);

UPDATE curso
SET codigo = UPPER(LEFT(REGEXP_REPLACE(nome, '[^A-Za-z0-9]', '', 'g'), 10)) || '_' || LEFT(REPLACE(id::text, '-', ''), 6),
    duracao_semestres = 8
WHERE codigo IS NULL;

ALTER TABLE curso
    ALTER COLUMN codigo SET NOT NULL,
    ALTER COLUMN duracao_semestres SET NOT NULL,
    ADD CONSTRAINT uk_curso_codigo UNIQUE (codigo),
    ADD CONSTRAINT ck_curso_duracao_semestres CHECK (duracao_semestres > 0);

ALTER TABLE estudante
    ADD COLUMN registro_academico VARCHAR(20),
    ADD COLUMN data_ingresso DATE,
    ADD COLUMN situacao_academica VARCHAR(20) NOT NULL DEFAULT 'ATIVO',
    ADD COLUMN atualizado_em TIMESTAMP(6);

WITH seq AS (
    SELECT id,
           TO_CHAR(COALESCE(criado_em, NOW()), 'YYYY') || LPAD((ROW_NUMBER() OVER (ORDER BY id))::text, 6, '0') AS ra,
           COALESCE(criado_em::date, CURRENT_DATE) AS dt
    FROM estudante
    WHERE registro_academico IS NULL
)
UPDATE estudante e
SET registro_academico = seq.ra,
    data_ingresso = seq.dt
FROM seq
WHERE e.id = seq.id;

-- Garante integridade de curso_id antes de tornar NOT NULL
DELETE FROM estudante WHERE curso_id IS NULL;

ALTER TABLE estudante
    ALTER COLUMN registro_academico SET NOT NULL,
    ALTER COLUMN data_ingresso SET NOT NULL,
    ALTER COLUMN curso_id SET NOT NULL,
    ADD CONSTRAINT uk_estudante_ra UNIQUE (registro_academico);

ALTER TABLE professor
    ADD COLUMN titulacao VARCHAR(20),
    ADD COLUMN data_contratacao DATE,
    ADD COLUMN atualizado_em TIMESTAMP(6);

ALTER TABLE disciplina
    ADD COLUMN atualizado_em TIMESTAMP(6);

ALTER TABLE periodo_letivo
    ADD COLUMN situacao VARCHAR(20) NOT NULL DEFAULT 'PLANEJADO',
    ADD COLUMN atualizado_em TIMESTAMP(6),
    ADD CONSTRAINT ck_periodo_datas CHECK (data_fim > data_inicio);
