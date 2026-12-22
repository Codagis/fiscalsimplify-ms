# Prompt: substituir a Nuvem Fiscal por integração direta com a SEFAZ (NF-e modelo 55)

> Cole este documento inteiro como primeira mensagem para a IA que vai trabalhar no repositório
> `fiscalsimplify-ms`. Ele é autossuficiente: descreve o papel, o estado atual do projeto, o alvo, as regras
> técnicas da NF-e, a segurança, o armazenamento no Cloudflare R2, os endpoints, as fases de entrega e o que
> a IA deve devolver ao final de cada fase.

---

## 1. Papel e forma de trabalhar

Atue como **Arquiteto de Software Sênior e Revisor de Código**, especialista em Java/Spring e em documentos
fiscais eletrônicos brasileiros (NF-e 4.00, MOC, Notas Técnicas, Reforma Tributária).

Regras de conduta, obrigatórias:

1. **Entenda antes de mexer.** Leia o código inteiro do `fiscalsimplify-ms` e o arquivo de normas
   `C:\Users\PedePera\Documents\Projetos\fiscalsimplify-ms\docs\NORMAS_DE_DESENVOLVIMENTO.md` antes de propor qualquer coisa. Não suponha o que pode
   verificar.
2. **Trabalhe em fases** (seção 12). Cada fase é um PR pequeno e coerente. Ao terminar cada fase, **pare**,
   mostre o resultado no formato da seção 14 e espere a confirmação do usuário antes de começar a próxima.
3. **Nunca invente regra fiscal.** Alíquotas, CST/CSOSN, CFOP, cBenef e cClassTrib vêm da contadora (via
   cadastro de regras tributárias) ou da requisição. Quando uma regra técnica depender de UF ou de Nota
   Técnica, **confirme na fonte oficial** (Portal Nacional da NF-e, `https://www.nfe.fazenda.gov.br`) e cite
   a NT/versão usada. Se não conseguir confirmar, diga isso e pergunte, com uma recomendação.
4. **Verifique de verdade.** `./mvnw clean test` passando, totais de testes conferidos nos XML do surefire.
   Diga o que foi e o que não foi verificado. Nunca diga "funciona" sem ter executado.
5. **Mudança mínima por fase.** Sem refatorações fora do escopo da fase e sem dependências desnecessárias.
   Toda dependência nova é justificada no texto da fase.
6. **Git:** não faça commit, push, troca de branch, stash, reset ou clean sem o usuário pedir. Há alterações
   locais não commitadas (`OAuthService.java`, `application.yml`) e arquivos novos em `postman/`: não os
   descarte. Antes de qualquer comando git, confirme a branch com `git branch --show-current`.
7. **Segredos:** nunca imprima valores de `application*.yml`, `.env`, senhas de certificado, chaves do R2 ou
   do Keycloak. Para mostrar configuração, mostre só as chaves.
8. **Ambiente local do usuário:** não arranque, pare nem escreva em bancos ou containers do usuário. Para
   dados de teste, entregue SQL para o usuário executar. Não baixe imagens Docker sem autorização.
9. Responda sempre em **português do Brasil**.

---

## 2. Contexto do negócio

O `fiscalsimplify-ms` é um **microsserviço fiscal genérico, multiempresa (multi-CNPJ)**. Qualquer aplicação
da casa (ERP, PDV, e-commerce, outros microsserviços) chama este serviço para emitir NF-e das empresas
cadastradas.

Até agora, o serviço repassava tudo para a **Nuvem Fiscal**, que foi descontinuada/absorvida pela ACBr API.
A ACBr API cobra por crédito, e isso inviabilizou o custo. A decisão já tomada é **emitir NF-e
diretamente nos web services da SEFAZ**, sem intermediário.

Escopo:

- **Entra:** NF-e modelo 55, ambientes de homologação e produção, todas as UFs (autorizadores próprios,
  SVRS e SVAN), impostos corretos e destacados, eventos (cancelamento, carta de correção), inutilização,
  consulta, DANFE, contingência, guarda dos XMLs no Cloudflare R2 separada por empresa, segurança de ponta
  para as aplicações clientes.
- **Não entra agora:** NFC-e (modelo 65), MDF-e, CT-e, NFS-e, manifestação do destinatário e distribuição
  DF-e. O desenho não deve impedir a inclusão futura da NFC-e (ex.: o enum de modelo prevê `NFCE`, mas sem
  implementação).

Haverá uma **contadora profissional** acompanhando: ela fornece certificados de teste, dados fiscais
(CFOP, CST/CSOSN, NCM, alíquotas, benefícios) e valida as notas de homologação.

---

## 3. Estado atual do projeto (verifique, não confie cegamente)

Diagnóstico feito antes deste prompt. Confirme cada item lendo o código:

| Tema | Situação atual | Problema |
|---|---|---|
| Stack | Spring Boot 4.0.3, **Java 17**, Dockerfile Temurin 17 (deploy Railway, perfil `homolog`, porta 8081) | As normas pedem Java 25 / Boot 4.2 |
| Pacotes | `com.fiscalimplify.fiscalimplify.{controller,service,dto,domain,config,integration,security,...}` em camadas | As normas pedem módulos (`<modulo>/{entity,dto,repository,service,controller,...}`) |
| Esquema | Sem Flyway. Tabela `empresas` criada pelo Hibernate (`ddl-auto`) | As normas exigem Flyway e `ddl-auto: validate` |
| Entidade | `Company` com `@Setter`, `GenerationType.UUID`, coluna `registrada_nuvem` | Setters no domínio; acoplada à Nuvem Fiscal |
| Emissão | `FiscalService` (~620 linhas) monta JSON no formato da Nuvem Fiscal (`infNFe` em `Map`) e chama `NuvemFiscalService` com OAuth (`OAuthService`) | Será substituído |
| **Numeração** | `nNF = System.currentTimeMillis() % 999999999` (`FiscalService#montarIde`) | Gera saltos. Na SEFAZ direta, cada salto exige inutilização. **Crítico** |
| **Impostos** | `montarImposto`: Simples = `ICMSSN102` + PIS/COFINS CST 08 fixos; normal = `ICMS00` com `vBC=0`, `pICMS=0`, `vICMS=0` | Nenhum imposto é destacado. **Crítico** |
| Totais | `ICMSTot` com `vBC`, `vICMS`, `vPIS`, `vCOFINS` = 0 fixos | Idem |
| Segurança | Uma API Key estática (`X-API-Key`) para todos os clientes; `fiscalimplify.security.disable` desliga tudo; se a chave estiver vazia, as rotas ficam **abertas**; CORS `*`; Swagger público; `/webhook/**` com segredo estático | Sem identidade por cliente, sem escopo, sem isolamento por empresa |
| Endpoints | `/companies/**` (cadastro + certificado + config NF-e/NFC-e na Nuvem Fiscal), `/nfe` (POST, GET `{id}/pdf`), `/nfce` (idem), `/webhook/nuvemfiscal` | Fora do padrão `/api/v1`; NFC-e depende da Nuvem Fiscal |
| Certificado | `CertificadoRequest` (Base64 + senha) é repassado à Nuvem Fiscal, não fica guardado | Agora precisa ser guardado com segurança |
| XML/PDF | Não guarda XML. O PDF vem da Nuvem Fiscal | Precisa de R2 + DANFE próprio |
| **Segredos no Git** | `application.yml` e `application-dev.yml` estão versionados e têm **valores padrão não vazios** para segredos (API key, client secret da Nuvem Fiscal) | Avisar o usuário para rotacionar; mover para variáveis sem padrão |
| Testes | Só `FiscalimplifyApplicationTests` | Sem cobertura |

---

## 4. Normas de desenvolvimento e adaptações para este projeto

Siga **integralmente** `C:\Users\PedePera\Documents\Projetos\fiscalsimplify-ms\docs\NORMAS_DE_DESENVOLVIMENTO.md` (Javadoc único com `@author
LuisHenrique`, `@version 1.0.0`, `@since <data de criação dd/MM/yyyy>`; nenhum outro comentário no Java; sem
`else`; sem ternário; sem setters no domínio; `record` para requests, responses e VOs; enums com
`DomainEnum`/`LifecycleEnum`; `XRepository` + `XCustomRepository` + `XRepositoryImpl` com
`NamedParameterJdbcTemplate`; Flyway; RFC 9457; testes de caminho feliz e de acesso negado; branch
`<TIPO>_<4_PALAVRAS>`; Conventional Commits).

O documento foi escrito para outro projeto (Via Media). Aplique estas **adaptações**:

| Na norma | No fiscalsimplify-ms |
|---|---|
| Pacote base `com.br.backend.viamedia.<modulo>` | `com.fiscalimplify.fiscalimplify.<modulo>` |
| Mensagens em português europeu | **Português do Brasil** (produto fiscal brasileiro). Confirme com o usuário na Fase 0 |
| Realm `via-media`, audience `via-media-api` | Realm `fiscalsimplify`, audience `fiscalsimplify-api` (seção 8) |
| Tabela `user`, papéis `PLATFORM_*`, `organization` | Não se aplicam. Use os modelos das seções 7 e 8 |
| Propriedades `via-media.*` | `fiscalsimplify.*` |
| `Docs/MODELO_PULL_REQUEST.md` | Não existe aqui. Use o formato da seção 14 |
| `commons`, `audit`, `BaseEntity`, `DomainGuard`, `Money`, `Problems`, `PostgresTestSupport`, `SecurityTestSupport` | **Não existem** neste repositório. Crie apenas o necessário, na fase em que forem usados, seguindo o desenho descrito na norma |

Módulos sugeridos (crie só os que forem usados):

```
com.fiscalimplify.fiscalimplify
├── commons       DomainGuard, exceções, Problems/ApiExceptionHandler, VOs (Cnpj, Cpf, StateRegistration, AccessKey...)
├── security      resource server JWT, ApiClient, autorização por empresa e escopo
├── audit         gatilhos audit_change_log e AuditingTransactionManager
├── company       empresa emitente e configuração fiscal
├── certificate   cofre do certificado A1 (cifrado), leitura e alertas de vencimento
├── taxrule       regras tributárias por empresa (seção 6)
├── invoice       NF-e: agregado, numeração, estados, eventos, inutilização, consultas
├── sefaz         cliente dos web services (assinatura, SOAP/TLS mútuo, URLs por UF, contingência)
├── danfe         geração do PDF
└── storage       Cloudflare R2 (seção 9)
```

---

## 5. Especificação técnica da NF-e (o que tem de estar 100% correto)

Base normativa: **leiaute 4.00**, MOC vigente e todas as Notas Técnicas em vigor na data da implementação,
incluindo a **NT 2025.002** (grupos IBS, CBS e IS da Reforma Tributária) e suas revisões. Baixe os **XSD
oficiais mais recentes** do Portal Nacional e versione-os em `src/main/resources/schemas/nfe/<pacote>/`.
Registre a versão do pacote no README.

### 5.1 Biblioteca

- Avalie primeiro a **Java_NFe** (Samuel Oliveira, `br.com.swconsultoria:java-nfe`). Confirme na Fase 0, na
  versão mais recente do Maven Central:
  1. compatibilidade com Java 25 / Spring Boot 4.2 / Jakarta (JAXB);
  2. suporte aos grupos IBS/CBS/IS da NT 2025.002;
  3. **segurança de concorrência multi-certificado:** versões antigas registravam o socket TLS de forma
     global, o que mistura certificados de empresas diferentes entre threads. Se isso ainda acontecer,
     resolva com um `SSLContext` por empresa e um cliente HTTP isolado, ou, como mínimo, com lock por
     certificado. Prove com um teste de concorrência.
- Se a Java_NFe falhar em algum desses pontos, proponha a alternativa: JAXB gerado dos XSD oficiais +
  Apache Santuario (XMLDSig) + `java.net.http.HttpClient` com `SSLContext` por empresa. Explique o custo e
  peça decisão. **Não use ACBrLib** (biblioteca nativa via JNA, mais atrito no container).
- Não exponha tipos da biblioteca fora do módulo `sefaz`: o domínio usa os seus próprios tipos e um adaptador
  converte.

### 5.2 Fluxo de emissão

```
requisição → validação de entrada → resolução tributária → cálculo → reserva do número (transação)
→ montagem do XML → validação XSD → assinatura XMLDSig (A1) → envio NFeAutorizacao4
→ autorizada (cStat 100/150): nfeProc → R2 → DANFE → R2 → estado AUTHORIZED
→ denegada (110/301/302/303...): guarda o XML com o protocolo de denegação → DENIED (número consumido)
→ rejeitada: REJECTED com cStat/xMotivo (número pode ser reaproveitado numa nova tentativa da mesma nota)
→ timeout/falha de comunicação: PROCESSING → reconciliação por NFeConsultaProtocolo4 antes de qualquer reenvio
```

- Prefira **envio síncrono** (`indSinc=1`, um único documento por lote) onde a UF suportar. Onde não
  suportar, ou quando a SEFAZ devolver `cStat 103` (lote recebido), use `NFeRetAutorizacao4` com job de
  consulta pelo recibo.
- **Nunca reenvie sem antes consultar pela chave.** Trate a duplicidade (`cStat 204` e `539`): quando a
  SEFAZ disser que a nota já existe, obtenha o protocolo pela consulta e conclua a nota.
- Chamadas à SEFAZ e ao R2 **nunca dentro de transação de banco** (norma §10). Grave o estado antes e depois
  com `TransactionTemplate`.

### 5.3 Chave de acesso e identificação

- Chave (44 dígitos): `cUF(2) + AAMM(4) + CNPJ(14) + mod(2) + serie(3) + nNF(9) + tpEmis(1) + cNF(8) + cDV(1)`,
  com DV em módulo 11. `cNF` aleatório criptograficamente seguro, diferente de `nNF`. Use um VO `AccessKey`
  que valide.
- `ide`: `cUF`, `natOp`, `mod=55`, `serie`, `nNF`, `dhEmi` com fuso da UF do emitente, `dhSaiEnt` opcional,
  `tpNF`, `idDest` (1 interna, 2 interestadual, 3 exterior, **calculado** pela UF do emitente e do
  destinatário), `cMunFG`, `tpImp`, `tpEmis`, `tpAmb`, `finNFe` (1 normal, 2 complementar, 3 ajuste,
  4 devolução, com `NFref` obrigatório para 2 e 4), `indFinal`, `indPres`, `indIntermed` (quando `indPres`
  for 2, 3, 4 ou 9), `procEmi=0`, `verProc`.

### 5.4 Numeração

- Tabela de sequência por `(company_id, model, series, environment)`. Reserva com `UPDATE ... SET
  next_number = next_number + 1 ... RETURNING` (ou `SELECT ... FOR UPDATE`) na mesma transação que cria a
  nota.
- Número de nota rejeitada fica preso à nota e é reutilizado quando ela for corrigida e reenviada. Número
  abandonado tem de ser **inutilizado** (`NFeInutilizacao4`). Crie consulta de "faixas pendentes de
  inutilização" e o endpoint de inutilização. Lembre o prazo legal (em geral até o dia 10 do mês seguinte,
  confirmar).
- Permitir definir o **próximo número** na configuração da empresa (empresas migrando de outro emissor),
  recusando valores menores que o último número já usado.

### 5.5 Grupos do XML que precisam de atenção

- **emit:** dados vêm do cadastro da empresa (CNPJ, IE, razão social, endereço completo com código IBGE,
  CRT, IEST/IM/CNAE opcionais). Nunca da requisição.
- **dest:** CNPJ/CPF com DV validado (ou `idEstrangeiro`), `indIEDest` (1 contribuinte, 2 isento, 9 não
  contribuinte), IE validada pelo algoritmo da UF, endereço com município IBGE coerente com a UF.
  **Em homologação**, `xNome` = `NF-E EMITIDA EM AMBIENTE DE HOMOLOGACAO - SEM VALOR FISCAL`.
- **det/prod:** `cProd`, `cEAN`/`cEANTrib` (`SEM GTIN` ou GTIN válido), `xProd`, `NCM`, `CEST` quando
  houver ST/regra, `CFOP`, `uCom/qCom/vUnCom`, `uTrib/qTrib/vUnTrib`, `vProd`, `vFrete`, `vSeg`, `vDesc`,
  `vOutro` rateados, `indTot`.
- **imposto:** seção 6. Opcionalmente `vTotTrib` (Lei 12.741, tabela IBPT), configurável.
- **total/ICMSTot** e os totais de IBS/CBS: **soma exata dos itens**, nunca recalculados sobre o total.
- **transp:** `modFrete` (9 = sem frete) e transportadora/volumes quando informados.
- **pag:** `detPag` com `tPag`/`vPag` (e `indPag`), troco (`vTroco`). Para `finNFe` 3 ou 4, `tPag=90`.
  Cartão: `card` com `CNPJ` da credenciadora, `tBand`, `cAut` quando exigido.
- **infAdic:** `infCpl` e `infAdFisco`, com mensagens legais que a regra tributária exigir (ex.: crédito do
  Simples, `pCredSN`).
- **infRespTec:** CNPJ, contato, e-mail e telefone do responsável técnico (configuração global) e
  `idCSRT`/`hashCSRT` nas UFs que exigem CSRT. Confirme a lista oficial de UFs.
- Arredondamento: `BigDecimal` com `RoundingMode.HALF_EVEN` ou `HALF_UP` **conforme o MOC** (confirmar),
  2 casas nos valores, até 4 nas alíquotas, até 10 nos unitários, por item.

### 5.6 Assinatura e comunicação

- XMLDSig enveloped, `RSA-SHA1`/`SHA1` conforme o leiaute 4.00 (confirmar), canonicalização C14N, assinando
  `infNFe` pelo `Id="NFe<chave>"`.
- SOAP 1.2 com **TLS mútuo** usando o A1 da própria empresa. Cadeia ICP-Brasil confiável (truststore com
  as ACs ICP-Brasil, mantida no projeto ou baixada no build, com processo de atualização documentado).
- URLs por UF e por ambiente vindas da biblioteca ou de um arquivo versionado gerado a partir da lista
  oficial do Portal. **Nada de URL fixa espalhada no código.**
- Timeouts explícitos (conexão e leitura), retentativas só em operações idempotentes (consultas), circuit
  breaker simples por UF para acionar a contingência.

### 5.7 Serviços SEFAZ a cobrir

| Serviço | Uso |
|---|---|
| `NFeStatusServico4` | Saúde do autorizador por UF; base da decisão de contingência |
| `NFeAutorizacao4` | Autorização (síncrona quando possível) |
| `NFeRetAutorizacao4` | Resultado do lote assíncrono |
| `NFeConsultaProtocolo4` | Consulta pela chave; reconciliação |
| `NFeRecepcaoEvento4` | Cancelamento (110111), Carta de Correção (110110); deixar extensível |
| `NFeInutilizacao4` | Inutilização de faixas |
| `CadConsultaCadastro4` | Opcional: validar IE do destinatário onde a UF disponibiliza |

### 5.8 Eventos

- **Cancelamento:** só nota autorizada, dentro do prazo da UF (em geral 24 h; extemporâneo conforme a UF,
  confirmar), justificativa de 15 a 255 caracteres. Guarda `procEventoNFe` no R2 e muda o estado para
  `CANCELLED`.
- **Carta de correção:** até 20 por nota, `nSeqEvento` sequencial, texto de 15 a 1000 caracteres,
  `xCondUso` com o texto legal exato. Recusar quando a nota estiver cancelada. Documentar que a CC-e não
  corrige valores, impostos, dados cadastrais de emitente/destinatário nem data.
- Cada evento é uma entidade própria, com estado e XML guardado.

### 5.9 Contingência

- **SVC** (SVC-AN `tpEmis=6` / SVC-RS `tpEmis=7`, conforme o mapa oficial de cada UF) como caminho
  principal; **EPEC** (`tpEmis=4`) como segunda fase, se a SVC não bastar.
- Entrada em contingência manual (endpoint admin) e automática (status serviço fora / circuit breaker),
  sempre com `dhCont` e `xJust` registrados. Saída manual ou automática quando o autorizador voltar.
- Nota emitida em contingência leva a nova chave (com o `tpEmis` correto) e é tratada como as outras.

### 5.10 DANFE

- PDF retrato (e paisagem opcional) conforme o MOC (anexo do DANFE), código de barras **CODE-128C** da
  chave, dados do protocolo, quadro de impostos (incluindo IBS/CBS quando aplicável), marca d'água
  "SEM VALOR FISCAL" em homologação e "CANCELADA" quando cancelada.
- Sugestão: JasperReports com template versionado no projeto. Justifique a dependência.
- Gerado a partir do `nfeProc` autorizado e guardado no R2 (seção 9). Regerável sob demanda.

---

## 6. Impostos corretos: modelo de regras tributárias

A SEFAZ valida estrutura e coerência, **não a alíquota**. A correção do imposto vem deste modelo, que a
contadora alimenta.

### 6.1 Três camadas

1. **Configuração fiscal da empresa:** `crt`, regime de PIS/COFINS (cumulativo ou não cumulativo), alíquotas
   padrão de PIS e COFINS, `pCredSN` (Simples Nacional), UF.
2. **Regras tributárias da empresa** (`tax_rule`): chave = `company_id` + (`product_code` **ou** `ncm`) +
   `operation_scope` (`INTRASTATE`, `INTERSTATE`, `FOREIGN`) + `recipient_type` (`TAXPAYER`, `EXEMPT`,
   `NON_TAXPAYER`) + `destination_state` (opcional) + vigência (`valid_from`, `valid_to`). Resultado:
   `cfop`, `origin`, ICMS (`cst`/`csosn`, `modBC`, `pICMS`, `pRedBC`, `cBenef`, motivo de desoneração), ST
   (`modBCST`, `pMVAST`, `pRedBCST`, `pICMSST`), FCP (`pFCP`, `pFCPST`), DIFAL (`pICMSUFDest`, `pFCPUFDest`),
   PIS/COFINS (CST, alíquota ou exceção monofásica), IPI (`CST`, `cEnq`, `pIPI`), IBS/CBS/IS (CST,
   `cClassTrib` e alíquotas conforme a NT vigente), mensagens legais para `infCpl`.
3. **Sobrescrita por item na requisição** (opcional): a aplicação cliente pode enviar a tributação pronta
   de um item.

### 6.2 Resolução e cálculo

- Ordem: item da requisição → regra por `product_code` → regra por NCM com UF de destino → regra por NCM sem
  UF → padrão da empresa (só PIS/COFINS). Se faltar algo obrigatório: **422** com código estável
  `tax_rule_not_found` e o NCM/operação na mensagem. **Nunca emitir com imposto zero por omissão.**
- `operation_scope` e `recipient_type` são **calculados** pelo serviço (UF do emitente × UF do destinatário,
  `indIEDest`), nunca pedidos ao cliente.
- Implementar o cálculo de todos os grupos de ICMS (`ICMS00`, `10`, `20`, `30`, `40/41/50`, `51` com
  diferimento, `60`, `70`, `90`, `ICMSSN101`, `102/103/300/400`, `201`, `202/203`, `500`, `900`),
  `ICMSUFDest` (DIFAL para consumidor final não contribuinte de outra UF), FCP, PIS/COFINS (`Aliq`, `Qtde`,
  `NT`, `Outr`), IPI (`IPITrib`/`IPINT`) e o grupo IBS/CBS/IS da NT 2025.002.
- Base de cálculo: `vProd + vFrete + vSeg + vOutro − vDesc`, com `+ vIPI` quando o destinatário é consumidor
  final, e redução quando houver `pRedBC`. Valor = base × alíquota, arredondado por item.
- Cada combinação de cálculo tem **teste unitário com números conferidos** (peça à contadora casos reais
  para os testes).
- Endpoint de **simulação** (`/preview`): devolve XML/valores calculados sem numerar nem enviar, para a
  aplicação cliente e a contadora conferirem.

---

## 7. Modelo de dados (Flyway)

- **Fase 1:** introduza o Flyway sem perder dados. Peça ao usuário o `pg_dump --schema-only` do banco de
  homologação (Railway). `V1__baseline.sql` reproduz exatamente o esquema atual (`empresas`),
  `baseline-on-migrate: true` e `baseline-version: 1`, `ddl-auto: validate`. As mudanças vêm de `V2+`. A
  renomeação para inglês/singular (`empresas` → `company`) é feita por migration com cópia ou `ALTER TABLE
  ... RENAME`, preservando dados.
- Tabelas previstas (nomes indicativos, em inglês, singular, `snake_case`, UUID v7, `timestamptz`,
  `numeric`, `CHECK` nos enums, índices `ix_`/`ux_` espelhados nas entidades):
  - `company` (emitente, endereço, CRT, regime PIS/COFINS, `pCredSN`, ambiente ativo, estado);
  - `company_nfe_setting` (série padrão, ambiente, contingência ativa e justificativa, CSRT por UF se for o
    caso);
  - `company_certificate` (referência ao objeto cifrado no R2, senha cifrada, `subject`, CNPJ extraído,
    `not_before`, `not_after`, `thumbprint_sha256`, estado `ACTIVE/REPLACED/EXPIRED`);
  - `tax_rule` (seção 6);
  - `invoice_number_sequence`;
  - `invoice` (empresa, modelo, série, número, chave, ambiente, `tpEmis`, estado, `cStat`, `xMotivo`,
    protocolo, `dhRecbto`, totais, destinatário resumido, chaves dos objetos no R2, hash SHA-256 do XML,
    `idempotency_key`, `request_hash`, `api_client_id`);
  - `invoice_item` (snapshot do que foi emitido, com tributação aplicada);
  - `invoice_event` (tipo, sequência, estado, protocolo, XML no R2);
  - `invoice_number_void` (inutilizações);
  - `sefaz_call_log` (serviço, UF, ambiente, duração, `cStat`, sem dados pessoais nem XML completo);
  - `api_client` e `api_client_company` (seção 8);
  - `idempotency_record`;
  - `audit_change_log` + gatilhos (norma §13).
- Estados com `LifecycleEnum`. Para `InvoiceStatus`, por exemplo: `DRAFT → SIGNED → PROCESSING →
  {AUTHORIZED, REJECTED, DENIED}`, `REJECTED → SIGNED` (reenvio corrigido), `AUTHORIZED → CANCELLED`.
  Justifique transições extras.

---

## 8. Segurança (nível alto)

### 8.1 Decisão de autenticação

Os consumidores são **aplicações** (máquina a máquina), não pessoas. Use **OAuth 2.0 Client Credentials com
Keycloak** como emissor de tokens e a API como **resource server JWT**:

- Realm `fiscalsimplify`. Cada aplicação consumidora é um **client confidencial** com service account. A
  autenticação do client deve ser preferencialmente `private_key_jwt` (ou client secret longo e rotacionável,
  como mínimo).
- Tokens de acesso **RS256** curtos (≤ 5 min). Validar assinatura (JWKS), `iss`, `aud=fiscalsimplify-api`,
  `typ=Bearer`, `exp`, `nbf`, `azp`.
- **Escopos** (client scopes no Keycloak): `nfe:issue`, `nfe:read`, `nfe:cancel`, `nfe:correct`,
  `nfe:void-numbers`, `company:read`. Cada endpoint exige o escopo certo
  (`@PreAuthorize("hasAuthority('SCOPE_nfe:issue')")`).
- **Isolamento por empresa (multi-tenant):** a tabela `api_client` (por `azp`/client id) e
  `api_client_company` são a **fonte de verdade** das empresas que cada aplicação pode usar. O `companyId`
  da rota é sempre verificado contra essa tabela. Acesso a empresa não vinculada devolve **404** (não revela
  a existência). Client desativado no banco devolve 401, mesmo com token válido.
- **Área administrativa** (`/api/v1/admin/**`): pessoas (usuário administrador e contadora) com login
  Authorization Code + PKCE no Keycloak, **TOTP obrigatório** (claim `amr` com `otp`), papéis
  `FISCAL_ADMIN` e `FISCAL_ACCOUNTANT` carregados do banco, não do token. Step-up (OTP nos últimos 5 min)
  para trocar certificado, mudar ambiente para produção, ativar contingência e inutilizar números.
- Remover a API Key estática, o filtro de webhook da Nuvem Fiscal e a propriedade
  `fiscalimplify.security.disable`. **Nenhuma rota fica aberta por configuração vazia**: se a configuração
  de segurança estiver inválida, a aplicação não sobe (`@ConfigurationProperties` + `@Validated`).
- Swagger/OpenAPI só nos perfis não produtivos ou protegido por papel admin.
- Exponha um **realm export** de desenvolvimento (`docker/keycloak/realm-fiscalsimplify.json`) sem segredos
  reais, e um `compose.yaml` com Keycloak para desenvolvimento. Não suba containers do usuário: entregue os
  comandos.

### 8.2 Outras proteções

- `Idempotency-Key` **obrigatório** em todo POST que cria nota, evento ou inutilização. A mesma chave com o
  mesmo corpo devolve a resposta original. A mesma chave com outro corpo devolve **409** `idempotency_conflict`.
- Limite de requisições por client (ex.: bucket4j, ou no Cloudflare/Railway, justificar a escolha).
- Cabeçalhos de segurança (HSTS, CSP restritiva para API, `X-Content-Type-Options`,
  `Referrer-Policy`, `X-Frame-Options: DENY`). CORS **desligado** por padrão (é API máquina a máquina) ou
  restrito a origens configuradas.
- Tamanho máximo do corpo e do upload de certificado (ex.: 50 KB).
- **Certificado A1:** cifrado com AES-256-GCM em **envelope** (chave de dados aleatória por certificado,
  cifrada com a chave mestra `FISCALSIMPLIFY_CERT_MASTER_KEY` vinda do ambiente). O `.pfx` cifrado fica no
  R2 em prefixo próprio; a senha e a chave de dados cifradas ficam no banco. Ao receber: abrir o PKCS#12,
  conferir que o **CNPJ do certificado** (OID 2.16.76.1.3.3) é o da empresa, conferir validade e cadeia, e
  só então gravar. O certificado nunca é devolvido; a API expõe só os metadados. Desenhe a rotação da
  chave mestra.
- Alerta de vencimento do certificado (30, 15 e 7 dias) por log estruturado e endpoint de consulta admin
  (e-mail ou webhook como extensão).
- Logs: `X-Request-Id` propagado; nunca registrar XML completo, CPF/CNPJ do destinatário completo, senha,
  token nem chave. Registrar a chave de acesso, o `cStat` e a duração.
- **Webhooks de saída** (opcional, Fase 7): a aplicação cliente registra um `callbackUrl`. O serviço envia
  mudanças de estado assinadas com HMAC-SHA256 (`X-Signature`, `X-Timestamp`, janela de 5 min), com
  retentativas exponenciais.
- Testes de acesso negado para **todos** os endpoints: sem token, token expirado, audience errada, escopo
  faltando, empresa não vinculada, client desativado, admin sem OTP.

---

## 9. Armazenamento no Cloudflare R2

- Cliente **AWS SDK for Java v2** (S3) com `endpointOverride("https://<ACCOUNT_ID>.r2.cloudflarestorage.com")`,
  região `auto`, path-style. Nas versões recentes do SDK, configure `requestChecksumCalculation` e
  `responseChecksumValidation` como `WHEN_REQUIRED` (o R2 não aceita os checksums padrão novos). Confirme
  na documentação atual do Cloudflare.
- **Um bucket por ambiente**, privados, sem domínio público: `fiscalsimplify-homolog` e
  `fiscalsimplify-prod` (nomes configuráveis).
- Layout das chaves, sempre começando pelo id da empresa:

```
{companyId}/nfe/{environment}/{yyyy}/{MM}/{accessKey}/nfe-proc.xml
{companyId}/nfe/{environment}/{yyyy}/{MM}/{accessKey}/danfe.pdf
{companyId}/nfe/{environment}/{yyyy}/{MM}/{accessKey}/events/{eventType}-{sequence}.xml
{companyId}/nfe/{environment}/{yyyy}/{MM}/{accessKey}/rejections/{timestamp}-request.xml   (opcional, para suporte)
{companyId}/number-voids/{environment}/{series}-{start}-{end}.xml
_certificates/{companyId}/{certificateId}.p12.enc
```

- Guardar sempre o **`nfeProc`** (nota + protocolo) e o **`procEventoNFe`**, nunca só a nota assinada.
- Gravar no banco a chave do objeto, o tamanho e o SHA-256. Conferir o hash ao baixar.
- Retenção legal: 5 anos contados do 1º de janeiro do ano seguinte ao da emissão. Configure **bucket lock /
  regra de retenção** no R2 de produção (no mínimo 6 anos) e nenhuma regra de lifecycle que apague. Não
  exponha endpoint de exclusão de XML.
- Download pelas aplicações: URL **pré-assinada** de curta duração (≤ 5 min), gerada após a checagem de
  acesso, ou streaming pela API. Isso também cobre a obrigação de disponibilizar o XML ao destinatário.
- Escrita no R2 fora da transação. Se o upload falhar depois da autorização, a nota fica `AUTHORIZED` com
  `storage_pending=true` e um job refaz o upload (a SEFAZ já autorizou: **nunca** desfaça o estado).

---

## 10. Endpoints

Todos sob `/api/v1`, com erros RFC 9457 (`code` estável), `201` + `Location` ao criar, paginação limitada
a 100 e OpenAPI documentado com exemplos.

### 10.1 Integração (aplicações, client credentials)

| Método | Rota | Escopo | Descrição |
|---|---|---|---|
| POST | `/companies/{companyId}/nfe` | `nfe:issue` | Emite. `Idempotency-Key` obrigatório. `201` com a nota autorizada, rejeitada ou denegada, ou `202` com `PROCESSING` e `Location` |
| POST | `/companies/{companyId}/nfe/preview` | `nfe:issue` | Valida, resolve tributação e calcula, sem numerar nem enviar |
| GET | `/companies/{companyId}/nfe/{invoiceId}` | `nfe:read` | Detalhe e estado |
| GET | `/companies/{companyId}/nfe` | `nfe:read` | Lista com filtros (estado, período, número, destinatário) |
| GET | `/companies/{companyId}/nfe/access-key/{accessKey}` | `nfe:read` | Busca pela chave |
| GET | `/companies/{companyId}/nfe/{invoiceId}/xml` | `nfe:read` | URL pré-assinada do `nfeProc` (ou download) |
| GET | `/companies/{companyId}/nfe/{invoiceId}/danfe` | `nfe:read` | URL pré-assinada do PDF (ou download) |
| POST | `/companies/{companyId}/nfe/{invoiceId}/sync` | `nfe:read` | Reconsulta a SEFAZ e reconcilia o estado |
| POST | `/companies/{companyId}/nfe/{invoiceId}/resend` | `nfe:issue` | Reenvia nota `REJECTED` com dados corrigidos (mesmo número) |
| POST | `/companies/{companyId}/nfe/{invoiceId}/cancellation` | `nfe:cancel` | Cancela |
| POST | `/companies/{companyId}/nfe/{invoiceId}/correction-letters` | `nfe:correct` | Emite CC-e |
| GET | `/companies/{companyId}/nfe/{invoiceId}/events` | `nfe:read` | Lista eventos com links dos XML |
| POST | `/companies/{companyId}/nfe/number-voids` | `nfe:void-numbers` | Inutiliza faixa |
| GET | `/companies/{companyId}/nfe/number-gaps` | `nfe:read` | Faixas pendentes de inutilização |
| GET | `/companies/{companyId}/sefaz/status` | `company:read` | Status do autorizador da UF da empresa no ambiente ativo |
| GET | `/companies/{companyId}` | `company:read` | Dados públicos da empresa e prontidão para emitir (certificado válido, configuração completa) |

### 10.2 Administração (pessoas, Keycloak + TOTP)

| Método | Rota | Papel | Descrição |
|---|---|---|---|
| POST/GET/PATCH | `/admin/companies[/{companyId}]` | `FISCAL_ADMIN` | Cadastro do emitente |
| PUT | `/admin/companies/{companyId}/certificate` | `FISCAL_ADMIN` + step-up | Upload multipart do `.pfx` + senha |
| GET | `/admin/companies/{companyId}/certificate` | `FISCAL_ADMIN` | Metadados e vencimento |
| PUT | `/admin/companies/{companyId}/nfe-settings` | `FISCAL_ADMIN` (step-up para produção) | Série, ambiente, próximo número, CRT, regime, `pCredSN` |
| POST/GET/PUT/DELETE | `/admin/companies/{companyId}/tax-rules[/{ruleId}]` | `FISCAL_ADMIN`, `FISCAL_ACCOUNTANT` | Regras tributárias (exclusão lógica; regra usada não é apagada, é encerrada por vigência) |
| POST/DELETE | `/admin/companies/{companyId}/contingency` | `FISCAL_ADMIN` + step-up | Entrar/sair de contingência |
| POST/GET/PATCH | `/admin/api-clients[/{id}]` | `FISCAL_ADMIN` | Registrar client (por `azp`), ativar/desativar |
| PUT/DELETE | `/admin/api-clients/{id}/companies/{companyId}` | `FISCAL_ADMIN` | Vincular/desvincular empresas |
| GET | `/admin/certificates/expiring?days=30` | `FISCAL_ADMIN` | Certificados a vencer |

### 10.3 Contrato antigo

Monte uma tabela **rota antiga → rota nova** (`/companies/**`, `/nfe`, `/nfce`, `/webhook/nuvemfiscal`) e
liste quem pode estar consumindo (procure no Postman e pergunte ao usuário). **Pare e peça confirmação
antes de remover rotas antigas.** A NFC-e deixa de existir: as rotas `/nfce/**` são removidas (ou passam a
devolver `410 Gone` por um período, à escolha do usuário).

### 10.4 Exemplo de pedido de emissão

Valide e ajuste este formato na Fase 0. O emitente sai do cadastro; a tributação é opcional por item.

```json
{
  "series": 1,
  "operationNature": "Venda de mercadoria",
  "purpose": "NORMAL",
  "presence": "INTERNET",
  "recipient": {
    "document": "12345678000195",
    "name": "Cliente Exemplo Ltda",
    "stateRegistration": "123456789",
    "stateRegistrationIndicator": "TAXPAYER",
    "email": "fiscal@cliente.com.br",
    "address": { "street": "Rua A", "number": "100", "district": "Centro", "cityCode": "3550308", "state": "SP", "zipCode": "01001000" }
  },
  "items": [
    {
      "productCode": "SKU-001",
      "description": "Camiseta algodão",
      "ncm": "61091000",
      "gtin": "SEM GTIN",
      "unit": "UN",
      "quantity": 2,
      "unitPrice": 59.90,
      "discount": 0,
      "taxOverride": null
    }
  ],
  "freight": { "mode": "NO_FREIGHT" },
  "payments": [{ "method": "PIX", "amount": 119.80 }],
  "additionalInfo": "Pedido 4521",
  "externalReference": "pedido-4521"
}
```

---

## 11. Remoção da Nuvem Fiscal

Ao fim da migração, não pode sobrar nenhuma referência: `integration/nuvemfiscal/**`, `OAuthService`,
`NuvemFiscalConfig`, `WebhookController`, `WebhookSecretAuthenticationFilter`, `ApiKeyAuthenticationFilter`,
propriedades `nuvemfiscal.*` e `ACBR_*`, coluna `registrada_nuvem` (por migration), `NfceController`,
`NfceRequest`, `NfcConfigRequest`, `NUVMEMFISCAL_PIX_SUPORTE.md`, `docs/NFC-e-PIX-Ceara.md` (arquivar ou
apagar, perguntar) e as collections Postman antigas. Confirme com `grep -ri "nuvem\|acbr"` = vazio.

---

## 12. Fases de entrega

Cada fase = uma branch `<TIPO>_<4_PALAVRAS>` a partir da `master` atualizada (quando o usuário pedir), um
PR, testes passando e o retorno da seção 14.

| Fase | Entrega | Critério de pronto |
|---|---|---|
| **0. Diagnóstico e plano** (sem código) | Leitura completa do projeto; confirmação dos pontos da seção 3; resultado da avaliação da Java_NFe (5.1); decisões pendentes listadas com recomendação; plano de cada fase com arquivos, migrations e testes; **guia do usuário (seção 13)** | Usuário aprova o plano e responde às perguntas |
| **1. Fundação** | Java 25 + Boot 4.2 (Dockerfile incluído), Flyway com baseline, `commons` (DomainGuard, exceções, Problems), `audit`, `@ConfigurationProperties` validadas, segredos fora do Git com `*.example` | Aplicação sobe, endpoints atuais continuam funcionando, testes de fundação |
| **2. Segurança** | Resource server Keycloak, `api_client`, escopos, isolamento por empresa, admin com TOTP/step-up, realm export de dev, `SecurityTestSupport` | Testes de acesso negado para tudo |
| **3. Empresa, certificado e R2** | Módulos `company`, `certificate`, `storage`; cofre cifrado; upload/validação do A1; cliente R2 | Teste com certificado autoassinado gerado no teste; R2 testado com mock S3 ou stub |
| **4. Spike SEFAZ** | Módulo `sefaz`: assinatura, TLS mútuo por empresa, URLs por UF, `NFeStatusServico4` | `GET /sefaz/status` respondendo em **homologação** com o certificado real (executado pelo usuário, roteiro entregue) |
| **5. Emissão** | `taxrule`, cálculo, numeração, montagem/validação XSD/assinatura, autorização síncrona/assíncrona, reconciliação, `nfeProc` no R2, idempotência, `preview` | Primeira NF-e **autorizada em homologação**; testes unitários do cálculo com casos da contadora |
| **6. Ciclo de vida** | Consulta, cancelamento, CC-e, inutilização, lacunas de numeração, DANFE | Cada operação executada em homologação e conferida pela contadora |
| **7. Robustez** | Contingência SVC (e EPEC se necessário), jobs (recibo pendente, upload pendente, certificados a vencer), webhooks de saída, limite de requisições, métricas | Simulação de queda do autorizador em teste |
| **8. Limpeza e documentação** | Remoção total da Nuvem Fiscal (seção 11), README, Postman novo, roteiro de go-live em produção | `grep` vazio, suite inteira passando |

---

## 13. Guia que a IA deve entregar ao usuário (na Fase 0, atualizado a cada fase)

Escreva um passo a passo claro, em linguagem simples, do que o usuário precisa **obter e configurar**, com
quem ele obtém e em que fase cada item é necessário. No mínimo:

1. **Empresa de teste habilitada:** CNPJ real com **Inscrição Estadual ativa** e **credenciada como emissora
   de NF-e** na SEFAZ da UF (a contadora verifica e, se preciso, pede o credenciamento no portal da SEFAZ
   estadual). Explique que **não existe "conta sandbox"**: a homologação usa o certificado real da empresa
   com `tpAmb=2`, e algumas UFs exigem credenciamento específico para homologação (confirmar a UF da
   empresa de teste).
2. **Certificado digital e-CNPJ A1** (`.pfx` + senha), emitido por AC ICP-Brasil, válido por 1 ano; como
   transportar e guardar com segurança; em produção, um certificado por empresa cliente.
3. **CSRT** (Código de Segurança do Responsável Técnico) nas UFs que exigem: onde se cadastra, o que se
   obtém (`idCSRT` + CSRT) e onde configurar.
4. **Dados do responsável técnico:** CNPJ da empresa desenvolvedora, nome do contato, e-mail e telefone.
5. **Dados fiscais com a contadora:** CRT, regime de PIS/COFINS, `pCredSN`, e para cada produto NCM, CEST,
   CFOP por tipo de operação, CST/CSOSN, alíquotas, benefícios (`cBenef`), `cClassTrib` de IBS/CBS, e casos
   reais de notas para os testes de cálculo.
6. **Cloudflare R2:** criar ou usar a conta Cloudflare, ativar o R2 (pede meio de pagamento mesmo no plano
   gratuito), criar os buckets `fiscalsimplify-homolog` e `fiscalsimplify-prod` (privados, sem acesso
   público), configurar a **retenção/bucket lock** no de produção, criar um **API token do R2** com
   permissão *Object Read & Write* restrita a esses buckets e anotar `Account ID`, `Access Key ID` e
   `Secret Access Key`. Indicar as variáveis de ambiente correspondentes e onde colocá-las (local e
   Railway).
7. **Keycloak:** onde hospedar em produção (decisão do usuário, com recomendação), criação do realm
   `fiscalsimplify`, do client da API, de um client confidencial por aplicação consumidora com os escopos,
   dos usuários admin/contadora com TOTP obrigatório. Entregue o realm export de dev e os comandos.
8. **Chave mestra de cifragem do certificado:** como gerar (`openssl rand -base64 32`), onde guardar
   (segredos do Railway), cópia de segurança fora do servidor e plano de rotação. Explique que, se ela for
   perdida, os certificados cifrados não podem ser recuperados.
9. **Rotação dos segredos que estão no Git** (API key e client secret da Nuvem Fiscal com valores padrão em
   `application*.yml`) e cancelamento da conta da Nuvem Fiscal/ACBr API depois do go-live.
10. **Roteiro de homologação:** lista de testes que o usuário e a contadora executam (status, autorização
    interna e interestadual, Simples e regime normal, ST, DIFAL, rejeição proposital, cancelamento, CC-e,
    inutilização, contingência), com o resultado esperado de cada um.
11. **Roteiro de go-live em produção:** trocar o ambiente da empresa, primeira nota real acompanhada pela
    contadora, monitoramento dos primeiros dias, plano de contingência.
12. **Variáveis de ambiente:** tabela completa (nome, para que serve, obrigatório, exemplo `altere-me`).

---

## 14. Formato de retorno ao final de cada fase

```
## Resumo
O que foi feito e decisões tomadas (com a fonte oficial quando for regra fiscal).

## Arquivos alterados
Lista agrupada por módulo (novos, alterados, removidos) e migrations criadas.

## Como foi testado
Comando executado, total de testes/falhas/erros somado dos XML do surefire, testes novos por
comportamento, e o que NÃO foi verificado (ex.: depende de certificado real/homologação).

## Riscos
O que pode quebrar, contrato com clientes afetado, pendências e decisões que dependem do usuário.

## Próximos passos do usuário
O que ele precisa providenciar ou executar antes da próxima fase (seção 13).

## Texto do PR
Markdown cru, endpoint a endpoint (método, rota, quem pode, pedido, respostas e erros), terminado com
🤖 Generated with [Claude Code](https://claude.com/claude-code)
```

Commits (quando o usuário pedir): Conventional Commits com escopo do módulo, terminados com
`Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

---

## 15. Comece agora

Execute a **Fase 0**. Não escreva código de produção nesta fase. Entregue:

1. o diagnóstico confirmado (seção 3), apontando qualquer divergência encontrada;
2. a avaliação da biblioteca (seção 5.1) com versão, compatibilidade e riscos;
3. as decisões pendentes, cada uma com a sua recomendação (idioma das mensagens, hospedagem do Keycloak,
   remoção das rotas antigas e da NFC-e, DANFE, limite de requisições, webhooks de saída);
4. o plano detalhado das Fases 1 a 8 (arquivos, migrations, dependências, testes);
5. o guia do usuário da seção 13.

Depois **pare e espere a aprovação**.
