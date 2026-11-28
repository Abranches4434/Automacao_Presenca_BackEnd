-- Migração V9: Log de auditoria (§5.15)
-- Antecipado da F8 para a F6: presença (RN-PRE-12) e nota (RN-NOT-06) já precisam ser auditadas.
-- Com isso a numeração prevista no §9.2 desloca: avaliação/nota = V10, matriz/pré-requisito = V11.

CREATE TABLE log_auditoria (
    id UUID PRIMARY KEY,
    entidade VARCHAR(60) NOT NULL,
    entidade_id UUID NOT NULL,
    acao VARCHAR(20) NOT NULL,
    usuario_id UUID,
    dados_antes JSONB,
    dados_depois JSONB,
    ocorrido_em TIMESTAMP(6) NOT NULL,
    ip_origem VARCHAR(45)
);

CREATE INDEX idx_log_auditoria_entidade ON log_auditoria (entidade, entidade_id, ocorrido_em DESC);
CREATE INDEX idx_log_auditoria_usuario ON log_auditoria (usuario_id, ocorrido_em DESC);

-- Somente INSERT: bloqueia UPDATE/DELETE mesmo para a própria aplicação
CREATE FUNCTION fn_log_auditoria_imutavel() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'log_auditoria e somente insercao';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_log_auditoria_imutavel
    BEFORE UPDATE OR DELETE ON log_auditoria
    FOR EACH ROW EXECUTE FUNCTION fn_log_auditoria_imutavel();
