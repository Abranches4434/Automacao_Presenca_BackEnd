package com.automacao.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "seguranca")
public class SecurityProperties {
    private Jwt jwt = new Jwt();
    private Cors cors = new Cors();
    private AdminBootstrap adminBootstrap = new AdminBootstrap();
    private RedefinicaoSenha redefinicaoSenha = new RedefinicaoSenha();

    @Getter
    @Setter
    public static class RedefinicaoSenha {
        /** Página do front que recebe o token: o e-mail leva {@code urlBase + token}. */
        private String urlBase = "http://localhost:5173/redefinir-senha?token=";
        private String remetente = "nao-responda@instituicao.edu.br";
        private long validadeMinutos = 30;
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long accessTokenExpirationMinutes = 15;
        private long refreshTokenExpirationDays = 7;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = List.of();
    }

    @Getter
    @Setter
    public static class AdminBootstrap {
        private String email;
        private String password;
    }
}
