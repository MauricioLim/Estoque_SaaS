# Contexto: SaaS de controle de validade, giro e compras para pequenos comércios

## Visão geral
Produto SaaS multi-tenant, revendido por assinatura mensal a pequenos comércios (mercadinhos, padarias, pequenas distribuidoras), principalmente em Santa Catarina. Uma única instalação hospedada por nós atende todos os clientes, com isolamento de dados por empresa.

## Sócios
- Mauricio: estudante de Ciência da Computação (FURB), foco em backend Java, nível júnior/estagiário. Responsável principalmente por [backend / preencher].
- Sócio: [nome, especialidade e responsabilidades: front-end, comercial, etc.].
- Disponibilidade: tempo parcial, cerca de 10 a 15 horas por semana cada.
- Status do acordo de sociedade: [pendente / assinado]. Precisa definir papéis, divisão de receita e saída de sócio.

## A dor que resolvemos
- Produto vencido na prateleira gera prejuízo direto, e o controle costuma ser de cabeça ou em papel.
- Compra no "achismo": estoque parado por meses e falta do item mais vendido.
- Sistemas existentes (PDV/ERP) costumam ser caros e complexos. Nosso diferencial é simplicidade e preço.

## Escopo
Validade, giro e compras fazem parte do MVP (ADR 0003). A ordem das entregas está em `docs/roadmap.md`.

**MVP, Parte A: validade por lote** (entregas 1 a 11; ao final, marco de piloto)
- Login, cadastro de empresa, isolamento e gestão de usuários (papéis DONO e FUNCIONARIO).
- Cadastro de produtos e fornecedores (com prazo de entrega).
- Entrada de lotes com validade e quantidade.
- Baixa por FEFO. Movimentações imutáveis com tipo (entrada, venda, descarte, promoção, ajuste) e origem (manual, importação, ajuste).
- Painel "vence em 3, 7 e 15 dias". Alerta diário por e-mail (WhatsApp depois).
- Importação de produtos por planilha e leitura de código de barras pela câmera.
- Relatório mensal de perdas por produto e fornecedor.
- Preparação para produção: deploy, HTTPS, backup, termos de uso e política de privacidade.

**MVP, Parte B: giro e compras** (entregas 12 a 15, em paralelo aos pilotos, que geram o histórico de saídas)
- Importação de CSV de vendas do PDV/ERP do cliente.
- Giro: dias sem venda, média de saída, produtos parados, curva ABC.
- Sugestão de compras: ponto de reposição (demanda média x prazo do fornecedor + estoque de segurança), com cuidado para perecíveis.

**Depois do MVP:** papel COMPRADOR, alertas por WhatsApp, recuperação de senha, cobrança da assinatura, pedido de compra formal (lista completa no roadmap).

**Integração direta com ERP** (somente sob demanda de cliente pagante)
- Camada de adaptadores, um por ERP, sem afetar o núcleo. Cobrada como implantação à parte.
- Questão em aberto: em SaaS, como acessar o ERP que roda na rede local do cliente (agente local, exportação agendada etc.).

## Decisões já tomadas
- Modelo de entrega: SaaS multi-tenant.
- Produto unifica validade com giro e compras, tudo no MVP, com as entregas de validade primeiro (ADR 0003).
- Arquitetura: monólito modular em Spring Boot, organizado por funcionalidade.
- Stack: Java 21, Spring Boot 4.2 (ADR 0001), PostgreSQL 17, Flyway, Docker Compose. Frontend PWA em React + Vite + TypeScript.
- Uso principal será pelo celular.
- Papéis no MVP: DONO (usuários, relatórios, compras, ajustes) e FUNCIONARIO (entrada e baixa). COMPRADOR fica para depois.
- Autenticação JWT com Spring Security resource server (ADR 0002).

## Pontos importantes de modelagem
- Entidades principais: Empresa, Usuario, Produto, Fornecedor, Lote, Movimentacao (e, na Parte B, importação de vendas; giro e sugestão de compra são calculados a partir das movimentações).
- Isolamento por empresa: coluna `empresa_id` com filtro explícito; empresa vem só do token via `TenantContext`; recurso de outra empresa responde 404; FKs compostas `(id, empresa_id)` (ADR 0002).
- Lote é a entidade central: o saldo vive no lote, não no produto.
- O maior atrito do produto é o cadastro inicial e o registro de saídas. O MVP deve incluir importação de planilha e leitura de código de barras.

## Código existente
O Mauricio tem um projeto próprio, Estoque_Spring (API REST em Spring Boot com JWT, JPA/Hibernate, upload de imagem, MySQL, deploy em VM com Nginx). A autenticação já foi feita do zero neste repositório (JWT multi-tenant), então não há reaproveitamento previsto; no máximo, consultar a configuração de deploy com Nginx. Não será usado diretamente: o produto terá repositório novo, com domínio remodelado para empresa e lote. Pendente combinar por escrito se esse código entra na sociedade.

## Hipóteses de preço (a validar com clientes)
- Essencial (validade): R$ 59 a R$ 119 por mês.
- Completo (com giro e compras): R$ 149 a R$ 299 por mês.
- Integração com ERP: taxa de implantação entre R$ 1.000 e R$ 3.000 e adicional mensal de R$ 100 a R$ 300.
Esses valores são estimativas, não dados de mercado.

## Validação planejada
- Entrevistar 5 a 10 donos de mercadinhos e padarias da região (Blumenau e arredores) sobre como controlam validade e quanto perdem por mês.
- Conseguir 2 a 3 pilotos gratuitos por 30 dias e depois passar para cobrança.
- Pilotos começam no marco de piloto (fim da entrega 11 do roadmap), sem esperar giro e compras.
- Critério para considerar o MVP validado: pelo menos 2 clientes dispostos a pagar e com uso semanal real.

## Riscos conhecidos
- Ticket baixo exige muitos clientes e um canal de venda barato.
- Tempo parcial dos dois sócios.
- Escopo crescendo: ideias novas vão para uma lista e só são discutidas ao fim de cada fase.
- Custo da API oficial do WhatsApp (por isso começar com e-mail).
- LGPD, backup e suporte como responsabilidade da dupla, por ser SaaS.

## Status atual
- Atualizado em 2026-12-17. MVP, Parte A, entrega 1 (base) em andamento.
- Feito (ainda sem commit, testes de integração não executados): cadastro de empresa, login JWT, isolamento, CRUD de fornecedor e produto pela API.
- Próximos passos: rodar os testes e commitar a base; concluir a entrega 1 (gestão de usuários e restrição por papel).
- Entrevistas realizadas: [preencher].
