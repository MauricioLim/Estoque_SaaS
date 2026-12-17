# Spec: Gestão de usuários (fechamento da Entrega 1)

**Status:** aprovada pelo dono em 2026-12-17, com as sugestões de todas as dúvidas.

## Problema
Hoje cada empresa tem um único usuário, o DONO criado no cadastro. Quem trabalha na loja (estoquista, caixa, repositor) não tem acesso próprio, então usa a senha do dono ou não usa o sistema. Isso trava o uso diário: o registro de entradas e saídas, que é o que mais pesa no produto, precisa ser feito por quem está na loja. O dono também precisa conseguir cortar o acesso de quem saiu da empresa sem apagar o histórico dessa pessoa.

O front (Entrega 2) também precisa saber quem está logado e de qual empresa ("Mercadinho X, olá Ana") sem decodificar o token.

## Quem usa
- **Dono da loja (DONO):** cadastra funcionários, vê quem tem acesso, corta e devolve acesso.
- **Funcionário (FUNCIONARIO):** não gerencia usuários. Só consulta os próprios dados e os da empresa (`/api/me`).

## Histórias
- H1: Como DONO, quero cadastrar um funcionário com nome, e-mail e senha inicial, para que ele registre movimentações com o próprio acesso, sem usar a minha senha.
- H2: Como DONO, quero ver a lista de usuários da minha empresa, ativos e inativos, para saber quem tem acesso.
- H3: Como DONO, quero desativar um funcionário, para cortar o acesso de quem saiu sem perder o histórico dele.
- H4: Como DONO, quero reativar um funcionário desativado, para devolver o acesso sem criar outro cadastro.
- H5: Como usuário logado (DONO ou FUNCIONARIO), quero consultar meus dados e os da minha empresa, para que o app mostre quem está logado e em qual empresa.
- H6: Como dono do produto, quero que só o DONO gerencie usuários e que nenhuma empresa veja ou mexa em usuário de outra, para manter o isolamento e a autoridade do dono.

## Regras de negócio
- RN1: Nesta entrega existem só DONO e FUNCIONARIO. Todo usuário criado pela gestão de usuários é FUNCIONARIO, e o pedido de criação não escolhe papel (se vier no corpo, é ignorado). O único DONO de cada empresa é o criado no cadastro da empresa.
- RN2: O e-mail é único no sistema todo, porque o login é feito só pelo e-mail. Ele passa pela mesma normalização do cadastro (sem espaços nas pontas, em minúsculas). Se já estiver em uso, por usuário ativo ou inativo, de qualquer empresa, a criação é recusada com a mesma mensagem do cadastro ("E-mail já cadastrado").
- RN3: A validação é a mesma do cadastro de empresa: nome obrigatório, até 150 caracteres; e-mail obrigatório e válido, até 254; senha de 8 a 72 caracteres. A senha nunca aparece em nenhuma resposta.
- RN4: Todo usuário criado pertence à empresa de quem está logado. A empresa vem sempre do token, nunca da requisição (ADR 0002).
- RN5: Usuário inativo não consegue fazer login e recebe a mesma resposta de credenciais erradas (401 genérico).
- RN6: Nada é apagado. Desativar só muda a situação para inativo, e o usuário continua na lista e no histórico.
- RN7: A empresa sempre tem pelo menos um DONO ativo. Nesta entrega, nenhum DONO pode ser desativado pela gestão de usuários, e isso inclui o DONO desativar a si mesmo.
- RN8: Desativar quem já está inativo, ou reativar quem já está ativo, é idempotente: responde sucesso com a situação atual e não muda nada.
- RN9: Só o DONO acessa as rotas de gestão de usuários: listar, buscar por id, criar, desativar e reativar. O FUNCIONARIO recebe 403. Isso fecha também a listagem e a busca por id que já existem e hoje estão abertas.
- RN10: Usuário de outra empresa é tratado como inexistente: responde 404 (ADR 0002).
- RN11: `/api/me` atende qualquer usuário autenticado e devolve só os dados do próprio usuário (id, nome, e-mail, papel, situação) e da própria empresa (id, nome).
- RN12: Conforme o ADR 0002, quem é desativado continua com o token que já tinha até ele expirar (8h). Esta entrega não revoga tokens. Exceção: `/api/me` consulta o usuário no banco e responde 401 se ele estiver inativo, para o front levar ao login.
- RN13: A lista vem ordenada por nome e mostra a situação de cada usuário. Lista só com o DONO é um caso normal.

## Critérios de aceite
**H1: criar funcionário**
- CA1 (H1): Dado um DONO autenticado, quando ele cria um usuário com nome, e-mail e senha válidos, então a resposta é 201 com id, nome, e-mail, papel FUNCIONARIO e ativo verdadeiro, sem senha nem hash.
- CA2 (H1): Dado um funcionário recém-criado, quando ele faz login com e-mail e senha inicial, então recebe um token com papel FUNCIONARIO e a empresa do DONO que o criou.
- CA3 (H1): Dado um DONO autenticado, quando ele cria um usuário mandando `papel = DONO` no corpo, então o usuário é criado como FUNCIONARIO.
- CA4 (H1, erro): Dado que "ana@x.com" é usado na empresa B, quando o DONO da empresa A cria um usuário com " Ana@X.com ", então a resposta é 409 com a mensagem do cadastro e nada é criado.
- CA5 (H1, erro): Dado um usuário inativo com "joao@x.com", quando o DONO cria outro usuário com esse e-mail, então a resposta é 409.
- CA6 (H1, erro): Quando o DONO cria um usuário com senha de 7 ou de 73 caracteres, sem nome, ou com e-mail inválido, então a resposta é 400 e nada é criado.

**H2: listar**
- CA7 (H2): Dado uma empresa com o DONO, um funcionário ativo e um inativo, quando o DONO lista os usuários, então a resposta é 200 com exatamente os 3, ordenados por nome, cada um com a situação correta.
- CA8 (H2): Dado uma empresa recém-cadastrada, quando o DONO lista os usuários, então a lista tem só o DONO.
- CA9 (H2, erro): Quando um FUNCIONARIO chama a listagem ou a busca por id, então a resposta é 403.

**H3: desativar**
- CA10 (H3): Dado um funcionário ativo de A, quando o DONO de A o desativa, então a resposta é 200 com ativo falso e ele continua na listagem como inativo.
- CA11 (H3): Dado um funcionário desativado, quando ele faz login com a senha correta, então a resposta é 401 com a mesma mensagem de senha errada.
- CA12 (H3, erro): Quando o DONO tenta desativar a si mesmo, então a resposta é 409, com mensagem explicando que o dono não pode ser desativado, e ele continua ativo e consegue fazer login.
- CA13 (H3): Dado um funcionário já inativo, quando o DONO o desativa de novo, então a resposta é 200 e ele continua inativo.
- CA14 (H3, erro): Quando o DONO desativa um id inexistente, então a resposta é 404.

**H4: reativar**
- CA15 (H4): Dado um funcionário inativo, quando o DONO o reativa, então a resposta é 200 com ativo verdadeiro e ele volta a fazer login com a senha que já tinha.
- CA16 (H4): Dado um funcionário já ativo, quando o DONO o reativa, então a resposta é 200 e nada muda.
- CA17 (H4, erro): Quando um FUNCIONARIO tenta desativar ou reativar qualquer usuário, inclusive a si mesmo, então a resposta é 403 e nada muda.

**H5: /api/me**
- CA18 (H5): Dado um DONO autenticado, quando ele chama `GET /api/me`, então a resposta é 200 com o id, o nome, o e-mail, o papel DONO e a situação dele, e o id e o nome da empresa.
- CA19 (H5): Dado um FUNCIONARIO autenticado, quando ele chama `GET /api/me`, então a resposta é 200 com os dados dele (papel FUNCIONARIO) e os da empresa dele.
- CA20 (H5): A resposta de `/api/me` não contém senha, hash nem dados de outros usuários.
- CA21 (H5, erro): Quando `GET /api/me` é chamado sem token, com token inválido ou com token expirado, então a resposta é 401.
- CA27 (H5, erro): Dado um funcionário desativado com token ainda válido, quando ele chama `GET /api/me`, então a resposta é 401.

**H6: papel e isolamento**
- CA22 (H6): Dado as empresas A e B, quando o DONO de B busca, desativa ou reativa um usuário de A pelo id, então a resposta é 404 e o usuário de A não muda.
- CA23 (H6): Dado as empresas A e B, quando o DONO de A cria um funcionário, então ele não aparece na listagem do DONO de B.
- CA24 (H6): Dado um funcionário de A, quando ele chama `/api/me`, então a empresa devolvida é A.
- CA25 (H6, erro): Quando qualquer rota de gestão de usuários é chamada sem token, então a resposta é 401.
- CA26 (H6): O teste de isolamento de usuários que já existe continua passando.

## Permissões
| Ação | DONO | FUNCIONARIO | Sem login |
|---|---|---|---|
| Listar usuários da própria empresa | sim | 403 | 401 |
| Ver usuário por id da própria empresa | sim | 403 | 401 |
| Criar funcionário | sim (sempre FUNCIONARIO) | 403 | 401 |
| Desativar usuário | sim, exceto a si mesmo e outro DONO | 403 | 401 |
| Reativar usuário | sim | 403 | 401 |
| Excluir usuário | ninguém (não existe exclusão) | ninguém | ninguém |
| Próprios dados e da empresa (`/api/me`) | sim | sim | 401 |
| Qualquer ação sobre usuário de outra empresa | 404 | 403 (o papel é checado antes) | 401 |

## Dados pessoais
| Dado | Finalidade | Precisa mesmo? |
|---|---|---|
| Nome do funcionário | Identificar quem fez cada movimentação e aparecer na lista | Sim |
| E-mail do funcionário | Identificador de login (único no sistema). Nesta entrega não é usado para enviar e-mail | Sim |
| Senha | Autenticação. Guardada só como hash, nunca devolvida | Sim |

Nenhum outro dado é pedido. Para a LGPD: a política de privacidade (Entrega 11) deve citar que o dono da loja cadastra os dados dos funcionários e é responsável por eles.

## Fora do escopo
- Criar outro DONO e promover ou rebaixar papel.
- Editar nome ou e-mail de usuário.
- Trocar a própria senha e o DONO redefinir a senha de um funcionário.
- Recuperação de senha por e-mail.
- Revogar token ou derrubar a sessão de quem foi desativado.
- Excluir usuário.
- Paginação, busca e filtro na lista de usuários.
- Papel COMPRADOR.
- Editar os dados da empresa.
- Telas (Entrega 2).
- Log de auditoria.

## Decisões do dono (2026-12-17)
1. Um único DONO por empresa no MVP. O suporte resolve os casos de exceção.
2. Desativar e reativar são idempotentes (200, sem mudança).
3. O funcionário não troca a senha nesta entrega. A troca e a redefinição entram na Entrega 2a do roadmap.
4. `/api/me` de usuário inativo com token válido responde 401 (CA27).
5. O 409 para e-mail usado em outra empresa é aceito.

## Notas para quem implementar (não fazem parte da spec)
- `GET /api/usuarios` e `GET /api/usuarios/{id}` hoje não restringem papel. O `SecurityConfig` já converte a claim `papel` em `ROLE_DONO` e `ROLE_FUNCIONARIO`, mas nenhuma regra usa isso.
- O login já recusa usuário inativo com 401 genérico (`AuthService.login`). Basta cobrir com teste.
- A validação de senha (8 a 72) e a normalização de e-mail já existem em `CadastroRequest` e `AuthService.normalizarEmail`.
