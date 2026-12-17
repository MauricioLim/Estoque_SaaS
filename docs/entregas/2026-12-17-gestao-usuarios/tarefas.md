# Plano: Gestão de usuários (fechamento da Entrega 1)

**Status:** aprovado pelo dono em 2026-12-17.

## Abordagem
Entrega só de backend, sem migration: `papel` e `ativo` já existem (V2) com defaults. O trabalho fica no módulo `usuario`, mais três ajustes pequenos: restrição por papel centralizada no `SecurityConfig` (`hasRole("DONO")` em `/api/usuarios/**`, o conversor `papel` -> `ROLE_*` já existe); criar, desativar e reativar no `UsuarioService`/`UsuarioController`, no padrão do `FornecedorService`; e `/api/me` num controller próprio no pacote `usuario`, consultando o banco para responder 401 a usuário inativo (CA27).

Ordem: criação, restrição por papel, desativar e reativar, `/api/me`, isolamento e suíte completa, ADR.

## Decisões técnicas
| Decisão | Motivo | Alternativa descartada |
|---|---|---|
| Papel restringido no `SecurityConfig` com `.requestMatchers("/api/usuarios", "/api/usuarios/**").hasRole("DONO")`, antes do `anyRequest().authenticated()` | Um lugar só, visível e fácil de entender. O papel é checado antes do controller, então FUNCIONARIO recebe 403 (e não 404) para usuário de outra empresa, como pede a spec | `@EnableMethodSecurity` + `@PreAuthorize` por método: mais um mecanismo, e é fácil esquecer num método novo |
| "DONO não pode ser desativado" lança `ConflitoException("O dono da empresa não pode ser desativado")`, que vira 409. Regra: `alvo.getPapel() == DONO` | O CA12 pede 409. A exceção e o handler já existem | 422 ou 403. O 403 se confunde com falta de permissão |
| Rotas `POST /api/usuarios/{id}/desativar` e `POST /api/usuarios/{id}/reativar`, sem corpo, respondendo 200 com `UsuarioResponse` | A spec pede o corpo atualizado e não existe exclusão | `DELETE` (semântica de exclusão, 204), `PATCH {"ativo": false}` |
| Idempotência: só muda o estado se for diferente e sempre devolve o estado atual | RN8 e decisão 2 do dono | 409 quando já está no estado pedido |
| Ordem em desativar: buscar por `findByIdAndEmpresaId` (404), checar se é DONO (409), mudar o estado | O 404 de outra empresa vem antes de qualquer outra regra | n/a |
| `/api/me` em `usuario/MeController` chamando `UsuarioService.me()` | Os dados são do usuário. Não abre pacote novo | No `auth`, misturaria login com consulta. Pacote `me`, um módulo de uma rota só |
| Resposta do `/api/me`: `{"usuario": UsuarioResponse, "empresa": {"id","nome"}}` (`MeResponse` com o record aninhado `EmpresaResumo`, em `usuario/dto`) | Reaproveita o `UsuarioResponse`, que já não tem senha, e fica fácil para o front | Formato plano, que mistura as entidades |
| `me()` usa `findByIdAndEmpresaId(tenant.usuarioId(), tenant.empresaId())` e filtra ativo. Se não achar ou estiver inativo, lança a nova `SessaoInvalidaException`, que vira 401 ("Sessão inválida. Faça login novamente.") | CA27, respeitando o ADR 0002 | Reusar `CredenciaisInvalidasException` (mensagem errada) e revogar token (fora do escopo) |
| `normalizarEmail` sai do `AuthService` e vira `public static` em `Usuario` | Evita o ciclo `usuario -> auth`, e a regra é do usuário | Tornar público no `AuthService` |
| E-mail duplicado: `existsByEmail` global (RN2) lança `ConflitoException("E-mail já cadastrado")` | Mesma mensagem do cadastro (CA4, CA5) | n/a |
| A empresa do novo usuário vem de `empresas.getReferenceById(tenant.empresaId())` | O id vem do token, sem SELECT extra | `findById` com tratamento de ausência |
| O request de criação não tem campo `papel`. O service sempre usa FUNCIONARIO | RN1 e CA3 | Aceitar `papel` e validar |
| Sem migration | As colunas e o `unique(email)` já existem | n/a |

## Contrato da API
Erros de negócio em ProblemDetail (campo `detail`). 401 e 403 do Spring Security com corpo vazio. 400 de validação em ProblemDetail padrão.

`UsuarioResponse` = `{"id": 12, "nome": "Ana", "email": "ana@x.com", "papel": "FUNCIONARIO", "ativo": true}`.

| Método e rota | Quem acessa | Request | Response | Erros |
|---|---|---|---|---|
| `GET /api/usuarios` | DONO | nada | 200, `UsuarioResponse[]` da empresa, ativos e inativos, por nome | 401; 403 FUNCIONARIO |
| `GET /api/usuarios/{id}` | DONO | nada | 200, `UsuarioResponse` | 401; 403; 404 "Usuário não encontrado" |
| `POST /api/usuarios` | DONO | `{"nome","email","senha"}`: nome @NotBlank até 150; email @NotBlank @Email até 254; senha 8 a 72. Outros campos são ignorados | 201, `UsuarioResponse` (FUNCIONARIO, ativo) | 400; 401; 403; 409 "E-mail já cadastrado" |
| `POST /api/usuarios/{id}/desativar` | DONO | sem corpo | 200, `UsuarioResponse` com ativo false (idempotente) | 401; 403; 404; 409 "O dono da empresa não pode ser desativado" |
| `POST /api/usuarios/{id}/reativar` | DONO | sem corpo | 200, `UsuarioResponse` com ativo true (idempotente) | 401; 403; 404 |
| `GET /api/me` | qualquer autenticado | nada | 200, `{"usuario": {...}, "empresa": {"id","nome"}}` | 401 sem token, token inválido ou expirado; 401 "Sessão inválida. Faça login novamente." se o usuário estiver inativo |

## Tarefas

### [x] T1: Criar funcionário (POST /api/usuarios)
- Responsável: dev-backend
- Depende de: nenhuma | Paralela com: nenhuma
- Arquivos:
  - `usuario/Usuario.java` (novo `public static normalizarEmail`)
  - `auth/AuthService.java` (passa a usar `Usuario.normalizarEmail`)
  - `auth/dto/CadastroRequest.java` (construtor compacto com `trim` do e-mail)
  - teste: `auth/AuthIntegrationTest.java` (um teste novo)
  - `usuario/UsuarioRepository.java` (comentário: a criação de funcionário também usa a busca global por e-mail)
  - `usuario/dto/NovoUsuarioRequest.java` (novo)
  - `usuario/UsuarioService.java`
  - `usuario/UsuarioController.java`
  - teste: `ApiTestSupport.java`
  - teste: `usuario/UsuarioServiceTest.java` (novo, Mockito, no estilo do `AuthServiceTest`)
  - teste: `usuario/GestaoUsuarioIntegrationTest.java` (novo)
- O que fazer:
  - `NovoUsuarioRequest(nome, email, senha)` com as anotações do `CadastroRequest`, sem `papel`.
  - **Espaços nas pontas do e-mail (RN2, CA4).** Ajuste de 2026-12-17: o `@Email` recusa espaços e roda antes do service, então o CA4 dava 400 em vez de 409.
    - `NovoUsuarioRequest` e `CadastroRequest` ganham um construtor compacto `email = email == null ? null : email.trim();`, com o comentário "trim aqui para o @Email validar o valor já sem espaços (RN2)".
    - O nome continua com `trim()` no service, e as minúsculas continuam em `Usuario.normalizarEmail`.
    - Consequência: o cadastro de empresa passa de 400 para 201 com e-mail com espaços nas pontas.
    - Teste novo `cadastroAceitaEmailComEspacosEMaiusculas` no `AuthIntegrationTest`: cadastro com `"  " + email.toUpperCase() + " "` dá 201, e o login com o e-mail normalizado dá 200.
  - `UsuarioService.criar(req)` com `@Transactional`:
    - normaliza o e-mail;
    - se `existsByEmail`, lança `ConflitoException("E-mail já cadastrado")`;
    - cria `new Usuario(empresas.getReferenceById(tenant.empresaId()), req.nome().trim(), email, passwordEncoder.encode(req.senha()), Papel.FUNCIONARIO)`, salva e devolve `UsuarioResponse`.
  - Controller: `@PostMapping`, `@ResponseStatus(CREATED)`, `@Valid @RequestBody`.
  - `ApiTestSupport`:
    - sobrecarga `cadastrarEmpresa(mvc, nomeEmpresa, email)`;
    - `criarFuncionario(mvc, tokenDono, nome, email, senha)`, que devolve o id;
    - `login(mvc, email, senha)`, que devolve "Bearer ...".
  - Teste unitário: e-mail normalizado, papel sempre FUNCIONARIO, senha com hash, empresa do tenant, conflito sem `save`.
  - Testes de integração:
    - CA1: 201 sem `senha` nem `senhaHash` no corpo.
    - CA2: login do funcionário; decodificar o token com o `JwtDecoder` e conferir `papel` FUNCIONARIO e o `empresa_id` do DONO.
    - CA3: corpo com `"papel": "DONO"` cria FUNCIONARIO.
    - CA4: e-mail da empresa B, com espaços e maiúsculas, dá 409 "E-mail já cadastrado".
    - CA6: senha com 7 e com 73 caracteres, sem nome, e-mail inválido e e-mail só com espaços, todos 400. Depois a lista continua com 1 item.
- Pronto quando: `./mvnw test` passa por inteiro, com os testes antigos sem alteração, o teste novo do cadastro e o CA4 em 409 (CA1, CA2, CA3, CA4, CA6 e RN2 no cadastro).

### [ ] T2: Restringir a gestão de usuários ao DONO
- Responsável: dev-backend
- Depende de: T1 | Paralela com: nenhuma
- Arquivos: `compartilhado/seguranca/SecurityConfig.java`; teste `usuario/PermissaoUsuarioIntegrationTest.java` (novo)
- O que fazer:
  - `.requestMatchers("/api/usuarios", "/api/usuarios/**").hasRole("DONO")` antes de `anyRequest().authenticated()`, com um comentário curto.
  - Testes com FUNCIONARIO:
    - CA9: `GET /api/usuarios` e `GET /api/usuarios/{id}` (o próprio id e o do DONO) dão 403.
    - `POST /api/usuarios` dá 403, e a lista do DONO não muda.
    - CA25: sem token, listar, buscar e criar dão 401.
    - FUNCIONARIO pedindo id de usuário de outra empresa dá 403, não 404.
- Pronto quando: a suíte passa, incluindo o `IsolamentoUsuarioIntegrationTest` antigo sem alteração (CA9, CA25, CA26 parcial).

### [ ] T3: Desativar e reativar usuário
- Responsável: dev-backend
- Depende de: T2 | Paralela com: nenhuma
- Arquivos:
  - `usuario/Usuario.java` (`desativar()` e `reativar()`)
  - `usuario/UsuarioService.java`
  - `usuario/UsuarioController.java`
  - testes `UsuarioServiceTest`, `GestaoUsuarioIntegrationTest` e `PermissaoUsuarioIntegrationTest`
- O que fazer:
  - `private Usuario buscarDaEmpresa(Long id)`, que dá 404 "Usuário não encontrado", também usado no `buscar`.
  - `desativar(id)`: buscar; se for DONO, lança 409; se estiver ativo, desativa; devolve a resposta.
  - `reativar(id)`: buscar; se estiver inativo, reativa; devolve a resposta.
  - Ambos com `@Transactional`, usando dirty checking.
  - Controller: `@PostMapping("/{id}/desativar")` e `@PostMapping("/{id}/reativar")`.
  - Testes unitários: DONO lança conflito e continua ativo; idempotência nos dois sentidos.
  - Testes de integração:
    - CA7: lista de 3 em ordem, com nomes simples sem acento, como "Bruno", "Carla", "Dono Empresa X".
    - CA8: empresa nova lista só o DONO.
    - CA10: desativar dá 200, `ativo` false, e aparece inativo na lista.
    - CA11: login do desativado dá 401 com o mesmo `detail` da senha errada.
    - CA12: DONO desativando a si mesmo dá 409, e depois o login do DONO dá 200.
    - CA13: desativar duas vezes dá 200.
    - CA14: `Long.MAX_VALUE` dá 404.
    - CA15: reativar dá 200 e o login volta a funcionar com a senha original.
    - CA16: reativar quem está ativo dá 200 sem mudança.
    - CA5: criar com o e-mail de um inativo dá 409.
    - CA17 (no `PermissaoUsuarioIntegrationTest`): FUNCIONARIO desativa e reativa a si mesmo e a outro, tudo 403, sem mudança. Sem token nas duas rotas dá 401.
- Pronto quando: a suíte passa (CA5, CA7, CA8, CA10 a CA17, CA25 nas rotas novas).

### [ ] T4: Endpoint GET /api/me
- Responsável: dev-backend
- Depende de: T3 | Paralela com: nenhuma
- Arquivos:
  - `compartilhado/erro/SessaoInvalidaException.java` (novo)
  - `compartilhado/erro/ApiExceptionHandler.java` (handler 401)
  - `usuario/dto/MeResponse.java` (novo, com `EmpresaResumo` aninhado)
  - `usuario/UsuarioService.java` (método `me()`)
  - `usuario/MeController.java` (novo)
  - teste `usuario/MeIntegrationTest.java` (novo)
- O que fazer:
  - `me()` com `@Transactional(readOnly = true)`: `findByIdAndEmpresaId(tenant.usuarioId(), tenant.empresaId())`, depois `.filter(Usuario::isAtivo)`, depois `.orElseThrow(SessaoInvalidaException::new)`.
  - Montar o `MeResponse` dentro da transação, porque `empresa` é LAZY e `open-in-view` está false.
  - Não mexer no `SecurityConfig`.
  - Testes:
    - CA18: o DONO recebe os próprios dados e a empresa.
    - CA19: o FUNCIONARIO recebe os próprios dados e a empresa do DONO.
    - CA20: sem `senha`/`senhaHash`, só as chaves `usuario` e `empresa`.
    - CA21: sem token, token `Bearer abc.def.ghi` e token expirado (gerado com o `JwtEncoder`: issuedAt agora-2h, expiresAt agora-1h, por causa da tolerância de 60s), todos 401.
    - CA24: com empresas A e B, o funcionário de A recebe a empresa A.
    - CA27: o token é obtido antes da desativação; depois que o DONO desativa, `GET /api/me` com esse token dá 401.
- Pronto quando: a suíte passa (CA18 a CA21, CA24, CA27).

### [ ] T5: Ampliar o teste de isolamento e rodar a suíte limpa
- Responsável: dev-backend
- Depende de: T4 | Paralela com: nenhuma
- Arquivos: `usuario/IsolamentoUsuarioIntegrationTest.java`
- O que fazer:
  - Manter os dois testes atuais (CA26).
  - CA22: o DONO de B faz GET, desativar e reativar no id de um funcionário de A, e os três dão 404. Depois o funcionário de A continua ativo e faz login. Repetir com um funcionário inativo de A, que continua inativo depois do reativar de B.
  - CA23: o funcionário criado por A não aparece na lista de B.
  - Rodar `./mvnw clean test` e registrar o total no commit.
- Pronto quando: `./mvnw clean test` passa por inteiro (CA22, CA23, CA26).

### [ ] T6: Registrar ADR 0004 de autorização por papel
- Responsável: dev-backend
- Depende de: T2 | Paralela com: T3, T4, T5 (só toca `docs/adr/` e `CLAUDE.md`)
- Arquivos: `docs/adr/0004-autorizacao-por-papel.md` (novo; a 0003 já existe e trata do escopo do MVP); `CLAUDE.md` (uma linha em "Estrutura do repositório")
- O que fazer: um ADR curto (contexto, decisão, consequências) com quatro pontos:
  - o papel é checado por URL no `SecurityConfig`;
  - FUNCIONARIO recebe 403 antes de qualquer 404;
  - um único DONO por empresa, que não pode ser desativado;
  - `/api/me` responde 401 para usuário inativo, enquanto as demais rotas seguem o ADR 0002.
- Pronto quando: o arquivo existe e é coerente com o código da T2 e da T4.

Cobertura: CA1-4 e CA6 (T1); CA5, CA7-8 e CA10-17 (T3); CA9 (T2); CA18-21, CA24 e CA27 (T4); CA22-23 (T5); CA25 (T2 e T3); CA26 (T2 e T5).

## Riscos
- **Isolamento:** as consultas novas filtram por empresa do `TenantContext`. As exceções são intencionais: `existsByEmail` é global (RN2, decisão 5) e `getReferenceById` usa o id do token.
- **Corrida na criação:** dois pedidos simultâneos com o mesmo e-mail batem no `unique(email)` e dão 409 com a mensagem genérica "Conflito com dados existentes". O cadastro de empresa já se comporta assim; aceito.
- **Desativar e reativar simultâneos:** vence a última gravação; o estado final é sempre um dos pedidos, sem impacto em saldo. Sem `@Version`.
- **Token de desativado:** continua valendo nas demais rotas por até 8h (ADR 0002). Só o `/api/me` responde 401.
- **Campo desconhecido no JSON (CA3):** se o Jackson do Boot 4.2 rejeitar campos desconhecidos, usar `@JsonIgnoreProperties(ignoreUnknown = true)`. O teste do CA3 detecta isso.
- **Ordenação (CA7):** depende da collation do Postgres; os testes usam nomes simples.
- **Ordem do 403 e do 404:** se a regra de papel sair do `SecurityConfig`, o FUNCIONARIO passa a ver 404. O ADR 0004 e os testes da T2 protegem isso.

## Dúvidas para o dono
Nenhuma.
