# Guia: o que você precisa providenciar

Atualizado em 22/12/2026, com o código das Fases 1 a 5 pronto para homologação. **Comece pela seção 0.**

**Nunca envie senhas, certificados ou chaves pelo chat, por e-mail ou pelo Git.** Quando algo precisar ser
configurado, você mesmo coloca o valor no lugar indicado.

## Resumo por fase

| Antes da fase | Você precisa ter | Com quem |
|---|---|---|
| 1 | Respostas às decisões; estrutura do banco de homologação | Você |
| 2 | Definição de onde o Keycloak vai rodar; lista das aplicações que consomem a API | Você |
| 3 | Conta Cloudflare com R2; chave mestra; endereço completo das empresas | Você |
| 4 | Certificado A1 e empresa habilitada na SEFAZ | Contadora e certificadora |
| 5 | Dados fiscais dos produtos e notas reais de exemplo; responsável técnico; CSRT, se a UF exigir | Contadora e você |
| 6 | Tempo da contadora para conferir as notas de homologação | Contadora |
| 8 | Certificado de cada empresa cliente; XML antigos baixados; consumidores migrados | Você |

**Comece já** pelo certificado e pela habilitação da empresa: dependem de terceiros e bloqueiam a Fase 4.

---

## 0. Primeira nota em homologação (Ceará)

O código está pronto para este passo. Ele **não precisa de Keycloak nem de Cloudflare**. O ambiente é fixo em
homologação: este caminho não emite nota com valor fiscal.

### O que pedir à contadora

- [ ] Arquivo do certificado **A1** (`.pfx`) da empresa e a senha, por canais diferentes.
- [ ] Autorização da empresa para usar o certificado dela neste teste.
- [ ] CNPJ, razão social, Inscrição Estadual (CGF, 9 dígitos), CRT e endereço completo.
- [ ] Confirmação de que a empresa está credenciada para NF-e na SEFAZ-CE, inclusive em homologação.
- [ ] Um destinatário real com CNPJ e Inscrição Estadual ativos.
- [ ] Um produto: código, descrição, NCM, unidade, preço.
- [ ] A tributação dele: CFOP, origem, CST ou CSOSN, alíquota de ICMS, PIS, COFINS, e CST e `cClassTrib` de IBS/CBS.

### Regras do Ceará que o sistema já conhece

| Regra | Comportamento | Fonte |
|---|---|---|
| Autorizador | SEFAZ Virtual do RS (SVRS) | Portal Nacional da NF-e |
| ICMS interestadual de 12%, ou 4% para importados | **Recusa** outra alíquota | Lei 18.665/2023, art. 65 |
| ICMS interno de 20%, 25% ou 28% | **Avisa** se for outra, porque pode haver norma específica | Lei 18.665/2023, art. 65 |
| FECOP | Calcula o percentual informado; avisa se a alíquota passa de 20% e ele não veio | LC 37/2003 |
| Inscrição Estadual | Confere os 9 dígitos | Dígito verificador do CGF |
| Pagamento eletrônico vinculado à nota | Avisa a partir de 01/02/2027 | IN 87/2025 e IN 107/2026 |

**O sistema não inventa tributação.** Se faltar um dado, ele para com uma mensagem, sem gastar número.

### Subir com Docker no seu computador

O Docker sobe o PostgreSQL e o Keycloak; a API roda pelo Java. As senhas estão no `.env`.

```powershell
docker compose up -d --wait
```
```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.5.0.3'; .\mvnw.cmd spring-boot:run
```

- PostgreSQL: `localhost:5433`. É um banco **novo e vazio**; o seu, na porta 5432, não é usado.
- Keycloak: `http://localhost:8180`, com `KEYCLOAK_ADMIN_USERNAME` e `KEYCLOAK_ADMIN_PASSWORD` do `.env`.

### Subir na VPS Ubuntu

Tudo em Docker: PostgreSQL, Keycloak, API e Caddy (HTTPS automático). Recomendo 4 GB de memória.

1. Instale o Docker Engine com o plugin Compose 2.24 ou mais novo.
2. Aponte dois domínios para o IP da VPS, por exemplo `fiscal.suaempresa.com.br` e `login.suaempresa.com.br`.
3. No firewall, libere só as portas 22, 80 e 443.
4. Copie o projeto para a VPS e, na pasta dele:

```bash
cp .env.production.example .env && chmod 600 .env && nano .env
docker compose up -d --build --wait
docker compose logs -f api
```

5. O console do Keycloak não fica na internet. Abra um túnel no seu computador e acesse `http://localhost:8180`. Se o
   Keycloak local estiver ligado, pare-o antes, porque usa a mesma porta:

```bash
ssh -L 8180:127.0.0.1:8180 usuario@IP-DA-VPS
```

6. Crie os administradores e cadastre cada um no banco:

```bash
docker compose exec postgres psql -U postgres -d fiscaldb
```

- **Backup diário, guardado fora da VPS:** os dois bancos e o volume `fiscalsimplify_api-storage`.
  A chave `FISCALSIMPLIFY_CERT_MASTER_KEY` fica em outro lugar, nunca junto do backup.

```bash
docker compose exec -T postgres pg_dump -U postgres -Fc fiscaldb > fiscaldb.dump
docker compose exec -T postgres pg_dump -U postgres -Fc keycloak > keycloak.dump
```

- As senhas do banco e o realm só são aplicados na **primeira** subida. Depois, mude direto no PostgreSQL e no Keycloak.

### Tela de cadastro da empresa

Funciona igual no seu computador e em produção, e só abre para administrador. A primeira nota **não depende dela**: o
roteiro abaixo já cadastra a empresa.

1. O administrador entra pelo Keycloak, com senha e segundo fator, no client `fiscalsimplify-admin`.
2. A plataforma chama `POST /simplify/api/v1/admin/panel-links` com o token dele (`Authorization: Bearer ...`), sem corpo.
3. A resposta traz `url` e `expiresAt`. O administrador abre a `url` no navegador.

Tudo o que a empresa precisa para emitir entra por esta tela:

| Etapa | O que entra |
|---|---|
| Dados | CNPJ, Inscrição Estadual, endereço e regime tributário |
| Certificado | Arquivo A1 (`.pfx` ou `.p12`) e senha, guardados cifrados |
| Emissão | Homologação ou produção, série e próximo número. Ir para produção pede confirmação |
| Tributação | Regras por NCM ou produto, com os valores da contadora. Dispensável se a plataforma mandar a tributação em cada nota |
| Aplicações | Quais sistemas podem emitir pela empresa. O client precisa existir no Keycloak |

Regra de tributação não é editada: para corrigir, encerre a atual e use **Duplicar** para criar outra.

| Proteção | Como funciona |
|---|---|
| Quem gera o link | Perfil `fiscal-admin` no Keycloak, login com segundo fator há menos de 5 minutos e cadastro ativo em `admin_user` como `FISCAL_ADMIN` |
| Link | Vale 5 minutos e uma única vez. Gerar outro cancela o anterior |
| Sessão | Dura 30 minutos. Desativar a pessoa em `admin_user` encerra na hora; tirar o perfil só no Keycloak impede novos links, mas a sessão aberta segue até vencer |
| Códigos | Ficam fora da URL enviada ao servidor e dos logs. O banco guarda só o resumo deles |
| Auditoria | `panel_access` mostra quem gerou e usou cada link; `audit_change_log`, quem alterou cada empresa |

Para preparar:

- Crie o usuário no Keycloak, dê a ele o perfil de realm `fiscal-admin` e cadastre-o em `admin_user` (SQL na seção 7).
  Se o perfil já existir com outro nome, informe em `FISCALSIMPLIFY_ADMIN_ROLE`.
- Em produção, defina `FISCALSIMPLIFY_PUBLIC_URL` com o endereço público, por exemplo
  `https://fiscal.suaempresa.com.br/simplify`. Sem HTTPS a aplicação não sobe.
- Para testar pelo Postman: OAuth 2.0, *Authorization Code (With PKCE)*, client `fiscalsimplify-admin`, callback
  `http://localhost:3000/callback`, sem a opção de autorizar pelo navegador. Para o Bruno, abra a pasta `bruno`.
- Se vier 403 com tudo certo, o login é antigo: limpe o token (no Bruno, **Clear Cache**) e entre de novo.
- Se a plataforma chamar o endpoint direto do navegador, em outro domínio, será bloqueada: a API não libera CORS.
  Chame pelo servidor da plataforma.

O roteiro da primeira nota também traz os dados da empresa. Se o CNPJ já estiver cadastrado, ele **atualiza** o
cadastro com o que estiver no roteiro: mantenha os dois iguais.

### Passo a passo

1. Crie a pasta `homologacao` na raiz do projeto. O Git a ignora.
2. Copie `docs/exemplos/roteiro-homologacao.json` para `homologacao/roteiro.json` e preencha com a contadora.
   Campo que não se aplica fica `null`.
3. Coloque o certificado em `homologacao/certificado.pfx`.
4. Suba o banco pelo Docker (acima). O seu PostgreSQL da porta 5432 não é alterado.

5. No mesmo terminal do PowerShell, informe o Java e a senha do certificado. Ela não aparece na tela:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.5.0.3'
```
```powershell
$env:FISCALSIMPLIFY_RUNNER_CERT_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Senha do certificado' -AsSecureString)).Password
```
```powershell
$env:FISCALSIMPLIFY_RUNNER_ENABLED = 'true'
```

6. Emita:

```powershell
.\mvnw.cmd spring-boot:run
```

O final do log mostra a situação da SEFAZ, o número, a chave e o resultado.

| Resultado | O que fazer |
|---|---|
| `AUTHORIZED` | Pronto. O DANFE (`<chave>-danfe.pdf`) e o XML (`<chave>-procNFe.xml`) ficam na pasta `homologacao` |
| `REJECTED` | Leia o motivo com a contadora, corrija o roteiro, **troque o `idempotencyKey`** e rode de novo. A nova tentativa usa outro número |
| `PROCESSING` | A SEFAZ não respondeu. Consulte depois pela API (`/sync`) antes de tentar outra vez |

Pela API, o PDF sai em `GET /simplify/api/v1/companies/{companyId}/nfe/{invoiceId}/danfe` (escopo `nfe:read`). Ele é
gerado na hora, a partir do XML autorizado. Em homologação leva a marca "SEM VALOR FISCAL".

7. Ao terminar, feche esse terminal: a senha some com ele.

A série sugerida é a 889, para não se misturar com a numeração real da empresa.

---

## 1. Empresa de teste habilitada

Não existe conta de testes fictícia na SEFAZ. A homologação usa uma **empresa real, com certificado real**, em
um ambiente cujas notas não têm valor fiscal.

Peça à contadora para confirmar:

- [ ] CNPJ ativo e Inscrição Estadual ativa.
- [ ] Credenciamento como emissora de NF-e na SEFAZ do estado.
- [ ] Se o estado exige credenciamento separado para homologação.
- [ ] Qual é o estado. Ele define o servidor, a contingência, o CSRT e a inutilização.

## 2. Certificado digital e-CNPJ A1

- Compre de uma certificadora ICP-Brasil. Precisa ser do tipo **A1** (arquivo `.pfx`), não A3 (cartão ou token).
- Vale 1 ano. Anote o vencimento.
- Guarde o arquivo e a senha em lugares diferentes, por exemplo o arquivo em pasta cifrada e a senha num
  gerenciador de senhas.
- Em produção, cada empresa cliente precisa do seu próprio certificado.

## 3. CSRT (código do responsável técnico)

Código que a SEFAZ entrega a quem desenvolve o software. O **Paraná exige** em produção desde 23/02/2026. Os
outros estados variam.

- [ ] Verificar se o estado da empresa de teste exige.
- [ ] Se exigir, solicitar na página da SEFAZ estadual, com o CNPJ da empresa desenvolvedora.
- Você recebe dois valores: `idCSRT` e o CSRT. O CSRT é segredo.

## 4. Responsável técnico

Dados da empresa **desenvolvedora**, que vão em todas as notas: CNPJ, nome do contato, e-mail e telefone.

## 5. Dados fiscais com a contadora

Envie esta lista a ela.

**Da empresa**

- [ ] Regime tributário (CRT) e, se for Simples, o percentual de crédito (`pCredSN`).
- [ ] Se for Simples: optou pelo regime regular de IBS/CBS? Qual o código de atividade (`cAtivSN`) por produto?
- [ ] Endereço completo, com código IBGE do município.

**De cada produto**

- [ ] NCM, CEST (quando houver), origem e unidade.
- [ ] CFOP e CST/CSOSN para venda dentro do estado, para outro estado e para consumidor final.
- [ ] Alíquotas de ICMS, redução de base, ST/MVA, FCP, DIFAL e código de benefício (`cBenef`).
- [ ] IPI: CST, enquadramento e alíquota.
- [ ] IBS/CBS: CST e classificação (`cClassTrib`). Imposto Seletivo, se for o caso.

**Perguntas que preciso que ela responda**

1. Até 31/12/2026: quais CST e alíquotas de PIS e COFINS, e o ICMS sai da base deles? A partir de 01/01/2027 o sistema
   deixa de enviar os dois grupos (NT 2025.002 v1.61).
2. Qual alíquota de CBS aplicar em 2027? Encontrei 10,4% como padrão, em fonte não oficial.
3. O IBS e a CBS entram ou não na base do ICMS em 2027, no Ceará? Não encontrei posição da SEFAZ-CE. Sem essa
   resposta no cadastro (`icmsBaseIncludesIbsCbs`), a empresa do regime normal não emite a partir de 01/01/2027.
4. Por quantos anos os XML devem ser guardados, 5 ou 11?
5. No DIFAL, o estado de destino usa base única ou imposto por dentro? O sistema exige essa escolha em cada regra.
6. O produto tem FECOP, código de benefício (`cBenef`) ou a substituição por carga líquida do Ceará? A carga líquida
   **não** está implementada: o cálculo de ST usa margem (MVA) e alíquota.
7. A empresa já está obrigada a vincular o pagamento eletrônico à nota (IN 87/2025 e IN 107/2026)?

**Para os testes:** de 5 a 10 notas reais já autorizadas (XML), cobrindo venda interna, interestadual, com ST e
com DIFAL. Elas contêm dados de clientes: combine com a contadora como anonimizar antes de entrar no projeto.

## 6. Cloudflare R2 (armazenamento dos XML)

1. Crie ou acesse a conta em `dash.cloudflare.com`.
2. Ative o R2. Pode ser pedido um meio de pagamento.
3. Crie dois buckets **privados**: `fiscalsimplify-homolog` e `fiscalsimplify-prod`. Não ative acesso público.
4. No de produção, em **Settings > Bucket lock rules**, crie uma regra com o prefixo `xml/` e o prazo decidido
   em D9. **Não trave o bucket inteiro:** isso impediria atualizar o PDF de nota cancelada e trocar certificados.
   Faça isso só depois que a Fase 3 confirmar os nomes das pastas.
5. Crie um token para cada ambiente, com permissão **Object Read & Write** restrita ao respectivo bucket.
6. Guarde o `Account ID`, o `Access Key ID` e o `Secret Access Key`. O segredo só aparece uma vez.

Ao receber o certificado, a API cria a pasta da empresa sozinha:

```
empresas/padaria-sao-joao-ltda-11222333000181/
    certificado-<id>.p12.enc    certificado A1, cifrado
    dados.json                  cadastro, validade do certificado e senha cifrada
```

- O CNPJ vai no nome para que empresas de mesmo nome não dividam a pasta.
- `dados.json` é refeito quando o cadastro ou o certificado muda. A fonte oficial continua sendo o banco.
- Se a razão social mudar, a pasta mantém o nome antigo. O certificado trocado continua guardado nela.
- A chave mestra e as chaves do Cloudflare nunca vão para o R2.
- Os XML das notas ficam separados, em `xml/`.

Preço: a página da Cloudflare anuncia US$ 0,0185 por GB/mês para assinaturas feitas a partir de 01/01/2027.

## 7. Keycloak (login e autorização)

- Roda na VPS, no mesmo Docker Compose, com banco e usuário próprios.
- A configuração está em `docker/keycloak/` e sobe pelo `docker-compose.yml`. **Ainda não foi testada** com um Keycloak
  real: o Docker não está instalado nesta máquina.
- O segredo de cada aplicação é gerado pelo Keycloak, na tela do client. Ele não está no arquivo.
- O client da aplicação precisa existir nos dois lados: no Keycloak e em `POST /api/v1/admin/api-clients`. Depois
  vincule as empresas em `PUT /api/v1/admin/api-clients/{id}/companies/{companyId}`.
- O primeiro administrador entra por SQL. O `external_subject` é o ID do usuário na tela do Keycloak:

```sql
INSERT INTO admin_user (id, external_subject, name, role, active, created_at, updated_at, version)
VALUES (gen_random_uuid(), 'ID-DO-USUARIO-NO-KEYCLOAK', 'Seu nome', 'FISCAL_ADMIN', true, now(), now(), 0);
```
- Em produção você vai criar: o realm `fiscalsimplify`, um client para **cada aplicação** e os usuários da
  administração e da contadora, com segundo fator (TOTP).
- [ ] Listar as aplicações que chamam a API hoje e quais empresas cada uma usa.

## 8. Chave mestra dos certificados

Ela cifra os certificados de todas as empresas. Gere uma por ambiente, no Git Bash:

```bash
openssl rand -base64 32
```

- Coloque o valor nos segredos do Railway, na variável `FISCALSIMPLIFY_CERT_MASTER_KEY`.
- Guarde uma cópia **fora do servidor**, num gerenciador de senhas com acesso de duas pessoas.
- **Se ela for perdida, os certificados não podem ser recuperados** e cada empresa terá de enviar o seu de novo.
- Para trocar: mova a chave atual para `FISCALSIMPLIFY_CERT_PREVIOUS_MASTER_KEY`, coloque a nova em
  `FISCALSIMPLIFY_CERT_MASTER_KEY` e reenvie o certificado de cada empresa. Só então apague a anterior.

## 9. Segredos atuais e contas antigas

- [ ] Os valores padrão que estão no Git parecem textos de exemplo. Confirme que nenhum deles é usado em
      homologação. Se for, troque no Railway.
- [ ] Depois do go-live: baixe todos os XML da Nuvem Fiscal **antes** de encerrar a conta. O serviço atual não
      guarda cópia.

## 10. Estrutura do banco de homologação (Fase 1)

Exporta só a estrutura, sem dados. Troque o endereço pelo do seu banco; a senha será pedida na hora:

```powershell
pg_dump --schema-only --no-owner --no-privileges -h ENDERECO -p PORTA -U USUARIO -d BANCO -f schema-homolog.sql
```

Confira se o arquivo não contém dados antes de colocá-lo no projeto.

---

## 11. Roteiro de homologação

Executado por você e pela contadora nas Fases 4 a 7. O roteiro detalhado sai com cada fase.

| # | Teste | Resultado esperado |
|---|---|---|
| 1 | Status do serviço | Serviço em operação (107) |
| 2 | Venda dentro do estado, regime normal | Autorizada (100), ICMS, IBS e CBS conferidos |
| 3 | Venda para outro estado, a contribuinte | Autorizada, operação interestadual e alíquota corretas |
| 4 | Venda para outro estado, a consumidor final | Autorizada, com DIFAL e FCP |
| 5 | Venda por empresa do Simples | Autorizada, com CSOSN e crédito corretos |
| 6 | Produto com ST | Autorizada, com base e valor de ST conferidos |
| 7 | Devolução | Autorizada, com referência à nota original |
| 8 | Dado errado de propósito | Rejeitada; corrigida e reenviada **com o mesmo número** |
| 9 | Mesmo pedido enviado duas vezes | Uma única nota |
| 10 | Produto sem regra tributária | Erro 422, sem consumir número |
| 11 | Cancelamento dentro do prazo | Cancelada, PDF com "CANCELADA" |
| 12 | Carta de correção | Registrada, vinculada à nota |
| 13 | Inutilização de número | Homologada; em AC, BA e SP, recusada e registrada internamente |
| 14 | Contingência | Autorizada pela SVC, se estiver ativa em homologação |

## 12. Entrada em produção

1. Certificado da empresa cadastrado e válido por mais de 30 dias.
2. Regras tributárias revisadas e assinadas pela contadora.
3. Próximo número definido a partir da **última nota já emitida** no sistema antigo, na mesma série. Uma série
   nova evita conflito.
4. Emissão antiga desligada para essa empresa, para não haver dois sistemas numerando.
5. Ambiente alterado para produção, com o segundo fator.
6. Primeira nota real de baixo valor, com a contadora acompanhando, conferida no Portal da NF-e.
7. Conferência diária de rejeições, notas presas e uploads pendentes na primeira semana.
8. Uma empresa por vez. A próxima só entra depois que a anterior ficar estável.

**Se algo der errado:** pare a emissão da empresa e use o emissor alternativo definido com a contadora, em outra
série, até a correção.

---

## 13. Variáveis de ambiente

Localmente ficam no `.env`, fora do Git; nos servidores, nos
segredos do Railway.

| Variável | Para que serve | Obrigatória | Exemplo | Fase |
|---|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Perfil do ambiente | Sim | `homolog,railway` | 1 |
| `DB_HOST`, `DB_PORT`, `DB_DATABASE` | Endereço do banco | Sim | `localhost`, `5432`, `altere-me` | 1 |
| `DB_USERNAME`, `DB_PASSWORD` | Acesso ao banco | Sim | `altere-me` | 1 |
| `FISCAL_IMPLIFY_API_KEY` | Chave das rotas antigas | Até a Fase 8 | `altere-me` | 1 |
| `FISCAL_IMPLIFY_WEBHOOK_SECRET` | Webhook da Nuvem Fiscal | Até a Fase 8 | `altere-me` | 1 |
| `NUVEM_CLIENT_ID`, `NUVEM_CLIENT_SECRET` | Nuvem Fiscal | Até a Fase 8 | `altere-me` | 1 |
| `FISCALSIMPLIFY_OIDC_ISSUER_URI` | Endereço do realm no Keycloak | Sim | `https://altere-me/realms/fiscalsimplify` | 2 |
| `FISCALSIMPLIFY_OIDC_AUDIENCE` | Destinatário aceito nos tokens | Sim | `fiscalsimplify-api` | 2 |
| `FISCALSIMPLIFY_CERT_MASTER_KEY` | Cifra os certificados | Sim | `altere-me` | 3 |
| `FISCALSIMPLIFY_CERT_PREVIOUS_MASTER_KEY` | Lê o que foi cifrado antes da troca | Só na troca | vazio | 3 |
| `FISCALSIMPLIFY_ADMIN_CLIENT_IDS` | Clients da administração no Keycloak | Tem padrão | `fiscalsimplify-admin` | 2 |
| `FISCALSIMPLIFY_PUBLIC_URL` | Endereço público da aplicação, com `/simplify`. Monta o link da tela | Sim, fora do perfil `dev` | `https://fiscal.suaempresa.com.br/simplify` | 1 |
| `FISCALSIMPLIFY_ADMIN_ROLE` | Perfil de administrador no Keycloak | Tem padrão | `fiscal-admin` | 2 |
| `FISCALSIMPLIFY_STORAGE_TYPE` | `LOCAL` (disco) ou `R2`. No Railway só `R2` é aceito | Sim, no Railway | `R2` | 3 |
| `FISCALSIMPLIFY_R2_ACCOUNT_ID` | Conta Cloudflare | Sim | `altere-me` | 3 |
| `FISCALSIMPLIFY_R2_ACCESS_KEY_ID` | Acesso ao R2 | Sim | `altere-me` | 3 |
| `FISCALSIMPLIFY_R2_SECRET_ACCESS_KEY` | Segredo do R2 | Sim | `altere-me` | 3 |
| `FISCALSIMPLIFY_R2_BUCKET` | Bucket do ambiente | Sim | `fiscalsimplify-homolog` | 3 |
| `FISCALSIMPLIFY_TECH_CNPJ` | CNPJ do responsável técnico. Vazio: o grupo não vai na nota | Recomendada | `altere-me` | 5 |
| `FISCALSIMPLIFY_TECH_CONTACT` | Nome do contato | Sim | `altere-me` | 5 |
| `FISCALSIMPLIFY_TECH_EMAIL` | E-mail do contato | Sim | `altere-me` | 5 |
| `FISCALSIMPLIFY_TECH_PHONE` | Telefone do contato | Sim | `altere-me` | 5 |
| `FISCALSIMPLIFY_CSRT_ID`, `FISCALSIMPLIFY_CSRT_VALUE` | CSRT por estado | Só onde a UF exige | `altere-me` | 5 |
