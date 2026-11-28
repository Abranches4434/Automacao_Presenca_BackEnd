# Automação de Presença — Backend
## Especificação do que falta implementar

> **Base analisada:** `Automacao_Presenca_BackEnd.zip` (Spring Boot 4.1.2 · Java 21 · PostgreSQL · Spring Data JPA · Spring Security · springdoc 3.2.0 · Lombok).
> **Escopo:** sistema acadêmico universitário com controle de presença online — usuários, catálogo, oferta de turmas, grade de horários, aulas datadas, matrículas, presenças, avaliações e notas.
> **Como ler:** cada item recebe um ID (`C-xx` correção, `INF-xx` infraestrutura, `SEC-xx` segurança, `RN-xxx-xx` regra de negócio, `F0..F9` fase). Itens marcados com **[DECISÃO]** dependem de uma regra da instituição e têm um valor padrão sugerido.

---

## Sumário

1. [Estado atual do projeto](#1-estado-atual-do-projeto)
2. [Correções no código existente](#2-correções-no-código-existente)
3. [Infraestrutura transversal](#3-infraestrutura-transversal)
4. [Segurança (autenticação e autorização)](#4-segurança-autenticação-e-autorização)
5. [Modelo de domínio a implementar](#5-modelo-de-domínio-a-implementar)
6. [Regras de negócio por módulo](#6-regras-de-negócio-por-módulo)
7. [Casos de uso, DTOs e endpoints por módulo](#7-casos-de-uso-dtos-e-endpoints-por-módulo)
8. [Consultas e relatórios](#8-consultas-e-relatórios)
9. [Banco de dados e migrations](#9-banco-de-dados-e-migrations)
10. [Testes](#10-testes)
11. [Documentação, DevOps e observabilidade](#11-documentação-devops-e-observabilidade)
12. [Roteiro de implementação por fases](#12-roteiro-de-implementação-por-fases)
13. [Decisões em aberto](#13-decisões-em-aberto)
14. [Anexos](#14-anexos)

---

## 1. Estado atual do projeto

### 1.1 Arquitetura em uso (a manter)

```
com.automacao.backend
├── BackendApplication
├── config/                         EncoderConfig, SecurityConfig
├── domain/                         entidades JPA
│   └── repository/                 interfaces Spring Data
└── application/
    ├── controller/                 1 controller por agregado
    ├── dto/<modulo>/               records: *Request, *ShortResponse
    ├── usecases/<modulo>/          1 classe por operação (Add/GetAll/GetById/Update/Disable)
    └── infrastructure/exception/   NotFoundException, DataAlreadyRegistered, InvalidDataException
```

**Convenções observadas (todas as novas classes devem segui-las):**

| Aspecto | Convenção atual |
|---|---|
| Identificador | `UUID` com `@GeneratedValue(strategy = GenerationType.UUID)` |
| Auditoria | `@CurrentTimestamp private LocalDateTime criadoEm` |
| Exclusão | **Lógica**: `Boolean status = true`; `DELETE` apenas faz `status = false` |
| Casos de uso | `@Service @AllArgsConstructor`, método único `execute(...)`, `@Transactional` (jakarta) nas escritas |
| Validação de entrada | Bean Validation nos records de `*Request` + `@Valid` no controller |
| Validação de negócio | Método privado `validate(...)` no use case lançando exceções de `infrastructure/exception` |
| Retornos | `POST` → 201 + corpo; `PATCH`/`DELETE` → 204; listagens → `Page<...>` com `@ParameterObject Pageable` |
| Idioma | Nomes de domínio e mensagens em português |

### 1.2 Inventário do que já existe

| Módulo | Entidade | Repository | DTOs | Use cases | Controller | Observação |
|---|---|---|---|---|---|---|
| Usuário | ✅ | ✅ | ✅ (4) | ✅ (6, incl. troca de senha) | ✅ `/usuarios` | Sem login; `senha` com BCrypt |
| Estudante | ✅ | ✅ | ✅ | ✅ (5) | ✅ `/estudantes` | Sem número de matrícula acadêmica |
| Professor | ✅ | ✅ | ✅ | ✅ (5) | ✅ `/professores` | Tem `registro` e `departamento`; sem titulação |
| Curso | ✅ | ✅ | ✅ | ✅ (5) | ✅ `/cursos` | Sem validação de nome duplicado |
| Disciplina | ✅ | ✅ | ✅ | ✅ (5) | ✅ `/disciplinas` | `codigo` único, `cargaHoraria` |
| Período Letivo | ✅ | ✅ | ✅ | ✅ (5) | ✅ `/periodos-letivos` | Sem ciclo de vida (encerramento) |
| **Matrícula** | ⚠️ **esqueleto** | ⚠️ vazio | ❌ | ❌ | ❌ | Só `id` + `estudante` com `cascade = ALL` |
| Turma | ❌ | ❌ | ❌ | ❌ | ❌ | |
| Horário de Aula | ❌ | ❌ | ❌ | ❌ | ❌ | |
| Aula | ❌ | ❌ | ❌ | ❌ | ❌ | |
| Presença | ❌ | ❌ | ❌ | ❌ | ❌ | |
| Avaliação | ❌ | ❌ | ❌ | ❌ | ❌ | |
| Nota | ❌ | ❌ | ❌ | ❌ | ❌ | |
| Autenticação/JWT | ❌ | — | ❌ | ❌ | ❌ | `SecurityConfig` está `permitAll()` com `TODO` |
| Handler global de erros | ❌ | — | — | — | — | Não há `@ControllerAdvice` |
| Migrations | ❌ | — | — | — | — | `ddl-auto: update` |
| Testes | ⚠️ | — | — | — | — | Apenas `contextLoads()` |

### 1.3 Modelo de dados atual (ER simplificado)

```mermaid
erDiagram
    USUARIO ||--o| ESTUDANTE : "1..0-1"
    USUARIO ||--o| PROFESSOR : "1..0-1"
    CURSO   ||--o{ ESTUDANTE : "1..0-N"
    ESTUDANTE ||--o{ MATRICULA : "1..0-N (esqueleto)"
    DISCIPLINA }o--o{ PERIODO_LETIVO : "sem relação ainda"
```

`Disciplina` e `PeriodoLetivo` existem **isolados**: nada os conecta a professores, alunos ou horários. Toda a camada de **oferta, agenda e transações acadêmicas** está por fazer.

---

## 2. Correções no código existente

> Devem ser feitas **antes** (ou junto) da Fase 1, porque os novos módulos reaproveitam essas classes.

### 2.1 Bugs funcionais

| ID | Local | Problema | Correção |
|---|---|---|---|
| **C-01** | `UpdateUsuarioUseCase.validate` | Usa `existsByEmail(request.email())`. Um usuário que altera só o nome (mantendo o e-mail) é rejeitado com "email já registrado", pois encontra o **próprio** registro. Além disso, `validate` roda antes do `findById`. | Adicionar `existsByEmailAndIdNot(String email, UUID id)` em `UsuarioRepository`; buscar o usuário primeiro e validar depois. |
| **C-02** | `AddCursoUseCase` / `UpdateCursoUseCase` | `Curso.nome` é `unique` no banco, mas não há validação: duplicidade estoura `DataIntegrityViolationException` (HTTP 500). | `CursoRepository`: `existsByNome`, `existsByNomeAndIdNot`. Lançar `DataAlreadyRegistered` nos dois use cases. |
| **C-03** | `UpdateProfessorUseCase.validated` | `existsByUsuario(usuario)` retorna `true` para o **próprio** professor, então qualquer atualização que mantenha o usuário falha. Também permite trocar o usuário do professor. | Tornar o vínculo `usuario` **imutável** após criação (ver C-04) e remover essa validação do update. |
| **C-04** | `UpdateEstudanteUseCase` / `UpdateProfessorUseCase` | O update recebe `usuarioId` e reatribui o usuário sem checar se já pertence a outro estudante/professor → violação de `unique(usuario_id)` (500) ou transferência indevida de identidade. | Criar `EstudanteUpdateRequest(cursoId, ...)` e `ProfessorUpdateRequest(registro, departamento, ...)` **sem** `usuarioId`. |
| **C-05** | `Add/UpdateProfessorUseCase` | `Professor.registro` é `unique`, mas não é validado (500 em duplicidade). Falta `existsByRegistro` / `existsByRegistroAndIdNot`. | Adicionar métodos no `ProfessorRepository` e validar nos dois use cases. |
| **C-06** | `Add/UpdateProfessorUseCase` | Mensagem de erro copiada de estudante: *"O usuário vinculado ao **estudante** já possui cadastrado."* | Corrigir texto: *"O usuário informado já possui cadastro de professor."* |
| **C-07** | `ProfessorRequest` vs `EstudanteRequest` | Inconsistência de nome: `userId` (professor) × `usuarioId` (estudante). | Padronizar para `usuarioId` (mudança de contrato: avisar o front). |
| **C-08** | `Add/UpdateEstudanteUseCase`, `Add/UpdateProfessorUseCase` | Permitem vincular `Usuario` **desabilitado** e `Curso` **desabilitado**. | Validar `usuario.getStatus()` e `curso.getStatus()`; lançar `InvalidDataException`. |
| **C-09** | `Estudante.curso` / `EstudanteShortResponse.fromEntity` | A coluna `curso_id` é nullable, mas `fromEntity` chama `getCurso().getId()` → `NullPointerException` se houver estudante sem curso (ex.: dado legado). | `@ManyToOne(fetch = LAZY, optional = false)` + `@JoinColumn(nullable = false)`; tornar `fromEntity` null-safe. |

### 2.2 Problemas estruturais

| ID | Local | Problema | Correção |
|---|---|---|---|
| **C-10** | `Matricula` | `@ManyToOne(cascade = CascadeType.ALL)` para `Estudante`: remover/persistir uma matrícula propaga a operação ao estudante (pode **apagar o aluno**). Também não tem turma, situação nem datas. | Reescrever a entidade conforme [§5.9](#59-matricula-redesenho-da-entidade-existente). Nunca usar `cascade` em `@ManyToOne`. |
| **C-11** | Todas as entidades com `@Data` | `@Data` gera `equals/hashCode/toString` incluindo coleções. Nas relações bidirecionais (`Curso.estudantes` ↔ `Estudante.curso`; `Estudante.matricula` ↔ `Matricula.estudante`) isso causa **`StackOverflowError`** em `toString()`/`hashCode()` (ex.: log, `Set`, debug) e dispara carregamento lazy. `Usuario.toString()` também **expõe o hash da senha**. | Trocar `@Data` por `@Getter @Setter`; `@EqualsAndHashCode(onlyExplicitlyIncluded = true)` com `@EqualsAndHashCode.Include` só no `id`; `@ToString(onlyExplicitlyIncluded = true)` ou `@ToString.Exclude` em coleções e em `senha`. |
| **C-12** | `Estudante.matricula` | Campo de coleção no singular. | Renomear para `matriculas`. |
| **C-13** | `GetAllEstudantes/Professores/...` + `fromEntity` | **N+1**: para cada linha, acessa `usuario` e `curso` lazy. Só funciona porque `open-in-view` está ativo por padrão. | `@EntityGraph(attributePaths = {"usuario","curso"})` nos métodos de listagem/busca; depois configurar `spring.jpa.open-in-view: false`. |
| **C-14** | `Curso`, `Disciplina`, `PeriodoLetivo`, `Usuario` | Mapeamento `request → entidade` via `ObjectMapper.convertValue` é implícito: renomear/adicionar campo falha **silenciosamente** (campo fica `null`). Já os use cases de Estudante/Professor usam `fromEntity` explícito. | Padronizar: `static XxxShortResponse fromEntity(Xxx)` e `Xxx toEntity()`/setters explícitos. Remover `ObjectMapper` dos use cases. |
| **C-15** | `UsuarioController` | `PATCH /usuarios/{id}`, `PATCH /usuarios/senha/{id}`, `DELETE /usuarios/{id}` recebem o id por parâmetro (há `TODO` nos use cases). Qualquer um pode alterar a senha de qualquer um. | Criar `/me` (ver [§4.6](#46-endpoints-de-autenticação-e-perfil)) e restringir as rotas por `{id}` a `ADMIN`. |
| **C-16** | `UsuarioRequest` | `cpf` com `@Size(max=11)` + `@CPF` (aceita máscara na validação mas estoura o tamanho). `senha` sem teto: o BCrypt **trunca em 72 bytes**. `email` não é normalizado (unicidade sensível a caixa). | `@Pattern(regexp="\\d{11}")` + `@CPF`; `@Size(min=8, max=72)` + política de complexidade (§4.9); normalizar `email` com `trim().toLowerCase()` antes de validar/gravar. |
| **C-17** | Verbo `PATCH` | Os `PATCH` exigem corpo completo (semântica de `PUT`). | **[DECISÃO]** Migrar para `PUT` (substituição) ou aceitar corpo parcial. Padrão sugerido: `PUT` para substituição completa; `PATCH` apenas para ações pontuais (`/senha`, `/reativar`). |
| **C-18** | Todos os `Disable*UseCase` | Não verificam dependências (ex.: desabilitar `Curso` com estudantes ativos, `Disciplina` com turmas abertas, `Usuario` com estudante ativo) e não há operação inversa. | Regras na [§6.1](#61-regras-de-desativação-e-integridade) e novo endpoint `PATCH /{id}/reativar` em cada recurso. |
| **C-19** | Listagens `GetAll*` / `GetById*` | Retornam registros desativados misturados com ativos; sem filtros. | Parâmetro `status` (padrão: apenas ativos) e filtros por módulo ([§7](#7-casos-de-uso-dtos-e-endpoints-por-módulo)). |
| **C-20** | `Pageable` | Aceita `sort` por qualquer propriedade (propriedade inválida → `PropertyReferenceException` → 500) e `size` ilimitado. | Tratar no handler global (400) e definir `spring.data.web.pageable.max-page-size: 100`, `default-page-size: 20`. |

### 2.3 Ajustes de entidades existentes para suportar o novo modelo

| Entidade | Ajuste | Motivo |
|---|---|---|
| `Usuario` | + `administrador` (`Boolean`, default `false`), + `tentativasFalhas` (`int`), + `bloqueadoAte` (`LocalDateTime`), + `ultimoLoginEm` | Perfil ADMIN e proteção de login ([§4](#4-segurança-autenticação-e-autorização)) |
| `Estudante` | + `registroAcademico` (RA, único), + `dataIngresso`, + `situacaoAcademica` (enum), renomear `matricula` → `matriculas` | Identificação acadêmica; **não** confundir com a entidade `Matricula` (inscrição em turma) |
| `Professor` | + `titulacao` (enum), + `dataContratacao` | Previsto no modelo; hoje só há `registro` e `departamento` |
| `Curso` | + `codigo` (único), + `duracaoSemestres` (`Integer`) | Necessário para a matriz curricular |
| `Disciplina` | Documentar a unidade de `cargaHoraria` (**horas**, sugerido) | Base do cálculo de frequência final |
| `PeriodoLetivo` | + `situacao` (enum `PLANEJADO`, `EM_ANDAMENTO`, `ENCERRADO`) + operação `encerrar` | Ciclo de vida do semestre |


---

## 3. Infraestrutura transversal

### INF-01 — Handler global de exceções

**Hoje:** não existe `@ControllerAdvice`. `NotFoundException`, `DataAlreadyRegistered` e `InvalidDataException` propagam como **HTTP 500**; erros de `@Valid` saem no formato padrão do Spring, sem consistência.

**Criar** `application/infrastructure/handler/GlobalExceptionHandler` (`@RestControllerAdvice`) e o record `application/infrastructure/handler/ApiError`.

```java
public record ApiError(
    LocalDateTime timestamp,
    int status,
    String error,          // "Not Found", "Conflict"...
    String message,        // mensagem legível
    String path,
    List<FieldError> fields // somente em 400 de validação
) {
    public record FieldError(String field, String message) { }
}
```

| Exceção capturada | HTTP | Observação |
|---|---|---|
| `NotFoundException` | 404 | |
| `DataAlreadyRegistered` | 409 | |
| `InvalidDataException` | 400 | |
| **Nova** `BusinessRuleException` | 422 | Violação de regra de negócio (vagas esgotadas, conflito de horário...). Preferir a `InvalidDataException` para regras acadêmicas. |
| **Nova** `ForbiddenOperationException` | 403 | Regra de posse (professor tentando lançar nota em turma alheia). |
| `MethodArgumentNotValidException` | 400 | Preenche `fields` |
| `ConstraintViolationException` | 400 | Validação de `@RequestParam`/`@PathVariable` |
| `HttpMessageNotReadableException` | 400 | JSON inválido / enum desconhecido / data mal formatada |
| `MethodArgumentTypeMismatchException` | 400 | UUID inválido no path |
| `PropertyReferenceException` | 400 | `sort` por campo inexistente |
| `DataIntegrityViolationException` | 409 | Rede de segurança para constraints do banco; **não** vazar SQL na mensagem |
| `OptimisticLockingFailureException` | 409 | Concorrência (vagas, notas) |
| `AccessDeniedException` | 403 | Spring Security |
| `AuthenticationException` | 401 | Spring Security |
| `Exception` (genérica) | 500 | Mensagem genérica + log com `traceId`; sem stacktrace no corpo |

### INF-02 — Configuração e profiles

`application.yaml` atual tem usuário/senha do banco em texto puro, `ddl-auto: update` e nenhum profile. O `.gitignore` ignora `application-local.properties`, mas o projeto usa **YAML** — um `application-local.yaml` com segredos **seria commitado**.

| Item | Ação |
|---|---|
| Segredos | Mover para variáveis de ambiente: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`/chaves, `CORS_ORIGINS`. |
| `.gitignore` | Adicionar `application-local.yaml`, `application-*.yaml` com segredos, `.env`. |
| Profiles | `application.yaml` (comum), `application-dev.yaml`, `application-prod.yaml`, `application-test.yaml`. |
| JPA | `ddl-auto: validate` (dev/prod, com Flyway); remover `generate-ddl: true`; `open-in-view: false` (após C-13); `jdbc.time_zone: UTC`. |
| Paginação | `spring.data.web.pageable.default-page-size: 20`, `max-page-size: 100`. |
| Fuso horário | Definir `America/Sao_Paulo` para regras de aula/horário (ver `Clock` abaixo). |
| `Clock` | Bean `Clock` (`ZoneId.of("America/Sao_Paulo")`) injetado nos use cases que usam "agora" (check-in, matrícula, encerramento) — **obrigatório para testes determinísticos**. |
| Propriedades acadêmicas | Classe `AcademicoProperties` (`@ConfigurationProperties("academico")`), abaixo. |

```yaml
academico:
  media-minima: 6.0            # [DECISÃO]
  frequencia-minima: 75        # % da carga horária (LDB)  [DECISÃO]
  nota-maxima-padrao: 10.0
  justificada-conta-como-presente: false   # [DECISÃO]
  matricula:
    prazo-apos-inicio-dias: 15 # matrícula tardia permitida até X dias do início do período
    bloquear-disciplina-aprovada: true
  chamada:
    duracao-padrao-minutos: 10 # janela de check-in
    tamanho-codigo: 6
    max-tentativas-checkin: 5
```

### INF-03 — Base de entidades e auditoria

- Criar `@MappedSuperclass BaseEntity` com `id (UUID)`, `criadoEm` (`@CurrentTimestamp`), `atualizadoEm` (`@UpdateTimestamp`) e `equals/hashCode` por `id`. As novas entidades herdam dela. (Entidades antigas migram gradualmente.)
- Entidades de concorrência crítica (`Turma`, `Nota`) com `@Version Long versao`.
- **Auditoria de alterações sensíveis** (recomendado): entidade `LogAuditoria` (§5.15) alimentada por um serviço `AuditoriaService.registrar(...)`, chamado nos use cases que mexem em **nota, presença, encerramento/reabertura de turma e dados de usuário**.

### INF-04 — Padrões de consulta

- **Filtros**: usar `Specification<T>` (`JpaSpecificationExecutor`) ou `@Query` com parâmetros opcionais; cada `GetAll*UseCase` recebe um record `*Filter`.
- **Projeções/EntityGraph** em listagens para evitar N+1.
- **Datas**: sempre `LocalDate`/`LocalTime`/`LocalDateTime` em ISO-8601; `Instant` apenas se houver necessidade de UTC explícito.
- **Dinheiro/nota**: `BigDecimal` com `scale = 2` e `RoundingMode.HALF_UP`. Nunca `double`.

### INF-05 — Dependências a acrescentar no `pom.xml`

> Conferir nomes/versões exatos na versão do Spring Boot em uso antes de adicionar.

| Finalidade | Dependência (referência) |
|---|---|
| JWT | `spring-boot-starter-oauth2-resource-server` (usa Nimbus JOSE; permite `JwtEncoder`/`JwtDecoder`) **ou** `io.jsonwebtoken:jjwt-*` |
| Migrations | Flyway (`spring-boot-starter-flyway` + `flyway-database-postgresql`) |
| Actuator | `spring-boot-starter-actuator` |
| Testes de integração | Testcontainers (PostgreSQL) + `spring-boot-testcontainers` |
| E-mail (opcional, redefinição de senha) | `spring-boot-starter-mail` |
| Rate limit (opcional) | Bucket4j **ou** controle simples em memória/Postgres para login e check-in |

---

## 4. Segurança (autenticação e autorização)

**Hoje:** `SecurityConfig` desabilita CSRF e libera **todas** as rotas (`anyRequest().permitAll()`), com `TODO`. Não há login, token, perfil, nem verificação de posse. `PasswordEncoder` (BCrypt) já existe e é usado ao cadastrar/trocar senha.

### 4.1 Modelo de perfis (SEC-01)

Um usuário pode ser **estudante e/ou professor** (relações 0–1 independentes) e opcionalmente **administrador**. Não duplicar essa informação numa tabela de roles; **derivar**:

| Authority | Origem |
|---|---|
| `ROLE_ADMIN` | `usuario.administrador == true` |
| `ROLE_PROFESSOR` | existe `Professor` **ativo** vinculado ao usuário |
| `ROLE_ESTUDANTE` | existe `Estudante` **ativo** vinculado ao usuário |

**Classes novas** (`application/infrastructure/security/`):

| Classe | Responsabilidade |
|---|---|
| `AuthenticatedUser` (implements `UserDetails`) | Guarda `usuarioId`, `email`, `senhaHash`, `ativo`, `bloqueado`, `estudanteId?`, `professorId?` e as `GrantedAuthority`. |
| `UsuarioDetailsService` (implements `UserDetailsService`) | `loadUserByUsername(email)`: carrega `Usuario` + presença de `Estudante`/`Professor` ativos e monta `AuthenticatedUser`. |
| `CurrentUser` (componente) | Helper para os use cases: `usuarioId()`, `estudanteId()`, `professorId()`, `isAdmin()`. Evita acesso direto a `SecurityContextHolder` nos use cases. |
| `JwtService` | `gerarAccessToken(AuthenticatedUser)`, `validar(token)`, extração de claims. |
| `JwtAuthenticationFilter` (se não usar resource-server) | Lê `Authorization: Bearer`, valida e popula o `SecurityContext`. |
| `RestAuthenticationEntryPoint` | 401 em JSON (`ApiError`). |
| `RestAccessDeniedHandler` | 403 em JSON (`ApiError`). |

**Mudanças em `Usuario`:** `administrador`, `tentativasFalhas`, `bloqueadoAte`, `ultimoLoginEm` (ver §2.3).
**Bootstrap do primeiro admin (SEC-02):** `CommandLineRunner`/migration que cria um usuário admin quando não existe nenhum, com e-mail/senha vindos de variáveis de ambiente (`ADMIN_EMAIL`, `ADMIN_PASSWORD`); a senha inicial deve forçar troca no primeiro login (`senhaTemporaria` booleano).

### 4.2 Autenticação — JWT stateless (SEC-03)

| Token | Duração | Conteúdo / armazenamento |
|---|---|---|
| **Access token** | 15 min | `sub = usuarioId`, `email`, `roles`, `estudanteId?`, `professorId?`, `iat`, `exp`, `jti`. Assinado (HS256 com segredo ≥ 256 bits **ou** RS256 com par de chaves). Não persistido. |
| **Refresh token** | 7 dias | Valor aleatório opaco (≥ 256 bits). **Persistido hasheado** na entidade `RefreshToken`; rotação a cada uso; revogável. |

**Entidade `RefreshToken`** (`domain`): `id`, `usuario` (ManyToOne), `tokenHash` (SHA-256, único), `expiraEm`, `revogadoEm`, `substituidoPor` (UUID, nullable), `criadoEm`, `ipOrigem`, `userAgent`.
**Rotação:** ao usar um refresh token, revogar o atual e emitir um novo. Se um token **já revogado** for reapresentado → revogar **toda a cadeia** do usuário (detecção de reuso).

**Política de login:**
- Resposta de erro **genérica** ("credenciais inválidas") — não revelar se o e-mail existe.
- Usuário `status = false` não autentica.
- A cada falha: `tentativasFalhas++`; ao atingir 5 → `bloqueadoAte = agora + 15 min`; sucesso zera o contador.
- Tempo de resposta equalizado (executar `encoder.matches` mesmo com e-mail inexistente, contra um hash fictício).

### 4.3 `SecurityConfig` (reescrita) (SEC-04)

Requisitos:

- `SessionCreationPolicy.STATELESS`; `csrf` pode permanecer desabilitado **somente** porque a API é stateless com Bearer token (documentar o motivo).
- `authorizeHttpRequests`: liberar apenas `POST /auth/login`, `POST /auth/refresh`, `POST /auth/esqueci-senha`, `POST /auth/redefinir-senha`, `GET /actuator/health` e (apenas em `dev`) `/swagger-ui/**`, `/v3/api-docs/**`. **Todo o resto `authenticated()`** (nunca `permitAll` como padrão).
- `@EnableMethodSecurity` para usar `@PreAuthorize` nos controllers/use cases.
- `exceptionHandling` com os handlers JSON do §4.1.
- **CORS** (`CorsConfigurationSource`): origens vindas de `CORS_ORIGINS`; métodos `GET, POST, PUT, PATCH, DELETE, OPTIONS`; headers `Authorization, Content-Type`; sem `*` em produção.
- Cabeçalhos de segurança padrão do Spring mantidos (HSTS atrás de HTTPS, `X-Content-Type-Options`, `frame-options`).
- `PasswordEncoder`: manter BCrypt, explicitar `new BCryptPasswordEncoder(12)`.
- **OpenAPI** (`OpenApiConfig`): `SecurityScheme` Bearer JWT para o botão *Authorize* do Swagger.

### 4.4 Matriz de autorização por endpoint (SEC-05)

Legenda: ✅ permitido · 👤 somente o **próprio** registro · 🏫 somente **turmas em que é o professor responsável** · ❌ negado.

| Recurso / operação | ADMIN | PROFESSOR | ESTUDANTE |
|---|:-:|:-:|:-:|
| **Usuários** — listar / buscar por id / criar / editar / desativar | ✅ | ❌ | ❌ |
| **/me** — ver / editar nome-email / trocar senha | ✅ | ✅ | ✅ |
| **Estudantes** — CRUD | ✅ | ❌ | ❌ |
| Estudante — ver o próprio cadastro (`/me`) | ✅ | — | 👤 |
| **Professores** — CRUD | ✅ | ❌ | ❌ |
| **Cursos, Disciplinas, Períodos, Matriz, Dias não letivos** — escrita | ✅ | ❌ | ❌ |
| Cursos, Disciplinas, Períodos — **leitura** | ✅ | ✅ | ✅ |
| **Turmas** — criar / editar / cancelar / gerar aulas | ✅ | ❌ | ❌ |
| Turmas — listar / ver | ✅ | ✅ | ✅ |
| Turma — iniciar / encerrar | ✅ | 🏫 (encerrar) | ❌ |
| **Horários de aula** — escrita | ✅ | ❌ | ❌ |
| Horários — leitura | ✅ | ✅ | ✅ |
| **Aulas** — listar / ver | ✅ | ✅ | 👤 (só turmas em que está matriculado) |
| Aulas — criar extra / editar conteúdo / cancelar | ✅ | 🏫 | ❌ |
| Aula — abrir/encerrar chamada | ✅ | 🏫 | ❌ |
| Aula — **check-in** | ❌ | ❌ | 👤 (matriculado na turma) |
| **Matrículas** — criar / cancelar / trancar para qualquer aluno | ✅ | ❌ | ❌ |
| Matrículas — criar / cancelar a **própria** (se a instituição permitir autoatendimento) | — | — | 👤 **[DECISÃO]** |
| Matrículas — listar | ✅ | 🏫 (da turma) | 👤 |
| **Presenças** — lançar / ajustar / justificar | ✅ | 🏫 | ❌ |
| Presenças — consultar | ✅ | 🏫 | 👤 |
| **Avaliações** — CRUD | ✅ | 🏫 | ❌ |
| Avaliações — leitura | ✅ | 🏫 | 👤 (turmas matriculadas) |
| **Notas** — lançar / editar | ✅ | 🏫 | ❌ |
| Notas — consultar | ✅ | 🏫 | 👤 |
| **Boletim / histórico / grade semanal** | ✅ | 🏫 / própria grade | 👤 |
| **Auditoria** — consultar | ✅ | ❌ | ❌ |

**Como implementar a regra de posse (👤 / 🏫):**
1. `@PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")` no controller cobre o **papel**.
2. A **posse** é verificada no use case (ex.: `TurmaAccessPolicy.assertProfessorDaTurma(turma)`; `MatriculaAccessPolicy.assertEstudanteDaMatricula(matricula)`), usando `CurrentUser`. Em violação → `ForbiddenOperationException` (403).
3. Criar as classes `*AccessPolicy` em `application/infrastructure/security/policy/` para evitar duplicar a regra.
4. **Nunca** confiar em id de estudante/professor vindo do corpo/parâmetro quando o contexto é "próprio": usar `CurrentUser`.

### 4.5 Proteções adicionais (SEC-06)

| Item | Detalhe |
|---|---|
| **Rate limit** | Em `POST /auth/login` (por IP + e-mail) e `POST /aulas/{id}/checkin` (por usuário + aula). |
| **Código de chamada** | Gerado com `SecureRandom`, curto, com expiração; limite de tentativas por aluno/aula (`academico.chamada.max-tentativas-checkin`); não retornar o código a estudantes. |
| **IDs não sequenciais** | Já atendido (UUID); mesmo assim, tratar acesso a recurso alheio como **404** (não 403) quando o recurso não deve ter sua existência revelada. |
| **Mass assignment** | DTOs de entrada nunca aceitam `status`, `administrador`, `criadoEm`, `situacao` de resultado etc. |
| **Logs** | Nunca registrar senha, token, código de chamada; mascarar CPF (`***.***.***-12`). |
| **Dados pessoais (LGPD)** | CPF não deve aparecer em respostas de listagem; `UsuarioShortResponse` já omite — manter. Definir retenção/anonimização ao desativar usuário. |
| **Segredos** | `JWT_SECRET` via ambiente, rotacionável; nunca no repositório. |
| **Dependências** | Habilitar Dependabot/OWASP Dependency-Check no CI. |

### 4.6 Endpoints de autenticação e perfil

| Método | Rota | Acesso | Corpo / Resposta |
|---|---|---|---|
| POST | `/auth/login` | público | `LoginRequest(email, senha)` → `TokenResponse(accessToken, refreshToken, expiresIn, tokenType="Bearer")` |
| POST | `/auth/refresh` | público | `RefreshRequest(refreshToken)` → `TokenResponse` |
| POST | `/auth/logout` | autenticado | `RefreshRequest` → 204 (revoga o refresh token) |
| POST | `/auth/logout-todos` | autenticado | 204 (revoga todos os refresh tokens do usuário) |
| POST | `/auth/esqueci-senha` | público | `EsqueciSenhaRequest(email)` → **sempre 202** (não revelar existência) |
| POST | `/auth/redefinir-senha` | público | `RedefinirSenhaRequest(token, novaSenha)` → 204 |
| GET | `/me` | autenticado | `MeResponse(usuario, perfis[], estudante?, professor?)` |
| PATCH | `/me` | autenticado | `UsuarioUpdateRequest(nome, email)` → 204 |
| PATCH | `/me/senha` | autenticado | `UsuarioSenhaRequest` → 204 (substitui `/usuarios/senha/{id}`) |

**Casos de uso:** `LoginUseCase`, `RefreshTokenUseCase`, `LogoutUseCase`, `LogoutAllUseCase`, `ForgotPasswordUseCase`, `ResetPasswordUseCase`, `GetMeUseCase`.
**Entidade extra** (se houver redefinição por e-mail): `PasswordResetToken(id, usuario, tokenHash, expiraEm, usadoEm, criadoEm)` — validade 30 min, uso único.
**Após troca de senha:** revogar todos os refresh tokens do usuário.

### 4.7 Regras de segurança de dados no cadastro

- `AddUsuarioUseCase` passa a normalizar `email` (lowercase/trim) e `cpf` (somente dígitos) **antes** de `existsBy*`.
- Criação de `Usuario` por rota pública de **autocadastro**: **[DECISÃO]** — padrão sugerido: **não** haver autocadastro; somente `ADMIN` cria usuários.
- `DisableUsuarioUseCase`: ao desativar, revogar refresh tokens; se o usuário for `ADMIN`, impedir desativar o **último** administrador ativo.

### 4.8 Checklist de aceite de segurança

- [ ] Nenhuma rota além das públicas responde sem token (401).
- [ ] Token expirado/forjado → 401 em JSON.
- [ ] Estudante não acessa dados de outro estudante (teste automatizado).
- [ ] Professor não lança nota/presença em turma alheia (teste automatizado).
- [ ] Reuso de refresh token revoga a cadeia.
- [ ] Bloqueio após 5 falhas e desbloqueio após 15 min.
- [ ] Swagger inacessível em `prod`.

### 4.9 Política de senha

Mínimo 8 e máximo 72 caracteres; ao menos 1 letra e 1 dígito (**[DECISÃO]**: exigir maiúscula/símbolo); rejeitar senha igual ao e-mail/CPF; nova senha diferente da antiga. Implementar como anotação `@SenhaForte` (validator customizado) reutilizada em `UsuarioRequest`, `UsuarioSenhaRequest` e `RedefinirSenhaRequest`.


---

## 5. Modelo de domínio a implementar

### 5.1 Diagrama ER final (alvo)

```mermaid
erDiagram
    USUARIO ||--o| ESTUDANTE : "especializa"
    USUARIO ||--o| PROFESSOR : "especializa"
    USUARIO ||--o{ REFRESH_TOKEN : "possui"
    CURSO ||--o{ ESTUDANTE : "tem"
    CURSO ||--o{ MATRIZ_CURRICULAR : "define"
    DISCIPLINA ||--o{ MATRIZ_CURRICULAR : "compõe"
    DISCIPLINA ||--o{ PRE_REQUISITO : "exige"
    DISCIPLINA ||--o{ TURMA : "é ofertada em"
    PERIODO_LETIVO ||--o{ TURMA : "contém"
    PERIODO_LETIVO ||--o{ DIA_NAO_LETIVO : "restringe"
    PROFESSOR ||--o{ TURMA : "leciona"
    TURMA ||--|{ HORARIO_AULA : "tem grade"
    TURMA ||--o{ AULA : "gera"
    HORARIO_AULA ||--o{ AULA : "origina"
    TURMA ||--o{ MATRICULA : "recebe"
    ESTUDANTE ||--o{ MATRICULA : "realiza"
    MATRICULA ||--o{ PRESENCA : "registra"
    AULA ||--o{ PRESENCA : "recebe"
    TURMA ||--o{ AVALIACAO : "define"
    AVALIACAO ||--o{ NOTA : "recebe"
    MATRICULA ||--o{ NOTA : "obtém"
```

**Cardinalidades (mín–máx) e justificativa**

| Relação | Lado A | Lado B | Por quê |
|---|---|---|---|
| Usuário ↔ Estudante | Usuário 0–1 Estudante | Estudante 1–1 Usuário | Especialização opcional; todo estudante tem identidade base |
| Usuário ↔ Professor | Usuário 0–1 Professor | Professor 1–1 Usuário | Idem; um usuário pode ser as duas coisas |
| Curso ↔ Estudante | Curso 0–N | Estudante 1–1 Curso | Aluno pertence a um curso (dupla titulação fora do escopo) |
| Disciplina ↔ Turma | Disciplina 0–N | Turma 1–1 Disciplina | Catálogo (o quê) separado da oferta (quando/quem) |
| Período ↔ Turma | Período 0–N | Turma 1–1 Período | Toda turma pertence a um semestre |
| Professor ↔ Turma | Professor 0–N | Turma 1–1 Professor | Um responsável por turma (co-docência = evolução futura) |
| Turma ↔ HorárioAula | Turma 1–N | Horário 1–1 Turma | Toda turma precisa de ≥ 1 slot semanal |
| Turma ↔ Aula | Turma 0–N | Aula 1–1 Turma | Aulas datadas pertencem à turma |
| HorárioAula ↔ Aula | Horário 0–N | Aula 0–1 Horário | Slot gera várias aulas; aula **extra/reposição** não tem slot |
| Estudante ↔ Turma (via Matrícula) | Estudante 0–N Matrícula | Turma 0–N Matrícula | N:N resolvido pela associativa |
| Matrícula ↔ Presença | Matrícula 0–N | Presença 1–1 Matrícula | Garante que só matriculado tem presença |
| Aula ↔ Presença | Aula 0–N | Presença 1–1 Aula | Presença ancorada em aula **datada** |
| Turma ↔ Avaliação | Turma 0–N | Avaliação 1–1 Turma | Instrumentos e pesos por turma |
| Matrícula ↔ Nota ↔ Avaliação | Matrícula 0–N Nota | Avaliação 0–N Nota | N:N resolvido; cada nota = 1 matrícula + 1 avaliação |

> **Granularidade (decisão já tomada na modelagem):** cada **bloco de horário** (ex.: Seg 18:00–18:40) gera **sua própria `Aula`** com sua própria `Presença` (`HorarioAula 1–N Aula`). A "aula corrida de 80 min" é apenas **agrupamento na apresentação**; a frequência é somada em **minutos**.

### 5.2 Enums (pacote `domain/enums`)

Todos persistidos com `@Enumerated(EnumType.STRING)`.

| Enum | Valores |
|---|---|
| `SituacaoAcademica` (Estudante) | `ATIVO`, `TRANCADO`, `FORMADO`, `JUBILADO` |
| `Titulacao` (Professor) | `GRADUADO`, `ESPECIALISTA`, `MESTRE`, `DOUTOR`, `POS_DOUTOR` |
| `PeriodoSituacao` | `PLANEJADO`, `EM_ANDAMENTO`, `ENCERRADO` |
| `TurmaSituacao` | `ABERTA` (aceita matrículas), `EM_ANDAMENTO`, `ENCERRADA`, `CANCELADA` |
| `AulaStatus` | `AGENDADA`, `CHAMADA_ABERTA`, `ENCERRADA`, `CANCELADA` |
| `AulaTipo` | `REGULAR`, `REPOSICAO`, `EXTRA` |
| `MatriculaSituacao` | `ATIVA`, `TRANCADA`, `CANCELADA`, `APROVADO`, `REPROVADO_NOTA`, `REPROVADO_FALTA` |
| `PresencaSituacao` | `PRESENTE`, `AUSENTE`, `JUSTIFICADA` |
| `PresencaOrigem` | `CHECKIN` (aluno), `PROFESSOR` (lançamento manual), `SISTEMA` (falta automática no encerramento) |
| `TipoAvaliacao` | `PROVA`, `TRABALHO`, `PROJETO`, `SEMINARIO`, `OUTRO` |
| `TipoDiaNaoLetivo` | `FERIADO`, `RECESSO`, `EVENTO` |
| `AcaoAuditoria` | `CRIACAO`, `ALTERACAO`, `EXCLUSAO`, `ENCERRAMENTO`, `REABERTURA` |

### 5.3 Ajustes em entidades existentes

**`Usuario`** — adicionar:

| Atributo | Tipo | Constraint |
|---|---|---|
| `administrador` | `Boolean` | `not null`, default `false` |
| `senhaTemporaria` | `Boolean` | `not null`, default `false` (força troca no 1º login) |
| `tentativasFalhas` | `Integer` | `not null`, default `0` |
| `bloqueadoAte` | `LocalDateTime` | nullable |
| `ultimoLoginEm` | `LocalDateTime` | nullable |
| `atualizadoEm` | `LocalDateTime` | `@UpdateTimestamp` |

**`Estudante`** — adicionar / alterar:

| Atributo | Tipo | Constraint |
|---|---|---|
| `registroAcademico` | `String(20)` | `not null`, `unique` — RA gerado pelo sistema (ex.: `{ano}{seq}`) **[DECISÃO]** formato |
| `dataIngresso` | `LocalDate` | `not null` |
| `situacaoAcademica` | `SituacaoAcademica` | `not null`, default `ATIVO` |
| `curso` | `Curso` | `optional=false`, `nullable=false` (C-09) |
| `matriculas` | `List<Matricula>` | renomeado de `matricula` (C-12); `mappedBy="estudante"`, **sem cascade** |

**`Professor`** — adicionar: `titulacao` (`Titulacao`, nullable), `dataContratacao` (`LocalDate`, nullable). Manter `registro` (único) e `departamento`.

**`Curso`** — adicionar: `codigo` (`String(20)`, `unique`, `not null`), `duracaoSemestres` (`Integer`, `> 0`).

**`PeriodoLetivo`** — adicionar: `situacao` (`PeriodoSituacao`, default `PLANEJADO`), `atualizadoEm`. Constraint de banco: `CHECK (data_fim > data_inicio)`.

---

### 5.4 `Turma`

Oferta específica: **Disciplina + Período Letivo + Professor**. Resolve a ambiguidade "Class × Class Group" dos diagramas anteriores.

| Atributo | Tipo | Constraint / observação |
|---|---|---|
| `id` | `UUID` | PK |
| `disciplina` | `Disciplina` | `@ManyToOne(LAZY, optional=false)` |
| `periodoLetivo` | `PeriodoLetivo` | `@ManyToOne(LAZY, optional=false)` |
| `professor` | `Professor` | `@ManyToOne(LAZY, optional=false)` |
| `codigo` | `String(10)` | `not null`; identifica a turma na disciplina/período (ex.: `A`, `01`) |
| `vagas` | `Integer` | `not null`, `> 0` |
| `situacao` | `TurmaSituacao` | `not null`, default `ABERTA` |
| `encerradaEm` | `LocalDateTime` | nullable |
| `versao` | `Long` | `@Version` (controle de concorrência) |
| `criadoEm`, `atualizadoEm` | `LocalDateTime` | auditoria |
| `horarios` | `List<HorarioAula>` | `mappedBy="turma"` |
| `aulas` | `List<Aula>` | `mappedBy="turma"` |
| `matriculas` | `List<Matricula>` | `mappedBy="turma"` |
| `avaliacoes` | `List<Avaliacao>` | `mappedBy="turma"` |

- **Unicidade:** `UNIQUE (disciplina_id, periodo_letivo_id, codigo)`.
- **Índices:** `(periodo_letivo_id)`, `(professor_id, periodo_letivo_id)`, `(disciplina_id)`.
- **Exceção à convenção de exclusão lógica:** Turma usa `situacao` (`DELETE` ⇒ `CANCELADA`), não `Boolean status`.

```java
@Entity @Getter @Setter
public class Turma {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = LAZY, optional = false) private Disciplina disciplina;
    @ManyToOne(fetch = LAZY, optional = false) private PeriodoLetivo periodoLetivo;
    @ManyToOne(fetch = LAZY, optional = false) private Professor professor;
    @Column(nullable = false, length = 10) private String codigo;
    @Column(nullable = false) private Integer vagas;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private TurmaSituacao situacao = TurmaSituacao.ABERTA;
    private LocalDateTime encerradaEm;
    @Version private Long versao;
    // criadoEm / atualizadoEm ...
}
```

### 5.5 `HorarioAula`

Slot semanal recorrente da turma (a "grade"). Exemplo de Cálculo I: `SEG 18:00–18:40`, `SEG 18:40–19:20`, `QUA 20:15–21:00` → **3 registros**.

| Atributo | Tipo | Constraint / observação |
|---|---|---|
| `id` | `UUID` | PK |
| `turma` | `Turma` | `@ManyToOne(LAZY, optional=false)` |
| `diaSemana` | `DayOfWeek` | `@Enumerated(STRING)`, `not null` |
| `horaInicio` | `LocalTime` | `not null` |
| `horaFim` | `LocalTime` | `not null`; `CHECK (hora_fim > hora_inicio)` |
| `sala` | `String(50)` | nullable (ou entidade `Sala` no futuro) |
| `status` | `Boolean` | `default true` (desativado não gera novas aulas) |
| `criadoEm` | `LocalDateTime` | |

- **Unicidade:** `UNIQUE (turma_id, dia_semana, hora_inicio)`.
- **Índice:** `(turma_id)`, `(dia_semana, hora_inicio)`.
- **Método de domínio:** `int duracaoMinutos()` = `Duration.between(horaInicio, horaFim).toMinutes()`.

### 5.6 `DiaNaoLetivo`

Datas em que **não** se geram aulas (feriados, recessos).

| Atributo | Tipo | Constraint |
|---|---|---|
| `id` | `UUID` | PK |
| `data` | `LocalDate` | `not null` |
| `descricao` | `String(150)` | `not null` |
| `tipo` | `TipoDiaNaoLetivo` | `not null` |
| `periodoLetivo` | `PeriodoLetivo` | **nullable** (null = vale para todos os períodos) |
| `criadoEm` | `LocalDateTime` | |

`UNIQUE (data, periodo_letivo_id)` (tratar `NULL` com índice parcial no Postgres — ver §9).

### 5.7 `Aula`

Instância **datada** de um horário. Âncora da presença.

| Atributo | Tipo | Constraint / observação |
|---|---|---|
| `id` | `UUID` | PK |
| `turma` | `Turma` | `@ManyToOne(LAZY, optional=false)` |
| `horarioAula` | `HorarioAula` | `@ManyToOne(LAZY)`, **nullable** (aula `REPOSICAO`/`EXTRA` não tem slot) |
| `data` | `LocalDate` | `not null` |
| `horaInicio` | `LocalTime` | `not null` — **cópia** do horário (histórico imutável se o slot mudar) |
| `horaFim` | `LocalTime` | `not null` |
| `duracaoMinutos` | `Integer` | `not null`, `> 0` (persistido p/ somar frequência) |
| `tipo` | `AulaTipo` | `not null`, default `REGULAR` |
| `status` | `AulaStatus` | `not null`, default `AGENDADA` |
| `conteudo` | `String(1000)` | nullable — conteúdo ministrado |
| `motivoCancelamento` | `String(300)` | obrigatório quando `CANCELADA` |
| `chamadaAbertaEm` | `LocalDateTime` | nullable |
| `chamadaExpiraEm` | `LocalDateTime` | nullable |
| `codigoChamada` | `String(10)` | nullable; válido apenas com `status = CHAMADA_ABERTA` |
| `versao` | `Long` | `@Version` |
| `criadoEm`, `atualizadoEm` | `LocalDateTime` | |

- **Unicidade (idempotência da geração):** índice único parcial `(horario_aula_id, data) WHERE horario_aula_id IS NOT NULL`.
- **Índices:** `(turma_id, data)`, `(data)`, `(turma_id, status)`.
- **Máquina de estados:**

```
AGENDADA ──abrir chamada──▶ CHAMADA_ABERTA ──encerrar chamada──▶ ENCERRADA
   │                              │
   └────────────cancelar──────────┴──────────▶ CANCELADA
(ENCERRADA ──reabrir chamada [ADMIN, auditado]──▶ CHAMADA_ABERTA)
```

### 5.8 `MatrizCurricular` e `PreRequisito` (complementares)

**`MatrizCurricular`** — quais disciplinas compõem um curso.

| Atributo | Tipo | Constraint |
|---|---|---|
| `id` | `UUID` | PK |
| `curso` | `Curso` | `@ManyToOne(LAZY, optional=false)` |
| `disciplina` | `Disciplina` | `@ManyToOne(LAZY, optional=false)` |
| `periodoSugerido` | `Integer` | `> 0` e `≤ curso.duracaoSemestres` |
| `obrigatoria` | `Boolean` | default `true` (`false` = optativa) |

`UNIQUE (curso_id, disciplina_id)`.

**`PreRequisito`** — relação recursiva N:N em `Disciplina`.

| Atributo | Tipo | Constraint |
|---|---|---|
| `id` | `UUID` | PK |
| `disciplina` | `Disciplina` | disciplina que **exige** |
| `preRequisito` | `Disciplina` | disciplina **exigida** |

`UNIQUE (disciplina_id, pre_requisito_id)`; `CHECK (disciplina_id <> pre_requisito_id)`; **rejeitar ciclos** (A→B→A) no use case com busca em profundidade.

### 5.9 `Matricula` (redesenho da entidade existente)

Inscrição de um **Estudante** em uma **Turma**. Substitui o esqueleto atual (C-10).

| Atributo | Tipo | Constraint / observação |
|---|---|---|
| `id` | `UUID` | PK |
| `estudante` | `Estudante` | `@ManyToOne(LAZY, optional=false)` — **sem `cascade`** |
| `turma` | `Turma` | `@ManyToOne(LAZY, optional=false)` |
| `situacao` | `MatriculaSituacao` | `not null`, default `ATIVA` |
| `mediaFinal` | `BigDecimal(4,2)` | nullable — preenchida no encerramento da turma |
| `frequenciaFinal` | `BigDecimal(5,2)` | nullable — % |
| `canceladaEm` | `LocalDateTime` | nullable |
| `criadoEm` | `LocalDateTime` | = data da matrícula (usada na regra de matrícula tardia) |
| `atualizadoEm` | `LocalDateTime` | |
| `presencas` | `List<Presenca>` | `mappedBy="matricula"`, sem cascade |
| `notas` | `List<Nota>` | `mappedBy="matricula"`, sem cascade |

- **Unicidade:** índice único **parcial** `(estudante_id, turma_id) WHERE situacao <> 'CANCELADA'` — permite rematrícula após cancelamento preservando o histórico.
- **Índices:** `(turma_id, situacao)`, `(estudante_id, situacao)`.
- **Cancelamento = mudança de `situacao`**, nunca `DELETE` físico.

### 5.10 `Presenca`

Registro de comparecimento de **uma matrícula em uma aula**.

| Atributo | Tipo | Constraint / observação |
|---|---|---|
| `id` | `UUID` | PK |
| `aula` | `Aula` | `@ManyToOne(LAZY, optional=false)` |
| `matricula` | `Matricula` | `@ManyToOne(LAZY, optional=false)` |
| `situacao` | `PresencaSituacao` | `not null` |
| `origem` | `PresencaOrigem` | `not null` |
| `registradaEm` | `LocalDateTime` | `not null` |
| `registradaPor` | `Usuario` | `@ManyToOne(LAZY)`, nullable (null quando `SISTEMA`) |
| `justificativa` | `String(500)` | obrigatória se `JUSTIFICADA` |
| `atualizadoEm` | `LocalDateTime` | |

- **Unicidade:** `UNIQUE (aula_id, matricula_id)`.
- **Índices:** `(matricula_id)`, `(aula_id)`, `(aula_id, situacao)`.
- **Invariante:** `presenca.matricula.turma == presenca.aula.turma` (validada no use case; opcionalmente reforçada por trigger).

### 5.11 `Avaliacao`

Instrumento avaliativo de uma turma (prova 1, trabalho 2...).

| Atributo | Tipo | Constraint / observação |
|---|---|---|
| `id` | `UUID` | PK |
| `turma` | `Turma` | `@ManyToOne(LAZY, optional=false)` |
| `nome` | `String(100)` | `not null` |
| `tipo` | `TipoAvaliacao` | `not null` |
| `peso` | `BigDecimal(5,2)` | `> 0` e `≤ 100` (percentual) |
| `notaMaxima` | `BigDecimal(5,2)` | `> 0`, default `10.00` |
| `data` | `LocalDate` | nullable |
| `descricao` | `String(300)` | nullable |
| `criadoEm`, `atualizadoEm` | `LocalDateTime` | |

- **Unicidade:** `UNIQUE (turma_id, nome)`.
- **Exclusão:** física **somente se não houver nota lançada**; caso contrário `BusinessRuleException`. (Exceção à convenção de `status`.)

### 5.12 `Nota`

Valor obtido por uma matrícula em uma avaliação.

| Atributo | Tipo | Constraint / observação |
|---|---|---|
| `id` | `UUID` | PK |
| `matricula` | `Matricula` | `@ManyToOne(LAZY, optional=false)` |
| `avaliacao` | `Avaliacao` | `@ManyToOne(LAZY, optional=false)` |
| `valor` | `BigDecimal(5,2)` | `not null`, `≥ 0`, `≤ avaliacao.notaMaxima` |
| `lancadaPor` | `Usuario` | `@ManyToOne(LAZY, optional=false)` |
| `lancadaEm` | `LocalDateTime` | |
| `atualizadoEm` | `LocalDateTime` | |
| `versao` | `Long` | `@Version` |

- **Unicidade:** `UNIQUE (matricula_id, avaliacao_id)`.
- **Nota não lançada = ausência de linha** (distinto de nota zero).
- **Invariante:** `nota.matricula.turma == nota.avaliacao.turma`.

### 5.13 Entidades de segurança

`RefreshToken` e `PasswordResetToken` — especificadas em [§4.2](#42-autenticação--jwt-stateless-sec-03) e [§4.6](#46-endpoints-de-autenticação-e-perfil).

### 5.14 Cálculos derivados (não persistidos, exceto no fechamento)

Implementar em um serviço de domínio `CalculoAcademicoService` (sem acesso a HTTP), 100 % coberto por testes unitários.

| Cálculo | Fórmula |
|---|---|
| Duração da aula | `Duration.between(horaInicio, horaFim).toMinutes()` |
| Nota normalizada (0–10) | `nota.valor / avaliacao.notaMaxima × 10` |
| **Média parcial** | `Σ(notaNormalizada × peso) / Σ(peso das avaliações com nota lançada)` — exibida durante o semestre |
| **Média final** | `Σ(notaNormalizada × peso) / 100` — avaliação **sem nota conta 0**; `HALF_UP`, 2 casas |
| **Frequência parcial** | `minutos PRESENTE (+ JUSTIFICADA se configurado) / minutos das aulas ENCERRADAS e não canceladas` × 100 |
| **Frequência final** | `1 − (minutos de falta / (disciplina.cargaHoraria × 60))` × 100 **[DECISÃO]** denominador: carga horária da disciplina (padrão legal) × aulas efetivamente dadas |
| **Resultado** | `frequenciaFinal < frequencia-minima` → `REPROVADO_FALTA` (prevalece); senão `mediaFinal < media-minima` → `REPROVADO_NOTA`; senão `APROVADO` |
| **Grade semanal do aluno** | `Matrículas ATIVA do aluno no período` ⨝ `HorarioAula ativos` das turmas, ordenado por `diaSemana, horaInicio` (**sem entidade própria**) |

### 5.15 `LogAuditoria` (recomendado)

| Atributo | Tipo | Constraint |
|---|---|---|
| `id` | `UUID` | PK |
| `entidade` | `String(60)` | ex.: `Nota`, `Presenca`, `Turma` |
| `entidadeId` | `UUID` | |
| `acao` | `AcaoAuditoria` | |
| `usuarioId` | `UUID` | quem executou |
| `dadosAntes` / `dadosDepois` | `jsonb` (`String`/`JsonNode`) | nullable |
| `ocorridoEm` | `LocalDateTime` | |
| `ipOrigem` | `String(45)` | nullable |

Índice `(entidade, entidade_id, ocorrido_em DESC)`. Somente `INSERT` (sem update/delete).


---

## 6. Regras de negócio por módulo

> Cada regra deve virar (a) validação no `validate(...)` do use case **e** (b) ao menos um teste unitário que a quebra. Exceções: `InvalidDataException` (400), `BusinessRuleException` (422), `DataAlreadyRegistered` (409), `NotFoundException` (404), `ForbiddenOperationException` (403).

### 6.1 Regras de desativação e integridade

Substituem o comportamento atual dos `Disable*UseCase` (C-18). Todo `DELETE` continua sendo **lógico**; toda desativação passa a ter pré-condição e existe a operação `PATCH /{id}/reativar`.

| ID | Recurso | Só pode desativar se… | Efeito colateral |
|---|---|---|---|
| RN-DES-01 | **Usuário** | não for o último `ADMIN` ativo | Revoga refresh tokens. Se possuir `Estudante`/`Professor` ativo → **bloqueia** (desativar o perfil antes) **[DECISÃO: bloquear ou cascatear]** |
| RN-DES-02 | **Estudante** | não tiver `Matricula` `ATIVA`/`TRANCADA` em turma não encerrada | — |
| RN-DES-03 | **Professor** | não tiver `Turma` `ABERTA`/`EM_ANDAMENTO` | — |
| RN-DES-04 | **Curso** | não tiver `Estudante` ativo | — |
| RN-DES-05 | **Disciplina** | não tiver `Turma` `ABERTA`/`EM_ANDAMENTO` | Não afeta turmas encerradas (histórico) |
| RN-DES-06 | **Período Letivo** | não tiver `Turma` `ABERTA`/`EM_ANDAMENTO` | — |
| RN-DES-07 | **Reativar** | os "pais" estiverem ativos (ex.: reativar `Estudante` exige `Usuario` e `Curso` ativos) | — |
| RN-DES-08 | **Desativar já desativado** | — | Idempotente (204), sem erro |

### 6.2 Período Letivo (ciclo de vida)

| ID | Regra |
|---|---|
| RN-PER-01 | `dataFim > dataInicio` (já existe) e `nome` único (já existe). |
| RN-PER-02 | Transições: `PLANEJADO → EM_ANDAMENTO → ENCERRADO` (sem volta, exceto `ADMIN` reabrir, auditado). |
| RN-PER-03 | `encerrar` exige **todas** as turmas do período `ENCERRADA` ou `CANCELADA`. |
| RN-PER-04 | Não editar `dataInicio/dataFim` de período `ENCERRADO`. Alterar datas de período com aulas geradas exige regenerar aulas futuras (RN-AUL-06). |
| RN-PER-05 | **[DECISÃO]** Sobreposição de períodos: padrão **permitida** (cursos com calendários distintos). Se quiser bloquear: `existsByDataInicioLessThanEqualAndDataFimGreaterThanEqual`. |
| RN-PER-06 | Consulta "período corrente": `dataInicio ≤ hoje ≤ dataFim` e `status = true`. |

### 6.3 Turma

| ID | Regra |
|---|---|
| RN-TUR-01 | `Disciplina`, `PeriodoLetivo` e `Professor` devem existir e estar **ativos**; período não pode estar `ENCERRADO`. |
| RN-TUR-02 | `(disciplina, periodo, codigo)` único → `DataAlreadyRegistered`. |
| RN-TUR-03 | `vagas ≥ 1`. Ao editar, `vagas ≥ nº de matrículas ativas` (não reduzir abaixo da ocupação). |
| RN-TUR-04 | `disciplina` e `periodoLetivo` **imutáveis** se já houver matrícula, aula ou avaliação. `professor` pode ser trocado enquanto a turma não estiver `ENCERRADA` (revalidar conflito de horários — RN-HOR-03). |
| RN-TUR-05 | Transições: `ABERTA → EM_ANDAMENTO → ENCERRADA`; `ABERTA/EM_ANDAMENTO → CANCELADA`. Turma `ENCERRADA`/`CANCELADA` é **somente leitura**. |
| RN-TUR-06 | **Iniciar** exige ≥ 1 horário ativo e ≥ 1 matrícula ativa **[DECISÃO]**. |
| RN-TUR-07 | **Cancelar**: cancela aulas `AGENDADA` futuras e marca matrículas `ATIVA` como `CANCELADA` (com motivo); presenças/notas existentes são preservadas. |
| RN-TUR-08 | Encerramento: ver [§6.8](#68-encerramento-da-turma-fechamento). |
| RN-TUR-09 | Ocupação (`vagasOcupadas`) = apenas matrículas `ATIVA` (trancadas liberam a vaga — ver D-11). |

### 6.4 Horário de Aula e geração de Aulas

| ID | Regra |
|---|---|
| RN-HOR-01 | `horaFim > horaInicio`; ambos dentro de uma janela institucional (ex.: 06:00–23:59) **[DECISÃO]**. |
| RN-HOR-02 | **Sem sobreposição** de horários **na mesma turma** no mesmo dia (`h.horaInicio < :fim AND h.horaFim > :inicio`). Blocos **consecutivos** (18:00–18:40 e 18:40–19:20) **não** conflitam. |
| RN-HOR-03 | **Conflito de professor:** o mesmo professor não pode ter dois horários sobrepostos no mesmo dia, em turmas **não encerradas/canceladas do mesmo período**. |
| RN-HOR-04 | **Conflito de sala** (se `sala` informada): mesma sala, mesmo período/dia, intervalo sobreposto → 422. |
| RN-HOR-05 | Só é possível alterar/remover horário de turma `ABERTA`/`EM_ANDAMENTO`. Remover horário que já tem aula com presença/chamada → **desativar** (`status=false`), nunca apagar; aulas futuras `AGENDADA` sem presença são canceladas/removidas. |
| RN-AUL-01 | **Geração:** para cada `HorarioAula` ativo, para cada data `d` em `[periodo.dataInicio, periodo.dataFim]` com `d.getDayOfWeek() == diaSemana`, criar uma `Aula(REGULAR, AGENDADA)` copiando `horaInicio/horaFim` e calculando `duracaoMinutos`. |
| RN-AUL-02 | **Pular** datas presentes em `DiaNaoLetivo` (do período **ou** globais). |
| RN-AUL-03 | **Idempotente:** se já existe `Aula` para `(horario, data)`, não recria (índice único parcial garante). Reexecutar a geração é seguro. |
| RN-AUL-04 | Geração disparada por: `POST /turmas/{id}/gerar-aulas` (manual) e, opcionalmente, ao **iniciar** a turma. |
| RN-AUL-05 | Aulas de reposição/extras (`tipo ≠ REGULAR`) são criadas manualmente, sem `horarioAula`; não podem conflitar com horário do professor/sala (mesma checagem de RN-HOR-03/04 por data). |
| RN-AUL-06 | **Regeneração após mudança** (horário editado, período alterado, dia não letivo criado): reconcilia **apenas aulas futuras `AGENDADA` sem presença**; aulas passadas/encerradas nunca são alteradas (histórico). |
| RN-AUL-07 | Cancelar aula exige `motivoCancelamento`; aula `CANCELADA` **não entra** em nenhum cálculo de frequência. Presenças já lançadas são preservadas. |
| RN-AUL-08 | Não é possível abrir chamada de aula `CANCELADA`, nem de turma `ENCERRADA`/`CANCELADA`. |

### 6.5 Matrícula

| ID | Regra |
|---|---|
| RN-MAT-01 | Estudante **ativo** (`usuario.status`, `estudante.status` e `situacaoAcademica = ATIVO`). |
| RN-MAT-02 | Turma em `ABERTA`; ou `EM_ANDAMENTO` **somente** até `periodo.dataInicio + academico.matricula.prazo-apos-inicio-dias`. Período não pode estar `ENCERRADO`. |
| RN-MAT-03 | **Vagas:** `count(matrículas ATIVA da turma) < turma.vagas`. A checagem e a inserção ocorrem sob **lock pessimista** da turma (`findByIdForUpdate`) para evitar estouro por concorrência. |
| RN-MAT-04 | **Unicidade:** não pode haver matrícula não-cancelada do mesmo estudante na mesma turma. Após `CANCELADA`, nova matrícula cria **novo registro**. |
| RN-MAT-05 | **Conflito de horário:** nenhum `HorarioAula` ativo da turma pode sobrepor horários das turmas em que o estudante já está `ATIVA` **no mesmo período**. |
| RN-MAT-06 | **Mesma disciplina no mesmo período:** vedado matricular em duas turmas da mesma disciplina no período. |
| RN-MAT-07 | **Disciplina já aprovada:** vedado (configurável `bloquear-disciplina-aprovada`). |
| RN-MAT-08 | **Pré-requisitos** (se `PreRequisito` implementado): estudante precisa ter `APROVADO` em todos os pré-requisitos. |
| RN-MAT-09 | **Matriz do curso** (se `MatrizCurricular` implementada): disciplina da turma deve constar na matriz do curso do estudante. **[DECISÃO]** permitir "disciplina extracurricular" com flag. |
| RN-MAT-10 | **Cancelar:** permitido enquanto a turma não está `ENCERRADA`. Muda para `CANCELADA`, preserva presenças/notas, exclui a matrícula de todos os cálculos e libera a vaga. |
| RN-MAT-11 | **Trancar:** `ATIVA → TRANCADA` até prazo **[DECISÃO]**; libera vaga; não gera faltas futuras; pode ser destrancada se houver vaga. |
| RN-MAT-12 | **Matrícula tardia:** aulas com `data < data da matrícula` **não** geram falta para o aluno (usar `matricula.criadoEm.toLocalDate()`). |
| RN-MAT-13 | `situacao` de resultado (`APROVADO`, `REPROVADO_*`) só é escrita pelo **encerramento da turma** — nunca via API de matrícula. |
| RN-MAT-14 | Autoatendimento do estudante (se permitido): `estudanteId` vem de `CurrentUser`, nunca do corpo. |

### 6.6 Chamada e Presença

**Fluxo online de presença (check-in):**

```
Professor ──POST /aulas/{id}/abrir-chamada──▶ gera codigoChamada + chamadaExpiraEm   (aula → CHAMADA_ABERTA)
Estudante ──POST /aulas/{id}/checkin {codigo}──▶ valida e registra PRESENTE (origem CHECKIN)
Professor ──POST /aulas/{id}/encerrar-chamada──▶ faltas automáticas p/ quem não marcou (aula → ENCERRADA)
```

| ID | Regra |
|---|---|
| RN-PRE-01 | **Abrir chamada:** aula `AGENDADA` (ou `ENCERRADA` por `ADMIN`, auditado); turma `EM_ANDAMENTO`; `aula.data == hoje` **[DECISÃO]** (permitir tolerância de ±X dias para lançamento retroativo, só para professor/admin). |
| RN-PRE-02 | Abrir chamada gera `codigoChamada` (`SecureRandom`, `academico.chamada.tamanho-codigo` caracteres), `chamadaAbertaEm = agora`, `chamadaExpiraEm = agora + duração` (padrão 10 min; parametrizável no request, máx. = duração da aula **[DECISÃO]**). |
| RN-PRE-03 | **Check-in:** aula `CHAMADA_ABERTA`; `agora ≤ chamadaExpiraEm`; código confere; o usuário tem `Matricula` **ATIVA** na turma da aula; ainda não possui presença `PRESENTE` na aula (idempotente → 204/200 sem duplicar). |
| RN-PRE-04 | **Limite de tentativas** de check-in por aluno/aula (`max-tentativas-checkin`); excedido → 429/422 e registro em auditoria. |
| RN-PRE-05 | Código **nunca** retornado a estudantes; só ao professor responsável/admin na abertura. |
| RN-PRE-06 | **Encerrar chamada:** para cada matrícula `ATIVA` da turma (respeitando RN-MAT-12) **sem** presença na aula, criar `AUSENTE` com `origem = SISTEMA`; limpar `codigoChamada`; `status → ENCERRADA`. Expiração do tempo **não** encerra sozinha — usar job agendado (`@Scheduled`) que encerra chamadas expiradas há > X min **[DECISÃO]**. |
| RN-PRE-07 | **Lançamento manual (professor/admin):** upsert por `(aula, matricula)` em lote; `origem = PROFESSOR`; permitido enquanto a turma **não** estiver `ENCERRADA`; após encerramento, somente `ADMIN` com auditoria. |
| RN-PRE-08 | A matrícula informada deve **pertencer à turma da aula** e estar `ATIVA`; caso contrário `InvalidDataException`. |
| RN-PRE-09 | **Justificativa:** `JUSTIFICADA` exige texto (`justificativa`); só parte de `AUSENTE`. Conta como presença para frequência **apenas se** `academico.justificada-conta-como-presente = true` **[DECISÃO]**. |
| RN-PRE-10 | **Posse:** professor só atua em aulas das **suas** turmas (`TurmaAccessPolicy`). |
| RN-PRE-11 | Aula `CANCELADA` não aceita presença. |
| RN-PRE-12 | Toda criação/alteração manual de presença gera `LogAuditoria`. |
| RN-PRE-13 | **Frequência:** fórmulas em §5.14, calculada **em minutos** (um aluno presente nos 2 blocos de segunda = 80 min; ausente só no 2º = 40 min de falta). |
| RN-PRE-14 | **Alerta de risco:** `GET /turmas/{id}/frequencia` marca como `emRisco` o aluno cuja frequência projetada ficaria abaixo do mínimo. |

### 6.7 Avaliação e Nota

| ID | Regra |
|---|---|
| RN-AVA-01 | Criada/editada apenas pelo professor da turma ou `ADMIN`, em turma não `ENCERRADA`/`CANCELADA`. |
| RN-AVA-02 | `peso ∈ (0, 100]`; **soma dos pesos da turma ≤ 100** (validar somando as demais avaliações). |
| RN-AVA-03 | `(turma, nome)` único. |
| RN-AVA-04 | Alterar `peso`/`notaMaxima` com notas já lançadas: **permitido** apenas se todas as notas continuarem válidas (`valor ≤ novaNotaMaxima`); gera auditoria e recálculo de médias. |
| RN-AVA-05 | Excluir avaliação somente sem notas lançadas. |
| RN-NOT-01 | `0 ≤ valor ≤ avaliacao.notaMaxima`, escala 2, `HALF_UP`. |
| RN-NOT-02 | A matrícula deve estar `ATIVA` e pertencer à **mesma turma** da avaliação. |
| RN-NOT-03 | Lançamento por professor da turma ou `ADMIN`; turma não `ENCERRADA` (após encerramento, só `ADMIN` + auditoria + recálculo do fechamento). |
| RN-NOT-04 | Upsert por `(matricula, avaliacao)`; edição concorrente protegida por `@Version` (409). |
| RN-NOT-05 | **[DECISÃO]** Impedir lançar nota em avaliação com `data` futura. |
| RN-NOT-06 | Toda criação/edição de nota gera `LogAuditoria` (valor antes/depois). |
| RN-NOT-07 | Estudante só enxerga as **suas** notas; professor só as de **suas** turmas. |

### 6.8 Encerramento da turma (fechamento)

`POST /turmas/{id}/encerrar` (professor responsável ou `ADMIN`):

| Passo | Regra |
|---|---|
| 1. Pré-condições | Turma `EM_ANDAMENTO`; **soma dos pesos = 100** (RN-AVA-02 exige ≤100; aqui exige = 100); nenhuma aula `AGENDADA`/`CHAMADA_ABERTA` com data ≤ hoje (encerrar ou cancelar antes — ou a opção `forcar=true` só para `ADMIN`). |
| 2. Fechar chamadas | Aulas passadas ainda abertas são encerradas (gerando `AUSENTE` automático). |
| 3. Calcular | Para cada matrícula `ATIVA`: `mediaFinal`, `frequenciaFinal` (§5.14). Avaliação sem nota conta **0**. |
| 4. Resultado | Define `situacao` (`APROVADO` / `REPROVADO_NOTA` / `REPROVADO_FALTA`) com a regra do §5.14 e grava `mediaFinal`/`frequenciaFinal`. |
| 5. Travar | `turma.situacao = ENCERRADA`, `encerradaEm = agora`. Tudo vira somente leitura. |
| 6. Auditar | `LogAuditoria(ENCERRAMENTO)`. |
| Reabertura | `POST /turmas/{id}/reabrir` — somente `ADMIN`, com motivo; volta a `EM_ANDAMENTO`, zera resultados das matrículas e audita. |

> **[DECISÃO]** O modelo atual **não** prevê exame final/recuperação nem arredondamento institucional de média (ex.: 5,95 → 6,0). Se existirem, acrescentar: `Avaliacao.tipo = EXAME`, situação intermediária `EM_EXAME` e regra de substituição de nota.

### 6.9 Regras de cadastro (módulos existentes)

| ID | Regra |
|---|---|
| RN-USU-01 | `email` normalizado (lowercase/trim) e único; `cpf` somente dígitos, válido e único; senha conforme §4.9. |
| RN-EST-01 | Um `Usuario` só pode ter **um** `Estudante`; `registroAcademico` gerado pelo sistema, único e imutável. |
| RN-EST-02 | `situacaoAcademica ≠ ATIVO` bloqueia novas matrículas (RN-MAT-01). `TRANCADO`/`FORMADO`/`JUBILADO` mudam por endpoint dedicado. |
| RN-PRO-01 | Um `Usuario` só pode ter **um** `Professor`; `registro` único (C-05). |
| RN-CUR-01 | `nome` e `codigo` únicos (C-02). |
| RN-DIS-01 | `codigo` único (já existe); `cargaHoraria` em **horas**. |
| RN-MTZ-01 | `(curso, disciplina)` único; `periodoSugerido ≤ curso.duracaoSemestres`. |
| RN-PRQ-01 | Sem autorreferência e **sem ciclos** de pré-requisito. |
| RN-DNL-01 | `(data, periodo)` único; criar dia não letivo aciona RN-AUL-06 (cancelar aulas futuras `AGENDADA` naquela data). |


---

## 7. Casos de uso, DTOs e endpoints por módulo

> **Convenção de nomes (mantida):** `AddXUseCase`, `GetAllXsUseCase`, `GetXByIdUseCase`, `UpdateXUseCase`, `DisableXUseCase` (+ `EnableXUseCase` novo) e use cases específicos de ação. DTOs em `application/dto/<modulo>/`. Todos os `*Request` usam Bean Validation; nenhum aceita `id`, `status`, `situacao` de resultado ou `criadoEm`.

> **Nota técnica (JPQL):** nas `@Query` deste capítulo, literais de enum aparecem abreviados (`ABERTA`, `ATIVA`, `CANCELADA`) por legibilidade. Na implementação, usar o **nome qualificado** (`com.automacao.backend.domain.enums.TurmaSituacao.ABERTA`) ou, preferencialmente, **parâmetros** (`:situacoes`) para evitar ambiguidade e erro de parsing. Parâmetros nomeados (`:turmaId`) exigem `@Param` ou compilação com `-parameters` (já habilitada pelo `spring-boot-starter-parent`).

### 7.1 Ajustes transversais nos CRUDs existentes

Aplicar a **Usuário, Estudante, Professor, Curso, Disciplina, Período Letivo**:

| Item | Detalhe |
|---|---|
| Novo use case | `EnableXUseCase` (RN-DES-07) + `PATCH /{recurso}/{id}/reativar` → 204 |
| Filtros nas listagens | `status` (`true` padrão), `q` (busca textual por nome/código), mais específicos abaixo |
| `GetById` | Retorna também desativados (para administração), com `status` no corpo |
| Filtros específicos | **Estudantes:** `cursoId`, `situacaoAcademica`, `q` (nome/RA/CPF-parcial). **Professores:** `departamento`, `q`. **Disciplinas:** `q` (código/nome). **Períodos:** `situacao`, `corrente=true`. **Usuários:** `q`, `administrador`. |
| Novos endpoints | `PATCH /estudantes/{id}/situacao` (`SituacaoRequest`) · `POST /periodos-letivos/{id}/iniciar` · `POST /periodos-letivos/{id}/encerrar` · `POST /usuarios/{id}/desbloquear` (admin) · `POST /usuarios/{id}/resetar-senha` (admin, gera senha temporária) |
| DTOs a criar/alterar | `EstudanteRequest` (+ `dataIngresso`; sem `usuarioId` no update → `EstudanteUpdateRequest`), `ProfessorRequest` (`usuarioId`; + `titulacao`, `dataContratacao`) e `ProfessorUpdateRequest`, `CursoRequest` (+ `codigo`, `duracaoSemestres`), `PeriodoLetivoShortResponse` (+ `situacao`), `EstudanteShortResponse` (+ `registroAcademico`, `situacaoAcademica`, `dataIngresso`) |

### 7.2 Turma

**Repository `TurmaRepository`** (`extends JpaRepository<Turma, UUID>, JpaSpecificationExecutor<Turma>`)

```java
boolean existsByDisciplinaIdAndPeriodoLetivoIdAndCodigo(UUID disciplinaId, UUID periodoId, String codigo);
boolean existsByDisciplinaIdAndPeriodoLetivoIdAndCodigoAndIdNot(UUID disciplinaId, UUID periodoId, String codigo, UUID id);
boolean existsByDisciplinaIdAndSituacaoIn(UUID disciplinaId, Collection<TurmaSituacao> s);   // RN-DES-05
boolean existsByProfessorIdAndSituacaoIn(UUID professorId, Collection<TurmaSituacao> s);     // RN-DES-03
boolean existsByPeriodoLetivoIdAndSituacaoIn(UUID periodoId, Collection<TurmaSituacao> s);   // RN-DES-06 / RN-PER-03

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select t from Turma t where t.id = :id")
Optional<Turma> findByIdForUpdate(@Param("id") UUID id);                                      // RN-MAT-03

@EntityGraph(attributePaths = {"disciplina", "periodoLetivo", "professor", "professor.usuario"})
Page<Turma> findAll(Specification<Turma> spec, Pageable pageable);
```

**DTOs**

```java
public record TurmaRequest(
    @NotNull UUID disciplinaId, @NotNull UUID periodoLetivoId, @NotNull UUID professorId,
    @NotBlank @Size(max = 10) String codigo, @NotNull @Positive Integer vagas) { }

public record TurmaUpdateRequest(
    @NotNull UUID professorId, @NotBlank @Size(max = 10) String codigo, @NotNull @Positive Integer vagas) { }

public record TurmaFilter(UUID periodoLetivoId, UUID disciplinaId, UUID professorId,
    TurmaSituacao situacao, String q) { }

public record TurmaResponse(UUID id, String codigo, Integer vagas, long vagasOcupadas,
    TurmaSituacao situacao, DisciplinaShortResponse disciplina,
    PeriodoLetivoShortResponse periodoLetivo, ProfessorResumoResponse professor,
    List<HorarioAulaResponse> horarios) { }
```

**Use cases:** `AddTurmaUseCase`, `GetAllTurmasUseCase` (com `TurmaFilter`), `GetTurmaByIdUseCase`, `UpdateTurmaUseCase`, `CancelTurmaUseCase`, `StartTurmaUseCase`, `CloseTurmaUseCase` (fechamento — §6.8), `ReopenTurmaUseCase`, `GenerateAulasUseCase` (§6.4).

| Método | Rota | Acesso | Retorno |
|---|---|---|---|
| GET | `/turmas` | autenticado | 200 `Page<TurmaResponse>` (filtros: `periodoLetivoId`, `disciplinaId`, `professorId`, `situacao`, `q`) |
| GET | `/turmas/{id}` | autenticado | 200 |
| POST | `/turmas` | ADMIN | 201 |
| PUT | `/turmas/{id}` | ADMIN | 204 |
| DELETE | `/turmas/{id}` | ADMIN | 204 (cancela — RN-TUR-07) |
| POST | `/turmas/{id}/iniciar` | ADMIN | 204 |
| POST | `/turmas/{id}/encerrar` | ADMIN, 🏫 PROFESSOR | 200 `FechamentoTurmaResponse` |
| POST | `/turmas/{id}/reabrir` | ADMIN | 204 (`ReabrirRequest(motivo)`) |
| POST | `/turmas/{id}/gerar-aulas` | ADMIN | 200 `GeracaoAulasResponse(criadas, ignoradas, puladasPorDiaNaoLetivo)` |
| GET | `/turmas/{id}/matriculas` | ADMIN, 🏫 | 200 `Page<MatriculaResponse>` |
| GET | `/turmas/{id}/frequencia` | ADMIN, 🏫 | 200 (§8) |
| GET | `/turmas/{id}/diario` | ADMIN, 🏫 | 200 (§8) |

`FechamentoTurmaResponse(turmaId, encerradaEm, List<ResultadoAluno(matriculaId, estudante, mediaFinal, frequenciaFinal, situacao)>, aprovados, reprovadosNota, reprovadosFalta)`.

### 7.3 Horário de Aula

**Repository `HorarioAulaRepository`**

```java
List<HorarioAula> findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(UUID turmaId);
List<HorarioAula> findByTurmaIdOrderByDiaSemanaAscHoraInicioAsc(UUID turmaId);

// RN-HOR-02 — sobreposição dentro da mesma turma (ignorar o próprio registro no update)
@Query("""
  select count(h) > 0 from HorarioAula h
  where h.turma.id = :turmaId and h.status = true and h.diaSemana = :dia
    and h.horaInicio < :fim and h.horaFim > :inicio
    and (:ignoreId is null or h.id <> :ignoreId)""")
boolean existsSobreposicaoNaTurma(UUID turmaId, DayOfWeek dia, LocalTime inicio, LocalTime fim, UUID ignoreId);

// RN-HOR-03 — conflito do professor no período (turmas não encerradas/canceladas)
@Query("""
  select count(h) > 0 from HorarioAula h join h.turma t
  where t.professor.id = :professorId and t.periodoLetivo.id = :periodoId
    and t.situacao in (ABERTA, EM_ANDAMENTO) and h.status = true and h.diaSemana = :dia
    and h.horaInicio < :fim and h.horaFim > :inicio and t.id <> :turmaIgnorada""")
boolean existsConflitoProfessor(UUID professorId, UUID periodoId, DayOfWeek dia,
                                LocalTime inicio, LocalTime fim, UUID turmaIgnorada);

// RN-HOR-04 — conflito de sala (mesmo período/dia)
boolean existsConflitoSala(String sala, UUID periodoId, DayOfWeek dia, LocalTime inicio, LocalTime fim, UUID ignoreId);

// RN-MAT-05 — horários ativos das turmas em que o aluno está ATIVA no período
@Query("""
  select h from HorarioAula h join h.turma t join t.matriculas m
  where m.estudante.id = :estudanteId and m.situacao = ATIVA
    and t.periodoLetivo.id = :periodoId and h.status = true""")
List<HorarioAula> findHorariosAtivosDoEstudante(UUID estudanteId, UUID periodoId);
```

**DTOs:** `HorarioAulaRequest(@NotNull DayOfWeek diaSemana, @NotNull LocalTime horaInicio, @NotNull LocalTime horaFim, @Size(max=50) String sala)` (+ validação `horaFim > horaInicio` com `@AssertTrue` ou validator de classe); `HorarioAulaResponse(id, diaSemana, horaInicio, horaFim, duracaoMinutos, sala, status)`.

**Use cases:** `AddHorarioAulaUseCase`, `GetHorariosByTurmaUseCase`, `UpdateHorarioAulaUseCase`, `DisableHorarioAulaUseCase` (+ aciona RN-AUL-06).

| Método | Rota | Acesso |
|---|---|---|
| GET | `/turmas/{turmaId}/horarios` | autenticado |
| POST | `/turmas/{turmaId}/horarios` | ADMIN (201) |
| PUT | `/horarios-aula/{id}` | ADMIN (204) |
| DELETE | `/horarios-aula/{id}` | ADMIN (204, desativa) |

### 7.4 Dia Não Letivo

**Repository:** `existsByDataAndPeriodoLetivoId`, `existsByDataAndPeriodoLetivoIsNull`, e
`@Query("select d from DiaNaoLetivo d where d.periodoLetivo.id = :periodoId or d.periodoLetivo is null") List<DiaNaoLetivo> findAplicaveis(UUID periodoId)`.

**DTOs:** `DiaNaoLetivoRequest(@NotNull LocalDate data, @NotBlank @Size(max=150) String descricao, @NotNull TipoDiaNaoLetivo tipo, UUID periodoLetivoId)`; `DiaNaoLetivoResponse`.
**Use cases:** `AddDiaNaoLetivoUseCase` (aciona RN-DNL-01), `GetAllDiasNaoLetivosUseCase`, `GetDiaNaoLetivoByIdUseCase`, `UpdateDiaNaoLetivoUseCase`, `DeleteDiaNaoLetivoUseCase` (exclusão **física** — é parâmetro de calendário).
**Endpoints:** `GET /dias-nao-letivos?periodoLetivoId&ano` · `POST` · `PUT /{id}` · `DELETE /{id}` — escrita somente `ADMIN`.

### 7.5 Matriz Curricular e Pré-requisitos (complementar)

| Recurso | Use cases | Endpoints (ADMIN escreve, todos leem) |
|---|---|---|
| `MatrizCurricular` | `AddMatrizItemUseCase`, `GetMatrizByCursoUseCase`, `UpdateMatrizItemUseCase`, `RemoveMatrizItemUseCase` | `GET /cursos/{cursoId}/matriz` · `POST /cursos/{cursoId}/matriz` (`MatrizItemRequest(disciplinaId, periodoSugerido, obrigatoria)`) · `PUT /matriz/{id}` · `DELETE /matriz/{id}` |
| `PreRequisito` | `AddPreRequisitoUseCase` (valida ciclo), `GetPreRequisitosUseCase`, `RemovePreRequisitoUseCase` | `GET /disciplinas/{id}/pre-requisitos` · `POST /disciplinas/{id}/pre-requisitos` (`PreRequisitoRequest(preRequisitoId)`) · `DELETE /disciplinas/{id}/pre-requisitos/{preRequisitoId}` |

### 7.6 Aula, Chamada e Check-in

**Repository `AulaRepository`**

```java
boolean existsByHorarioAulaIdAndData(UUID horarioId, LocalDate data);                         // RN-AUL-03
List<Aula> findByTurmaIdAndDataBetweenOrderByDataAscHoraInicioAsc(UUID turmaId, LocalDate de, LocalDate ate);
List<Aula> findByTurmaIdAndStatusAndDataGreaterThanEqual(UUID turmaId, AulaStatus s, LocalDate d); // RN-AUL-06
List<Aula> findByTurmaIdAndStatusInAndDataLessThanEqual(UUID turmaId, Collection<AulaStatus> s, LocalDate d); // fechamento
List<Aula> findByStatusAndChamadaExpiraEmBefore(AulaStatus s, LocalDateTime limite);          // job de expiração

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select a from Aula a where a.id = :id")
Optional<Aula> findByIdForUpdate(UUID id);

@Query("select coalesce(sum(a.duracaoMinutos), 0) from Aula a where a.turma.id = :turmaId and a.status = ENCERRADA")
long somaMinutosEncerradas(UUID turmaId);

Page<Aula> findAll(Specification<Aula> spec, Pageable pageable);   // filtros: turmaId, de, ate, status, tipo
```

**DTOs**

```java
public record AulaExtraRequest(@NotNull UUID turmaId, @NotNull AulaTipo tipo /* REPOSICAO|EXTRA */,
    @NotNull LocalDate data, @NotNull LocalTime horaInicio, @NotNull LocalTime horaFim,
    @Size(max = 1000) String conteudo) { }
public record AulaUpdateRequest(@Size(max = 1000) String conteudo) { }          // conteúdo ministrado
public record AulaCancelRequest(@NotBlank @Size(max = 300) String motivo) { }
public record AbrirChamadaRequest(@Positive Integer duracaoMinutos) { }          // opcional
public record AbrirChamadaResponse(UUID aulaId, String codigo, LocalDateTime expiraEm) { }
public record CheckinRequest(@NotBlank String codigo) { }
public record AulaResponse(UUID id, UUID turmaId, UUID horarioAulaId, LocalDate data, LocalTime horaInicio,
    LocalTime horaFim, int duracaoMinutos, AulaTipo tipo, AulaStatus status, String conteudo,
    String motivoCancelamento, LocalDateTime chamadaExpiraEm) { }
```
> `codigoChamada` **não** aparece em `AulaResponse`.

**Use cases:** `GetAllAulasUseCase`, `GetAulaByIdUseCase`, `AddAulaExtraUseCase`, `UpdateAulaUseCase`, `CancelAulaUseCase`, `OpenChamadaUseCase`, `CloseChamadaUseCase`, `ReopenChamadaUseCase`, `CheckinUseCase`, `CloseExpiredChamadasJob` (`@Scheduled`).

| Método | Rota | Acesso | Retorno |
|---|---|---|---|
| GET | `/aulas` | autenticado (estudante vê só as suas) | 200 `Page<AulaResponse>` |
| GET | `/aulas/{id}` | autenticado (posse) | 200 |
| POST | `/aulas` | ADMIN, 🏫 | 201 (extra/reposição) |
| PATCH | `/aulas/{id}` | ADMIN, 🏫 | 204 (conteúdo) |
| POST | `/aulas/{id}/cancelar` | ADMIN, 🏫 | 204 |
| POST | `/aulas/{id}/abrir-chamada` | ADMIN, 🏫 | 200 `AbrirChamadaResponse` |
| POST | `/aulas/{id}/encerrar-chamada` | ADMIN, 🏫 | 204 |
| POST | `/aulas/{id}/reabrir-chamada` | ADMIN | 200 (auditado) |
| POST | `/aulas/{id}/checkin` | ESTUDANTE | 204 |

### 7.7 Matrícula

**Repository `MatriculaRepository`** (hoje vazio)

```java
boolean existsByEstudanteIdAndTurmaIdAndSituacaoNot(UUID estudanteId, UUID turmaId, MatriculaSituacao s);       // RN-MAT-04 (s = CANCELADA)
long countByTurmaIdAndSituacao(UUID turmaId, MatriculaSituacao s);                                               // RN-MAT-03
boolean existsByEstudanteIdAndTurmaDisciplinaIdAndTurmaPeriodoLetivoIdAndSituacaoIn(UUID e, UUID d, UUID p, Collection<MatriculaSituacao> s); // RN-MAT-06
boolean existsByEstudanteIdAndTurmaDisciplinaIdAndSituacao(UUID e, UUID d, MatriculaSituacao s);                 // RN-MAT-07 (APROVADO)

@EntityGraph(attributePaths = {"estudante", "estudante.usuario"})
List<Matricula> findByTurmaIdAndSituacao(UUID turmaId, MatriculaSituacao s);

@EntityGraph(attributePaths = {"turma", "turma.disciplina", "turma.periodoLetivo"})
List<Matricula> findByEstudanteIdAndTurmaPeriodoLetivoIdAndSituacaoIn(UUID e, UUID p, Collection<MatriculaSituacao> s);

Page<Matricula> findAll(Specification<Matricula> spec, Pageable pageable);   // filtros: estudanteId, turmaId, periodoId, situacao
```

**DTOs**

```java
public record MatriculaRequest(@NotNull UUID estudanteId, @NotNull UUID turmaId) { }   // ADMIN
public record MatriculaSelfRequest(@NotNull UUID turmaId) { }                          // autoatendimento (se permitido)
public record MatriculaResponse(UUID id, EstudanteResumoResponse estudante, TurmaResumoResponse turma,
    MatriculaSituacao situacao, BigDecimal mediaFinal, BigDecimal frequenciaFinal, LocalDateTime criadaEm) { }
```

**Use cases:** `AddMatriculaUseCase` (RN-MAT-01…09, com lock da turma), `GetAllMatriculasUseCase`, `GetMatriculaByIdUseCase`, `CancelMatriculaUseCase`, `LockMatriculaUseCase` (trancar), `UnlockMatriculaUseCase` (destrancar).

| Método | Rota | Acesso | Retorno |
|---|---|---|---|
| GET | `/matriculas` | ADMIN (filtros) | 200 `Page` |
| GET | `/matriculas/{id}` | ADMIN, 🏫, 👤 | 200 |
| POST | `/matriculas` | ADMIN | 201 |
| DELETE | `/matriculas/{id}` | ADMIN (👤 se autoatendimento) | 204 (cancela) |
| POST | `/matriculas/{id}/trancar` | ADMIN | 204 |
| POST | `/matriculas/{id}/destrancar` | ADMIN | 204 |
| GET | `/matriculas/{id}/presencas` | ADMIN, 🏫, 👤 | 200 |
| GET | `/matriculas/{id}/notas` | ADMIN, 🏫, 👤 | 200 |

### 7.8 Presença

**Repository `PresencaRepository`**

```java
Optional<Presenca> findByAulaIdAndMatriculaId(UUID aulaId, UUID matriculaId);
@EntityGraph(attributePaths = {"matricula", "matricula.estudante", "matricula.estudante.usuario"})
List<Presenca> findByAulaId(UUID aulaId);
List<Presenca> findByMatriculaIdOrderByAulaDataAscAulaHoraInicioAsc(UUID matriculaId);
boolean existsByAulaId(UUID aulaId);

@Query("""
  select coalesce(sum(a.duracaoMinutos), 0) from Presenca p join p.aula a
  where p.matricula.id = :matriculaId and p.situacao in :situacoes and a.status <> CANCELADA""")
long somaMinutos(UUID matriculaId, Collection<PresencaSituacao> situacoes);
```

**DTOs**

```java
public record PresencaItemRequest(@NotNull UUID matriculaId, @NotNull PresencaSituacao situacao,
    @Size(max = 500) String justificativa) { }
public record PresencaLoteRequest(@NotEmpty @Valid List<PresencaItemRequest> itens) { }
public record PresencaUpdateRequest(@NotNull PresencaSituacao situacao, @Size(max = 500) String justificativa) { }
public record PresencaResponse(UUID id, UUID aulaId, UUID matriculaId, EstudanteResumoResponse estudante,
    PresencaSituacao situacao, PresencaOrigem origem, LocalDateTime registradaEm, String justificativa) { }
```

**Use cases:** `GetPresencasByAulaUseCase`, `LaunchPresencasUseCase` (lote/upsert — RN-PRE-07/08), `UpdatePresencaUseCase` (ajuste/justificativa — RN-PRE-09), `GetPresencasByMatriculaUseCase`, `CalculateFrequenciaUseCase`.

| Método | Rota | Acesso | Retorno |
|---|---|---|---|
| GET | `/aulas/{aulaId}/presencas` | ADMIN, 🏫 | 200 |
| PUT | `/aulas/{aulaId}/presencas` | ADMIN, 🏫 | 200 `List<PresencaResponse>` |
| PATCH | `/presencas/{id}` | ADMIN, 🏫 | 204 |

### 7.9 Avaliação

**Repository `AvaliacaoRepository`**

```java
boolean existsByTurmaIdAndNome(UUID turmaId, String nome);
boolean existsByTurmaIdAndNomeAndIdNot(UUID turmaId, String nome, UUID id);
List<Avaliacao> findByTurmaIdOrderByDataAscNomeAsc(UUID turmaId);
@Query("select coalesce(sum(a.peso), 0) from Avaliacao a where a.turma.id = :turmaId and (:ignoreId is null or a.id <> :ignoreId)")
BigDecimal somaPesos(UUID turmaId, UUID ignoreId);                                                   // RN-AVA-02
```

**DTOs:** `AvaliacaoRequest(@NotBlank @Size(max=100) String nome, @NotNull TipoAvaliacao tipo, @NotNull @DecimalMin("0.01") @DecimalMax("100.00") BigDecimal peso, @DecimalMin("0.01") BigDecimal notaMaxima, LocalDate data, @Size(max=300) String descricao)`; `AvaliacaoResponse(id, turmaId, nome, tipo, peso, notaMaxima, data, descricao, notasLancadas, totalMatriculas)`.
**Use cases:** `AddAvaliacaoUseCase`, `GetAvaliacoesByTurmaUseCase`, `GetAvaliacaoByIdUseCase`, `UpdateAvaliacaoUseCase`, `DeleteAvaliacaoUseCase` (RN-AVA-05).

| Método | Rota | Acesso |
|---|---|---|
| GET | `/turmas/{turmaId}/avaliacoes` | ADMIN, 🏫, 👤 (matriculado) |
| POST | `/turmas/{turmaId}/avaliacoes` | ADMIN, 🏫 (201) |
| GET | `/avaliacoes/{id}` | ADMIN, 🏫, 👤 |
| PUT | `/avaliacoes/{id}` | ADMIN, 🏫 (204) |
| DELETE | `/avaliacoes/{id}` | ADMIN, 🏫 (204) |

### 7.10 Nota

**Repository `NotaRepository`**

```java
Optional<Nota> findByMatriculaIdAndAvaliacaoId(UUID matriculaId, UUID avaliacaoId);
List<Nota> findByMatriculaId(UUID matriculaId);
@EntityGraph(attributePaths = {"matricula", "matricula.estudante", "matricula.estudante.usuario"})
List<Nota> findByAvaliacaoId(UUID avaliacaoId);
boolean existsByAvaliacaoId(UUID avaliacaoId);                                                       // RN-AVA-05
```

**DTOs:** `NotaItemRequest(@NotNull UUID matriculaId, @NotNull @DecimalMin("0.00") BigDecimal valor)`; `NotaLoteRequest(@NotEmpty @Valid List<NotaItemRequest> itens)`; `NotaUpdateRequest(@NotNull @DecimalMin("0.00") BigDecimal valor)`; `NotaResponse(id, matriculaId, avaliacaoId, estudante, valor, lancadaEm, lancadaPor)`.
**Use cases:** `LaunchNotasUseCase` (lote/upsert — RN-NOT-01…06), `UpdateNotaUseCase`, `GetNotasByAvaliacaoUseCase`, `GetNotasByMatriculaUseCase`, `CalculateMediaUseCase`.

| Método | Rota | Acesso | Retorno |
|---|---|---|---|
| GET | `/avaliacoes/{avaliacaoId}/notas` | ADMIN, 🏫 | 200 |
| PUT | `/avaliacoes/{avaliacaoId}/notas` | ADMIN, 🏫 | 200 |
| PATCH | `/notas/{id}` | ADMIN, 🏫 | 204 |

### 7.11 Auditoria

**Use cases:** `GetLogsAuditoriaUseCase` (`entidade`, `entidadeId`, `usuarioId`, `de`, `ate`, paginado). **Endpoint:** `GET /auditoria` (ADMIN). **Serviço:** `AuditoriaService.registrar(entidade, id, acao, antes, depois)` (chamado pelos use cases de nota, presença, turma e usuário).

### 7.12 Classes de apoio (novas)

| Classe | Pacote | Função |
|---|---|---|
| `CalculoAcademicoService` | `domain/service` | Fórmulas de §5.14 — puro, sem I/O |
| `ConflitoHorarioService` | `domain/service` | Sobreposição de intervalos (professor, sala, aluno) |
| `GeradorAulasService` | `domain/service` | Algoritmo de RN-AUL-01…06 |
| `TurmaAccessPolicy`, `MatriculaAccessPolicy` | `infrastructure/security/policy` | Regras de posse (§4.4) |
| `CurrentUser` | `infrastructure/security` | Acesso ao usuário autenticado |
| `AcademicoProperties` | `config` | `@ConfigurationProperties("academico")` |
| `ClockConfig` | `config` | Bean `Clock` |
| `OpenApiConfig` | `config` | Esquema Bearer |
| `SchedulingConfig` | `config` | `@EnableScheduling` (job de chamadas expiradas) |
| `TimeRange` (record) | `domain/support` | `overlaps(TimeRange other)` reutilizável |


---

## 8. Consultas e relatórios

Todos somente leitura, sem entidade própria; implementados como use cases `Get*UseCase` que compõem repositories + `CalculoAcademicoService`. Para as consultas do estudante/professor logado, existem rotas `/me/...` (o id vem de `CurrentUser`).

| Consulta | Endpoint | Acesso | Conteúdo da resposta |
|---|---|---|---|
| **Grade semanal do aluno** | `GET /estudantes/{id}/grade-semanal?periodoLetivoId=` · `GET /me/grade-semanal` | ADMIN, 👤 | `GradeSemanalResponse(periodo, List<DiaGrade(diaSemana, List<SlotGrade(horaInicio, horaFim, sala, turmaId, disciplina, professor)>)>)` — junta `Matrícula ATIVA` ⨝ `HorarioAula` ativos, ordenado. **Agrupar blocos consecutivos** da mesma turma/dia na apresentação (18:00–19:20). Período omitido = período corrente. |
| **Grade do professor** | `GET /professores/{id}/grade-semanal?periodoLetivoId=` · `GET /me/grade-semanal` | ADMIN, 🏫 | Mesmo formato, a partir de `Turma.professor`. |
| **Turmas do professor** | `GET /professores/{id}/turmas?periodoLetivoId=&situacao=` | ADMIN, 🏫 | `Page<TurmaResponse>` |
| **Boletim do período** | `GET /estudantes/{id}/boletim?periodoLetivoId=` · `GET /me/boletim` | ADMIN, 👤 | Por matrícula: disciplina, turma, `List<NotaDetalhe(avaliacao, peso, valor)>`, **média parcial/final**, **frequência parcial/final**, situação. |
| **Histórico acadêmico** | `GET /estudantes/{id}/historico` · `GET /me/historico` | ADMIN, 👤 | Todas as matrículas **encerradas** agrupadas por período: disciplina, carga horária, média, frequência, resultado; **CR** (coeficiente de rendimento = média ponderada pela carga horária) **[DECISÃO]**. |
| **Frequência da turma** | `GET /turmas/{id}/frequencia` | ADMIN, 🏫 | Por matrícula: minutos presentes/faltas, % parcial, `emRisco` (RN-PRE-14). |
| **Frequência do aluno por turma** | `GET /me/matriculas/{matriculaId}/presencas` · `GET /matriculas/{id}/presencas` | ADMIN, 🏫, 👤 | Linha do tempo de aulas: data, horário, situação, justificativa + resumo (%). |
| **Diário de classe** | `GET /turmas/{id}/diario` | ADMIN, 🏫 | Matriz **aluno × aula** (`P`/`F`/`J`/vazio), conteúdo ministrado por aula, totais por aluno. Exportável (CSV/PDF — fase posterior). |
| **Pauta de notas** | `GET /turmas/{id}/pauta` | ADMIN, 🏫 | Matriz **aluno × avaliação** + média parcial/final. |
| **Minhas matrículas** | `GET /me/matriculas?periodoLetivoId=` | 👤 | Lista com situação, turma, horários. |
| **Turmas disponíveis p/ matrícula** | `GET /turmas?situacao=ABERTA&periodoLetivoId=&cursoId=` | autenticado | Com `vagasOcupadas`/`vagas` e **flag** `conflitaComMinhaGrade` (opcional). |
| **Aulas do dia** | `GET /me/aulas?data=` | 👤 / 🏫 | Aulas do dia do usuário, com status e se há chamada aberta (para o app mostrar o botão de check-in). |

---

## 9. Banco de dados e migrations

**Hoje:** o schema nasce de `ddl-auto: update` (sem histórico, sem constraints de negócio, sem índices além de PK/unique de `@Column`). Isto impede: constraints `CHECK`, índices parciais, rastreabilidade e deploy seguro.

### 9.1 Adoção do Flyway

1. Gerar **baseline** (`V1__baseline.sql`) com `pg_dump --schema-only` do banco atual.
2. Para bancos de desenvolvimento já existentes: `spring.flyway.baseline-on-migrate=true` + `baseline-version=1` (uma vez).
3. `spring.jpa.hibernate.ddl-auto=validate` em **todos** os profiles.
4. Cada fase abaixo entrega **seu** script de migration.

### 9.2 Scripts previstos

| Versão | Conteúdo |
|---|---|
| `V1__baseline.sql` | Schema atual (usuario, estudante, professor, curso, disciplina, periodo_letivo, matricula-esqueleto) |
| `V2__ajustes_cadastros.sql` | `usuario` (+administrador, senha_temporaria, tentativas_falhas, bloqueado_ate, ultimo_login_em, atualizado_em); `estudante` (+registro_academico UNIQUE, data_ingresso, situacao_academica; `curso_id` NOT NULL); `professor` (+titulacao, data_contratacao); `curso` (+codigo UNIQUE, duracao_semestres); `periodo_letivo` (+situacao, atualizado_em, `CHECK data_fim > data_inicio`). **Backfill** de `registro_academico`/`codigo` para linhas existentes antes do `NOT NULL`. |
| `V3__auth_tokens.sql` | `refresh_token`, `password_reset_token` (+ índices por `usuario_id`, `token_hash` UNIQUE, `expira_em`) |
| `V4__turma.sql` | `turma` + `UNIQUE(disciplina_id, periodo_letivo_id, codigo)` + `CHECK(vagas > 0)` + índices |
| `V5__horario_dia_nao_letivo.sql` | `horario_aula` (+ `CHECK hora_fim > hora_inicio`, `UNIQUE(turma_id, dia_semana, hora_inicio)`); `dia_nao_letivo` (+ `UNIQUE(data, periodo_letivo_id)` **e** índice parcial `UNIQUE(data) WHERE periodo_letivo_id IS NULL`) |
| `V6__aula.sql` | `aula` + `CHECK duracao_minutos > 0` + `UNIQUE INDEX (horario_aula_id, data) WHERE horario_aula_id IS NOT NULL` + índices `(turma_id, data)`, `(data)`, `(turma_id, status)` |
| `V7__matricula.sql` | `ALTER matricula`: + `turma_id` NOT NULL, `situacao`, `media_final`, `frequencia_final`, `cancelada_em`, `criado_em`, `atualizado_em`; **índice único parcial** `(estudante_id, turma_id) WHERE situacao <> 'CANCELADA'`; índices `(turma_id, situacao)`, `(estudante_id, situacao)`. *Se houver linhas legadas sem turma: limpar ou migrar manualmente antes do `NOT NULL`.* |
| `V8__presenca.sql` | `presenca` + `UNIQUE(aula_id, matricula_id)` + índices |
| `V9__avaliacao_nota.sql` | `avaliacao` (+ `UNIQUE(turma_id, nome)`, `CHECK peso > 0 AND peso <= 100`); `nota` (+ `UNIQUE(matricula_id, avaliacao_id)`, `CHECK valor >= 0`) |
| `V10__matriz_prerequisito.sql` | `matriz_curricular` (+ `UNIQUE(curso_id, disciplina_id)`); `pre_requisito` (+ `UNIQUE`, `CHECK disciplina_id <> pre_requisito_id`) |
| `V11__auditoria.sql` | `log_auditoria` (+ índice `(entidade, entidade_id, ocorrido_em DESC)`); revogar `UPDATE/DELETE` para o usuário da aplicação (opcional) |

### 9.3 Garantias que **só** o banco consegue dar (reforçar com constraint/trigger)

| Invariante | Mecanismo |
|---|---|
| Sem matrícula duplicada ativa | Índice único parcial (V7) |
| Sem presença duplicada | `UNIQUE(aula_id, matricula_id)` |
| Geração de aulas idempotente | Índice único parcial (V6) |
| `presenca.matricula.turma = presenca.aula.turma` e `nota.matricula.turma = nota.avaliacao.turma` | Validação no use case **+** trigger `BEFORE INSERT/UPDATE` (defesa em profundidade) |
| Estouro de vagas sob concorrência | Lock pessimista na `turma` (RN-MAT-03) |
| Nota/presença não alteradas após encerramento | Regra no use case; opcional trigger que bloqueia escrita se `turma.situacao = 'ENCERRADA'` |

### 9.4 Performance

- Índices listados nas tabelas do §5; revisar planos (`EXPLAIN`) das consultas de §8 (principalmente `somaMinutos`, `findHorariosAtivosDoEstudante` e o diário de classe).
- Listagens com `@EntityGraph`/`join fetch` (C-13); **proibido** `FetchType.EAGER`.
- Operações em lote (`LaunchPresencasUseCase`, `LaunchNotasUseCase`, `GenerateAulasUseCase`): `saveAll` com `hibernate.jdbc.batch_size: 50` e `order_inserts: true`.
- Considerar partição/arquivamento de `presenca` e `log_auditoria` por período no futuro (volume alto).

---

## 10. Testes

**Hoje:** só `BackendApplicationTests.contextLoads()`, que **exige um PostgreSQL local rodando** — o build falha em CI/ambiente sem banco.

### 10.1 Infraestrutura de testes

| Item | Ação |
|---|---|
| Banco de teste | **Testcontainers (PostgreSQL)** com Flyway aplicado (mesmo schema de produção). Evitar H2: o projeto depende de recursos do Postgres (índices parciais, `jsonb`). |
| Profile `test` | `application-test.yaml`; `Clock` fixo (`Clock.fixed`) via `@TestConfiguration`. |
| Base | `IntegrationTestBase` (`@SpringBootTest` + container compartilhado + limpeza por `@Transactional`/truncate). |
| Fixtures | `TestDataFactory`/builders: `umUsuario()`, `umEstudante()`, `umaTurmaComHorarios()`, etc. |
| Segurança | `spring-security-test` (já no `pom.xml`): `@WithMockUser`/JWT de teste por papel. |

### 10.2 O que testar

| Tipo | Escopo mínimo |
|---|---|
| **Unitário (puro)** | `CalculoAcademicoService` (médias, frequência, resultado, arredondamento, avaliação sem nota, justificada); `ConflitoHorarioService`/`TimeRange` (intervalos consecutivos **não** conflitam, sobreposição parcial, contenção); `GeradorAulasService` (datas por dia da semana, dias não letivos, idempotência, regeneração); detecção de ciclo de pré-requisito; `@SenhaForte`. |
| **Unitário de use case** (Mockito) | Cada `validate(...)`: **uma falha por regra** de §6 (RN-*). Casos felizes de Add/Update/Disable/Enable. |
| **Integração (repository)** | Queries de §7: conflito de professor/sala/aluno, `somaMinutos`, `somaPesos`, `existsBy...`, índices parciais (matrícula cancelada permite rematrícula). |
| **Integração (API / MockMvc)** | Status codes e corpo do `ApiError` por exceção; paginação/ordenção inválida; validação de DTOs; matriz de autorização (§4.4) — **cada linha** gera ao menos um teste 200/403/401. |
| **Concorrência** | Duas matrículas simultâneas na última vaga (apenas uma passa); duas edições simultâneas da mesma nota (409 por `@Version`); dois check-ins simultâneos do mesmo aluno (um registro). |
| **Fluxo ponta a ponta** | Criar período → disciplina → professor → turma + horários (`SEG 18:00–18:40`, `SEG 18:40–19:20`, `QUA 20:15–21:00`) → gerar aulas → matricular → abrir chamada → check-in → encerrar chamada → lançar notas → encerrar turma → conferir boletim. |
| **Segurança** | Acesso sem token, token expirado/adulterado, reuso de refresh token, bloqueio por tentativas, estudante × dado alheio, professor × turma alheia. |
| **Regressão dos bugs** | Um teste por item **C-01…C-09** (ex.: atualizar usuário mantendo o e-mail **não** deve falhar). |

**Meta de cobertura sugerida:** ≥ 80 % de linhas em `usecases` e `domain/service`; 100 % das regras `RN-*` com ao menos um teste.

---

## 11. Documentação, DevOps e observabilidade

| Item | Entrega |
|---|---|
| **README.md** (hoje só o título) | Visão do sistema, arquitetura em camadas, pré-requisitos (Java 21, Docker), como rodar (`docker compose up`, `./mvnw spring-boot:run`), variáveis de ambiente, como rodar testes, convenções (§1.1), link do Swagger. |
| **OpenAPI** | `@Tag` por controller (já existe) + `@Operation`/`@ApiResponse` nos endpoints novos; exemplos de request; esquema Bearer; agrupar por módulo. |
| **docker-compose.yml** | `postgres:16` com volume e healthcheck + (opcional) serviço `backend`. |
| **Dockerfile** | Multi-stage (build com Maven wrapper → runtime JRE 21), usuário não-root. |
| **Profiles/variáveis** | `.env.example` com `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ORIGINS`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`. |
| **CI** (GitHub Actions) | `mvn verify` com Testcontainers; cache Maven; análise de dependências; build da imagem. |
| **Logs** | Logback JSON em `prod`; `traceId`/`correlationId` por requisição (filtro + MDC); sem dados sensíveis (§4.5). |
| **Actuator** | `/actuator/health` (público), `info`; `metrics`/`prometheus` restritos. Métricas de negócio: check-ins/min, falhas de login, chamadas abertas. |
| **Jobs** | `CloseExpiredChamadasJob` (`@Scheduled`) com lock distribuído se houver > 1 instância (ex.: ShedLock) — ou garantir execução única. |
| **Padronização de código** | `.editorconfig` (o projeto mistura **tabs** e **4 espaços**), formatador (Spotless) e checkstyle básico. |
| **ADR / decisões** | Pasta `docs/adr/` registrando as decisões de §13 (formato curto). |
| **Contrato com o front** | Documentar mudanças de contrato: `userId → usuarioId` (C-07), `/me`, `PATCH → PUT` (C-17), novos campos. |

---

## 12. Roteiro de implementação por fases

> Ordem pensada pelas **dependências**: nada de Turma sem as correções; nada de Presença/Nota sem Matrícula; nada exposto sem segurança. Tamanho: **P** ≤ 1 dia · **M** 2–4 dias · **G** > 4 dias (estimativas relativas, por 1 dev familiarizado).

| Fase | Entrega | Depende de | Tam. | Critério de pronto |
|---|---|---|---|---|
| **F0 — Fundação** | INF-01 (handler global) · INF-02 (profiles/segredos/`Clock`) · Flyway + `V1` · Testcontainers + `IntegrationTestBase` · README · `.editorconfig` | — | M | `mvn verify` verde **sem banco local**; erros retornam `ApiError` |
| **F1 — Correções** | C-01…C-20 · ajustes §2.3 (`V2`) · `EnableXUseCase` + `/reativar` · filtros nas listagens | F0 | M | Testes de regressão dos bugs passando; contrato antigo versionado/avisado |
| **F2 — Segurança** | Perfis (§4.1) · JWT + refresh (`V3`) · `SecurityConfig` nova · `/auth/*` e `/me` · bootstrap admin · `@PreAuthorize` nos controllers existentes · `AccessPolicy` base | F1 | G | Checklist §4.8 100 % marcado; nenhuma rota aberta além das públicas |
| **F3 — Oferta** | `Turma` (`V4`) · `HorarioAula` + `DiaNaoLetivo` (`V5`) · conflitos de professor/sala · ciclo de vida do Período (iniciar/encerrar) | F2 | G | Criar turma com horários sem conflito; conflitos retornam 422 |
| **F4 — Agenda** | `Aula` (`V6`) · `GeradorAulasService` · `POST /turmas/{id}/gerar-aulas` · regeneração (RN-AUL-06) · aulas extra/reposição · cancelamento | F3 | G | Exemplo do Cálculo I gera 3 slots/semana; reexecução não duplica; dias não letivos pulados |
| **F5 — Matrícula** | `Matricula` redesenhada (`V7`) · lock de vagas · RN-MAT-01…14 · trancar/cancelar · `/me/matriculas` · grade semanal do aluno | F4 | G | Teste de concorrência da última vaga; conflito de horário bloqueia |
| **F6 — Presença** | `Presenca` (`V8`) · abrir/encerrar chamada · check-in · lançamento manual em lote · justificativa · job de expiração · frequência parcial | F5 | G | Fluxo de check-in ponta a ponta; falta automática no encerramento; rate limit ativo |
| **F7 — Avaliação e Notas** | `Avaliacao` + `Nota` (`V9`) · lançamento em lote · médias parciais · pauta | F5 | M | Soma de pesos validada; nota > máxima rejeitada; auditoria gravada |
| **F8 — Fechamento e relatórios** | Encerrar/reabrir turma (§6.8) · resultado final · boletim · histórico · diário de classe · frequência da turma · `LogAuditoria` (`V11`) | F6, F7 | G | Turma encerrada vira somente leitura; resultado coerente com §5.14 |
| **F9 — Complementos** | `MatrizCurricular` + `PreRequisito` (`V10`) · RN-MAT-08/09 · exportação CSV/PDF · e-mail de redefinição de senha · CR no histórico | F5/F8 | M | Matrícula valida pré-requisito e matriz |
| **Contínuo** | OpenAPI dos novos endpoints · testes por fase · CI · ADRs | — | — | Cobertura ≥ meta (§10.2) |

**Dependências resumidas**

```
F0 ─▶ F1 ─▶ F2 ─▶ F3 ─▶ F4 ─▶ F5 ─┬▶ F6 ─┐
                                    └▶ F7 ─┴▶ F8 ─▶ F9
```

**Definition of Done (por funcionalidade):** (1) entidade + migration; (2) repository com os métodos do §7; (3) DTOs com validação; (4) use case com `validate(...)` cobrindo as `RN-*`; (5) controller com `@PreAuthorize` e policy de posse; (6) testes unitário + integração + autorização; (7) OpenAPI atualizado; (8) auditoria onde o §6 pede.

---

## 13. Decisões em aberto

Cada item tem um **padrão sugerido** adotado neste documento; confirmar com a instituição antes da fase indicada.

| # | Decisão | Padrão adotado | Fase |
|---|---|---|---|
| D-01 | Frequência mínima e **denominador** (carga horária da disciplina × aulas dadas) | 75 %, sobre carga horária da disciplina | F6/F8 |
| D-02 | Média mínima de aprovação | 6,0 | F8 |
| D-03 | **Exame final / recuperação** existe? | Não (fora do escopo) | F8 |
| D-04 | Falta **justificada** conta como presença? | Não (`false`) | F6 |
| D-05 | Autoatendimento de matrícula pelo estudante | Não; só `ADMIN` matricula | F5 |
| D-06 | Autocadastro público de usuário | Não; só `ADMIN` cria | F2 |
| D-07 | Desativar `Usuario` com perfil ativo: bloquear ou cascatear | Bloquear | F1 |
| D-08 | Sobreposição de períodos letivos | Permitida | F3 |
| D-09 | Check-in: só no dia da aula? janela e duração máxima do código | Só no dia; 10 min; ≤ duração da aula | F6 |
| D-10 | Lançamento **retroativo** de presença (tolerância em dias) | Professor/Admin até encerrar a turma | F6 |
| D-11 | Trancamento: prazo e se libera vaga | Libera vaga; prazo = mesmo da matrícula tardia | F5 |
| D-12 | Matrícula **extracurricular** (fora da matriz) | Permitida com flag | F9 |
| D-13 | Formato do **RA** (registro acadêmico) | `{ano}{sequencial 6 dígitos}` | F1 |
| D-14 | Co-docência (mais de um professor por turma) | Fora do escopo (1 professor) | futuro |
| D-15 | Dupla titulação (aluno em 2 cursos) | Fora do escopo (1 curso) | futuro |
| D-16 | Arredondamento institucional da média (ex.: 5,95 → 6,0) | `HALF_UP`, 2 casas, sem arredondar p/ inteiro | F8 |
| D-17 | `PATCH` × `PUT` nas atualizações (C-17) | `PUT` p/ substituição; `PATCH` p/ ações | F1 |
| D-18 | Turma só inicia com horário **e** matrícula? | Sim | F3 |
| D-19 | Presença parcial por bloco (chegou atrasado = parte dos minutos) | Fora do escopo (bloco inteiro) | futuro |
| D-20 | Cálculo do CR (coeficiente de rendimento) | Média ponderada pela carga horária | F9 |

---

## 14. Anexos

### 14.1 Estrutura de pastas alvo

```
src/main/java/com/automacao/backend
├── BackendApplication.java
├── config/
│   ├── EncoderConfig.java            (BCrypt strength 12)
│   ├── SecurityConfig.java           (reescrita)
│   ├── OpenApiConfig.java            NOVO
│   ├── ClockConfig.java              NOVO
│   ├── SchedulingConfig.java         NOVO
│   └── AcademicoProperties.java      NOVO
├── domain/
│   ├── enums/                        NOVO (§5.2)
│   ├── service/                      NOVO (CalculoAcademico, ConflitoHorario, GeradorAulas)
│   ├── support/TimeRange.java        NOVO
│   ├── BaseEntity.java               NOVO
│   ├── Usuario, Estudante, Professor, Curso, Disciplina, PeriodoLetivo   (ajustados)
│   ├── Turma, HorarioAula, DiaNaoLetivo, Aula                            NOVOS
│   ├── Matricula                                                         REDESENHADA
│   ├── Presenca, Avaliacao, Nota                                         NOVOS
│   ├── MatrizCurricular, PreRequisito                                    NOVOS (F9)
│   ├── RefreshToken, PasswordResetToken, LogAuditoria                    NOVOS
│   └── repository/                   1 por entidade (§7)
└── application/
    ├── controller/                   + Auth, Me, Turma, HorarioAula, DiaNaoLetivo, Aula,
    │                                   Matricula, Presenca, Avaliacao, Nota, Relatorio, Auditoria
    ├── dto/<modulo>/
    ├── usecases/<modulo>/            (auth, turma, horarioaula, dianaoletivo, aula, matricula,
    │                                   presenca, avaliacao, nota, relatorio, auditoria, matriz)
    └── infrastructure/
        ├── exception/                + BusinessRuleException, ForbiddenOperationException
        ├── handler/                  GlobalExceptionHandler, ApiError            NOVO
        ├── security/                 AuthenticatedUser, UsuarioDetailsService, JwtService,
        │   └── policy/               CurrentUser, entry points, *AccessPolicy    NOVO
        └── audit/                    AuditoriaService                            NOVO
src/main/resources/
├── application.yaml  (+ -dev, -prod, -test)
└── db/migration/     V1 … V11
```

### 14.2 Totais do que falta (visão rápida)

| Categoria | Quantidade aproximada |
|---|---|
| Entidades novas | 12 (`Turma`, `HorarioAula`, `DiaNaoLetivo`, `Aula`, `Presenca`, `Avaliacao`, `Nota`, `MatrizCurricular`, `PreRequisito`, `RefreshToken`, `PasswordResetToken`, `LogAuditoria`) + `Matricula` redesenhada |
| Enums novos | 12 |
| Repositories novos | 12 (+ métodos novos em 6 existentes) |
| Controllers novos | 13 (`Auth`, `Me`, `Turma`, `HorarioAula`, `DiaNaoLetivo`, `Aula`, `Matricula`, `Presenca`, `Avaliacao`, `Nota`, `Relatorio`, `Auditoria`, `MatrizCurricular`) |
| Use cases novos | ~70 |
| Endpoints novos | ~80 |
| Migrations | 11 |
| Correções no código atual | 20 (C-01…C-20) |
| Regras de negócio catalogadas | 85 (`RN-*`) |

### 14.3 Glossário (evitar ambiguidade)

| Termo | Significado neste projeto |
|---|---|
| **Matrícula** (`Matricula`) | Inscrição de um estudante **em uma turma** |
| **Registro Acadêmico / RA** (`Estudante.registroAcademico`) | Número de identificação do aluno na instituição (**não** é a `Matricula`) |
| **Turma** | Oferta de uma disciplina em um período, com um professor |
| **Horário de Aula** | Slot semanal recorrente (ex.: seg 18:00–18:40) |
| **Aula** | Instância datada de um horário (ex.: seg 23/03, 18:00–18:40) |
| **Chamada** | Janela em que o professor abre o registro de presença de uma aula |
| **Check-in** | Marcação de presença feita pelo próprio aluno com o código da chamada |
| **Presença** | Registro (presente/ausente/justificada) de uma matrícula em uma aula |
| **Fechamento / encerramento da turma** | Cálculo de médias/frequências, definição do resultado e travamento |

