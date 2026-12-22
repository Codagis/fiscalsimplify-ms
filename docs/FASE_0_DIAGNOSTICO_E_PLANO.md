# Fase 0: diagnóstico, avaliação da biblioteca, decisões e plano

Data: 22/12/2026. Nenhum código de produção foi alterado. Base: `docs/PROMPT_INTEGRACAO_SEFAZ.md` e
`docs/NORMAS_DE_DESENVOLVIMENTO.md`. O que você precisa providenciar está em `docs/GUIA_DO_USUARIO.md`.

**Sumário**

1. [O que muda em relação ao prompt](#1-o-que-muda-em-relação-ao-prompt)
2. [Diagnóstico confirmado](#2-diagnóstico-confirmado)
3. [Avaliação da biblioteca](#3-avaliação-da-biblioteca)
4. [Regras fiscais conferidas](#4-regras-fiscais-conferidas)
5. [Decisões pendentes](#5-decisões-pendentes)
6. [Plano das fases 1 a 8](#6-plano-das-fases-1-a-8)
7. [Contrato antigo e contrato novo](#7-contrato-antigo-e-contrato-novo)
8. [O que não foi verificado](#8-o-que-não-foi-verificado)
9. [Fontes](#9-fontes)

---

## 1. O que muda em relação ao prompt

O prompt foi conferido contra o Portal Nacional da NF-e e o CONFAZ. Estes pontos dele estão desatualizados
ou incompletos, e o plano já usa a coluna da direita.

| Prompt | Situação em 22/12/2026 | Efeito no plano |
|---|---|---|
| Autorização assíncrona com `NFeRetAutorizacao4` (5.2, 5.7) | A NT 2023.002 v1.02 elimina o modo assíncrono: teste até 01/02/2027, produção em **05/04/2027**. `indSinc=0` passa a ser rejeitado (cStat 129) | Só envio síncrono. O job de recibo não é construído. A reconciliação é pela chave de acesso |
| Todo número abandonado tem de ser inutilizado (5.4, 5.7) | A inutilização **acabou em AC, BA e SP** (Ajuste SINIEF 40/26, desde 01/11/2026; serviço desligado em 11/11/2026, cStat 998). Nas demais UFs continua, até o dia 10 do mês seguinte | Regra por UF. Em AC, BA e SP a lacuna vira registro interno com justificativa |
| Estado `DENIED` para cStat 110/301/302/303 (5.2, 7) | A denegação da NF-e foi **revogada em 01/08/2024** (Ajuste SINIEF 43/23). Irregularidade fiscal agora é rejeição | Sai o estado `DENIED`. Se um autorizador ainda devolver protocolo de denegação, o número é bloqueado e gera alerta |
| Chave de 44 **dígitos**; CNPJ numérico (5.3, 5.5) | CNPJ **alfanumérico** em produção desde 01/07/2026 (NT Conjunta 2025.001 e NT 2026.004). A chave aceita letras nas 12 primeiras posições do CNPJ | `Cnpj` e `AccessKey` aceitam `[A-Z0-9]`; o DV usa o valor ASCII menos 48 |
| Código de barras **CODE-128C** (5.10) | Com CNPJ alfanumérico, o padrão sugerido é o híbrido CODE-128C + CODE-128A | Gerador híbrido, com o exemplo oficial da NT como teste |
| NT 2025.002 como única da reforma (5) | Está na v1.61 e foi dividida: 2026.005 (Simples), 2026.006 (split payment), 2026.008 (valor líquido), 2026.010 (DANFE), 2026.011 (eventos), 2026.013 (Imposto Seletivo) | Os XSD partem do pacote **010i v1.03**, de 21/12/2026 |
| PIS/COFINS como padrão da empresa (6.1) | PIS e COFINS são extintos em **01/01/2027**, com a CBS em cobrança efetiva. **Corrigido em 22/12/2026:** a primeira versão deste documento dizia que o XML ainda exigiria os dois grupos. A NT 2025.002 v1.61 dispensa: regras Q01-20 e S01-20, Exceção 2, não se aplicam a emissão a partir de 2027 | Até 31/12/2026 os grupos são obrigatórios e vêm da regra; a partir de 2027 o sistema não os envia |
| EPEC como segunda contingência (5.9) | Proibido para emitentes do **PR e da PB** desde 05/10/2026 (NT 2014.001 v1.41) | EPEC só se a SVC não bastar, e nunca para PR/PB |
| Entrada automática em SVC pelo circuit breaker (5.9) | A SVC só funciona depois que a SEFAZ de origem a ativa | O serviço só entra em SVC se o status da SVC responder em operação |
| R2: bastam os ajustes de checksum (9) | A Cloudflare exige também `chunkedEncodingEnabled(false)`; sem isso o upload falha com 403 | Cliente configurado com os dois ajustes |
| Chaves do R2 começando por `{companyId}` + bucket lock (9) | A trava do R2 é **por prefixo** e impede também **sobrescrever**. Travar o bucket inteiro impediria regerar o DANFE com "CANCELADA" e trocar certificados | Prefixos `xml/`, `danfe/` e `certificates/`, cada um seguido do `companyId`. Trava só em `xml/` |
| Guarda mínima de 6 anos (9) | O Ajuste SINIEF 2/2025 fala em 132 meses, e as fontes divergem se isso obriga a empresa ou só o fisco | Recomendo 11 anos (decisão D9) |

---

## 2. Diagnóstico confirmado

Os problemas da seção 3 do prompt se confirmam no código:

| Tema | Onde |
|---|---|
| Numeração pelo relógio | `FiscalService.java:387` |
| `idDest` sempre 1 | `FiscalService.java:390` |
| Impostos fixos ou zerados | `FiscalService.java:542-551`; totais a partir da linha 620 |
| Pagamento da NF-e sempre `90` (sem pagamento) | `FiscalService.java:307` |
| Rotas abertas se a chave ou o segredo estiver vazio | `SecurityConfig.java`, filtros de `/webhook/**` e da API |
| CORS `*`, Swagger público, chave única para todos | `SecurityConfig.java`, `ApiKeyAuthenticationFilter.java` |
| Sem Flyway, `ddl-auto: update`, entidade com `@Setter` | `application.yml`, `Company.java` |
| Só um teste (`contextLoads`) | `FiscalimplifyApplicationTests.java` |

### Divergências entre o prompt e o repositório

- `FiscalService` tem 760 linhas, não cerca de 620.
- `OAuthService.java` **não** está modificado, e `postman/` já está versionado. As alterações locais são
  `application.yml` (acrescenta `context-path: /simplify`), a exclusão de `docs/NFC-e-PIX-Ceara.md` e
  arquivos novos em `docs/`.
- **Segredos no Git:** os padrões versionados de API key, webhook e Nuvem Fiscal parecem textos de exemplo,
  não segredos reais, em todo o histórico desses arquivos. Confirme. Se alguém usou esses textos como valor
  em homologação, troque. Eles saem do código na Fase 1 de qualquer forma.
- Existem rotas que o prompt não lista: `GET /nfe`, `GET /nfe/{id}`, `/nfe/{id}/xml`, equivalentes em
  `/nfce`, `PUT /companies/{cnpj}/distnfe/config`, **`/nfe/received/**`** (notas recebidas) e
  **`POST /nfe/import-xml`**. As notas recebidas dependem da Nuvem Fiscal e **deixariam de funcionar**,
  porque a distribuição DF-e está fora do escopo (decisão D3).

### Problemas adicionais encontrados

- A empresa é registrada na Nuvem Fiscal com endereço fictício ("Rua Teste"), em `NuvemFiscalService.java:400`.
  O cadastro local **não tem** endereço, então logradouro, número, bairro e CEP terão de ser coletados de
  todas as empresas existentes.
- `POST /companies` é `@Transactional` e lança exceção quando a Nuvem falha. Pela leitura, a mensagem
  "Empresa salva, mas…" não corresponde ao que acontece: a transação é desfeita.
- Cartão sem dados da operadora é enviado como "sem pagamento" (`FiscalService.java:576-613`).
- O único teste sobe a aplicação inteira contra o banco configurado, com `ddl-auto: update`. Não o executei
  porque ele escreveria no seu PostgreSQL local. A Fase 1 o troca por banco embutido.
- O springdoc está na 2.8.4. A linha atual é a 3.x.

---

## 3. Avaliação da biblioteca

Avaliada a `br.com.swconsultoria:java-nfe` **4.3.3**, a mais recente no Maven Central (08/12/2026, licença MIT).

| Critério | Resultado |
|---|---|
| Java 25 + Spring Boot 4.2.1 | **Funciona** para assinar: compilou e executou num projeto isolado |
| Leiaute IBS/CBS/IS | **Atende**, com o pacote 010i v1.02. O oficial já é o 010i **v1.03**, de 21/12/2026 |
| TLS com vários certificados | Resolvido só com `modoMultithreading=true`. O padrão ainda registra o certificado de forma global |
| **Assinatura com vários certificados** | **Reprovada.** `Assinar.java` guarda a chave privada e o certificado em campos `static` |
| Sigilo em log | **Reprovada.** `Enviar.java` grava o XML completo em nível INFO, o que a norma proíbe |
| Dependências | Traz Axis2 1.7.5, `commons-httpclient` 3.1 e `xalan` 2.7.0, antigas e com manutenção encerrada ou parada |

### Teste de concorrência

Duas empresas fictícias, certificados autoassinados, assinaturas simultâneas:

| Cenário | Assinaturas | Com o certificado da **outra** empresa |
|---|---|---|
| Java_NFe, 1 thread | 100 | 0 |
| Java_NFe, 2 threads, modo multithreading | 1.000 | **18** |
| Java_NFe, 8 threads, modo multithreading | 2.000 | **18** |
| Java_NFe, 8 threads, trava global | 2.000 | 0 |
| Implementação própria, 8 threads, sem trava | 2.000 | 0 |

A troca acontece **sem erro nenhum**. O modo multithreading da biblioteca protege a conexão, não a assinatura.

### Recomendação: implementação própria

JAXB gerado dos XSD oficiais, assinatura pela API XMLDSig do próprio JDK e `java.net.http.HttpClient` com um
`SSLContext` por empresa. O que já foi testado: o pacote oficial 010i v1.03 gera e compila com JAXB 4 no
Java 25, e a assinatura concorrente funciona.

- **A favor:** isolamento real entre empresas, sem Axis2, controle dos logs, atualização do XSD no mesmo dia.
- **Custo:** montar os envelopes SOAP 1.2 e manter o arquivo de URLs por UF. Não é preciso Apache Santuario.
- **Atenção:** o JDK assina em SHA-1, mas recusa **validar** SHA-1 no modo seguro padrão. A validação da
  própria assinatura precisa de exceção local, nunca global.
- **Risco aberto:** o TLS mútuo com cada autorizador só pode ser provado na Fase 4, com certificado real.

**Plano B:** Java_NFe atrás de um adaptador, com trava global na assinatura, modo multithreading e os logs
dela desligados. Começa mais rápido, mas serializa as assinaturas e mantém as dependências antigas.

---

## 4. Regras fiscais conferidas

| Regra | Resultado | Fonte |
|---|---|---|
| Cancelamento | 24 horas da autorização, sem circulação da mercadoria nem duplicata escritural. O parágrafo que permite cancelamento extemporâneo por UF está na página, mas a vigência não ficou clara | Ajuste 07/05, cl. 12ª |
| Carta de correção | Não corrige valores do imposto, troca de remetente/destinatário, datas, campos da DU-E nem parcelas. A última consolida as anteriores | Ajuste 07/05, cl. 14ª-A |
| Autorizadores | Próprios: AM, BA, GO, MG, MS, MT, PE, PR, RS, SP. SVAN: MA. SVRS: demais | Portal, serviços web |
| Contingência | SVC-RS: AM, BA, GO, MA, MS, MT, PE, PR. SVC-AN: demais | Portal, serviços web |
| CSRT | O **PR** exige em produção desde 23/02/2026. As outras UFs precisam ser consultadas | NT 2018.005 v1.52 |
| `hashCSRT` | SHA-1 de CSRT + chave de acesso, em Base64. A NT traz exemplo, que vira teste | NT 2018.005 |
| IBS em 2027 | 0,05% estadual + 0,05% municipal | NT 2026.010 |
| CBS em 2027 | 10,4% na alíquota padrão, **segundo fonte secundária**. A contadora confirma | Barbieri Advogados |
| Ausência do grupo IBS/CBS | Ainda sem data para rejeição em produção, mas o preenchimento já é obrigatório por lei para o regime normal | NT 2025.002 v1.61 |
| Simples Nacional | Novos `tpRegimeIBSCBS`, `cAtivSN` e `gTribSN`. O MEI (CRT 4) não informa IBS/CBS | NT 2026.005 v1.01 |
| Imposto Seletivo | Campos em produção em 02/02/2027; validações em 15/03/2027 | NT 2026.013 |
| Novas validações da reforma | Produção em 22/03/2027 e 26/04/2027 | NT 2025.002 v1.61 |
| DANFE com IBS/CBS/IS | Novo leiaute em produção até 01/2027 | NT 2026.010 v1.10 |

**Consequência:** o leiaute terá mudanças em fevereiro, março e abril de 2027, durante o desenvolvimento. O
pacote de XSD e as tabelas oficiais (`cClassTrib`, NCM do IS) serão tratados como dados versionados, com
vigência, e não como regras no código.

---

## 5. Decisões pendentes

Para aceitar tudo, basta responder "aprovo com as recomendações".

| # | Decisão | Recomendação |
|---|---|---|
| D1 | Biblioteca | **Implementação própria** (seção 3) |
| D2 | Idioma das mensagens | **Português do Brasil** |
| D3 | Notas recebidas e importação de XML | Confirmar se alguém usa. Se sim, incluir a distribuição DF-e como fase própria **antes** da Fase 8. Se não, remover |
| D4 | Rotas antigas | Manter até a Fase 8 e só então remover, com a lista de consumidores confirmada |
| D5 | NFC-e | `410 Gone` por 90 dias e depois remover. **Se algum cliente emite NFC-e hoje, ele ficará sem emissor** |
| D6 | Hospedagem do Keycloak | Serviço próprio no Railway, com PostgreSQL separado e versão 26.8.x fixada |
| D7 | DANFE | **Apache PDFBox 3.0.8** com desenho próprio (mudou em 22/12/2026; antes era JasperReports) e gerador próprio do código de barras híbrido |
| D8 | Limite de requisições | `bucket4j` em memória, por client. Com mais de uma instância, migrar o contador para o PostgreSQL |
| D9 | Guarda dos XML no R2 | **11 anos**, com trava só em `xml/`. Confirmar com a contadora |
| D10 | Webhooks de saída | Adiar para a Fase 7 e só fazer se um consumidor precisar. A consulta por `GET` cobre o início |
| D11 | Prefixo `/simplify` | Remover, para as rotas ficarem em `/api/v1/...`. É alteração sua ainda não commitada, então só mexo com o seu ok |
| D12 | Autor no Javadoc | O prompt diz `LuisHenrique` e a norma mostra `kauaferr0412`. Seguir **LuisHenrique** |

---

## 6. Plano das fases 1 a 8

Cada fase é um PR. Nenhuma começa sem a sua aprovação da anterior. Pacote base:
`com.fiscalimplify.fiscalimplify`.

### Fase 1: fundação (`BUILD_PREPARANDO_BASE_PROJETO_FISCAL`)

- **Versões:** Java 25, Spring Boot 4.2.1, springdoc 3.3.x, imagens Temurin 25 no Dockerfile, com usuário não root.
- **Dependências:** starter do Flyway e módulo PostgreSQL (versão gerida pelo Boot, 12.11); banco embutido
  zonky para testes (não precisa de Docker).
- **Código:** `commons` (`DomainGuard`, exceções, `Problems`, `ApiExceptionHandler` em RFC 9457, `BaseEntity`),
  `audit`, propriedades validadas em `fiscalsimplify.*`.
- **Migrations:** `V1__baseline.sql` (cópia exata de `empresas`), `V2__create_audit_change_log.sql`,
  `afterMigrate__attach_change_audit.sql`. `ddl-auto` passa a `validate`.
- **Segredos:** sem padrão no Git; `.env.example` e `application-dev.yml.example`.
- **Testes:** migrations a partir do zero e sobre um banco já existente, configuração inválida impede a subida,
  formato dos erros, rotas atuais respondendo.
- **Depende de você:** `pg_dump --schema-only` de homologação.

### Fase 2: segurança (`FEAT_PROTEGENDO_API_COM_KEYCLOAK`)

- **Dependências:** starter do resource server OAuth2; `bucket4j` fica para a Fase 7.
- **Código:** `security` com validação de `iss`, `aud`, `typ`, `exp`, `nbf` e `azp`; `ApiClient`; verificação de
  empresa por client; papéis administrativos vindos do banco; TOTP e step-up; cabeçalhos; CORS desligado;
  Swagger fora de produção.
- **Migrations:** `V3__create_api_client.sql` (`api_client`, `api_client_company`, `admin_user`).
- **Dev:** `compose.yaml` e `docker/keycloak/realm-fiscalsimplify.json`, sem segredos.
- **Testes:** sem token, expirado, audience errada, sem escopo, empresa não vinculada (404), client
  desativado (401), admin sem OTP.
- **Transição:** as rotas antigas continuam com a API key até a Fase 8, mas chave vazia passa a impedir a subida.

### Fase 3: empresa, certificado e R2 (`FEAT_GUARDANDO_CERTIFICADO_EMPRESA_CIFRADO`)

- **Dependências:** AWS SDK v2 S3 (2.61.x).
- **Código:** `company` (agregado sem setters, endereço completo, `Cnpj` alfanumérico, IE por UF),
  `certificate` (AES-256-GCM em envelope, CNPJ extraído do certificado, validade e cadeia), `storage`.
- **Migrations:** `V4` renomeia `empresas` para `company` preservando os dados e cria os campos de endereço
  como opcionais; `V5` cria `company_nfe_setting` e `company_certificate`.
- **Regra:** empresa sem endereço completo aparece como "não pronta para emitir".
- **Testes:** CNPJ divergente, senha errada, certificado vencido, conteúdo cifrado adulterado, rotação da chave
  mestra, R2 simulado.

### Fase 4: conexão com a SEFAZ (`FEAT_CONECTANDO_STATUS_SERVICO_SEFAZ`)

- **Código:** `sefaz` com assinatura, `SSLContext` por empresa, truststore ICP-Brasil, SOAP 1.2, URLs por UF e
  ambiente em arquivo versionado, `NFeStatusServico4`.
- **Migration:** `V6__create_sefaz_call_log.sql`.
- **Testes:** concorrência com dois certificados na **assinatura e no TLS**, contra servidor local; timeout;
  resposta malformada; nenhum dado sensível no log.
- **Pronto quando:** você obtiver o status em homologação com o certificado real, pelo roteiro entregue.

### Fase 5: emissão

A maior fase. Proponho dividi-la em três PRs:

1. **5a, tributação** (`FEAT_CALCULANDO_TRIBUTOS_POR_REGRA`): `taxrule` com vigência, resolução, cálculo de
   ICMS, ST, FCP, DIFAL, IPI, PIS/COFINS, IBS, CBS e IS, e `/preview`. Migration `V7`. Testes com casos da contadora.
2. **5b, documento** (`FEAT_MONTANDO_XML_NOTA_FISCAL`): agregado `invoice`, `AccessKey`, numeração com trava,
   montagem e validação no XSD. Migrations `V8` (`invoice`, `invoice_item`, `invoice_number_sequence`) e `V9`
   (`idempotency_record`).
3. **5c, autorização** (`FEAT_AUTORIZANDO_NOTA_FISCAL_SEFAZ`): envio síncrono, reconciliação, duplicidade
   (204 e 539), `nfeProc` no R2, reenvio.

- **Estados:** `DRAFT → SIGNED → PROCESSING → {AUTHORIZED, REJECTED}`, `REJECTED → SIGNED`,
  `AUTHORIZED → CANCELLED`, e `REJECTED → ABANDONED`, que libera o número para inutilização ou registro interno.
- **Testes:** numeração concorrente sem salto nem repetição, falha de rede depois do envio, mesma
  `Idempotency-Key` com corpo diferente (409), regra tributária ausente (422), falha do R2 após a autorização.
- **Pronto quando:** a primeira NF-e for autorizada em homologação.

### Fase 6: ciclo de vida (`FEAT_GERENCIANDO_CICLO_NOTA_FISCAL`)

- **Código:** cancelamento, carta de correção, inutilização por UF, lacunas de numeração, `danfe` com o leiaute
  da NT 2026.010 (retrato).
- **Migrations:** `V10__create_invoice_event.sql`, `V11__create_invoice_number_void.sql`.
- **Testes:** prazo expirado, 20ª e 21ª carta de correção, inutilização recusada em AC/BA/SP, código de barras
  com o exemplo oficial, DANFE cancelado.

### Fase 7: robustez (`FEAT_ATIVANDO_CONTINGENCIA_NOTA_FISCAL`)

- **Código:** SVC manual e automática, jobs (nota em `PROCESSING`, upload pendente, certificado a vencer),
  limite por client, métricas, webhooks (se D10 mudar).
- **Migration:** `V12` com o controle dos jobs, para não rodarem em duplicidade.
- **Testes:** queda do autorizador, SVC inativa (não entra), retorno ao normal.

### Fase 8: limpeza e go-live (`REFACTOR_REMOVENDO_INTEGRACAO_NUVEM_FISCAL`)

- Remoção da seção 11 do prompt, migration que apaga `registrada_nuvem`, README, Postman novo, roteiro de produção.
- **Pré-condição:** consumidores migrados e D3 a D5 resolvidas. É a única fase que quebra o contrato antigo.
- A busca por "nuvem" e "acbr" deve ficar vazia no código. Este documento e o prompt são a exceção.

### Riscos principais

| Risco | Tratamento |
|---|---|
| Leiaute muda em fevereiro, março e abril de 2027 | XSD e tabelas versionados; revisão das NTs no início de cada fase |
| Emissão com dado fiscal errado | Sem padrão silencioso: falta de regra devolve 422 |
| TLS de alguma UF incompatível | Teste por autorizador na Fase 4, começando pela UF da empresa de teste |
| Empresas atuais sem endereço | Coleta antes da Fase 5 |
| Clientes que dependem de NFC-e ou de notas recebidas | D3 e D5 respondidas antes da Fase 1 |

---

## 7. Contrato antigo e contrato novo

| Rota antiga | Rota nova (sob `/api/v1`) |
|---|---|
| `POST /companies` | `POST /admin/companies` |
| `GET /companies`, `GET /companies/{id}`, `GET /companies/cnpj/{cnpj}` | `GET /admin/companies`, `GET /companies/{companyId}` |
| `PATCH /companies/{cnpj}` | `PATCH /admin/companies/{companyId}` |
| `PUT /companies/{cnpj}/certificado` | `PUT /admin/companies/{companyId}/certificate` |
| `PUT /companies/{cnpj}/nfe/config` | `PUT /admin/companies/{companyId}/nfe-settings` |
| `PUT /companies/{cnpj}/nfce/config` | Sem substituta |
| `PUT /companies/{cnpj}/distnfe/config` | Sem substituta (D3) |
| `POST /nfe` | `POST /companies/{companyId}/nfe` |
| `GET /nfe`, `GET /nfe/{id}` | `GET /companies/{companyId}/nfe`, `GET .../nfe/{invoiceId}` |
| `GET /nfe/{id}/pdf`, `GET /nfe/{id}/xml` | `GET .../nfe/{invoiceId}/danfe`, `GET .../nfe/{invoiceId}/xml` |
| `POST /nfe/import-xml`, `/nfe/received/**` | Sem substituta (D3) |
| `/nfce/**` | `410 Gone` e remoção (D5) |
| `POST /webhook/nuvemfiscal` | Removida |
| `GET /health` | Mantida |

As notas já emitidas ficam na Nuvem Fiscal. **Baixe os XML antes de encerrar a conta**, porque o serviço atual
não guarda cópia.

O único consumidor visível no repositório é a coleção do Postman. Os reais só você pode listar.

### Ajustes no pedido de emissão (10.4)

- `document` aceita letras, por causa do CNPJ alfanumérico.
- `payments` ganha dados opcionais do cartão (credenciadora, bandeira, autorização).
- Acrescentar `issueDate` (opcional), `referencedAccessKeys` (devolução e complementar) e `intermediary` (marketplace).
- `purpose` passa a incluir nota de crédito e de débito (finalidades 5 e 6), criadas pela reforma, mas sem
  implementação na primeira entrega.

---

## 8. O que não foi verificado

- Nenhuma chamada à SEFAZ, à Nuvem Fiscal, ao R2 ou ao Keycloak foi feita.
- O teste do projeto e o build atual não foram executados, para não escrever no seu banco.
- O arredondamento do MOC, a lista completa de UFs que exigem CSRT, os prazos de cancelamento extemporâneo
  por UF e o limite de 20 cartas de correção ainda serão conferidos na fase em que forem usados.
- As URLs de **homologação** por UF serão levantadas na Fase 4. A lista do portal que li é a de produção.
- A versão 4.2.1 do Boot foi testada só no projeto isolado, não neste repositório.
- A dispensa de PIS/COFINS no XML em 2027 foi lida na NT 2025.002 v1.61, mas ainda não foi testada na SEFAZ.

---

## 9. Fontes

- [Portal da NF-e, Notas Técnicas](https://www.nfe.fazenda.gov.br/portal/listaConteudo.aspx?tipoConteudo=04BIflQt1aY=):
  2014.001 v1.41, 2018.005 v1.52, 2023.002 v1.02, Conjunta 2025.001, 2025.002 v1.61, 2026.004 v1.01,
  2026.005 v1.01, 2026.006 v1.02, 2026.008 v1.02, 2026.010 v1.10, 2026.013 v1.00
- [Portal da NF-e, esquemas XML](https://www.nfe.fazenda.gov.br/portal/listaConteudo.aspx?tipoConteudo=BMPFMBoln3w=): pacote 010i v1.03
- [Portal da NF-e, serviços web por UF](https://www.nfe.fazenda.gov.br/portal/webServices.aspx?tipoConteudo=OUC/YVNWZfo=)
- [Ajuste SINIEF 07/05 consolidado, CONFAZ](https://www.confaz.fazenda.gov.br/legislacao/ajustes/2005/AJ007_05)
- [Java_NFe, versão 4.3.3](https://github.com/Samuel-Oliveira/Java_NFe/releases/tag/4.3.3)
- [Cloudflare R2 com AWS SDK para Java](https://developers.cloudflare.com/r2/examples/aws/aws-sdk-java/) e
  [bucket locks](https://developers.cloudflare.com/r2/buckets/bucket-locks/)
- [Notas de versão do Spring Boot 4.2](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes)
- Secundárias: [alíquota da CBS em 2027](https://www.barbieriadvogados.com/aliquota-cbs-2027/),
  [fim do PIS/COFINS na nota](https://faznota.com.br/blog/fim-do-pis-cofins-2027-nota-fiscal.php),
  [prazo de guarda do XML](https://simplifique.contmatic.com.br/blogs/prazo-de-guarda-de-xml-11-anos)
