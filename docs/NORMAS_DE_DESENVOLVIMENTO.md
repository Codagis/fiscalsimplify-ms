# Normas de Desenvolvimento — Via Media API

Este documento reúne as regras obrigatórias de código, arquitetura, banco de dados, segurança e fluxo de
trabalho do projeto. Todo pull request é revisado contra estas normas. Em caso de dúvida, siga o padrão já
existente no código e, se ainda assim houver ambiguidade, pergunte antes de inventar um padrão novo.

**Sumário**

1. [Stack](#1-stack)
2. [Estrutura de pacotes](#2-estrutura-de-pacotes)
3. [Documentação e comentários](#3-documentação-e-comentários)
4. [Estilo de código (Object Calisthenics)](#4-estilo-de-código-object-calisthenics)
5. [Entidades](#5-entidades)
6. [Value objects (`vo`)](#6-value-objects-vo)
7. [Enums](#7-enums)
8. [DTOs](#8-dtos)
9. [Repositories](#9-repositories)
10. [Services](#10-services)
11. [Controllers e API REST](#11-controllers-e-api-rest)
12. [Banco de dados e migrations](#12-banco-de-dados-e-migrations)
13. [Auditoria](#13-auditoria)
14. [Segurança e autenticação](#14-segurança-e-autenticação)
15. [Configuração e segredos](#15-configuração-e-segredos)
16. [Testes](#16-testes)
17. [Git: branches, commits e pull requests](#17-git-branches-commits-e-pull-requests)
18. [Checklist antes de abrir o PR](#18-checklist-antes-de-abrir-o-pr)

---

## 1. Stack

| Item | Versão / ferramenta |
|---|---|
| Linguagem | Java 25 |
| Framework | Spring Boot 4.2, Spring Security 7.2 |
| Persistência | Hibernate 7 (JPA) para escrita, `NamedParameterJdbcTemplate` para leitura |
| Banco | PostgreSQL 17, esquema versionado com Flyway |
| Autenticação | Keycloak 26 (OIDC), API como resource server JWT |
| JSON | Jackson 3 (`tools.jackson.*`; anotações continuam em `com.fasterxml.jackson.annotation`) |
| Utilitários | Lombok |
| Testes | JUnit 5, MockMvc, PostgreSQL embutido (zonky), Mockito |

Build e testes: `./mvnw test`. O código não pode ter erros de compilação nem testes quebrados.

---

## 2. Estrutura de pacotes

Monólito modular. Cada módulo fica direto em `com.br.backend.viamedia.<modulo>`, **sem** camada
intermediária como `.domain`, `.core` ou `.app`. Todos os pacotes do módulo ficam dentro dele:

```
com.br.backend.viamedia.<modulo>
├── config        configurações e propriedades do módulo
├── controller    endpoints REST
├── dto           DTOs de consulta e records de request/response
├── entity        entidades JPA (agregados)
├── enums         enumerações do domínio
├── repository    XRepository, XCustomRepository e XRepositoryImpl
├── service       casos de uso
└── vo            value objects (sempre "vo", nunca "valueobjects")
```

Regras:

- Crie só os pacotes de que o módulo precisa; não crie pacotes vazios.
- Código compartilhado entre módulos fica em `commons` (`entity`, `vo`, `enums`, `dto`, `exception`,
  `validation`, `web`).
- Segurança fica no módulo `security`; auditoria no módulo `audit`.
- Um módulo não acessa o `repository` de outro módulo para escrever: use o `service` dele.

---

## 3. Documentação e comentários

**Toda classe, interface, enum e record** (código principal e testes) tem **exatamente um** Javadoc, no
topo do tipo, com descrição e as três tags abaixo, nesta ordem:

```java
/**
 * Descrição objetiva do que o tipo representa e das regras importantes que ele garante.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
```

- `@since` usa o formato `dd/MM/yyyy` com a data de criação do arquivo.
- **Nenhum outro comentário é permitido** no código Java: nada de `//`, `/* */` ou Javadoc em métodos e
  campos. Se o código precisa de comentário para ser entendido, renomeie variáveis e métodos ou extraia
  métodos com nomes que expliquem a intenção.
- Comentários em arquivos YAML, SQL e de configuração são permitidos quando explicam uma decisão.

---

## 4. Estilo de código (Object Calisthenics)

| Regra | Como aplicar |
|---|---|
| **Sem `else`** | Use guard clauses com `return`/`throw` antecipado, `Optional`, polimorfismo ou mapas. |
| **Sem operador ternário** (`a ? b : c`) | Use `Optional.ofNullable(...).map(...).orElse(...)`, guard clause ou método extraído. |
| **Sem setters no domínio** | Estado de entidades muda por métodos de domínio com nome de negócio (`approve`, `suspend`, `enableMfa`), que validam a transição. A única exceção são os DTOs de consulta (seção 8). |
| **Guard clauses** | Valide pré-condições no início do método com `DomainGuard.require(...)` / `notNull` / `notBlank`. |
| **Nomes expressivos** | Nada de abreviações obscuras. Variáveis dizem exatamente o que representam. |
| **Métodos pequenos** | Um nível de abstração por método; extraia métodos privados com nomes claros. |
| **Imutabilidade** | Value objects, requests e responses são `record`. Coleções expostas são cópias imutáveis (`List.copyOf`, `Set.copyOf`). |

Outras regras:

- Injeção de dependência **só por construtor** com `@RequiredArgsConstructor` e campos `private final`.
  Proibido `@Autowired` em campo no código principal.
- **Idioma:** código (classes, métodos, variáveis, tabelas, colunas) em inglês. Mensagens de domínio e de
  erro exibidas ao usuário em **português europeu** (ex.: "Não pode alterar o estado da sua própria conta.").
- Erros de regra de negócio lançam `DomainRuleViolationException` (via `DomainGuard`); recurso inexistente
  lança `ResourceNotFoundException`; conflito de estado lança `ResourceConflictException`.
- Tabulação para indentação (padrão do projeto).

```java
public void suspend(String reason) {
	changeStatus(UserStatus.SUSPENDED, reason);
}

private void changeStatus(UserStatus target, String reason) {
	this.status = status.transitionTo(target);
	this.statusReason = DomainGuard.maxLength(reason, 500, "O motivo");
}
```

---

## 5. Entidades

- Estendem `BaseEntity` (id UUID v7 gerado pela aplicação, implementa `Persistable`), `CreatedEntity` ou
  `AuditableEntity` (datas de criação/alteração e versão para lock otimista).
- `@NoArgsConstructor(access = AccessLevel.PROTECTED)` para o JPA; criação por construtor público ou
  método de fábrica estático com nome de negócio (`Organization.registerPlatform(...)`).
- **Tudo declarado explicitamente**, com os mesmos nomes das migrations:
  - `@Table(name = ...)` com todos os `@Index` (`ix_`, `ux_`) que existem no SQL;
  - `@Column(name = ..., nullable = ..., length = ...)` em todos os campos;
  - `@Enumerated(EnumType.STRING)` em enums (nunca ordinal).
- Tipos: dinheiro em `Money`/`BigDecimal` (`numeric`), datas e horas em `Instant` (`timestamptz`, UTC),
  JSON em `jsonb` com `@JdbcTypeCode(SqlTypes.JSON)`.
- Arquivos (logos, documentos, fotos) são sempre um `FileReference` (`<nome>_file_id` + `<nome>_url`)
  apontando para `stored_file`, nunca bytes no banco.
- Invariantes são verificadas nos métodos de domínio e em `@PrePersist`/`@PreUpdate`.
- Getters via Lombok `@Getter` quando necessários; coleções internas expostas só como cópia imutável.

---

## 6. Value objects (`vo`)

- São `record` (`@Embeddable` quando persistidos) e **validam-se no construtor compacto** com `DomainGuard`.
- Expõem um método de fábrica `of(...)`.
- Exemplos existentes: `EmailAddress`, `TaxNumber` (NIF com dígito de controle), `Iban`, `Money`,
  `LicensePlate`, `PhoneNumber`, `DateRange`, `GeoCoordinate`, `FileReference`.
- Antes de criar um VO novo, verifique se já existe um em `commons/vo`.

---

## 7. Enums

Enums são profissionais e carregam as próprias regras, não são simples listas de constantes:

- **Todos** implementam `DomainEnum`: cada constante tem `label` e `description` em português. O
  `name()` da constante é o código gravado no banco.
- Enums de **estado com ciclo de vida** implementam `LifecycleEnum<E>` e declaram as transições permitidas
  (`nextStates()`). Entidades mudam de estado **somente** com `status.transitionTo(destino)`, que recusa
  transições inválidas.
- Regras de negócio de cada valor ficam no próprio enum como atributos/métodos
  (`UserStatus.isSignInAllowed()`, `UserRole.isPlatformStaff()`).
- Lombok `@Getter` + `@RequiredArgsConstructor`; uma constante por linha, separadas por linha em branco.
- Conversão de código externo: `DomainEnum.fromCode(Tipo.class, codigo)`.
- Toda constante nova precisa ser incluída no `CHECK` da coluna correspondente via migration.

```java
@Getter
@RequiredArgsConstructor
public enum UserStatus implements LifecycleEnum<UserStatus> {

	ACTIVE("Ativa", "Acesso normal.", true, true),

	SUSPENDED("Suspensa", "Sem acesso até ser reativada.", false, false),

	BLOCKED("Bloqueada", "Entra apenas para consultar e recorrer.", true, false);

	private final String label;

	private final String description;

	private final boolean signInAllowed;

	private final boolean operationAllowed;

}
```

---

## 8. DTOs

Todo módulo tem o pacote `dto` com seus DTOs. Dois tipos:

| Tipo | Forma | Sufixo | Exemplo |
|---|---|---|---|
| **DTO de consulta** (preenchido pelo `BeanPropertyRowMapper`) | classe com Lombok `@Data` | `Dto` | `UserSummaryDto` |
| **Request** (corpo de entrada da API) | `record` com Bean Validation (`@NotBlank`, `@Email`, `@Size`...) | `Request` | `CreateUserRequest` |
| **Response / filtros** | `record` | `Dto` / `Filter` | `MfaStatusDto`, `UserSearchFilter` |

- Os nomes das propriedades do DTO de consulta são **exatamente** os aliases das colunas na consulta.
- DTOs não contêm regra de negócio.
- Controllers nunca devolvem entidades: sempre DTOs.

```java
@Data
public class OrganizationSummaryDto {

	private UUID id;

	private OrganizationType type;

	private String name;

	private String taxNumber;

	private String email;

	private AccountApproval approval;

	private Instant createdAt;

}
```

---

## 9. Repositories

Cada agregado tem **três arquivos** no pacote `repository` do módulo:

| Arquivo | Papel |
|---|---|
| `XRepository` | `interface XRepository extends JpaRepository<X, UUID>, XCustomRepository`. Usado **para escrita** (`save`, `findById`, `existsById`) e métodos `default` simples (`getRequired`). |
| `XCustomRepository` | Interface com os métodos de **consulta** que devolvem DTOs. |
| `XRepositoryImpl` | `@Repository @RequiredArgsConstructor`, implementa `XCustomRepository` com SQL nativo. O Spring Data liga a implementação automaticamente pelo sufixo `Impl`. |

### Regras do `XRepositoryImpl`

1. Único campo: `private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;`
2. Cada método segue **sempre esta ordem**:
   1. **Valores fixos como variáveis locais**, com nome que diz exatamente o que representam. Nenhum
      literal de negócio (tipo, status, flag, limite, separador, caractere de escape) fica escrito no SQL.
   2. **`MapSqlParameterSource params`** com essas variáveis e os argumentos do método.
   3. **`String sql`** em text block (`""" ... """`).
   4. **Execução** com `namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(XDto.class))`.
3. SQL:
   - palavras-chave em **MAIÚSCULAS** (`SELECT`, `FROM`, `INNER JOIN`, `WHERE`, `ORDER BY`);
   - tabelas com alias curto de três letras (`usr`, `org`, `rol`);
   - cada coluna seguida do **alias com o nome da propriedade do DTO, sem `AS`**
     (`usr.organization_id organizationId`);
   - parâmetros sempre nomeados (`:clienteId`), nunca concatenação de valores no SQL;
   - a tabela `user` é palavra reservada no PostgreSQL: escreva sempre `"user"`.
4. Filtros opcionais: `(CAST(:parametro AS tipo) IS NULL OR coluna = :parametro)`; valores nulos
   adicionados com o tipo SQL (`params.addValue("status", valor, Types.VARCHAR)`).
5. Paginação: `LIMIT :quantidadeMaxima OFFSET :linhasIgnoradas` e uma consulta `COUNT(*)` com os mesmos
   filtros; retorno `Page<XDto>` via `PageImpl`.
6. Listas de enums (ex.: níveis de acesso) vêm agregadas com `STRING_AGG(..., :separador)` e o
   `BeanPropertyRowMapper` converte para `List<Enum>`. Nada de N+1.
7. Busca textual com `ILIKE ... ESCAPE :caractereEscapeLike`, escapando `%`, `_` e o próprio caractere.
8. Resultado único: `.stream().findFirst()` devolvendo `Optional`.

### Exemplo

```java
@Repository
@RequiredArgsConstructor
public class OrganizationRepositoryImpl implements OrganizationCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<UUID> findPlatformId() {

		String tipoOrganizacaoPlataforma = OrganizationType.PLATFORM.name();
		Integer apenasPlataformaMaisAntiga = 1;

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("tipoOrganizacaoPlataforma", tipoOrganizacaoPlataforma)
				.addValue("apenasPlataformaMaisAntiga", apenasPlataformaMaisAntiga);

		String sql = """
				SELECT org.id
				FROM organization org
				WHERE org.type = :tipoOrganizacaoPlataforma
				ORDER BY org.created_at
				LIMIT :apenasPlataformaMaisAntiga
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class).stream().findFirst();
	}

}
```

**Proibido:** Criteria API, montagem dinâmica de SQL com `StringBuilder`/condições concatenadas,
`@Query` com projeções por interface, e devolver entidades para a camada web.

---

## 10. Services

- Um service por caso de uso ou grupo coeso (`UserProvisioningService`, `UserQueryService`, `MfaService`).
- Services só de leitura: `@Transactional(readOnly = true)` na classe.
- **Chamadas externas (Keycloak, e-mail, storage) nunca acontecem dentro de transação de banco.** Use
  `TransactionTemplate` só no trecho que escreve no banco.
- **Ordem segura das operações:** se uma etapa falhar, o sistema deve ficar no estado mais seguro.
  Exemplos: ao suspender, grava no banco primeiro e depois desativa no Keycloak; ao criar usuário, se o
  banco falhar depois de criar no Keycloak, a identidade é apagada (compensação).
- Falhas não críticas (ex.: e-mail de ativação) são registradas em log e não desfazem a operação.
- Log com SLF4J; nunca logar senhas, tokens, segredos ou dados pessoais completos.

---

## 11. Controllers e API REST

- Prefixo `/api/v1/...`; rotas administrativas em `/api/v1/admin/...`; dados da própria pessoa em
  `/api/v1/me/...`.
- Usuário logado sempre via `@AuthenticationPrincipal AuthenticatedUser principal`. **Identificadores de
  organização ou usuário do próprio solicitante vêm da sessão, nunca do request.**
- Autorização por papel com `@PreAuthorize("hasRole('PLATFORM_ADMIN')")` além das regras globais.
- Entrada validada com `@Valid` + Bean Validation; parâmetros de paginação com `@Min`/`@Max` (máximo 100).
- Status HTTP corretos: `201 Created` com `Location` ao criar, `204 No Content` em ações sem corpo.
- Erros no formato **RFC 9457** (`application/problem+json`) com propriedade `code` estável, gerados por
  `ApiExceptionHandler`/`SecurityExceptionHandler` (`Problems.of(...)`). Nunca devolver stack trace.

---

## 12. Banco de dados e migrations

- O esquema muda **somente por migration Flyway** em `src/main/resources/db/migration`
  (`V<n>__<descricao>.sql`). O Hibernate só valida (`ddl-auto: validate`). Migration já aplicada
  **nunca** é editada: crie uma nova.
- Nomes de tabelas e colunas em inglês, `snake_case`, no singular. A tabela de pessoas chama-se `user`.
- Chaves primárias UUID v7 geradas pela aplicação; pontos GPS e logs de auditoria usam `bigint` sequencial.
- Enums em `varchar` com `CHECK` listando os valores; dinheiro em `numeric`; datas em `timestamptz`.
- Prefixos de nome: `ix_` índice, `ux_` índice único, `uq_` unique constraint, `ck_` check,
  `fk_` chave estrangeira, `ex_` exclusion constraint.
- Todo índice criado no SQL é declarado também no `@Table` da entidade com o mesmo nome (exceto
  predicados parciais/expressões, que só existem no SQL).
- Índices pensados para as consultas reais (colunas de filtro + ordenação, índices parciais quando fizer
  sentido).

---

## 13. Auditoria

- **Todas as tabelas são auditadas automaticamente** por gatilhos que gravam em `audit_change_log` cada
  `INSERT`, `UPDATE`, `DELETE` e `TRUNCATE`, com quem agiu, o id da requisição e os dados antes/depois.
- Tabelas novas são ligadas à auditoria sozinhas pelo callback `afterMigrate__attach_change_audit.sql`;
  não é preciso fazer nada na migration.
- `audit_change_log` é imutável. Nunca desative gatilhos de auditoria.
- Toda escrita deve passar por transação gerida pelo Spring (o `AuditingTransactionManager` informa ao
  banco o usuário e a requisição).

---

## 14. Segurança e autenticação

- **Keycloak** cuida do login, senhas, TOTP, sessões e bloqueio por força bruta. A API nunca recebe nem
  armazena senhas.
- A API aceita apenas **tokens de acesso RS256** do realm `via-media`, validando assinatura, `iss`, `aud`
  (`via-media-api`), `typ` (`Bearer`), `azp` (clientes autorizados), `exp`, `sub`.
- **O banco é a fonte de verdade** de papéis e status: a cada requisição a pessoa é carregada por
  `external_subject`. Nunca confie em papéis vindos do token.
- **MFA:** obrigatório para equipe da plataforma (`PLATFORM_*`) e para quem ativou; sem `amr` contendo
  `otp`, só acessa `/api/v1/me/**`. Desativar MFA exige step-up (login com OTP nos últimos 5 minutos).
- Conta `SUSPENDED` → 401; conta `BLOCKED` → só leitura e autoatendimento.
- A API é stateless: sem sessão, sem CSRF, sem form login; CORS restrito às origens configuradas;
  cabeçalhos de segurança obrigatórios (CSP, HSTS, `X-Frame-Options`, `Referrer-Policy`...).
- Qualquer endpoint novo precisa de teste cobrindo acesso negado (sem token, papel errado, sem MFA).
- Dados sigilosos: nunca em logs, URLs ou mensagens de erro.

---

## 15. Configuração e segredos

- **Nenhum segredo no Git.** Segredos ficam no `.env` e em `application-dev.yml`, ambos no `.gitignore`.
  Mantenha os modelos `.env.example` e `application-dev.yml.example` atualizados com `altere-me`.
- `application.yml` não tem segredos: valores vêm de variáveis de ambiente com padrão seguro para dev.
- Propriedades próprias em `via-media.*`, mapeadas por `@ConfigurationProperties` em `record` com
  `@Validated` (a aplicação não sobe com configuração inválida).

---

## 16. Testes

- `./mvnw test` precisa passar antes de abrir o PR.
- Testes de integração estendem `PostgresTestSupport` (PostgreSQL 17 embutido, migrations reais).
- Testes de segurança estendem `SecurityTestSupport` (tokens assinados de verdade, mesmo decodificador de
  produção); integrações externas (Keycloak) são simuladas com `@MockitoBean`.
- Toda funcionalidade nova tem teste do caminho feliz **e** dos casos de erro/acesso negado.
- Consultas novas no `XRepositoryImpl` têm teste exercitando filtros, paginação e o mapeamento do DTO.
- Nomes de teste descrevem o comportamento: `suspensionCutsAccessImmediately()`.
- As mesmas regras de Javadoc e estilo valem para o código de teste.

---

## 17. Git: branches, commits e pull requests

### 17.1 Nome de branch

```
<TIPO>_<RESUMO_DA_IMPLEMENTACAO_EM_4_PALAVRAS>
```

- `TIPO` é um dos tipos do **Conventional Commits** (tabela abaixo), em maiúsculas.
- O resumo tem **exatamente 4 palavras**, em **MAIÚSCULAS**, **sem acentos nem cedilha**, separadas por
  **underline** (`_`). Sem espaços, hífens, barras ou números de versão.
- O resumo descreve a implementação, de preferência começando por um verbo no gerúndio.

| Tipo | Quando usar | Exemplo de branch |
|---|---|---|
| `FEAT` | Funcionalidade nova | `FEAT_CRIANDO_TELA_LOGIN_USUARIO` |
| `FIX` | Correção de bug | `FIX_CORRIGINDO_CALCULO_VALOR_REPASSE` |
| `REFACTOR` | Mudança de código sem alterar comportamento | `REFACTOR_REORGANIZANDO_PACOTES_MODULO_FROTA` |
| `PERF` | Melhoria de desempenho | `PERF_OTIMIZANDO_CONSULTA_LISTAGEM_USUARIOS` |
| `TEST` | Somente testes | `TEST_COBRINDO_REGRAS_SEGUNDO_FATOR` |
| `DOCS` | Somente documentação | `DOCS_ATUALIZANDO_NORMAS_DESENVOLVIMENTO_PROJETO` |
| `STYLE` | Formatação, sem mudança de lógica | `STYLE_PADRONIZANDO_FORMATACAO_CLASSES_IDENTITY` |
| `BUILD` | Build, dependências, Docker | `BUILD_ATUALIZANDO_VERSAO_SPRING_BOOT` |
| `CI` | Pipelines de integração contínua | `CI_ADICIONANDO_ETAPA_TESTES_PIPELINE` |
| `CHORE` | Manutenção que não entra em outro tipo | `CHORE_REMOVENDO_ARQUIVOS_NAO_UTILIZADOS` |
| `REVERT` | Reversão de alteração anterior | `REVERT_DESFAZENDO_ALTERACAO_FLUXO_LOGIN` |

Inválidos: `feat/login`, `FEAT_LOGIN`, `FEAT-CRIANDO-TELA-LOGIN`, `FEAT_CRIANDO_TELA_DE_LOGIN_USUARIO`
(5 palavras), `FEAT_CRIAÇÃO_TELA_LOGIN_USUÁRIO` (acentos).

### 17.2 Mensagens de commit (Conventional Commits 1.0.0)

```
<tipo>(<escopo>): <descrição no imperativo, minúsculas, sem ponto final>

[corpo opcional: o que mudou e por quê]

[rodapé opcional: BREAKING CHANGE: ..., Refs: #123]
```

- `tipo` em minúsculas, mesmos tipos da tabela acima (`feat`, `fix`, `refactor`...).
- `escopo` é o módulo afetado (`identity`, `security`, `organization`, `fleet`, `campaign`...).
- Descrição curta (até ~72 caracteres), no imperativo: "adiciona", "corrige", "remove".
- Mudança incompatível: `!` depois do tipo/escopo e rodapé `BREAKING CHANGE:`.
- Um commit = uma mudança coerente. Não misture refatoração com funcionalidade.

Exemplos:

```
feat(identity): adiciona ativacao opcional do segundo fator
fix(security): recusa tokens sem claim azp
refactor(organization)!: substitui consultas criteria por sql nativo

BREAKING CHANGE: OrganizationSummaryDto deixa de ser record
```

### 17.3 Pull requests

- Abra o PR preenchendo o modelo em [`Docs/MODELO_PULL_REQUEST.md`](MODELO_PULL_REQUEST.md).
- Título do PR no formato de commit convencional: `feat(identity): adiciona ativacao opcional do segundo fator`.
- PR pequeno e focado; um assunto por PR.
- Não faça merge sem revisão aprovada e com testes passando.

---

## 18. Checklist antes de abrir o PR

- [ ] Branch no padrão `<TIPO>_<4_PALAVRAS>`.
- [ ] Commits no padrão Conventional Commits.
- [ ] Toda classe nova com o Javadoc único (`@author`, `@version`, `@since`) e nenhum outro comentário.
- [ ] Sem `else`, sem ternário, sem setters no domínio.
- [ ] Pacotes no padrão do módulo (`entity`, `vo`, `enums`, `dto`, `repository`, `service`, `controller`).
- [ ] Repositories no padrão `XRepository` + `XCustomRepository` + `XRepositoryImpl`, com valores fixos em
      variáveis, SQL em text block com aliases e `BeanPropertyRowMapper`.
- [ ] Enums novos implementando `DomainEnum` (e `LifecycleEnum` se tiverem estados).
- [ ] Mudança de esquema por migration nova, com índices espelhados na entidade.
- [ ] Endpoints novos protegidos e com testes de acesso negado.
- [ ] Nenhum segredo, token ou dado pessoal no código, nos logs ou no PR.
- [ ] `./mvnw test` passando.
- [ ] README/documentação atualizados quando o comportamento mudou.
