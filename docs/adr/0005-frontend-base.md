# ADR 0005: Base do frontend (site responsivo, token no navegador, erros e CORS)

**Data:** 2026-12-17
**Status:** aceita

## Contexto
A entrega "frontend base" (`docs/entregas/2026-12-17-frontend-base/`) cria o primeiro front, em `frontend/`, com React + Vite + TypeScript: criar conta, login, início e gestão de usuários. O uso principal é pelo celular, no balcão ou no depósito, e a dupla tem pouco tempo para manter código e dependências.

Era preciso decidir: se o site funciona offline; onde guardar o token; como o front reage a sessão expirada; em que formato a API devolve erro de validação; de que origens a API aceita chamadas do navegador; e quantas bibliotecas entram.

## Decisão
1. **Site responsivo com manifest, sem service worker.** `public/manifest.webmanifest` ("Validade", `lang` pt-BR, `display` standalone, `theme_color` #1f7a3d, ícones 192, 512 e maskable 512) permite o atalho na tela inicial. Não há service worker nem `vite-plugin-pwa`: sem modo offline, e sem bugs de cache difíceis de depurar. A câmera para código de barras funciona num site comum em HTTPS.
2. **Token só no `localStorage`, na chave `validade.token`** (`src/sessao/armazenamento.ts`). Só a string do token é guardada, para a sessão sobreviver ao fechar o navegador. Nome, e-mail, empresa e papel ficam só em memória e vêm do `GET /api/me`, nunca da decodificação do JWT. Ao sair, o token é apagado e os dados em memória são zerados.
   - **Risco:** um XSS conseguiria ler o token e usá-lo até expirar (8h, sem revogação, ADR 0002).
   - **Mitigações:** o React escapa todo texto do usuário (`{texto}` no JSX, com teste do `Campo` para `<b>Ana</b><script>`); `dangerouslySetInnerHTML` é proibido; poucas dependências de execução (item 6).
   - Cookie httpOnly foi descartado porque exige mudar a autenticação e tratar CSRF. `sessionStorage` foi descartado porque a sessão some ao fechar o navegador.
3. **401 centralizado em `src/api/cliente.ts`.** Toda chamada à API passa por `apiFetch`; nenhuma tela chama `fetch` direto. Regras:
   - 401 numa requisição que levou token apaga o token e chama o callback registrado pelo `SessaoProvider` (`definirAoEncerrarSessao`), que zera a sessão e grava o aviso "Sua sessão terminou. Entre novamente."; a `RotaPrivada` leva ao login. Vale com corpo vazio ou com ProblemDetail.
   - Login e criar conta não levam token, então o 401 delas vira erro de credenciais, tratado pela tela.
   - Chamada autenticada sem token guardado (outra aba saiu) encerra a sessão sem chamar a API.
   - Tempo limite de 20s (`AbortSignal.timeout`). Tempo esgotado, falha de rede, CORS recusado e 502/503/504 viram "sem conexão" e não apagam o token.
   - Toda falha vira `ErroApi` com um `tipo` (`sem-conexao`, `sessao-encerrada`, `credenciais`, `sem-permissao`, `validacao`, `conflito`, `nao-encontrado`, `inesperado`), para cada tela tratar poucos casos.
4. **400 de validação com `campos`.** O `ApiExceptionHandler` responde ProblemDetail com `title` "Dados inválidos", `detail` "Confira os campos indicados." e `campos`, um objeto `{ "campo": "mensagem" }` com uma mensagem por campo, em português. Quando um campo tem várias violações, vence a primeira de `NotBlank`, `NotNull`, `Size`, `Email`; depois, ordem alfabética do código. O handler nunca lê `getRejectedValue`, então nenhum 400 devolve o valor enviado (a senha, por exemplo). Corpo vazio ou malformado responde 400 com `detail` "Não foi possível ler os dados enviados.", sem `campos`. O Boot 4.2 omite `"type": "about:blank"` por ser o valor padrão; o front não depende de `type`, só de `detail` e `campos`.
5. **CORS por `CORS_ALLOWED_ORIGINS`.** Lista separada por vírgula, na propriedade `app.cors.origens`, com padrão `http://localhost:5173`. O record `CorsProperties` impede a API de subir se a lista estiver vazia, tiver item em branco ou qualquer item contendo `*`. O `SecurityConfig` usa `.cors(withDefaults())` com um `CorsConfigurationSource` só para `/api/**`: métodos GET, POST, PUT, PATCH, DELETE e OPTIONS, cabeçalhos `Authorization` e `Content-Type`, `allowCredentials` false (o token vai no cabeçalho, não em cookie), preflight em cache por 1h. Origem fora da lista recebe 403 sem `Access-Control-Allow-Origin`. CORS não é autenticação: a proteção continua sendo o token.
6. **Dependências mínimas.** Execução: `react`, `react-dom` e `react-router` (modo declarativo). Desenvolvimento: `vite`, `@vitejs/plugin-react`, `typescript`, `@types/react`, `@types/react-dom` e `vitest`. A sessão usa um Context do próprio React; o CSS é um único `src/estilos.css`; os ícones são gerados por script só com módulos nativos do Node. Sem axios, sem biblioteca de componentes, sem `jwt-decode`, sem Testing Library. A checagem estática fica com o TypeScript `strict` no build (`tsc -b && vite build`).

## Consequências
- Sem offline: sem internet, as telas mostram "sem conexão". Service worker só depois do MVP, se os pilotos pedirem, registrado em novo ADR.
- O atalho na tela inicial só abre em tela cheia com HTTPS. Pelo IP da rede local, em HTTP, tende a abrir como aba comum. A verificação fica para a Entrega 11; nesta entrega só se confere que manifest e ícones estão no build.
- O token no `localStorage` depende de não haver XSS. Uma Content Security Policy entra na Entrega 11, junto com HTTPS e deploy. Qualquer biblioteca nova de execução precisa de justificativa, porque amplia essa superfície.
- Trocar o token para cookie httpOnly exige novo ADR: muda a autenticação, o CORS (`allowCredentials`) e exige proteção contra CSRF.
- Toda chamada nova à API deve passar por `apiFetch`. Uma tela que use `fetch` direto escapa do tratamento de 401, do tempo limite e da conversão de erros.
- Produto e fornecedor já respondem no formato com `campos`, mas suas mensagens seguem o padrão do Hibernate Validator até a Entrega 3 pôr `message` nas anotações dos DTOs.
- Em produção, `CORS_ALLOWED_ORIGINS` precisa ter só o endereço oficial do front. A variável `VITE_API_URL` entra no build: trocar o endereço da API exige build novo.
- Sem ESLint: erros comuns com hooks não são apontados automaticamente. ESLint é opcional e pode entrar depois, se o código crescer.
- Os testes do front rodam só com `vitest` em ambiente `node` (`cliente.ts` com `fetch` simulado e `Campo` com `renderToStaticMarkup`). Testes de interação em navegador ficam para quando houver necessidade comprovada.
