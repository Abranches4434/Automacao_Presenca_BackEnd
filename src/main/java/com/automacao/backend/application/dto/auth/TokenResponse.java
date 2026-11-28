package com.automacao.backend.application.dto.auth;

public record TokenResponse(
    String accessToken,
    String refreshToken,
    long expiresIn,
    String tokenType,
    boolean senhaTemporaria
) {
    public TokenResponse(String accessToken, String refreshToken, long expiresIn, boolean senhaTemporaria) {
        this(accessToken, refreshToken, expiresIn, "Bearer", senhaTemporaria);
    }
}
