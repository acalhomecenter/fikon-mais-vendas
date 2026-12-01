# Fikon+ Vendas (fikon-vendas-novo)

App Android (Java, Gradle/AGP 8.1, minSdk 21) dos consultores da Acal. É um clone do app
"consultores" (que falava com a **ApiGemco**, sistema antigo) em migração para o ERP **Fikon**.
Responder sempre em **português do Brasil**.

- Repositório: `github.com/acalhomecenter/fikon-mais-vendas`, branch `main`.
- Documentação da API Fikon: `../app-fikon-api (1).html` (as rotas ficam no `<script>`, array `ROTAS`).
- O app `../consultores` é só referência; não alterar.

## Ambientes (base URL)

| Base | Selo no login | Rotas publicadas |
|---|---|---|
| `https://acal.fikon.com.br` (produção, ativa no `LoginActivity.BASE_URL_FIKON`) | P | só login, cliente, preço/cupom, recurso |
| `https://dacal.fikon.com.br` (homologação) | D | idem acal |
| `https://dfikon.fikon.com.br` (`FikonApiClient.DEFAULT_BASE_URL`) | — | todas as 29 da documentação |

**Orçamento, pedidos, condições de pagamento, frete, contatos e validação de estoque dão 404 na
acal/dacal** (confirmado em 18/11/2026). O usuário pediu aos responsáveis para publicar
o `9701 Rotas App Fikon.ijs` no ambiente correto. Até lá o fechamento de orçamento falha nessas bases.

## Arquitetura da integração

- `helper/FikonApiClient` — Retrofit (`service/ApiFikon`), token Bearer e loja salvos em
  `SharedPreferences "usuario.salvo"`; login, cliente, CEP, contatos, recurso; mapeamentos
  Fikon ↔ modelos antigos (`Cliente`, `Enderecos`, `ProdutoGemco`).
- `helper/FikonVendasClient` — orçamento, pedido (transformar/gravar/aprovar), condições,
  promoção (`preco/promocao`), cupom (`preco/cupom` + `confirmar`). `ativo()` = há sessão Fikon.
- `FikonApp` (Application, no manifest) dá Context aos helpers antigos criados sem Context.
- Os helpers antigos (`ClienteHelper`, `OrcamentoHelper`, `PedidosHelper`, `LoginHelper`) têm
  um desvio no início de cada método: com sessão Fikon chamam o cliente Fikon, senão ApiGemco.
- `helper/FikonPagamentoDialog` substitui o `PopupFormaPgto` (escolha de parcelas da condição Fikon).
- `helper/UiFormat` — CPF/CNPJ formatado sem quebrar e selos de status das listas.

## Regras e armadilhas já descobertas

- Login Fikon devolve **HTTP 200 mesmo com senha errada**: checar `dados.token`.
- Login só aceita `tipo_usuario` "Vendedores"/"Consultores do Sistema" (Splash: só "Vendedores").
  Usuário "Administrador" vem como "Pessoas" e sem loja → recusado.
- Código Fikon do vendedor (ex.: `V0042`) fica em `codigoFikon`; `codigo` guarda só dígitos
  (≈26 telas fazem `Integer.parseInt(usuarioLogado.get("codigo"))`). Login grava via `SalvarUsuarioFikon`.
- `GET cliente` sempre com `classe=-2007889000` (`FikonApiClient.CLASSE_CLIENTE`); busca por
  CPF/CNPJ ou código (não por nome). Carteira do consultor: sem rota (lista vazia).
- `GET recurso` sempre com `trazerFiscal=false` (pedido do usuário).
- Telas antigas chamam `equals()/substring()/format()` direto nos campos: todo campo de
  `Cliente`/`Enderecos` vindo da Fikon tem de ser texto vazio/zero, nunca null.
  Teste: `app/src/test/.../FikonClienteMappingTest` (usa o JSON real da Fikon).
- Natureza jurídica pela `classe` ("Pessoa Fisica/Juridica"); `Codcli` = chave quando o código tem letras.
- Telefone `"085 4932016"` → DDD 85 / 4932016 (`splitPhone`).
- Condições (`pedidos/pesquisarCondicoes`): `nome` vem null; descrição em `codigo`; o tipo vem em
  `tipoDeDocumento[0]` com `codigo` (DH/BO/...) e `nome`; a chave do tipo vem como texto.
  No select aparece "nome do tipo - chave" (ex.: "Boleto - 280003", `FikonCondPagamento`).
- Parcelas: entre `numParcelas.minimo` e `maximo`, e o máximo cai para
  `floor(total / valorMinimoDaParcela)` (`FikonCondicao.validarParcelas`). Erro em vermelho no campo,
  ajuda com a faixa permitida; o Finalizar valida todos os campos de uma vez. Teste: `FikonCondicaoTest`.
- Pagamento: `chaveCondNeg` = chave da condição; `tipo` = `tipoDeDocumento[0].codigo`.
  Serviços adicionais entram no `frete`.
- Preço "a prazo"/Preco2/condição "01" são regras do sistema antigo: desligadas com sessão Fikon.
- Fechamento do orçamento: fases da obra, especificadores, serviços de frete e Credz (ApiGemco)
  removidos dos campos; fase ficou opcional.

## Segredos

- Chave Azure: `local.properties` → `azure.storage.key` (ou env `AZURE_STORAGE_KEY`) → `BuildConfig`.
  Nunca versionar. APK/AAB e `app/debug|release` estão no `.gitignore`.
- `PROMO_TOKEN` foi removido do código mas está no histórico do GitHub: **precisa ser revogado**.
  O `ApiGemco.token` também está versionado.

## Visual (redesign)

- Paleta em `values/colors_blue_light_blue.xml` (nomes antigos mantidos), temas em `styles.xml`,
  componentes em `values/home_styles.xml` (estilos `Fikon.*`; filhos com `parent="Fikon"` para
  **não herdar `clickable`** do cartão).
- Regra: mudar aparência sem mudar IDs, tipos de view, fluxos e validações.
- Logo: `drawable/logo_fikon*.xml` (vetor do SVG); ícone: `ic_launcher_fikon_foreground` + PNGs.
- Feito: login, home, listas de clientes/orçamentos/pedidos. Pendente: popups, telas de
  lançamento (orçamento/pedido) e formulários de cadastro.

## Build, testes e prévia

```bash
./gradlew :app:assembleDebug --offline
./gradlew :app:testDebugUnitTest --tests "br.com.acalfortaleza.fikonmais.FikonClienteMappingTest" --offline
```

- Prévia sem login (só debug): `DebugPreviewActivity`, `--es tela home|clientes|orcamentos|pedidos`.
- O AVD do usuário (`Medium_Phone_API_36.1`) está sem espaço: para prints, criar um AVD
  temporário copiando `~/.android/avd/Medium_Phone.avd/config.ini` com `disk.dataPartition.size=6G`,
  rodar com `-no-window -gpu swiftshader_indirect` e apagar no fim. Conceder `CAMERA` via `pm grant`.
- Commits em português, terminando com a linha `Co-Authored-By` da sessão. Push só quando pedido.

## Pendências conhecidas

- Rotas da Fikon na acal/dacal (bloqueia orçamento/pedido nessas bases).
- Sem rota: busca por nome, carteira, crédito/histórico de compras, lista de pedidos por período,
  serviços de frete, fases/especificadores, mídias.
- Ainda na ApiGemco no pedido: política de desconto, PIX/links FixPay, status e estoque no lançamento.
- Tela de contatos: Fikon só inclui (sem alterar/excluir); validação de e-mail ainda é ApiGemco.
