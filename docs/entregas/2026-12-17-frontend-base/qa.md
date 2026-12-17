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
