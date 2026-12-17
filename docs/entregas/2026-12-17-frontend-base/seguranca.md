# Segurança e LGPD: APROVADO

Revisão de `main...HEAD` (branch feature/frontend-base) em 2026-12-17. Não há achado crítico nem alto. O relatório foi escrito pelo agente seguranca-lgpd e salvo pelo coordenador.

O que foi executado:
- `./mvnw test` com ErroValidacaoIntegrationTest, CorsIntegrationTest, CorsDuasOrigensIntegrationTest e CorsPropertiesTest: 27 testes, 0 falhas. A suíte completa não foi rodada.
- `npm test` em frontend/: 25 testes, 0 falhas.
- `npm audit` e `npm audit --omit=dev` em frontend/: "found 0 vulnerabilities" nos dois.

Os pendentes S1 a S9 da entrega de gestão de usuários continuam abertos. Esta entrega não piorou nenhum deles. Ela também não mexeu em `JWT_SECRET` nem em `SWAGGER_ENABLED`, e o S1 segue obrigatório antes do deploy.

## Achados

### S10 [MÉDIA] Token no localStorage sem CSP
- Onde: `frontend/src/sessao/armazenamento.ts:16` (`localStorage.setItem`) e `frontend/index.html`, que não tem Content-Security-Policy. O risco já estava aceito no `tarefas.md`.
- Como explorar: não há ponto de XSS no código atual. Se surgir um no futuro (dependência comprometida, `dangerouslySetInnerHTML` ou `href` montado com dado de usuário), o script consegue ler `validade.token` e usar o token por até 8h, de qualquer lugar. O DONO não tem como revogar esse token.
- Correção sugerida: na Entrega 11, CSP no Nginx (`default-src 'self'; script-src 'self'; connect-src <API>; object-src 'none'; base-uri 'none'; frame-ancestors 'none'`). Manter a proibição de `dangerouslySetInnerHTML` e registrar no ADR 0005 que o risco foi aceito.
- Responsável: dev-frontend (CSP no deploy: dono/infra)

### S11 [BAIXA] .gitignore da raiz não cobre .env.local nem .env.*
- Onde: `.gitignore:4`, que ignora só `.env`. `.env.local` na raiz e `backend/.env.local` não são ignorados. O `frontend/.gitignore` (`*.local`) cobre `frontend/.env.local`.
- Como explorar: alguém cria `.env.local` ou `.env.production` na raiz ou em backend/ com `JWT_SECRET` ou a senha do banco, roda `git add .` e o segredo vai para o histórico.
- Correção sugerida: `.env`, `.env.*` e `!.env.example` no .gitignore da raiz.
- Responsável: dev-backend

### S12 [BAIXA] Navegador do DONO oferece salvar a senha inicial do funcionário
- Onde: `frontend/src/telas/NovoUsuario.tsx:126` (`autoComplete="new-password"`), junto com o e-mail em `autoComplete="off"` (linha 115).
- Como explorar: o gerenciador de senhas do DONO pode guardar a senha do funcionário como se fosse dele, ou sobrescrever a dele. Isso agrava o S3, que segue pendente.
- Correção sugerida: `autoComplete="off"` no campo de senha inicial. Alguns navegadores ignoram; a solução de verdade é o convite ou senha provisória do S3 (Entrega 2a).
- Responsável: dev-frontend

## Dados pessoais nesta entrega
- **Nenhum dado pessoal novo.** O front coleta os mesmos campos que o backend já recebia:
  - criar conta: nome da empresa, nome, e-mail e senha;
  - login: e-mail e senha;
  - novo funcionário: nome, e-mail e senha inicial.
- **Finalidade de cada campo:**
  - nome: identificar quem usa o sistema e quem registra movimentações;
  - e-mail: login;
  - senha: autenticar, guardada só como hash BCrypt.
- **No navegador:**
  - só o JWT fica no localStorage, com as claims `sub`, `empresa_id` e `papel`, sem nome nem e-mail;
  - nome, e-mail e empresa ficam só em memória, vindos de `/api/me`;
  - sair, receber 401 com token ou sair em outra aba apaga o token e zera esses dados.
- **Para onde os dados vão:** só para a API. Não há `console.log` em src/, analytics, CDN nem terceiros.
- **Lacunas que continuam abertas**, já registradas antes e dependentes de decisão do dono com apoio jurídico:
  - falta aviso de privacidade na tela de criar conta (termos e política estão previstos para a Entrega 11);
  - base legal;
  - papel do SaaS (controlador ou operador);
  - retenção dos dados;
  - direitos do titular.
- **Recomendação:** não começar o piloto sem o aviso de privacidade na tela de cadastro.

## Verificado e sem problema
- **400 de validação:**
  - usa só `getDefaultMessage()` e nunca `getRejectedValue`;
  - nenhuma mensagem usa `${validatedValue}`;
  - corpo ilegível recebe mensagem fixa;
  - os testes CA35 e CA36 confirmam que a senha não volta na resposta.
- **CORS:**
  - vale só para `/api/**`;
  - a API não sobe com a lista vazia, com item em branco ou com `*`;
  - `allowCredentials=false`;
  - só os cabeçalhos Authorization e Content-Type;
  - origem não configurada recebe 403 sem o cabeçalho;
  - o preflight não revela quais rotas existem.
- **Autorização:** o diff do SecurityConfig só adiciona o CORS. As regras de `permitAll` e `hasRole("DONO")` não mudaram.
- **Isolamento pelo front:**
  - o front não envia `empresaId`;
  - os ids vêm da lista da própria empresa, com `encodeURIComponent`;
  - quem decide é a API.
- **XSS no front:**
  - o código não usa `dangerouslySetInnerHTML`, `innerHTML`, `eval`, `document.write` nem `window.open`;
  - todo `href` e `to` é fixo;
  - o `location.state` só é testado como booleano;
  - `window.confirm` recebe texto puro.
- **Segredos:**
  - o `.env.example` só tem `VITE_API_URL`;
  - o README traz só os valores padrão de desenvolvimento, com aviso;
  - `dist/` e `node_modules` são ignorados;
  - não há segredo no histórico.
- **Dependências do front:** poucas, e o `npm audit` não encontrou vulnerabilidades.
- **Service worker:** não existe, então nenhuma resposta autenticada fica em cache.

## Não verificado
- A suíte completa do backend nesta revisão (o coordenador a rodou a cada tarefa: 118 testes, 0 falhas).
- O comportamento real no navegador e no celular.
- Os erros 400 da classe base do Spring (como id não numérico no caminho), que podem repetir o valor enviado. Isso já existia antes desta branch.
- `vite.config.ts` com `host: true` expõe o servidor de desenvolvimento na rede local. É necessário para testar no celular e vale só em dev.
- As dependências do backend (Maven), que continuam sem ferramenta de scan.
- O ADR 0005, que foi commitado depois desta revisão.
- A configuração de produção, que ainda não existe.

## Rodada de correção 1

**Veredito: APROVADO.** Escopo: `git diff 6f3c15a..HEAD` (commits e915179 e e29b4aa). Nenhum arquivo de `compartilhado/seguranca` do código principal mudou.

### Status dos achados anteriores
- **S11 resolvido.** `.gitignore` com `.env.*` e `!.env.example`; `git check-ignore -v` confirma `.env`, `.env.local`, `.env.production` e `backend/.env.prod` ignorados, e `frontend/.env.example` rastreado.
- **S12 resolvido.** `NovoUsuario.tsx:127` usa `autoComplete="off"`. Limite: alguns gerenciadores de senha ignoram `off`; a solução de fato é o S3 (Entrega 2a).

### S13 [BAIXA] Com gravação recusada e leitura funcionando, um token antigo no localStorage passa na frente do token novo em memória
- Onde: `frontend/src/sessao/armazenamento.ts:12-17` (`lerToken` lê primeiro o localStorage) e `20-27` (`gravarToken` não remove o valor antigo quando o `setItem` falha).
- Cenário: cota cheia (`setItem` lança, `getItem` funciona) e um `validade.token` de outra conta já gravado na mesma origem. Ao entrar, a aba mostra a conta antiga. A API continua isolando por token: não há vazamento entre empresas, só mistura de contas no mesmo navegador.
- Correção sugerida: dar prioridade à cópia em memória em `lerToken` e tentar `removeItem` no `catch` de `gravarToken`, com teste começando com um token antigo na chave.
- Responsável: dev-frontend

### Verificado e sem problema
- **Token em memória (B1):** é limpo ao sair, no 401 e ao trocar de conta; fica só no módulo e se perde ao recarregar.
- **ApiExceptionHandler (B2):** texto fixo em português para todo erro da classe base, sem dado da requisição; validação de campos e corpo ilegível não passam pela troca; handlers próprios inalterados.
- **401/403 e autorização:** sem mudança; `CorsRespostasDeErroIntegrationTest`, `PermissaoUsuarioIntegrationTest` e `IsolamentoUsuarioIntegrationTest` passam.
- **B3:** "Sair" usa o `sair()` do contexto; "Voltar" é link interno fixo.
- Testes executados: backend `Tests run: 133, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS; frontend 49 testes passando.

### Não verificado
- Navegador real com armazenamento bloqueado ou cota cheia (só testes unitários com storage simulado).
- Se os gerenciadores de senha respeitam `autocomplete="off"`.
- Erros que vão para o `/error` do Spring Boot (`BasicErrorController`), fora do `ResponseEntityExceptionHandler`.
- O 413 na prática (não há upload neste escopo).
