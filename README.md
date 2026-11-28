
# Automação de Presença — Backend

API REST para gestão acadêmica e controle de presença online (usuários, estudantes, professores, cursos, disciplinas, períodos letivos, turmas, horários, aulas, matrículas, presenças, avaliações e notas).

## Stack

- **Java 21** · **Spring Boot 4.1.2**
- **PostgreSQL 16** · **Flyway** · **Spring Data JPA**
- **Spring Security** · **springdoc-openapi 3.2.0**
- **Testcontainers** (PostgreSQL) para testes de integração

## Arquitetura

```text
com.automacao.backend
├── config/                         Configurações (Clock, OpenAPI, Security, Properties)
├── domain/                         Entidades JPA e repositórios Spring Data
└── application/
    ├── controller/                 Controllers REST
    ├── dto/<modulo>/               Records *Request e *Response
    ├── usecases/<modulo>/          Casos de uso (@Service, método único execute)
    └── infrastructure/
        ├── exception/              Exceções de domínio e aplicação
        └── handler/                GlobalExceptionHandler e ApiError
```

## Pré-requisitos

- Java 21
- Docker (para banco local via `docker compose` e testes de integração com Testcontainers)

## Como executar localmente

1. Copie `.env.example` para `.env` e ajuste as variáveis se necessário.
2. Suba o PostgreSQL:
    ```bash
    docker compose up -d
    ```
3. Execute a aplicação:
    ```bash
    ./mvnw spring-boot:run
    ```
4. Acesse a documentação Swagger (disponível no profile `dev`):
    - `http://localhost:8080/swagger-ui.html`

## Variáveis de ambiente

| Variável                 | Descrição                                | Padrão (`dev`)                                |
| ------------------------ | ---------------------------------------- | --------------------------------------------- |
| `SPRING_PROFILES_ACTIVE` | Profile ativo (`dev`, `prod`, `test`)    | `dev`                                         |
| `PORT`                   | Porta HTTP da aplicação                  | `8080`                                        |
| `DB_URL`                 | URL JDBC do PostgreSQL                   | `jdbc:postgresql://localhost:5432/automation` |
| `DB_USER`                | Usuário do banco                         | `postgres`                                    |
| `DB_PASSWORD`            | Senha do banco                           | `root`                                        |
| `JWT_SECRET`             | Segredo para assinatura JWT (≥ 256 bits) | —                                             |
| `CORS_ORIGINS`           | Origens permitidas no CORS               | —                                             |
| `ADMIN_EMAIL`            | E-mail do administrador inicial          | —                                             |
| `ADMIN_PASSWORD`         | Senha inicial do administrador           | —                                             |

## Testes

```bash
./mvnw verify
```

Os testes de integração sobem um container PostgreSQL automaticamente via Testcontainers com as migrations do Flyway aplicadas.
