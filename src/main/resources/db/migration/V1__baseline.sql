-- Baseline do schema inicial existente antes da adoção do Flyway

CREATE TABLE usuario (
    id UUID PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    senha VARCHAR(255) NOT NULL,
    cpf VARCHAR(11) NOT NULL UNIQUE,
    criado_em TIMESTAMP(6),
    status BOOLEAN
);

CREATE TABLE curso (
    id UUID PRIMARY KEY,
    nome VARCHAR(100) NOT NULL UNIQUE,
    descricao VARCHAR(200) NOT NULL,
    criado_em TIMESTAMP(6),
    status BOOLEAN
);

CREATE TABLE disciplina (
    id UUID PRIMARY KEY,
    codigo VARCHAR(20) NOT NULL UNIQUE,
    nome VARCHAR(100) NOT NULL,
    ementa VARCHAR(1000),
    carga_horaria INTEGER NOT NULL,
    criado_em TIMESTAMP(6),
    status BOOLEAN
);

CREATE TABLE periodo_letivo (
    id UUID PRIMARY KEY,
    nome VARCHAR(20) NOT NULL UNIQUE,
    data_inicio DATE NOT NULL,
    data_fim DATE NOT NULL,
    criado_em TIMESTAMP(6),
    status BOOLEAN
);

CREATE TABLE estudante (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL UNIQUE REFERENCES usuario (id),
    curso_id UUID REFERENCES curso (id),
    criado_em TIMESTAMP(6),
    status BOOLEAN
);

CREATE TABLE professor (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL UNIQUE REFERENCES usuario (id),
    registro VARCHAR(20) NOT NULL UNIQUE,
    departamento VARCHAR(100),
    criado_em TIMESTAMP(6),
    status BOOLEAN
);

CREATE TABLE matricula (
    id UUID PRIMARY KEY,
    estudante_id UUID REFERENCES estudante (id)
);
