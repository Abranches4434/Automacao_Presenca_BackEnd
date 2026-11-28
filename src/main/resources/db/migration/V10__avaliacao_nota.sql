-- Migração V10: Avaliações e Notas (F7 / §5.11 / §5.12 / §9.2)
-- (V9 foi usada pela auditoria, antecipada para a F6.)

CREATE TABLE avaliacao (
    id UUID PRIMARY KEY,
    turma_id UUID NOT NULL REFERENCES turma (id),
    nome VARCHAR(100) NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    peso NUMERIC(5, 2) NOT NULL,
    nota_maxima NUMERIC(5, 2) NOT NULL DEFAULT 10.00,
    data DATE,
    descricao VARCHAR(300),
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6),
    CONSTRAINT uk_avaliacao_turma_nome UNIQUE (turma_id, nome),
    CONSTRAINT ck_avaliacao_peso CHECK (peso > 0 AND peso <= 100),
    CONSTRAINT ck_avaliacao_nota_maxima CHECK (nota_maxima > 0),
    CONSTRAINT ck_avaliacao_tipo CHECK (tipo IN ('PROVA', 'TRABALHO', 'PROJETO', 'SEMINARIO', 'OUTRO'))
);

CREATE INDEX idx_avaliacao_turma ON avaliacao (turma_id);

CREATE TABLE nota (
    id UUID PRIMARY KEY,
    matricula_id UUID NOT NULL REFERENCES matricula (id),
    avaliacao_id UUID NOT NULL REFERENCES avaliacao (id),
    valor NUMERIC(5, 2) NOT NULL,
    lancada_por_id UUID NOT NULL REFERENCES usuario (id),
    lancada_em TIMESTAMP(6) NOT NULL,
    versao BIGINT DEFAULT 0,
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6),
    CONSTRAINT uk_nota_matricula_avaliacao UNIQUE (matricula_id, avaliacao_id),
    CONSTRAINT ck_nota_valor CHECK (valor >= 0)
);

CREATE INDEX idx_nota_avaliacao ON nota (avaliacao_id);
CREATE INDEX idx_nota_matricula ON nota (matricula_id);

-- §9.3: a matrícula da nota precisa ser da mesma turma da avaliação, e o valor não pode exceder a nota máxima
CREATE FUNCTION fn_nota_consistente() RETURNS trigger AS $$
DECLARE
    v_turma_avaliacao UUID;
    v_nota_maxima NUMERIC(5, 2);
BEGIN
    SELECT turma_id, nota_maxima INTO v_turma_avaliacao, v_nota_maxima FROM avaliacao WHERE id = NEW.avaliacao_id;
    IF v_turma_avaliacao IS DISTINCT FROM (SELECT turma_id FROM matricula WHERE id = NEW.matricula_id) THEN
        RAISE EXCEPTION 'nota: matricula % nao pertence a turma da avaliacao %', NEW.matricula_id, NEW.avaliacao_id;
    END IF;
    IF NEW.valor > v_nota_maxima THEN
        RAISE EXCEPTION 'nota: valor % maior que a nota maxima %', NEW.valor, v_nota_maxima;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_nota_consistente
    BEFORE INSERT OR UPDATE OF matricula_id, avaliacao_id, valor ON nota
    FOR EACH ROW EXECUTE FUNCTION fn_nota_consistente();
