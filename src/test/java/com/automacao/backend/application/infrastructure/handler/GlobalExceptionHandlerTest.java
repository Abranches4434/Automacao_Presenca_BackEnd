package com.automacao.backend.application.infrastructure.handler;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.exception.TooManyRequestsException;
import com.automacao.backend.config.ClockConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-03-23T12:00:00Z"), ClockConfig.ZONA_PADRAO);
        mockMvc = MockMvcBuilders.standaloneSetup(new DummyController())
                .setControllerAdvice(new GlobalExceptionHandler(fixedClock))
                .build();
    }

    @Test
    void deveRetornar404ParaNotFoundException() throws Exception {
        mockMvc.perform(get("/dummy/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Recurso não encontrado."))
                .andExpect(jsonPath("$.path").value("/dummy/not-found"));
    }

    @Test
    void deveRetornar409ParaDataAlreadyRegistered() throws Exception {
        mockMvc.perform(get("/dummy/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Já cadastrado."));
    }

    @Test
    void deveRetornar400ParaInvalidDataException() throws Exception {
        mockMvc.perform(get("/dummy/invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Dado inválido."));
    }

    @Test
    void deveRetornar422ParaBusinessRuleException() throws Exception {
        mockMvc.perform(get("/dummy/business"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Regra de negócio violada."));
    }

    @Test
    void deveRetornar404ParaRotaInexistenteE405ParaMetodoNaoSuportado() throws Exception {
        mockMvc.perform(get("/rota/que/nao/existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(post("/dummy/not-found"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void deveRetornar429ParaTooManyRequestsException() throws Exception {
        mockMvc.perform(get("/dummy/too-many"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void deveRetornar403ParaForbiddenOperationException() throws Exception {
        mockMvc.perform(get("/dummy/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Operação proibida."));
    }

    @Test
    void deveRetornar400ComCamposParaValidacaoBeanValidation() throws Exception {
        mockMvc.perform(post("/dummy/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fields[0].field").value("nome"));
    }

    @Test
    void deveRetornar400ParaUuidInvalidoNoPath() throws Exception {
        mockMvc.perform(get("/dummy/uuid/nao-eh-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @RestController
    static class DummyController {
        @GetMapping("/dummy/not-found")
        void notFound() {
            throw new NotFoundException("Recurso não encontrado.");
        }

        @GetMapping("/dummy/conflict")
        void conflict() {
            throw new DataAlreadyRegistered("Já cadastrado.");
        }

        @GetMapping("/dummy/invalid")
        void invalid() {
            throw new InvalidDataException("Dado inválido.");
        }

        @GetMapping("/dummy/business")
        void business() {
            throw new BusinessRuleException("Regra de negócio violada.");
        }

        @GetMapping("/dummy/too-many")
        void tooMany() {
            throw new TooManyRequestsException("Muitas tentativas.");
        }

        @GetMapping("/dummy/forbidden")
        void forbidden() {
            throw new ForbiddenOperationException("Operação proibida.");
        }

        @PostMapping("/dummy/validate")
        void validate(@RequestBody @Valid DummyBody body) {
        }

        @GetMapping("/dummy/uuid/{id}")
        void uuid(@PathVariable UUID id) {
        }
    }

    record DummyBody(@NotBlank String nome) {
    }
}
