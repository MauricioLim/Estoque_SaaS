# ADR 0004: Autorização por papel checada por URL no `SecurityConfig`

**Data:** 2026-12-17
**Status:** aceita

## Contexto
A entrega "gestão de usuários" (`docs/entregas/2026-12-17-gestao-usuarios/`) cria o papel FUNCIONARIO ao lado do DONO. Só o DONO pode listar, buscar, criar, desativar e reativar usuários (RN9). O token já carrega a claim `papel`, e o `SecurityConfig` já a converte em `ROLE_DONO` e `ROLE_FUNCIONARIO` (ADR 0002), mas nenhuma regra usava isso.

O ADR 0002 manda responder 404 para recurso de outra empresa, e o token não é revogado antes de expirar (8h). Era preciso definir onde checar o papel, em que ordem isso fica em relação ao 404 e como tratar o usuário desativado.

## Decisão
1. **Papel checado por URL, no `SecurityConfig`:** `requestMatchers(...).hasRole("DONO")` antes de `anyRequest().authenticated()`. A checagem acontece no filtro, antes do controller. Não usamos `@EnableMethodSecurity` com `@PreAuthorize` por método: seria mais um mecanismo, espalhado pelos controllers, e é fácil esquecer a anotação num método novo. Por URL, a regra fica num lugar só e cobre automaticamente toda rota nova sob o mesmo prefixo.
2. **403 antes de 404:** como o papel é checado antes de qualquer consulta, o FUNCIONARIO recebe 403 em `/api/usuarios/**` mesmo quando o id é de outra empresa. Isso não revela nada, porque a resposta é a mesma para qualquer id. Para o DONO, recurso de outra empresa continua 404 (ADR 0002).
3. **Um único DONO por empresa no MVP:** é o usuário criado no cadastro da empresa. Todo usuário criado pela gestão é FUNCIONARIO, e o pedido de criação não escolhe papel (se vier no corpo, é ignorado). O DONO não pode ser desativado, nem por ele mesmo: a tentativa responde 409. Casos de exceção (troca de dono, por exemplo) ficam com o suporte.
4. **Usuário desativado:** `GET /api/me` consulta o usuário no banco e responde 401 se ele estiver inativo, para o front levar ao login. As demais rotas continuam aceitando o token até ele expirar, conforme o ADR 0002. Não há revogação de token.

## Consequências
- Toda rota nova restrita a papel precisa de uma linha no `SecurityConfig` e de um teste que prove o 403 para o papel sem acesso. Rota fora de um prefixo já coberto fica aberta a qualquer autenticado se a linha for esquecida.
- Mover a checagem de papel para o service ou para `@PreAuthorize` com consulta ao banco mudaria a ordem: o FUNCIONARIO passaria a receber 404 para recurso de outra empresa. Os testes de permissão da gestão de usuários (`PermissaoUsuarioIntegrationTest`) protegem esse comportamento.
- Regras por URL não expressam condições sobre o recurso (por exemplo, "só o próprio usuário"). Se isso aparecer, reavaliar `@PreAuthorize` ou a checagem no service, registrando em novo ADR.
- Um funcionário desativado ainda pode chamar as demais rotas por até 8h. Aceito no MVP; o front sai da sessão ao receber 401 do `/api/me`.
- Promover ou rebaixar papel e ter mais de um DONO ficam fora do MVP; o modelo (`papel` por usuário) já comporta isso.
