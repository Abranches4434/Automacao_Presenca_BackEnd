-- Migração V7: Matrícula redesenhada (F5 / §5.9 / §9.2)
-- A tabela da V1 era um esqueleto (id, estudante_id) sem turma: linhas legadas não têm significado
-- acadêmico e não podem receber turma_id NOT NULL, por isso são descartadas.
DELETE FROM matricula;

ALTER TABLE matricula
    ALTER COLUMN estudante_id SET NOT NULL,
    ADD COLUMN turma_id UUID NOT NULL REFERENCES turma (id),
    ADD COLUMN situacao VARCHAR(20) NOT NULL DEFAULT 'ATIVA',
    ADD COLUMN media_final NUMERIC(4, 2),
    ADD COLUMN frequencia_final NUMERIC(5, 2),
    ADD COLUMN matriculada_em TIMESTAMP(6) NOT NULL,
    ADD COLUMN trancada_em TIMESTAMP(6),
    ADD COLUMN cancelada_em TIMESTAMP(6),
    ADD COLUMN motivo_cancelamento VARCHAR(300),
    ADD COLUMN criado_em TIMESTAMP(6),
    ADD COLUMN atualizado_em TIMESTAMP(6),
    ADD CONSTRAINT ck_matricula_situacao CHECK (situacao IN
        ('ATIVA', 'TRANCADA', 'CANCELADA', 'APROVADO', 'REPROVADO_NOTA', 'REPROVADO_FALTA')),
    ADD CONSTRAINT ck_matricula_cancelada CHECK (situacao <> 'CANCELADA' OR cancelada_em IS NOT NULL);

-- RN-MAT-04: no máximo uma matrícula não cancelada por estudante/turma; após cancelar, permite rematrícula
CREATE UNIQUE INDEX uk_matricula_estudante_turma_vigente
    ON matricula (estudante_id, turma_id) WHERE situacao <> 'CANCELADA';

CREATE INDEX idx_matricula_turma_situacao ON matricula (turma_id, situacao);
CREATE INDEX idx_matricula_estudante_situacao ON matricula (estudante_id, situacao);
