# QA: APROVADO

Em 2026-12-17 a API foi testada rodando de verdade (curl contra localhost:8080 e Postgres local). Os 27 critérios de aceite passaram. Foram encontrados 3 bugs, todos LEVES, e o achado S4 da revisão de segurança foi confirmado.

## Critérios de aceite
| CA | Passou? | Como foi testado | Resultado real |
|---|---|---|---|
| CA1 | sim | DONO cria funcionário | 201 FUNCIONARIO ativo, sem senha nem hash |
| CA2 | sim | Login do funcionário e leitura do JWT | `papel=FUNCIONARIO`, `empresa_id` do DONO |
| CA3 | sim | Corpo com `papel`, `empresaId`, `ativo` e `id` | Todos ignorados: 201 FUNCIONARIO na empresa do token |
| CA4 | sim | E-mail de outra empresa com espaços e maiúsculas, nos dois sentidos | 409 "E-mail já cadastrado" |
| CA5 | sim | E-mail de um usuário inativo | 409 |
| CA6 | sim | Senha de 7 e de 73 caracteres, nome ausente ou em branco, e-mail inválido ou em branco | 400. Senha de 8 e de 72 caracteres dá 201 |
| CA7 | sim | Lista com DONO, ativos e inativo | Ordenada por nome, com a situação correta |
| CA8 | sim | Empresa nova | Só o DONO |
| CA9 | sim | FUNCIONARIO lista e busca | 403 |
| CA10 | sim | Desativar | 200 `ativo:false` e continua na lista |
| CA11 | sim | Login de inativo, comparado com senha errada e e-mail inexistente | 401 com o mesmo detail nos três |
| CA12 | sim | DONO desativa a si mesmo | 409, e o login dele continua dando 200 |
| CA13 | sim | Desativar duas vezes e 10 vezes em paralelo | Sempre 200 |
| CA14 | sim | Ids Long.MAX, -1 e 0 | 404 |
| CA15 | sim | Reativar | 200, e o login volta a funcionar |
| CA16 | sim | Reativar quem já está ativo | 200, nada muda |
| CA17 | sim | FUNCIONARIO tenta desativar, reativar, criar, PUT, DELETE e HEAD | 403 em todos |
| CA18 | sim | /api/me do DONO | 200 com usuário e empresa |
| CA19 | sim | /api/me do FUNCIONARIO | 200 com a empresa do DONO |
| CA20 | sim | Chaves da resposta | Só `usuario` e `empresa`, sem senha |
| CA21 | sim | Sem token, token inválido, assinatura adulterada, `alg:none`, token expirado | 401 |
| CA22 | sim | DONO de B age sobre usuários de A | 404, e o estado de A não muda |
| CA23 | sim | Lista do DONO de B | Só o DONO de B |
| CA24 | sim | /api/me do funcionário de A | Empresa A |
| CA25 | sim | As 5 rotas sem token ou com token inválido | 401 |
| CA26 | sim | `./mvnw clean test` | Isolamento 5/5 |
| CA27 | sim | Token antigo de funcionário desativado | 401 "Sessão inválida", e /api/produtos continua 200 (RN12) |

Bordas testadas sem problema:
- Acento e emoji no nome.
- Limites de 150 e 151 caracteres no nome e de 254 e 255 no e-mail.
- JSON vazio ou inválido.
- Id não numérico.
- Clique duplo e 10 criações simultâneas com o mesmo e-mail (só uma é gravada).
- Lista com 201 usuários (cerca de 40 ms).
- Variações de URL com FUNCIONARIO: 403 ou 400.
- Regressão de cadastro, login, produto e fornecedor.

## Bugs
### B1 [LEVE] E-mail com espaço não quebrável (U+00A0) na ponta escapa da normalização
- **Passos:** criar `bruno@exemplo.test`, depois criar `"bruno@exemplo.test\u00a0"`.
- **Esperado:** 409.
- **Aconteceu:** 201 e um segundo usuário. Com e-mail colado de WhatsApp ou planilha, o funcionário nunca consegue fazer login.
- **Também afeta:** o cadastro de empresa.
- **Causa provável:** `String.trim()` não remove U+00A0, e `strip()` remove.
- **Responsável:** dev-backend.

### B2 [LEVE] Nome com caractere nulo (U+0000) devolve 409 "Conflito com dados existentes"
- **Esperado:** 400.
- **Aconteceu:** o Postgres rejeita o 0x00, e o handler genérico transforma isso em 409.
- **Responsável:** dev-backend.

### B3 [LEVE] Nome só com caracteres invisíveis (U+00A0, U+200B) é aceito
- **Esperado:** 400.
- **Aconteceu:** 201, e o nome aparece em branco no topo da lista.
- **Responsável:** dev-backend.

### S4 confirmado (já conhecido)
Qualquer senha com mais de 72 bytes gera 500. Exemplos: 72 "ç" e também 37 "ç" (74 bytes).

### Observações (não são bugs pela spec)
- O 400 de validação vem com o detail genérico "Invalid request content.", sem dizer o campo. Isso atrapalha o front da Entrega 2.
- Nome com 150 caracteres e espaços nas pontas dá 400, porque a validação roda antes do trim.
- Token com assinatura válida mas sem `empresa_id` gera 500 no /api/me. Só é explorável com o segredo, então depende do S1.
- Senha enviada como número JSON é aceita.

## Testes automatizados
- **Comando:** `cd backend && ./mvnw clean test`.
- **Antes:** 67 testes, 0 falhas.
- **Com o arquivo do QA:** 70 testes, 3 falhas intencionais.
- **Arquivo criado:** `backend/src/test/java/com/saas/validade/usuario/BordasCriacaoUsuarioIntegrationTest.java`, com `b1EmailComEspacoNaoQuebravelNaPontaContaComoJaCadastrado`, `b2NomeComCaractereNuloDa400` e `b3NomeSoComCaracteresInvisiveisDa400`. Os três falham hoje.

## Não testado
- Swagger UI no navegador.
- Expiração real de 8h (foi simulada).
- Carga acima de 200 usuários e concorrência entre instâncias.
- Outra collation do banco.

## Ambiente
A API foi encerrada, e o Postgres continua rodando, sem nenhum volume tocado. Ficaram no banco local só dados fictícios do QA: empresas "Mercadinho QA A/B" e outras, e cerca de 240 usuários `@exemplo.test`.

---

# Rodada de correção 1 (commit c0040d1): QA REPROVADO

B1, B2, B3 e S4 corrigidos e confirmados com a API rodando, inclusive no cadastro de empresa e no login. Os principais CAs continuam passando: CA1, CA4, CA9, CA11, CA12, CA22 e CA27. Também não houve regressão em produto e fornecedor. Testes: 85 passando. Com o arquivo novo do QA são 88, com 3 falhas intencionais.

## Bugs novos
- **B4 [LEVE]** Login com U+0000 no e-mail, em qualquer posição, devolve 409 "Conflito com dados existentes" em vez de 401.
  - **Causa:** o Postgres recusa o 0x00 na consulta.
  - **Regressão parcial:** nas pontas, o `trim()` antigo removia esse caractere.
  - **Impacto:** a resposta não depende de o e-mail existir, então não serve para descobrir e-mails.
- **B5 [LEVE]** Login com senha acima de 72 bytes dá 200 quando os primeiros 72 bytes coincidem com a senha real, porque o BCrypt trunca a senha. Isso é inconsistente com a regra do S4.

Teste que falha hoje: `backend/src/test/java/com/saas/validade/auth/LoginBordasRodada1IntegrationTest.java`.

## Observação fora do escopo
Produto com nome contendo U+0000 dá 409. É a mesma causa do B2, e fornecedor provavelmente também. Fica para a entrega de produto.

---

# Rodada de correção 2 (commit 29ac60f): QA APROVADO

Testado com a API rodando de verdade:
- **B4:** U+0000 no e-mail dá 401 genérico em todas as posições, com e-mail existente ou inexistente.
- **B5:** senha acima de 72 bytes dá 401, e a senha certa continua dando 200.
- **Regressão:** sem problemas no login (U+00A0, maiúsculas, inativo), nos CAs 1, 9, 12, 22 e 27, no cadastro, em produto e em fornecedor.

Testes: `./mvnw clean test` deu 91 testes e 0 falhas.

O S9 foi confirmado e **não é bloqueante**:
- e-mail com caractere C1 (U+0085 etc.) é aceito no cadastro e na criação, mas nunca consegue fazer login;
- é raro em uso real;
- deve ser corrigido junto com o S7.
