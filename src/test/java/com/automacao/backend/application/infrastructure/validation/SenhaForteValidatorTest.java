package com.automacao.backend.application.infrastructure.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SenhaForteValidatorTest {

    private final SenhaForteValidator validator = new SenhaForteValidator();

    @Test
    void deveAceitarSenhaValida() {
        assertTrue(validator.isValid("Senha123", null));
        assertTrue(validator.isValid("a1".repeat(36), null)); // 72 chars
    }

    @Test
    void deveRejeitarSenhaCurtaOuAcimaDe72Caracteres() {
        assertFalse(validator.isValid("Abc1234", null));
        assertFalse(validator.isValid("a1".repeat(37), null)); // 74 chars
    }

    @Test
    void deveRejeitarSenhaSemLetraOuSemDigito() {
        assertFalse(validator.isValid("12345678", null));
        assertFalse(validator.isValid("abcdefgh", null));
    }
}
