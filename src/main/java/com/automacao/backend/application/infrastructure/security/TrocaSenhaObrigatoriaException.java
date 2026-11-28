package com.automacao.backend.application.infrastructure.security;

import org.springframework.security.access.AccessDeniedException;

/** SEC-02: o usuário está com senha temporária e precisa trocá-la (PATCH /me/senha) antes de usar a API. */
public class TrocaSenhaObrigatoriaException extends AccessDeniedException {
    public TrocaSenhaObrigatoriaException() {
        super("Troca de senha obrigatória: altere a senha temporária em PATCH /me/senha e renove o token em /auth/refresh.");
    }
}
