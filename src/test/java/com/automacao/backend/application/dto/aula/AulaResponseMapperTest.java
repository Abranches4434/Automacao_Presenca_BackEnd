package com.automacao.backend.application.dto.aula;

import com.automacao.backend.application.dto.aula.AulaResponse.MinhaPresenca;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class AulaResponseMapperTest {

    @Test
    void deveExporDisciplinaETurmaSemExporCodigoDaChamada() throws Exception {
        Turma turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setCodigo("T01");
        Disciplina disciplina = new Disciplina();
        disciplina.setId(UUID.randomUUID());
        disciplina.setNome("Tecnologia de Comunicação de Dados");
        turma.setDisciplina(disciplina);

        Aula aula = new Aula();
        aula.setId(UUID.randomUUID());
        aula.setTurma(turma);
        aula.setCodigoChamada("A1B2C3");

        AulaResponse resposta = AulaResponse.fromEntity(aula);

        assertEquals("T01", resposta.turmaCodigo());
        assertEquals("Tecnologia de Comunicação de Dados", resposta.disciplinaNome());
        String json = new ObjectMapper().writeValueAsString(resposta);
        assertFalse(json.contains("codigoChamada"));
        assertFalse(json.contains("A1B2C3"));
    }

    @Test
    void deveMapearMinhaPresencaQuandoInformada() {
        Presenca presenca = new Presenca();
        presenca.setSituacao(PresencaSituacao.PRESENTE);
        presenca.setRegistradaEm(LocalDateTime.of(2026, 3, 16, 18, 3, 12));

        AulaResponse resposta = AulaResponse.fromEntity(new Aula(), MinhaPresenca.from(presenca));

        assertEquals(PresencaSituacao.PRESENTE, resposta.minhaPresenca().situacao());
        assertEquals(LocalDateTime.of(2026, 3, 16, 18, 3, 12), resposta.minhaPresenca().registradaEm());
        assertNull(AulaResponse.fromEntity(new Aula()).minhaPresenca());
    }

    @Test
    void deveSerNullSafeQuandoTurmaOuDisciplinaEstaoAusentes() {
        Aula aula = new Aula();
        aula.setId(UUID.randomUUID());

        AulaResponse resposta = AulaResponse.fromEntity(aula);

        assertNull(resposta.turmaCodigo());
        assertNull(resposta.disciplinaNome());

        Turma turma = new Turma();
        turma.setId(UUID.randomUUID());
        aula.setTurma(turma);

        resposta = AulaResponse.fromEntity(aula);

        assertNull(resposta.turmaCodigo());
        assertNull(resposta.disciplinaNome());
    }
}
