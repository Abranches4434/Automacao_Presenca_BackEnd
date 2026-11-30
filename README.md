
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
| `RESET_PASSWORD_URL`     | Página do front que recebe o token de redefinição de senha | `http://localhost:5173/redefinir-senha?token=` |
| `MAIL_FROM`              | Remetente dos e-mails                    | `nao-responda@instituicao.edu.br`             |
| `SPRING_MAIL_HOST` / `_PORT` / `_USERNAME` / `_PASSWORD` | Servidor SMTP. Sem ele, o link de redefinição vai para o log (só em `dev`) | — |

## Primeiro acesso

O administrador inicial (`ADMIN_EMAIL`/`ADMIN_PASSWORD`) é criado com **senha temporária**: até trocá-la em
`PATCH /me/senha`, a API responde 403 para tudo, exceto `GET /me`, `PATCH /me/senha` e `/auth/*`. Depois da troca,
faça login de novo (ou `POST /auth/refresh`) para obter um token sem a restrição. O mesmo vale para senhas
resetadas pelo administrador (`POST /usuarios/{id}/resetar-senha`).

### Dados de teste (profile `dev`)

No profile `dev` (padrão local), o `DevSeedRunner` cria dados de forma idempotente no startup. Ele não roda em `prod` nem em `test`.

| Perfil | E-mail | Senha |
|---|---|---|
| Professor | `prof.dev@instituicao.edu.br` | `Senha1234` |
| Aluno 1 | `aluno1.dev@instituicao.edu.br` | `Senha1234` |
| Aluno 2 | `aluno2.dev@instituicao.edu.br` | `Senha1234` |

Todos já estão com `senhaTemporaria=false`. A turma `T01-DEV` fica `EM_ANDAMENTO`, com os dois alunos matriculados e uma aula `AGENDADA` no dia do startup, das 18:00 às 18:40.

### Dados de teste no Render

Contas criadas em `https://automacao-presenca-backend.onrender.com` para validação do fluxo BLE:

| Perfil | E-mail | Senha |
|---|---|---|
| Professor | `prof.ble.236332441@teste.edu.br` | `Senha1234` |
| Aluno | `aluno.ble.236332441@teste.edu.br` | `Senha1234` |

IDs da fixture:

- `aulaId`: `76c70986-2a2c-46dd-8b26-165888a406c7`
- `turmaId`: `69e1af74-11ee-4da8-a8b1-067478441a7a`

Para testar, o professor abre a chamada nessa aula e o aluno transmite presença BLE.

## Testes

```bash
./mvnw verify
```

Os testes de integração sobem um container PostgreSQL automaticamente via Testcontainers com as migrations do Flyway aplicadas.

### Teste end-to-end do fluxo BLE

Com a API local rodando, o script cria professor, aluno, turma, matrícula e aula do dia, depois valida emissão de token, registro de presença e rejeições:

```bash
./scripts/test-ble-e2e.sh full
```

Para criar apenas os dados e deixar a validação para o aplicativo móvel:

```bash
./scripts/test-ble-e2e.sh fixtures
```

Se a senha temporária do administrador já foi trocada, informe a senha atual:

```bash
ADMIN_SENHA=AdminSeguro123 ./scripts/test-ble-e2e.sh full
```
