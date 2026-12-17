# ADR 0003: Giro e sugestão de compras entram no MVP, depois da validade

**Data:** 2026-12-17
**Status:** aceita

## Contexto
O plano original dividia o produto em fases: Fase 1 (MVP) só com controle de validade, e Fase 2 (giro e compras) apenas para clientes com histórico de saídas e depois de pelo menos 2 clientes dispostos a pagar. O dono do produto considera giro e sugestão de compras parte do núcleo da proposta de valor ("ficar sem o que vende bem e comprar demais do que fica parado") e decidiu incluí-los no MVP.

Restrições: a dupla trabalha 10 a 15 horas por semana cada; giro e compras só dão resultado útil com semanas de vendas registradas, que um cliente novo não tem.

## Decisão
1. O MVP inclui validade, giro e sugestão de compras, em 15 entregas (`docs/roadmap.md`).
2. **Parte A (entregas 1 a 11):** validade por lote, alertas, importação de produtos, relatório de perdas e preparação para produção. Ao final, **marco de piloto**: 2 ou 3 clientes começam a usar.
3. **Parte B (entregas 12 a 15):** importação de vendas, giro, curva ABC e sugestão de compras, desenvolvidas em paralelo aos pilotos.
4. Giro e sugestão de compras são calculados a partir das movimentações de VENDA. Não há tabela própria de vendas além do registro de importação.

## Consequências
- O produto entregue fica mais completo, o que sustenta o plano "Completo" de preço (hipótese a validar).
- O caminho até o MVP completo fica mais longo. Mitigação: pilotos começam no marco da Parte A, sem esperar a Parte B.
- Deixa de existir o portão "só construir giro depois de 2 clientes dispostos a pagar". Risco: construir a Parte B sem validar que os clientes querem e conseguem fornecer dados de venda. Mitigação: usar o feedback dos pilotos para ajustar ou adiar as entregas 12 a 15 antes de começá-las.
- Os pilotos geram o histórico de saídas necessário para testar as fórmulas de giro e compras com dados reais.
- O critério "2 clientes dispostos a pagar com uso semanal real" passa a ser o critério de validação do MVP.
