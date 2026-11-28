-- Migração V8: Presenças (F6 / §5.10 / §9.2 / §9.3)

CREATE TABLE presenca (
    id UUID PRIMARY KEY,
    aula_id UUID NOT NULL REFERENCES aula (id),
    matricula_id UUID NOT NULL REFERENCES matricula (id),
    situacao VARCHAR(20) NOT NULL,
    origem VARCHAR(20) NOT NULL,
    registrada_em TIMESTAMP(6) NOT NULL,
    registrada_por_id UUID REFERENCES usuario (id),
    justificativa VARCHAR(500),
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6),
    CONSTRAINT uk_presenca_aula_matricula UNIQUE (aula_id, matricula_id),
    CONSTRAINT ck_presenca_situacao CHECK (situacao IN ('PRESENTE', 'AUSENTE', 'JUSTIFICADA')),
    CONSTRAINT ck_presenca_origem CHECK (origem IN ('CHECKIN', 'PROFESSOR', 'SISTEMA')),
    -- RN-PRE-09: justificada exige texto
    CONSTRAINT ck_presenca_justificativa CHECK (situacao <> 'JUSTIFICADA' OR justificativa IS NOT NULL)
);

CREATE INDEX idx_presenca_matricula ON presenca (matricula_id);
CREATE INDEX idx_presenca_aula ON presenca (aula_id);
CREATE INDEX idx_presenca_aula_situacao ON presenca (aula_id, situacao);

-- §9.3: defesa em profundidade — a matrícula da presença precisa ser da mesma turma da aula
CREATE FUNCTION fn_presenca_mesma_turma() RETURNS trigger AS $$
BEGIN
    IF (SELECT turma_id FROM aula WHERE id = NEW.aula_id)
       IS DISTINCT FROM (SELECT turma_id FROM matricula WHERE id = NEW.matricula_id) THEN
        RAISE EXCEPTION 'presenca: matricula % nao pertence a turma da aula %', NEW.matricula_id, NEW.aula_id;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_presenca_mesma_turma
    BEFORE INSERT OR UPDATE OF aula_id, matricula_id ON presenca
    FOR EACH ROW EXECUTE FUNCTION fn_presenca_mesma_turma();
