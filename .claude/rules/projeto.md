# Estoque_SaaS: regras do projeto

Este arquivo é carregado em toda sessão. Mantenha curto e atualizado.

## Produto

SaaS de controle de validade e estoque para mercadinhos e padarias: validade por lote, alertas de vencimento, giro de estoque e sugestão de compras. Cada empresa cliente (tenant) só enxerga os próprios dados. Uso principal pelo celular. Plano de entregas em `docs/roadmap.md`.

## Stack

- Java / Spring Boot: Java 21, Spring Boot 4.2, Maven (`backend/`, pacote `com.saas.validade`, organizado por funcionalidade). Ver ADR 0001.
- Banco e migrations: PostgreSQL 17 via Docker Compose (porta 5433). Flyway em `backend/src/main/resources/db/migration/V<n>__descricao.sql`. `ddl-auto: validate`.
- Frontend: React + Vite + TypeScript, site responsivo com manifest (atalho na tela inicial), sem service worker, em `frontend/`. Chamadas à API só por `src/api/cliente.ts`. Ver ADR 0005.
- Isolamento entre empresas: coluna `empresa_id` com filtro explícito. `empresaId` só via `TenantContext` (token JWT), repositories só com métodos `...AndEmpresaId`, recurso de outra empresa responde 404, FKs compostas `(id, empresa_id)`. Ver ADR 0002.

## Comandos

Windows/PowerShell, a partir da raiz do projeto:

- Subir o ambiente: `docker compose up -d` e depois `cd backend; .\mvnw.cmd spring-boot:run` (API em http://localhost:8080, Swagger em /swagger-ui.html)
- Build: `cd backend; .\mvnw.cmd clean package`
- Testes: `cd backend; .\mvnw.cmd clean test` (Docker Desktop precisa estar rodando: Testcontainers)
- Frontend: `cd frontend; npm install; npm run dev` (http://localhost:5173). Build: `npm run build` (saída em `frontend/dist`). Testes: `npm test`.
- Passo a passo completo, variáveis de ambiente e acesso pelo celular: `README.md`.

## Regras que não se negociam

1. Nenhum dado de uma empresa aparece para outra.
2. O saldo do estoque só muda por movimentação registrada.
3. O banco só muda por migration nova.
4. Segredo só em variável de ambiente, nunca no git.
5. Não coletar dado pessoal sem finalidade definida.
6. Push, merge e deploy são feitos pelo dono, nunca por agente.
7. Não afirmar que algo funciona sem ter executado.

## Idioma

Documentos, mensagens ao usuário e commits em português. Nomes no código seguem o padrão que já existe no projeto.

## Decisões

- 2026-12-17: Spring Boot 4.2 em vez de 3.x, porque a 3.x está no fim do suporte (ADR 0001).
- 2026-12-17: isolamento por `empresa_id` explícito e JWT com resource server, por ser simples e testável (ADR 0002).
- 2026-12-17: MVP inclui validade, giro e sugestão de compras. As entregas de validade vêm primeiro, para os pilotos começarem cedo e gerarem o histórico que o giro exige (ADR 0003).
- 2026-12-17: papéis no MVP são só DONO e FUNCIONARIO. COMPRADOR fica para depois, porque o dono cuida das compras.
- 2026-12-17: frontend em React + Vite + TypeScript, por causa do uso no celular, da câmera para código de barras e do volume de material de estudo.
- 2026-12-17: `CLAUDE.md` e `docs/` são versionados. Só `docs/privado/` fica fora do git.
- 2026-12-17: site responsivo com manifest, sem service worker (sem offline). Service worker só depois do MVP, se os pilotos pedirem, porque é fonte de bugs de cache difíceis de depurar e a câmera funciona num site comum em HTTPS.
- 2026-12-17: frontend base (ADR 0005): token no `localStorage`, 401 centralizado em `cliente.ts`, 400 com `campos` em português, CORS por `CORS_ALLOWED_ORIGINS` e dependências mínimas. CSP fica para a Entrega 11.
