CREATE TABLE token_beacon (
    id UUID PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL,
    estudante_id UUID NOT NULL REFERENCES estudante (id),
    criado_em TIMESTAMP(6) NOT NULL,
    expira_em TIMESTAMP(6) NOT NULL,
    consumido_em TIMESTAMP(6),
    aula_id UUID REFERENCES aula (id),
    CONSTRAINT uk_token_beacon_hash UNIQUE (token_hash),
    CONSTRAINT ck_token_beacon_consumo CHECK ((consumido_em IS NULL) = (aula_id IS NULL))
);

CREATE INDEX idx_token_beacon_estudante_expira ON token_beacon (estudante_id, expira_em);
CREATE INDEX idx_token_beacon_expira ON token_beacon (expira_em);

ALTER TABLE presenca DROP CONSTRAINT ck_presenca_origem;
ALTER TABLE presenca ADD CONSTRAINT ck_presenca_origem
    CHECK (origem IN ('CHECKIN', 'PROFESSOR', 'SISTEMA', 'BLE'));
