# Segurança e LGPD: APROVADO

Revisão de `main...HEAD` em 2026-12-17. Não há achados críticos nem altos. O revisor rodou `./mvnw test`: 67 testes passaram, 0 falharam.

Os achados S1, S2 e S5 já existiam antes desta branch, mas esta entrega aumenta o impacto deles. **O S1 precisa ser resolvido antes de qualquer deploy.**

## Achados

### S1 [MÉDIA] Segredo JWT com valor padrão público
- **Onde:** `backend/src/main/resources/application.yml:22`, que tem `${JWT_SECRET:dev-apenas-local-...}`. O valor padrão passa na checagem de 32 bytes do `JwtProperties`.
- **Risco:** se a aplicação subir em produção sem `JWT_SECRET`, qualquer pessoa consegue forjar um token com `papel=DONO` e o `empresa_id` de qualquer empresa. A partir desta entrega, isso inclui criar e desativar usuários. Depende de um erro de deploy.
- **Correção:**
  - deixar o valor padrão só no perfil `dev`, ou recusar o valor conhecido fora desse perfil, para a aplicação não subir sem `JWT_SECRET`;
  - fazer o mesmo com `SWAGGER_ENABLED`, que hoje vem `true` por padrão (linhas 15 e 17).
- **Quando:** antes do deploy (Entrega 11) ou numa entrega pequena de segurança.

### S2 [MÉDIA] Login sem limite de tentativas
- **Onde:** `auth/AuthController.java:30-32` e `AuthService.java:47`.
- **Risco:** agora há mais contas por empresa, com senhas iniciais escolhidas pelo DONO e que não podem ser trocadas. Senhas fracas ficam expostas a força bruta.
- **Correção:**
  - limitar tentativas por IP e por e-mail, respondendo 429;
  - registrar a decisão num ADR;
  - priorizar a Entrega 2a.

### S3 [MÉDIA] O DONO sabe a senha do funcionário
- **Onde:** `usuario/UsuarioService.java:41-42`.
- **Risco:** não dá para provar quem fez cada movimentação, que é justamente a finalidade declarada do nome do funcionário.
- **Correção:** na Entrega 2a, criar a flag `senha_provisoria` com troca obrigatória no primeiro login, ou trocar a senha inicial por um convite com link.

### S4 [BAIXA] Senha de até 72 caracteres com acentos gera 500
- **Onde:** `usuario/dto/NovoUsuarioRequest.java:15` e `auth/dto/CadastroRequest.java:12`.
- **Risco:** `@Size(max = 72)` conta caracteres, mas o BCrypt limita bytes. Uma senha com 72 "ç" tem 144 bytes e gera 500.
- **Correção:** validar o tamanho em bytes UTF-8, ou tratar a exceção do encoder como 400, com teste.

### S5 [BAIXA] Descobrir se um e-mail está cadastrado sem login
- **Onde:** `auth/AuthService.java:36-37` (o cadastro público responde 409) e `AuthService.java:50-52` (o login demora mais quando o e-mail existe).
- **Correção:**
  - aplicar o limite de tentativas do S2 também ao cadastro;
  - no login, rodar o `matches` contra um hash fixo quando o e-mail não existir.

### S6 [BAIXA] Sem registro de quem desativou ou reativou
- **Onde:** `usuario/UsuarioService.java:63-81`.
- **Correção:** numa entrega futura, criar uma tabela de auditoria com `empresa_id`, autor, alvo (só o id), ação e horário.

**Observação sobre um risco aceito:** o token de quem foi desativado continua valendo por até 8h. Isso não permite escalar privilégio. Mas, quando entrarem movimentações de estoque, vale reavaliar se 8h é aceitável para um funcionário demitido.

## LGPD
- **Dados:** nome, e-mail e senha do funcionário (a senha só como hash BCrypt). Cada um tem finalidade definida na spec, e nada a mais é coletado. Não aparecem em logs, e-mails nem terceiros.
- **Acesso:** o DONO da própria empresa e o próprio usuário, via `/api/me`. Coberto pelos testes CA9, CA17, CA22, CA23 e CA24.
- **Em aberto, para o dono decidir com apoio jurídico:**
  - papel do SaaS (operador ou controlador) em relação aos dados de funcionário;
  - base legal;
  - retenção, porque "nada é apagado" mantém nome e e-mail de quem foi desligado para sempre;
  - direitos do titular: hoje não há correção, exportação nem anonimização.

## Verificado sem problema
- **Isolamento:**
  - todas as consultas novas filtram pela empresa do `TenantContext`;
  - `existsByEmail` e `findByEmail` são globais de propósito;
  - usuário de outra empresa responde 404.
- **Mass assignment:** a requisição só tem nome, e-mail e senha. O papel é fixado como FUNCIONARIO, e a empresa vem do token.
- **Escalada de privilégio:**
  - FUNCIONARIO recebe 403 em `/api/usuarios` e `/api/usuarios/**`;
  - o DONO não pode ser desativado;
  - não existe rota para promover usuário.
- **Respostas:** senha e hash não aparecem em nenhuma resposta (CA1, CA20). O `/api/me` devolve só os dados do próprio usuário e da própria empresa.
- **Injeção e segredos:** não há SQL concatenado nem segredo novo no diff, e o `.env` nunca foi versionado.

## Não verificado
- Vulnerabilidades conhecidas nas dependências (o projeto não tem nenhuma ferramenta de scan).
- Variações de URL (barra no final, `;`, codificação percent) na comparação de caminhos entre Spring Security e MVC.
- XSS pelo campo `nome`: depende de como o front da Entrega 2 vai exibir o valor.
- Configuração de produção (CORS, actuator, container), porque ainda não existe.

---

# Rodada de correção 1 (commit c0040d1): APROVADO

Esta revisão cobre só o que mudou: `Texto.aparar`, `@TextoVisivel` e `@SenhaBcrypt`. Não há regressão de isolamento nem de autorização.

**S4: resolvido.** `@SenhaBcrypt` conta bytes UTF-8 nos dois únicos pontos que chamam `encode`. No login, `BCrypt.checkpw` não lança exceção, então a resposta é 401 genérico, sem servir para descobrir e-mails.

## Achados novos
- **S7 [BAIXA]** Caracteres invisíveis, de direção de texto e homóglifos (letras parecidas de outros alfabetos) no meio do e-mail são aceitos, por exemplo `ana\u200B@x.com` e `\u0430na@x.com` com "a" cirílico.
  - **Onde:** `usuario/Usuario.java:68-69`, `CadastroRequest.java:13` e `NovoUsuarioRequest.java:16`.
  - **Risco:** criar uma conta "sósia", que aparece igual na tela. Não dá para entrar na conta de outra pessoa nem burlar a unicidade. O problema já existia antes desta correção.
  - **Correção:** recusar e-mail com caractere de controle, de formato ou de espaço em qualquer posição. Opcionalmente, aceitar só ASCII.
- **S8 [BAIXA]** `@TextoVisivel` aceita caracteres de formato no meio do nome, como U+202E, que inverte o texto.
  - **Onde:** `TextoVisivelValidator.java:17-22`.
  - **Risco:** o nome aparece invertido na tela. O impacto é visual.
  - **Correção:** recusar também os controles de direção (U+202A a U+202E e U+2066 a U+2069).

## Não verificado
Login com U+0000 no e-mail: o `aparar` não remove esse caractere, e o `trim` antigo removia. A resposta provável é 409 ou 500, e não 401. Não depende de o e-mail existir, então não serve para descobrir e-mails. Ficou para o QA confirmar.

---

# Rodada de correção 2 (commit 29ac60f): APROVADO

As checagens antecipadas no login não servem para descobrir e-mails, nem pela resposta nem pelo tempo dela, porque dependem só do que vem na requisição. Os validators mantêm o mesmo comportamento. Não há regressão de autenticação. B4 e B5 estão resolvidos.

## Achado novo
- **S9 [BAIXA]** O cadastro e a criação de funcionário aceitam e-mail com caractere de controle C1 (ex.: `ana\u0085@x.com`), porque o `@Email` deixa passar. Só que o login passa a recusar esse e-mail sempre, e a conta nunca consegue entrar.
  - **Onde:** `CadastroRequest.java:13`, `NovoUsuarioRequest.java:16` e `AuthService.java:55`.
  - **Raiz:** a mesma do S7.
  - **Correção:** recusar o mesmo conjunto de caracteres na criação, junto com a correção do S7.
