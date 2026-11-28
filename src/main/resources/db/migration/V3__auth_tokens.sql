-- Tokens de autenticação e redefinição de senha (F2 / SEC-03 / §4.6)

CREATE TABLE refresh_token (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES usuario (id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expira_em TIMESTAMP(6) NOT NULL,
    revogado_em TIMESTAMP(6),
    substituido_por UUID,
    ip_origem VARCHAR(45),
    user_agent VARCHAR(255),
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6)
);

CREATE INDEX idx_refresh_token_usuario ON refresh_token (usuario_id);
CREATE INDEX idx_refresh_token_expira ON refresh_token (expira_em);

CREATE TABLE password_reset_token (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES usuario (id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expira_em TIMESTAMP(6) NOT NULL,
    usado_em TIMESTAMP(6),
    criado_em TIMESTAMP(6),
    atualizado_em TIMESTAMP(6)
);

CREATE INDEX idx_password_reset_usuario ON password_reset_token (usuario_id);
CREATE INDEX idx_password_reset_expira ON password_reset_token (expira_em);
