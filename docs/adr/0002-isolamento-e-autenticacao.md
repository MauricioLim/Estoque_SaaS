# ADR 0002: Isolamento por `empresa_id` explícito e autenticação JWT com resource server

**Data:** 2026-12-17
**Status:** aceita

## Contexto
O produto é SaaS multi-tenant: uma instalação atende todas as empresas. Vazamento de dados entre clientes é o pior defeito possível. A dupla trabalha em tempo parcial, então a solução precisa ser simples de entender e de depurar.

Opções de isolamento avaliadas: coluna `empresa_id` com filtro explícito, `@TenantId` do Hibernate, Row Level Security do PostgreSQL e schema por tenant.

## Decisão
1. **Isolamento:** toda tabela de dados de cliente tem `empresa_id`. O filtro é explícito no código:
   - o `empresaId` vem sempre do token, via `TenantContext`; nunca de path, query ou corpo;
   - repositories expõem apenas métodos com empresa (`findByIdAndEmpresaId`, `findAllByEmpresaId...`); não usar `findById` puro em entidade de cliente;
   - recurso de outra empresa responde **404** (não 403), para não revelar que existe;
   - todo módulo tem teste de isolamento (empresa A não vê, altera nem baixa dados da empresa B).
2. **Autenticação:** Spring Security resource server com JWT assinado em HS256 (chave em `JWT_SECRET`). O token carrega `sub` (id do usuário), `empresa_id` e `papel`. Sessão stateless.

## Consequências
- Simples, visível e testável; sem infraestrutura extra.
- Risco: esquecer o filtro numa consulta. Mitigado pelas regras acima e pelos testes de isolamento.
- Migração futura para `@TenantId` ou RLS é possível sem mudar o schema.
- Token não é revogável antes de expirar: usuário desativado continua acessando até a expiração (8h). Aceitável no MVP; rever se houver necessidade.
