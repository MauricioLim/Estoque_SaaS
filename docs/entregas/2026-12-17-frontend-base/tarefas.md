# Plano: Entrega 2, frontend base (site responsivo, conta, login e usuários)

**Status:** aprovado pelo dono em 2026-12-17.

## Abordagem
**Backend:** dois ajustes pequenos e independentes, sem migration e sem consulta nova:
- 400 de validação listando os campos, com mensagens em português;
- CORS por variável de ambiente.

**Front:** criado em `frontend/` com o modelo `react-ts` do Vite, sem ESLint.
- Só três dependências de execução: `react`, `react-dom` e `react-router`.
- A sessão fica num único Context do React, que é recurso do próprio React, não biblioteca.
- Todas as chamadas à API passam por `src/api/cliente.ts`: token, tempo limite de 20s, tratamento do 401 e conversão de erros ficam ali. Nenhuma tela chama `fetch` direto.

**Ordem:**
1. Backend (T1 e T2), em paralelo com o esqueleto do front (T3).
2. Cliente e sessão (T4).
3. Telas de conta, login e início (T5).
4. Tela de usuários (T6).
5. README (T7) e ADR (T8).

## Decisões técnicas
| Decisão | Motivo | Alternativa descartada |
|---|---|---|
| **Formato do 400:** ProblemDetail com `title` "Dados inválidos", `detail` "Confira os campos indicados." e `campos`, um objeto `{ "campo": "mensagem" }` com uma mensagem por campo | O front lê `erro.campos.email` direto | Lista `[{campo, mensagem}]`, que obriga o front a agrupar. `errors` padrão do Spring, que vem em inglês e repete o valor |
| **Uma mensagem por campo**, escolhida pela prioridade: `NotBlank`, `NotNull`, `Size`, `Email`, depois as outras em ordem alfabética | Resposta previsível e fácil de testar | Juntar todas as mensagens |
| Mensagens no atributo `message` das anotações dos DTOs | Ficam visíveis junto do campo | `ValidationMessages.properties` |
| Corpo malformado ou vazio responde 400 com `detail` "Não foi possível ler os dados enviados.", sem `campos` | RN33 | Padrão do Spring, em inglês |
| O handler nunca usa `rejectedValue` | RN32 e CA35: a senha nunca volta | n/a |
| **Token no `localStorage`** (chave `validade.token`), só a string do token | RN1: a sessão sobrevive ao fechar o navegador. Nome e e-mail ficam só em memória | `sessionStorage`, que some ao fechar. Cookie httpOnly, que exige mudar a autenticação e tratar CSRF |
| Papel e nomes vêm do `/api/me`, nunca da decodificação do JWT | RN9, e sem a biblioteca `jwt-decode` | Decodificar o token |
| **401 centralizado no `cliente.ts`:** um 401 numa requisição que levou token apaga o token e chama `aoEncerrarSessao`. O provider grava o aviso "Sua sessão terminou. Entre novamente." e a `RotaPrivada` leva ao login. Login e criar conta não levam token, então o 401 delas é erro comum | Uma regra só, sem exceção por rota (CA17) | Tratar em cada tela. Interceptor do axios |
| Uma chamada autenticada sem token guardado (outra aba saiu) também encerra a sessão | Coerência entre abas | Escutar o evento `storage` |
| **Tempo limite:** `AbortSignal.timeout(20_000)`. Tempo esgotado, erro de rede e 502/503/504 viram "sem conexão" | Decisão 5 e RN21 | `setTimeout` manual |
| Erros convertidos em `ErroApi`, com `tipo`: `sem-conexao`, `sessao-encerrada`, `credenciais`, `sem-permissao`, `validacao`, `conflito`, `nao-encontrado` ou `inesperado` | Cada tela trata poucos casos | Cada tela ler o status HTTP |
| `react-router` no modo declarativo (`BrowserRouter`, `Routes`, `Route`) | URLs reais, botão voltar e o padrão mais documentado | Roteamento manual. Modo "data/framework" |
| **Rotas:** `/login` e `/criar-conta` usam `RotaPublica`; `/`, `/usuarios` e `/usuarios/novo` usam `RotaPrivada`; `*` vai para `/` | RN5 e CA14 | n/a |
| **`/api/me`:** o provider chama ao abrir, se houver token. A tela inicial chama sempre que é montada (RN6). As duas chamadas ao abrir em `/` são intencionais | Simples, e o funcionário desativado sai ao voltar à tela inicial | Controlar quando já chamou |
| Na tela de usuários, papel diferente de DONO ou um 403 mostra "sem permissão" | RN10 e CA20 | n/a |
| **Envio único:** hook `useEnvioUnico` com trava `useRef` e o estado `enviando` | O `useRef` bloqueia o segundo toque antes de a tela ser redesenhada | Só `disabled` |
| **Confirmação de desativar com `window.confirm`**, com o texto "Desativar {nome}? Essa pessoa não vai mais conseguir entrar no sistema. Você pode reativar depois." | Zero código, funciona no celular e mostra texto puro | Modal próprio |
| Depois de cada ação, a lista é recarregada com GET | Sempre igual ao que a API devolve | Atualizar o item localmente |
| Formulários com `noValidate` e validação própria (`src/validacao.ts`), com as mesmas mensagens da API. Nome conta `length` antes de aparar; senha de 8 a 72 caracteres e até 72 bytes; e-mail aparado e conferido com `/^[^\s@]+@[^\s@]+$/` | RN17, sem os balões do navegador | Validação nativa do HTML |
| Texto do usuário sempre como `{texto}` no JSX. **`dangerouslySetInnerHTML` é proibido** | RN24 e CA22 | n/a |
| **CSS:** um único `src/estilos.css`, pensado primeiro para o celular. Coluna de até 480px, botões com pelo menos 44px, `overflow-wrap: anywhere`, lista em cartões | RN26 e CA40 | Tailwind ou biblioteca de componentes |
| **Testes do front:** só `vitest`, em ambiente `node`. Testa o `cliente.ts` com `fetch` simulado e o `Campo` com `renderToStaticMarkup` | Decisão 6, com uma única dependência de teste | Testing Library mais jsdom (3 dependências) |
| **Sem ESLint.** A checagem fica com o TypeScript `strict` no build | Mínimo de dependências | ESLint, que pode entrar depois |
| **CORS:** variável `CORS_ALLOWED_ORIGINS` (lista separada por vírgula), na propriedade `app.cors.origens`, com padrão `http://localhost:5173` | RN34 e decisão 4 | Origem fixa no código |
| `CorsProperties` impede a API de subir se a lista estiver vazia ou tiver `*` ou item em branco | "Nunca qualquer origem" garantido | Só documentar |
| CORS no `SecurityConfig` com `.cors(withDefaults())` e um bean `CorsConfigurationSource` em `/api/**`, cabeçalhos `Authorization` e `Content-Type`, `allowCredentials=false` | O preflight precisa passar antes da autenticação | `@CrossOrigin` por controller. `WebMvcConfigurer` |
| **Endereço da API no front:** `VITE_API_URL`, padrão `http://localhost:8080`, com exemplo em `frontend/.env.example`. Sem proxy do Vite | O CORS é exercitado de verdade, e API fora do ar vira "sem conexão" | Proxy do Vite |
| `vite.config.ts` com `server: { host: true, port: 5173, strictPort: true }` | Abre na rede local, e a porta fixa bate com o CORS | Flag no comando |
| **Manifest** `public/manifest.webmanifest`: "Validade", `lang` pt-BR, `display` standalone, `theme_color` #1f7a3d, ícones 192, 512 e maskable 512. O `index.html` aponta para o manifest, para o `apple-touch-icon` e para o favicon | RN27, CA39 e decisão 1 | `vite-plugin-pwa`, que traz service worker |
| **Ícone provisório** (quadrado verde com um "V" branco), gerado por `frontend/scripts/gerar-icones.mjs` só com módulos nativos do Node. Os PNGs são commitados | Sem dependência e fácil de trocar | `sharp` ou canvas |
| **Sem service worker** | Decisão 8 e RN28 | n/a |
| **README na raiz**, pelo devops: o que instalar; subir banco, API e front; build; testes; tabela de variáveis; abrir no celular pela rede local (IP, `.env.local`, CORS, firewall); atalho na tela inicial, com o aviso sobre HTTP | RN29, RN36 e CA46 | README só em `frontend/` |

## Contrato da API
Nenhuma rota nova. Mudam o formato do 400 e os cabeçalhos de CORS. O resto segue `docs/entregas/2026-12-17-gestao-usuarios/tarefas.md`.

**400 de validação:**
```json
{
  "type": "about:blank",
  "title": "Dados inválidos",
  "status": 400,
  "detail": "Confira os campos indicados.",
  "campos": {
    "email": "E-mail inválido",
    "nomeEmpresa": "Informe o nome da empresa",
    "senha": "A senha deve ter de 8 a 72 caracteres"
  }
}
```
**Nota da T1:** o Boot 4.2 omite `"type": "about:blank"` por ser o valor padrão. O front não deve depender de `type`.

**400 de corpo malformado:** o mesmo formato, com `detail` "Não foi possível ler os dados enviados." e sem `campos`. Nenhum 400 contém o valor enviado.

**Mensagens:**
| Campo | Vazio | Formato ou caractere | Tamanho | Bytes (`SenhaBcrypt`) |
|---|---|---|---|---|
| `nomeEmpresa` | Informe o nome da empresa | O nome da empresa tem caracteres inválidos | O nome da empresa deve ter até 150 caracteres | n/a |
| `nome` | Informe o nome | O nome tem caracteres inválidos | O nome deve ter até 150 caracteres | n/a |
| `email` | Informe o e-mail | E-mail inválido | O e-mail deve ter até 254 caracteres | n/a |
| `senha` | Informe a senha | n/a | A senha deve ter de 8 a 72 caracteres | A senha deve ter no máximo 72 bytes (letras acentuadas contam como 2) |
| login: `email` e `senha` | Informe o e-mail / Informe a senha | n/a | n/a | n/a |

**CORS (`/api/**`):**
- **Origem configurada:** a resposta traz `Access-Control-Allow-Origin` com a própria origem, nunca `*`.
- **Origem não configurada:** 403, sem esse cabeçalho.

## Tarefas

### [x] T1: 400 de validação com campos e mensagens em português
- Responsável: dev-backend
- Depende de: nenhuma
- Paralela com: T2, T3
- Arquivos:
  - `compartilhado/erro/ApiExceptionHandler.java`
  - `auth/dto/CadastroRequest.java`, `auth/dto/LoginRequest.java`, `usuario/dto/NovoUsuarioRequest.java`
  - `compartilhado/validacao/TextoVisivel.java` e `SenhaBcrypt.java` (mensagem padrão)
  - teste novo `compartilhado/erro/ErroValidacaoIntegrationTest.java`
- O que fazer:
  - Sobrescrever `handleMethodArgumentNotValid`: agrupar os erros por campo (`TreeMap`), escolher uma mensagem pela prioridade e nunca ler `getRejectedValue`.
  - Sobrescrever `handleHttpMessageNotReadable`.
  - Pôr `message` em cada anotação, conforme a tabela.
- Testes:
  - CA33: `nomeEmpresa` "", `email` "x" e `senha` "abc1234" dão exatamente 3 chaves com os textos da tabela.
  - CA34: criação de funcionário e login com campos inválidos.
  - CA35: a resposta não contém a senha, testando 7 caracteres e 37 "ç".
  - CA36: corpo `{` e corpo vazio, sem `campos` e sem "JSON", "Exception" ou "parse".
  - RN31: `POST /api/produtos` com `nome` vazio lista `campos.nome`.
- Pronto quando: `.\mvnw.cmd clean test` passa, com os 91 testes antigos sem alteração (cobre CA33 a CA36 e CA38).

### [x] T2: CORS por variável de ambiente
- Responsável: dev-backend
- Depende de: nenhuma
- Paralela com: T1, T3
- Arquivos:
  - `compartilhado/seguranca/CorsProperties.java` (novo)
  - `SecurityConfig.java`
  - `application.yml` (`app.cors.origens: ${CORS_ALLOWED_ORIGINS:http://localhost:5173}`)
  - testes `CorsPropertiesTest.java` e `CorsIntegrationTest.java`
- O que fazer:
  - Record que recusa lista vazia, `*` e item em branco, registrado em `@EnableConfigurationProperties`.
  - Bean `CorsConfigurationSource` e `.cors(withDefaults())`.
- Testes:
  - OPTIONS `/api/auth/login` com a origem padrão dá 200 com o cabeçalho.
  - `GET /api/me` com token e a origem padrão traz o cabeçalho.
  - Origem `http://malicioso.exemplo` dá 403 sem o cabeçalho, no preflight e na chamada real.
  - Nenhuma resposta tem `*`.
  - Teste unitário: duas origens funcionam; `*` e lista vazia lançam exceção.
- Pronto quando: a suíte passa (cobre CA44, CA45, CA38 e a parte de API do CA43).

### [x] T3: Esqueleto do frontend, manifest e ícones
- Responsável: dev-frontend
- Depende de: nenhuma
- Paralela com: T1, T2
- Arquivos novos em `frontend/`:
  - modelo `react-ts` do Vite, sem ESLint;
  - `vite.config.ts` (com `server` e `test.environment: 'node'`);
  - `index.html` (`lang` pt-BR, viewport, manifest, `theme-color`, `apple-touch-icon`, título "Validade", `noscript` em português);
  - `.env.example`, `public/manifest.webmanifest`, ícones PNG, `favicon.svg`;
  - `scripts/gerar-icones.mjs`, `src/main.tsx`, `src/App.tsx` (provisório), `src/estilos.css`.
- O que fazer:
  - Dependências: só `react`, `react-dom`, `react-router`, `vite`, `@vitejs/plugin-react`, `typescript`, `@types/react`, `@types/react-dom` e `vitest`.
  - Scripts `dev`, `build` (`tsc -b && vite build`), `preview` e `test` (`vitest run`).
  - Manter o `.gitignore` do modelo.
  - Se o Node não for encontrado: `export PATH="/c/Program Files/nodejs:$PATH"`.
- Pronto quando:
  - `npm run build` passa;
  - `npm test` roda;
  - `dist/` tem o manifest e os ícones;
  - nada registra service worker.

### [x] T4: Cliente da API e sessão
- Responsável: dev-frontend
- Depende de: T3
- Paralela com: T1, T2
- Arquivos novos:
  - `src/api/`: `cliente.ts` (`apiFetch`, `ErroApi`, `TEMPO_LIMITE_MS`, `definirAoEncerrarSessao`), `tipos.ts`, `auth.ts`, `usuarios.ts`, `erros.ts` (`separarErros`, que devolve `{ porCampo, topo }`);
  - `src/sessao/`: `armazenamento.ts`, `SessaoContext.tsx` (`SessaoProvider`, `useSessao`), `RotaPrivada.tsx`, `RotaPublica.tsx`;
  - `src/componentes/`: `Carregando.tsx`, `SemConexao.tsx`, `SemPermissao.tsx`;
  - `src/App.tsx` com rotas e telas provisórias;
  - testes `cliente.test.ts` e `erros.test.ts`.
- O que fazer:
  - Seguir as Decisões.
  - `sair()` apaga o token e zera `me`.
  - Os redirecionamentos usam `replace`.
- Testes (com `vi.stubGlobal`):
  - 401 com corpo vazio e com ProblemDetail, com token, encerram a sessão (CA17);
  - 401 sem token vira `credenciais`;
  - tempo esgotado e `TypeError` viram `sem-conexao` e mantêm o token;
  - 500 e HTML viram `inesperado`;
  - 400 com e sem `campos` é separado corretamente.
- Pronto quando: build e testes passam (cobre a regra automatizada de CA15, CA17 e RN3).

### [x] T5: Telas de criar conta, login, início e sair
- Responsável: dev-frontend
- Depende de: T1, T2, T4
- Paralela com: nenhuma
- Arquivos:
  - `src/validacao.ts`;
  - `src/componentes/`: `Campo.tsx` (com `aria-invalid` e `aria-describedby`), `CampoSenha.tsx`, `Aviso.tsx`, `useEnvioUnico.ts`;
  - `src/telas/`: `Login.tsx`, `CriarConta.tsx`, `Inicio.tsx`;
  - `src/App.tsx`;
  - teste `Campo.test.tsx`.
- O que fazer:
  - Formulários com `noValidate`, validação local e erros da API via `separarErros`. Os dados ficam no formulário em caso de erro.
  - E-mail com `type="email"`, `inputMode="email"`, `autoCapitalize="none"`, `autoComplete="username"`.
  - Senha com `current-password` no login e `new-password` no cadastro.
  - Login: "E-mail ou senha inválidos" no topo, mostra o aviso da sessão e sempre vai para `/`.
  - Criar conta: um conflito mostra "E-mail já cadastrado" no campo, com link "Entrar".
  - Início: `carregarMe()` ao montar; mostra empresa, nome, "Usuários" (só DONO) e "Sair"; sem conexão, mostra `SemConexao`.
  - Teste do `Campo`: o erro aparece ligado ao campo, e `<b>Ana</b><script>` sai escapado.
- Pronto quando: build e testes passam, e há um roteiro manual para o QA (360px, API no ar) cobrindo CA1 a CA16, CA37, CA40 e CA43.

### [ ] T6: Tela de usuários
- Responsável: dev-frontend
- Depende de: T5
- Paralela com: T7
- Arquivos: `src/telas/Usuarios.tsx`, `src/telas/NovoUsuario.tsx`, `src/App.tsx`
- O que fazer:
  - Cartões com nome, e-mail, papel e situação.
  - Estados de carregando, vazio (RN12), erro e com dados.
  - DONO sem botão de desativar.
  - Desativar: trava, `window.confirm`, envio e recarga da lista. Reativar sem confirmação.
  - 409 ou 404 mostram a mensagem no topo.
  - FUNCIONARIO ou 403 mostram `SemPermissao`.
  - Novo usuário: e-mail com `autoComplete="off"`, senha com `new-password` e opção de mostrar. Um 201 navega para `/usuarios` com o aviso. Um 409 mostra "E-mail já cadastrado" no campo.
- Pronto quando: build e testes passam, e há um roteiro manual com duas empresas cobrindo CA18 a CA32, CA40 e CA43.

### [x] T7: README na raiz
- Responsável: devops
- Depende de: T2, T5
- Paralela com: T6, T8
- Arquivos: `README.md` (novo); conferir `frontend/.env.example`
- O que fazer: escrever as seções das Decisões, incluindo o aviso sobre o atalho em HTTP e como testar o CA39. Depois, seguir o README do zero.
- Pronto quando: seguindo só o README, banco, API e front sobem, o build passa e o login abre no celular pela rede local (cobre CA46, RN29 e RN36).

### [ ] T8: ADR 0005 do frontend
- Responsável: dev-frontend
- Depende de: T6
- Paralela com: T7
- Arquivos: `docs/adr/0005-frontend-base.md`
- O que fazer: ADR curto cobrindo site sem service worker, token no `localStorage` e o risco de XSS, 401 centralizado, formato do 400, CORS por variável e dependências mínimas.
- Pronto quando: o arquivo existe e bate com o código.

Cobertura: CA33 a CA36 e CA38 (T1); CA38, CA43 (API), CA44 e CA45 (T2); CA39 (código, T3); CA15 e CA17 automatizados (T4); CA1 a CA16, CA37, CA40 e CA43 (T5); CA18 a CA32, CA40 e CA43 (T6); CA46 e CA39 (como testar, T7).

## Riscos
- **Isolamento:**
  - não há consulta nova no backend;
  - o front nunca envia `empresaId`;
  - ao sair, os dados em memória são zerados (CA10).
- **Concorrência:** o toque duplo é bloqueado no front. Dois cadastros simultâneos caem no `unique` e dão 409, que aparece como "E-mail já cadastrado".
- **Migration:** nenhuma.
- **Token no `localStorage`:** um XSS roubaria o token. Mitigação: o React escapa o texto, `dangerouslySetInnerHTML` é proibido e há poucas dependências. Uma CSP pode entrar na Entrega 11.
- **Atalho em HTTP pelo IP da rede:** provavelmente abre como aba comum, não em tela cheia. Para o CA39, usar `chrome://inspect` com encaminhamento USB e `localhost` no celular.
- **Firewall do Windows:** pode bloquear as portas 5173 e 8080. Fica no README.
- **`VITE_API_URL` entra no build:** trocar o endereço exige um build novo.
- **Jackson do Boot 4.2:** se `campos` não aparecer no JSON, os testes da T1 pegam.
- **Produto e fornecedor:** as mensagens saem no padrão do Hibernate Validator até a Entrega 3.
- **CORS não é autenticação.** A proteção continua sendo o token.
- **Sem ESLint:** erros comuns com hooks não são apontados automaticamente.
- **Senha do funcionário:** o navegador do DONO pode oferecer salvá-la no lugar da dele.

## Dúvidas para o dono
Nenhuma. Decisão do dono (2026-12-17): o CA39 (atalho abrindo em tela cheia) fica para a Entrega 11, com HTTPS. Nesta entrega, só o código é verificado: manifest e ícones presentes no build.
