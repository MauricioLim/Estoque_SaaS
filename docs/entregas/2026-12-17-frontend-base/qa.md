# QA: APROVADO (com 3 bugs leves)

QA da Entrega 2 (frontend base), branch `feature/frontend-base`, em 2026-12-17. Nenhum critério de aceite falhou. Não há bug bloqueante nem grave.

## Como foi testado
- **Suítes:** backend e front rodados antes e depois dos testes novos.
- **API:** subi a API com `mvnw spring-boot:run`, sem `CORS_ALLOWED_ORIGINS`, e o banco do `docker compose` que já estava no ar.
  - Testei por HTTP com `Origin: http://localhost:5173`, usando curl e scripts Node (`fetch`).
  - Usei duas empresas e só e-mails `@exemplo.test`.
- **Front:** `npm run dev` (5173) e `npm run preview` (4173).
- **Navegador real:** rodei os fluxos no Microsoft Edge headless, controlado pelo DevTools Protocol a partir de um script Node, sem nenhuma dependência nova. A tela foi emulada em 360x800 (`mobile: true`). Onde a tabela diz "passou no navegador", o teste foi executado nesse Edge. Limites:
  - não é um celular físico;
  - o "toque" é `element.click()`;
  - "duplo toque" são dois `click()` seguidos, no mesmo tique, antes de a tela ser redesenhada;
  - "sem internet" foi simulado bloqueando as URLs da API (`Network.setBlockedURLs`);
  - "fechar e reabrir" foi uma recarga completa no mesmo perfil;
  - para os casos de 409 e 403 vindos da API, a resposta foi trocada por `Fetch.fulfillRequest`.
- **Segunda API (porta 8081):** subi uma segunda instância para provar a variável de CORS (lista com espaço, `*` e lista vazia). Já está encerrada.
- **Encerramento:** ao final, parei só os processos que iniciei. As portas 8080, 8081, 5173, 4173 e 9333 ficaram livres, e nenhum volume foi tocado.

## Critérios de aceite

| CA | Status | Evidência |
|---|---|---|
| CA1 | passou no navegador e por HTTP | Criar conta leva a `/` com "Mercadinho São João Ltda ..." e "Olá, Maria Dona.". Por HTTP: `201`, e `/api/me` devolve empresa e nome com acento e `&` |
| CA2 | passou no navegador | Depois da recarga completa, continua em `/` com o nome da empresa. O processo do navegador não foi reiniciado |
| CA3 | passou por HTTP e no navegador | Por HTTP: e-mail repetido em maiúsculas e com espaços dá `409 "E-mail já cadastrado"`, e a contagem de `empresa` no banco ficou 25 → 25. No navegador: "E-mail já cadastrado" com o link "Entrar" ao lado do campo |
| CA4 | passou no navegador | "Informe o nome da empresa" e "A senha deve ter de 8 a 72 caracteres" ao lado dos campos, nenhuma requisição à API e foco no primeiro campo com erro |
| CA5 | passou no navegador | Dois cliques geram 1 `POST /api/auth/cadastro`. Cai em `/`, sem "E-mail já cadastrado" |
| CA6 | passou no navegador e por HTTP | DONO e FUNCIONARIO entram e veem o nome da própria empresa |
| CA7 | passou no navegador e por HTTP | Senha errada mostra "E-mail ou senha inválidos", com e-mail e senha preenchidos, em `/login`. Por HTTP, e-mail inexistente e usuário desativado dão `401` com a mesma mensagem. No navegador, o desativado também (passo do CA16) |
| CA8 | passou no navegador | "Informe o e-mail" ao lado do campo e nenhuma requisição |
| CA9 | passou no navegador | "Sair" leva a `/login` e apaga `validade.token`. Depois da recarga, continua em `/login` |
| CA10 | passou no navegador | `history.back()` duas vezes e `/usuarios` digitado mantêm em `/login`, sem nome, empresa ou funcionário na tela |
| CA11 | passou no navegador | O DONO vê "Usuários" e "Sair" |
| CA12 | passou no navegador | O FUNCIONARIO vê empresa, nome e "Sair", sem link "Usuários" |
| CA13 | passou no navegador (API bloqueada) | Ao abrir com a API inacessível: "Sem conexão. Verifique a internet e tente de novo.", com "Tentar de novo" e "Sair", e o token mantido. Ao liberar a API e tentar de novo, volta à tela sem pedir login |
| CA14 | passou no navegador | Logado, `/login`, `/criar-conta` e `/nao-existe` levam a `/` |
| CA15 | passou no navegador e por HTTP | Com token inválido no `localStorage`, abrir `/usuarios` leva a `/login` com "Sua sessão terminou. Entre novamente.". Com o token trocado e a lista aberta, tocar em "Reativar" faz o mesmo. Por HTTP, um JWT **vencido**, assinado com o segredo de desenvolvimento, dá `401` com corpo vazio e com `Access-Control-Allow-Origin` |
| CA16 | passou no navegador | O DONO desativa o funcionário. Quando o funcionário volta ao início, vai para `/login` com o aviso e o token é apagado. Ao tentar entrar de novo, vê "E-mail ou senha inválidos" |
| CA17 | passou no navegador | 401 com corpo vazio (token adulterado) e 401 com mensagem (`"Sessão inválida. Faça login novamente."`, de funcionário desativado) têm o mesmo resultado. Também é coberto por `cliente.test.ts` |
| CA18 | passou no navegador | 3 cartões: "Maria Dona, Dono, Ativo", "João Funcionário, Funcionário, Ativo" e "`<b>Ana</b>...`, Funcionário, Inativo" |
| CA19 | passou no navegador | Só o dono, sem botão "Desativar", com "Você ainda não cadastrou funcionários" e "Cadastrar funcionário" |
| CA20 | passou no navegador e por HTTP | `/usuarios` e `/usuarios/novo` mostram "Você não tem permissão para acessar esta tela" e "Voltar para o início", sem `GET /api/usuarios` e sem dados. O funcionário continua logado. Por HTTP: `403` com cabeçalho CORS |
| CA21 | passou por HTTP | A lista de A não tem ninguém de B, e a de B só tem B. O dono de B desativando ou reativando um usuário de A recebe `404 "Usuário não encontrado"` |
| CA22 | passou no navegador | O nome aparece literal no `textContent`, sem `<b>` nem `<script>` no DOM e sem diálogo de alerta. A confirmação de desativar mostra o texto puro |
| CA23 | passou no navegador | Volta para `/usuarios` com "Funcionário cadastrado. Passe o e-mail e a senha para ele.", sem a senha na tela. Ao recarregar, o aviso some |
| CA24 | passou no navegador (mesmo navegador, depois de sair) | O funcionário entra e vê a empresa do dono, sem "Usuários". Não foi testado num segundo navegador simultâneo |
| CA25 | passou no navegador | `"  FUNC...@EXEMPLO.TEST "` mostra "E-mail já cadastrado" no campo, com nome e senha mantidos. A lista continua com 3 |
| CA26 | passou no navegador | Dois cliques geram 1 `POST /api/usuarios`, sem erro de duplicado. Por HTTP, dois POST **simultâneos** sem a trava do front dão `201` e `409 "Conflito com dados existentes"`, que o front mostra como "E-mail já cadastrado" (RN16) |
| CA27 | passou no navegador (API bloqueada) | "Sem conexão..." no topo, dados mantidos. Depois de liberar a API, 1,5 s sem tocar em nada: nada foi criado e o usuário continua logado |
| CA28 | passou no navegador | Um `confirm` com "Desativar João Funcionário? Essa pessoa não vai mais conseguir entrar no sistema. Você pode reativar depois." |
| CA29 | passou no navegador | Ao confirmar, ele fica Inativo, com "Reativar". O login dele dá `401 "E-mail ou senha inválidos"` |
| CA30 | passou no navegador | Ao cancelar, não sai nenhum POST, ele continua Ativo e os botões são liberados |
| CA31 | passou no navegador | "Reativar" não abre diálogo, ele volta a Ativo e entra com a senha antiga (`200`) |
| CA32 | passou no navegador | Dois cliques em Desativar geram 1 diálogo e 1 POST, seguido de GET. Dois cliques em Reativar geram 1 POST, seguido de GET |
| CA33 | passou por HTTP | Devolve `campos` com `nomeEmpresa` "Informe o nome da empresa", `email` "E-mail inválido" e `senha` "A senha deve ter de 8 a 72 caracteres" |
| CA34 | passou por HTTP | Criar funcionário inválido lista `nome`, `email` e `senha`. Login vazio lista `email` e `senha`, em português |
| CA35 | passou por HTTP | A senha não volta na resposta, com 7 caracteres, 73 ASCII e 37 "ç" (este último com a mensagem de bytes) |
| CA36 | passou por HTTP | Corpo `{`, corpo vazio e tipo errado num campo (`"email":[...]`) dão "Não foi possível ler os dados enviados.", sem `campos` |
| CA37 | passou no navegador | `qa@b..c` passa na validação do front, e a API recusa. "E-mail inválido" aparece ao lado do e-mail, e os outros campos são mantidos. Não precisou de breakpoint |
| CA38 | passou | `mvnw clean test`: os 118 testes existentes passam (ver Testes) |
| CA39 | adiado (Entrega 11) | Só o build foi conferido: `dist/manifest.webmanifest` com "Validade", standalone e pt-BR, e os ícones 192x192, 512x512, maskable 512x512 e apple 180x180. Nenhum `serviceWorker` no bundle nem em `src/` |
| CA40 | passou no navegador (360 px emulado) | `scrollWidth <= innerWidth` em `/login` (com e sem aviso), `/criar-conta` (com erros, "Mostrar" e nome de 167 caracteres sem espaço), `/`, `/usuarios` (com nome e e-mail longos sem espaço) e `/usuarios/novo` (com erros). Botões e links-botão com 44 px |
| CA43 | passou no navegador | Todo o roteiro rodou a partir de `http://localhost:5173` com a API na 8080, incluindo os preflights de desativar e reativar, sem falha de CORS |
| CA44 | passou por HTTP | `Origin: http://malicioso.exemplo` e `Origin: null` dão `403` sem `Access-Control-Allow-Origin`, no preflight e na chamada real. Nenhuma resposta traz `*`. A API não sobe com `CORS_ALLOWED_ORIGINS='*'` nem com o valor vazio (mensagem clara) |
| CA45 | passou por HTTP | Sem a variável, `http://localhost:5173` é aceita. Com `'http://localhost:5173, http://localhost:4173'` (com espaço), as duas são aceitas e `localhost:3000` é recusada |
| CA46 | parcial | Segui o README nesta máquina: banco, API, `npm run dev` e `npm run build` funcionaram. Não verifiquei a "máquina sem nada rodando" (o banco já estava no ar), nem a abertura no celular pela rede |

Itens do roteiro-manual além dos CAs, executados no navegador:
- validação local do novo usuário (3 erros, nenhuma requisição);
- foco no primeiro erro;
- "Mostrar senha";
- `inputmode`/`autocapitalize`/`type` do e-mail;
- só `validade.token` no storage;
- o aviso de cadastro não volta ao recarregar;
- 409 do dono, via resposta trocada: a mensagem da API aparece no topo e a lista é recarregada;
- 403 da API na lista, via resposta trocada: "sem permissão", sem dados, e a sessão continua;
- sem conexão em `/usuarios` e no Início com o app já carregado, com "Tentar de novo" e "Sair";
- RN7: depois do aviso de sessão, entrar de novo leva a `/` e o aviso some;
- os nomes acessíveis "Desativar {nome}" e "Reativar {nome}" funcionam: os cliques do script usaram esses `aria-label`.

## Bugs

### B1 [LEVE] Com o armazenamento bloqueado, o login fica impossível e a mensagem não explica o motivo
- **Onde:** `frontend/src/sessao/armazenamento.ts:15`. `gravarToken` não tem try/catch, ao contrário de `lerToken` e `apagarToken`.
- **Passos para reproduzir** (executados no Edge, com `Storage.prototype.setItem` lançando `SecurityError`, como faz o navegador com cookies e dados de site bloqueados):
  1. Em `/login`, entre com dados corretos.
  2. Em `/criar-conta`, crie uma conta nova e toque em "Criar conta" duas vezes, em momentos separados.
- **Esperado:** uma mensagem que diga que o navegador está bloqueando o armazenamento do site, sem criar conta "fantasma" sem aviso.
- **Aconteceu:**
  - Ao entrar: "Não foi possível concluir. Tente de novo." O botão é liberado, e a mensagem é a mesma a cada tentativa.
  - Ao criar conta, primeiro envio: a empresa **é criada no servidor**, mas a tela mostra "Não foi possível concluir. Tente de novo.".
  - Segundo envio: "E-mail já cadastrado" com o link "Entrar", que também não funciona.
- **Sobre o achado do ADR:** a exceção **não** escapa sem tratamento. `entrar(token)` está dentro do `try` das telas, então ela vira o erro genérico. Não há tela branca nem erro no console.
- **Gravidade:** LEVE. Afeta só navegadores com armazenamento bloqueado, que hoje não teriam sessão de qualquer forma, porque `lerToken` devolve `null` e cada chamada encerraria a sessão. Só pôr try/catch em `gravarToken` não resolve: a sessão cairia logo depois com "Sua sessão terminou". A correção precisa de uma mensagem específica.
- **Responsável:** dev-frontend
- **Teste:** `frontend/src/sessao/armazenamento.test.ts`, teste "BUG B1". **Falha hoje** e fica no projeto. Se a correção escolher outro desenho (por exemplo, devolver um booleano), ajuste o teste à forma escolhida, mantendo a intenção.

### B2 [LEVE, já existia antes] 400 de id não numérico no caminho repete o valor e vem em inglês
- **Passos para reproduzir:** `POST /api/usuarios/valor-enviado-qa/desativar` com o token do DONO.
- **Esperado:** de acordo com a RN32 ("A resposta de erro nunca repete o valor enviado") e a RN30 (texto geral em português), um 400 em português sem o valor.
- **Aconteceu:** `{"detail":"Failed to convert 'id' with value: 'valor-enviado-qa'","status":400,"title":"Bad Request"}`. O 415 (Content-Type errado) também vem em inglês e repete o tipo enviado.
- **Por que não reprovei:**
  - o valor é um trecho da URL montado por quem chama, não um campo do corpo;
  - não é senha;
  - o front nunca gera essa URL (os ids vêm da lista, com `encodeURIComponent`);
  - o comportamento já existia antes da branch (a revisão de segurança o deixou em "não verificado").

  Se o dono ler a RN32 ao pé da letra para toda resposta de erro, este bug passa a ser motivo de reprovação.
- **Responsável:** dev-backend (sobrescrever `handleTypeMismatch`/`handleExceptionInternal` no `ApiExceptionHandler`)
- **Teste:** `backend/src/test/java/com/saas/validade/compartilhado/erro/ErroSemEcoDoValorIntegrationTest.java`. **Falha hoje** e fica no projeto.

### B3 [LEVE] Erro ao carregar a lista de usuários deixa a tela sem saída
- **Onde:** `frontend/src/telas/Usuarios.tsx:136-142`. O estado `erro` da `ListaUsuarios` renderiza `SemConexao` sem `aoSair` e sem link "Voltar para o início".
- **Passos para reproduzir** (verificado no código, não executado): com `/api/me` respondendo, faça o `GET /api/usuarios` falhar (sem conexão só nessa chamada, ou um 500).
- **Esperado:** junto com "Tentar de novo", uma saída, como já existe na `RotaPrivada` e no Início ("Sair") e no `SemPermissao` ("Voltar para o início").
- **Aconteceu:** só "Tentar de novo". A pessoa depende do botão voltar do navegador. Quando o app é aberto direto em `/usuarios` sem conexão, quem responde é a `RotaPrivada`, que tem "Sair", e esse caso passou no navegador.
- **Responsável:** dev-frontend

## Observações (não são bugs desta spec)
- **Troca de conta em outra aba:** se a aba 1 está aberta como DONO da empresa A e a aba 2 sai e entra como outra conta, a aba 1 continua mostrando os dados de A em memória até a próxima chamada. A partir daí, usa o token novo; a API isola e responde 404 ou 403. Não há vazamento pela API. O plano descartou de propósito escutar o evento `storage`. Verificado no código.
- **NBSP no nome:** o front diz "Informe o nome", e a API, "O nome tem caracteres inválidos". Os dois recusam.
- **`npm run preview` roda na 4173**, que não está no CORS padrão. O preflight da 4173 dá `403`, e o app mostraria "Sem conexão". O README não fala do preview. Se ele for usado para testar o build, documente `CORS_ALLOWED_ORIGINS=http://localhost:5173,http://localhost:4173`.
- **Validação de e-mail do front mais frouxa que a da API** (`a@b..c`, `.a@b.com`, `a@-b.com` passam no front): é o que o plano prevê. A API decide, e o erro aparece no campo (CA37).
- **Curl do Git Bash no Windows não manda UTF-8** em argumentos com acento, e a API responde "Não foi possível ler os dados enviados.". Não é bug da API: pelo Node, com UTF-8, tudo funciona. Vale saber ao testar pelo terminal.

## Testes automatizados

| Comando | Resultado |
|---|---|
| `cd backend && ./mvnw clean test`, antes dos testes novos | `Tests run: 118, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS |
| `cd backend && ./mvnw clean test`, com os testes novos | `Tests run: 126, Failures: 1, Errors: 0, Skipped: 0`, BUILD FAILURE. A falha é só `ErroSemEcoDoValorIntegrationTest` (B2, intencional) |
| `cd frontend && npm test`, antes | `Tests 25 passed (25)` |
| `cd frontend && npm test`, com os testes novos | `Tests 1 failed / 46 passed (47)`. A falha é só "BUG B1" em `armazenamento.test.ts` (intencional) |
| `cd frontend && npm run build`, antes e depois | ok (`tsc -b && vite build`, 114 módulos) |

**Testes novos (não commitados):**
- `backend/src/test/java/com/saas/validade/compartilhado/seguranca/CorsRespostasDeErroIntegrationTest.java` (7 testes, passam). Garante `Access-Control-Allow-Origin` nas respostas de erro de que o front depende:
  - 401 com corpo vazio (token adulterado);
  - 401 sem token;
  - 401 com mensagem (funcionário desativado);
  - 403 do FUNCIONARIO em `/api/usuarios`;
  - 401 de login errado;
  - 400 de validação (`qa@b..c`);
  - 409 de e-mail repetido.

  Sem esse cabeçalho, o navegador transformaria esses erros em "Sem conexão".
- `backend/src/test/java/com/saas/validade/compartilhado/erro/ErroSemEcoDoValorIntegrationTest.java` (1 teste, **falha hoje**, B2).
- `frontend/src/validacao.test.ts` (18 testes, passam). Cobre a RN17, com as bordas conferidas contra a API:
  - 150 e 151 caracteres, com espaços das pontas contando;
  - emoji conta 2;
  - invisíveis e caracteres de controle;
  - e-mail com 254 e 255 caracteres e e-mail aparado;
  - senha de 7, 8, 72 e 73 caracteres, e 36 e 37 "ç";
  - CA4, CA8 e o formulário de novo usuário vazio.
- `frontend/src/sessao/armazenamento.test.ts` (4 testes: 3 passam e 1 **falha hoje**, o B1). Cobre só a chave `validade.token`, o token vazio como sem sessão, e ler e apagar sem lançar com o armazenamento bloqueado.

Os scripts de QA ao vivo (HTTP e navegador headless) ficaram fora do projeto, no scratchpad da sessão. Eles exigem API e front no ar, por isso não entraram na suíte.

## Não testado
- **Celular físico:** Android e iPhone, teclado de e-mail real, toque real, "Adicionar à tela inicial" e a abertura pela rede local (CA39 e a parte de celular do CA46).
- **Fechar e reabrir o processo do navegador:** só testei a recarga no mesmo perfil.
- **Modo offline real:** a falta de rede foi simulada bloqueando só a API. O tempo limite de 20 s não foi exercitado ao vivo; está coberto pelo teste unitário existente.
- **Segundo navegador simultâneo** para o CA24, e a observação sobre abas.
- **CA46 numa máquina limpa.**
- **Leitor de tela real e navegação por Tab.** Foco e `aria-label` foram conferidos indiretamente.
- **O B3 em execução** (só verificado no código).

## Reteste da rodada 1

Reteste em 2026-12-17 da rodada de correção 1 (commits `e915179` e `e29b4aa`), branch `feature/frontend-base`.
- **API:** `mvnw spring-boot:run` na 8080, com o banco do `docker compose` que já estava no ar.
- **Front:** `npm run dev` na 5173.
- **Navegador:** Edge headless via DevTools Protocol, em 360x800, com os mesmos limites descritos no início deste relatório.
- **Dados:** só fictícios, com e-mails `@exemplo.test`.

**Veredito: APROVADO.** Os três bugs foram corrigidos e verificados em execução. A regressão passou, e não há bug novo.

### Status dos bugs

| Bug | Status | Como testei | Resultado real |
|---|---|---|---|
| B1 | **corrigido** | No navegador, com `Storage.prototype.setItem` lançando `SecurityError` (injetado antes de carregar a página), criei a conta com dois cliques em "Criar conta" | Cai em `/` com "Padaria Bloqueio Ação ..." e "Olá, Bia Dona.". Houve 1 `POST /api/auth/cadastro`, sem "E-mail já cadastrado" e sem o erro genérico. Nada foi gravado no `localStorage` |
| B1, sessão em memória | ok | Na mesma aba, só pela navegação interna: abri Usuários, cadastrei um funcionário, desativei, saí e entrei de novo pelo login | Tudo funcionou. Depois de "Sair", o voltar do navegador fica em `/login` sem dados |
| B1, recarga | como desenhado | Recarreguei com o armazenamento bloqueado | Volta a `/login` sem tela branca e sem o aviso "Sua sessão terminou" |
| B1, `window.localStorage` inacessível | ok | Fiz o getter de `localStorage` lançar, como no Chrome com dados de site bloqueados | Cria a conta, cai no início, a lista abre e "Sair" leva a `/login` (3 rodadas) |
| B2 | **corrigido** | Por HTTP, com `Origin: http://localhost:5173` e token de DONO. Ver os casos abaixo | Todos em português, sem repetir o valor e com `Access-Control-Allow-Origin` |
| B3 | **corrigido** | No navegador, deixei `/api/me` responder e interceptei só `GET /api/usuarios` (`Fetch.failRequest` para simular falta de conexão, e resposta 500) | Ver os casos abaixo |
| S12 | ok | Abri `/usuarios/novo` no navegador | A "Senha inicial" tem `autocomplete="off"` |
| S11 | ok | Rodei `git check-ignore` | `.env.local`, `.env.production` e `backend/.env.prod` são ignorados. `.env.example` não é |

Casos do B2:
- **Id não numérico** (`/api/usuarios/valor-enviado-qa/desativar`): 400 com `"Parâmetro inválido."`.
- **Id com acento e `<script>`, e id maior que o Long:** 400 com `"Parâmetro inválido."`.
- **Content-Type errado:** 415 com `"Formato de dados não suportado. Envie JSON."`.
- **Método errado (`DELETE /api/me`):** 405 com `"Método não permitido para este endereço."` e o cabeçalho `Allow: GET` mantido.
- **Rota inexistente:** 404 com `"Recurso não encontrado."`. Sem token, a mesma rota dá 401, então o mapa de rotas não vaza.
- **Accept impossível:** 406 com `"Formato de resposta não suportado."`.
- **Erros de domínio intactos:**
  - 404 "Usuário não encontrado" (inclusive com id `-1`);
  - 409 "E-mail já cadastrado";
  - 401 "E-mail ou senha inválidos";
  - 400 com `campos`;
  - 400 "Não foi possível ler os dados enviados.";
  - 401 sem token, com corpo vazio.

Casos do B3:
- **Sem conexão, entrando pela navegação interna:** "Sem conexão. Verifique a internet e tente de novo.", com "Tentar de novo", "Sair" e "Voltar para o início". O caminho continua em `/usuarios`, então o erro vem da lista, não da `RotaPrivada`. Sem rolagem horizontal e com botões de pelo menos 44 px.
- **"Voltar para o início":** leva a `/`, ainda logado.
- **500 abrindo `/usuarios` direto:** "Não foi possível concluir. Tente de novo.", com as mesmas três saídas.
- **"Tentar de novo", depois de a API voltar:** carrega a lista.
- **"Sair":** leva a `/login` e apaga o token.

### Regressão
- **HTTP** (`qa2.mjs`, o mesmo roteiro da primeira rodada): `falhas=0`. Cobre:
  - criar conta (com acento e `&`) e e-mail repetido 409, sem empresa nova;
  - `/api/me`, isolamento A/B (404 entre empresas) e 403 do FUNCIONARIO, com CORS;
  - criar, desativar e reativar usuário, inclusive desativar duas vezes ao mesmo tempo;
  - dois POST simultâneos (201 e 409);
  - login (senha errada, inexistente e desativado);
  - 401 com corpo vazio e com CORS;
  - CA33 a CA36;
  - CORS (CA43 a CA45: origem estranha e `null` recusadas, preflight da origem padrão aceito).
- **Navegador** (`navegador.mjs`, o mesmo roteiro da primeira rodada): **70 de 70 verificações OK**. Cobre CA1 a CA32, CA37 e CA40:
  - criar conta, login, início e sair;
  - usuários: criar, desativar, reativar e cancelar, com clique duplo;
  - 401 leva ao login com "Sua sessão terminou. Entre novamente.";
  - 400 com campos, 403 e 409.

  O script terminou com um "ERRO" no bloco final de diagnóstico do B1: esse bloco esperava continuar em `/login` com o botão de envio, mas agora o login com armazenamento bloqueado leva a `/`. É a correção funcionando, não regressão.
- **Falso alarme do meu script:** no primeiro roteiro do B1, o caso com `localStorage` inacessível deu um FAIL em "Sair". O script clicou enquanto o Início ainda mostrava "Carregando...". Com espera pelo botão, passou nas 3 rodadas.

### Comandos

| Comando | Resultado real |
|---|---|
| `cd backend && ./mvnw clean test` | `Tests run: 133, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS. Inclui `ErroSemEcoDoValorIntegrationTest`, que falhava na primeira rodada (B2) |
| `cd frontend && npm test`, antes do teste novo | `Test Files 5 passed (5)`, `Tests 49 passed (49)` |
| `cd frontend && npm test`, com o teste novo | `Test Files 6 passed (6)`, `Tests 52 passed (52)` |
| `cd frontend && npm run build` | ok: 114 módulos, `dist/assets/index-*.js` com 275,54 kB |

**Teste novo (não commitado):** `frontend/src/componentes/SemConexao.test.tsx`, com 3 testes, que passam. É a regressão do B3:
- com `aoSair` e `linkInicio`, aparecem "Tentar de novo", "Sair" e o link "Voltar para o início" (`href="/"`);
- a mensagem própria substitui a de sem conexão;
- sem as opções, não aparecem saídas a mais.

Não há teste de bug falhando nesta rodada.

### Bugs novos
Nenhum.

### Observações (não são bugs)
- **`title` em inglês:** os erros do framework mantêm o `title` padrão do HTTP ("Bad Request", "Not Found", "Method Not Allowed" etc.), como os erros de domínio já faziam antes. O front usa só o `detail`, que agora está em português. Se a RN30 valer também para o `title`, é um ajuste pequeno no `handleExceptionInternal`.
- **Token antigo em escrita bloqueada:** se a escrita falhar mas um token antigo continuar legível no `localStorage`, `lerToken` prefere o antigo ao de memória. Não encontrei como chegar nesse estado pela interface: com um token guardado, `/login` redireciona ao início, e um token inválido é apagado pelo 401, porque `removeItem` funciona com a cota cheia. Verifiquei no código; não executei.

### Não testado nesta rodada
- **Celular físico e cookies bloqueados de verdade** nas configurações do navegador. O bloqueio foi simulado por script injetado.
- **Navegação privada do Safari.**
- **415, 405 e 406 pelo front:** o front não gera essas chamadas.

### Encerramento
- Parei só a API (PID 19256) e o Vite (PID 17608) que iniciei. O Edge headless foi fechado pelos próprios scripts.
- As portas 8080, 5173, 4173 e 9333 ficaram livres.
- O container `validade-db-1` continua no ar, e nenhum volume foi tocado.
