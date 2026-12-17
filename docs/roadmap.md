# Roadmap do MVP

**Status:** aprovado em 2026-12-17. Escopo registrado no ADR 0003.

## Princípios

- Cada entrega funciona e pode ser testada sozinha, de ponta a ponta (API, tela quando houver, testes, incluindo isolamento entre empresas).
- A ordem importa: cada entrega usa só o que as anteriores já entregaram.
- Uma entrega por vez pela esteira `/entregar`. Ideias novas vão para "Depois do MVP" e só são discutidas ao fim do MVP.
- O MVP inclui validade, giro e compras (decisão de 2026-12-17). As entregas de validade vêm primeiro. **Marco de piloto:** ao fim da entrega 11, o produto já resolve a dor do vencido e pode ir para os 2 ou 3 pilotos. O giro (entregas 12 a 15) precisa de semanas de histórico de saídas, que os próprios pilotos vão gerar.

## Pré-requisito (manual, sem /entregar)

O código da base existe, mas está sem commit, e a esteira exige `git status` limpo.

1. Abrir o Docker Desktop.
2. `cd backend; .\mvnw.cmd clean test` e conferir se tudo passa.
3. Fazer o commit na `main`: código atual, `.gitignore`, `CLAUDE.md`, `docs/` e `.claude/`.

---

## Parte A: validade (até o marco de piloto)

### Entrega 1: base (login, empresa, isolamento e usuários)

Já pronto: cadastro de empresa com usuário DONO, login JWT, `TenantContext`, isolamento de usuário, produto e fornecedor.

Falta:
- O DONO cria um funcionário (nome, e-mail, senha inicial), lista os usuários e desativa ou reativa um deles.
- Restrição por papel: só o DONO gerencia usuários. O FUNCIONARIO recebe 403 nessas rotas.
- Usuário desativado não faz login.
- O DONO não pode desativar a si mesmo, para a empresa nunca ficar sem dono.
- `GET /api/me` devolve dados do usuário logado e da empresa (vai ser usado pelo front).
- Teste de isolamento: o DONO da empresa A não vê nem desativa usuário da B.

**Como testar:** pelo Swagger, cadastrar 2 empresas, criar funcionários, tentar operações cruzadas e operações de DONO com token de FUNCIONARIO.

```
/entregar Fechar a base do sistema. Já existem cadastro de empresa, login JWT e isolamento por TenantContext (ver ADR 0002). Falta a gestão de usuários: o DONO cria funcionário com nome, e-mail e senha inicial, lista, desativa e reativa usuários; só DONO acessa essas rotas (FUNCIONARIO recebe 403); usuário inativo não faz login; o DONO não pode desativar a si mesmo; criar GET /api/me com dados do usuário logado e da empresa. Incluir testes de papel e de isolamento entre empresas.
```

### Entrega 2: frontend base (site responsivo, cadastro e login)

- Projeto `frontend/` com React + Vite + TypeScript, site responsivo com manifest (atalho na tela inicial), sem service worker.
- Telas de criar conta (empresa + dono), login, sair e tela inicial com o nome da empresa (via `/api/me`).
- Token guardado no navegador. Token expirado volta para o login.
- Tela de usuários para o DONO (lista, criar funcionário, desativar).
- Backend: CORS liberado só para a origem do front, configurável por variável de ambiente.
- README com os comandos para rodar o front.

**Como testar:** no celular ou no modo responsivo do navegador, criar conta, entrar, sair, criar funcionário e entrar com ele.

```
/entregar Criar o frontend em frontend/ com React, Vite e TypeScript, como site responsivo para uso no celular. Telas: criar conta (empresa e dono), login, sair, tela inicial com nome da empresa usando GET /api/me, e tela de usuários só para o DONO (listar, criar funcionário, desativar). Token expirado leva ao login. No backend, liberar CORS apenas para a origem do front, configurada por variável de ambiente. Documentar os comandos de rodar e build.
```

### Entrega 2a: troca e redefinição de senha

Incluída em 2026-12-17, durante a spec da Entrega 1. Sem isso, o funcionário fica preso à senha inicial que o dono escolheu.
- O usuário logado troca a própria senha, informando a atual.
- O DONO define uma nova senha para um funcionário da empresa.
- Telas das duas ações.

**Como testar:** trocar a própria senha e entrar com a nova; o DONO redefine a senha de um funcionário, que entra com ela.

```
/entregar Troca e redefinição de senha. O usuário logado troca a própria senha informando a senha atual; o DONO define uma nova senha para um funcionário da própria empresa (FUNCIONARIO recebe 403, usuário de outra empresa responde 404). Mesmas regras de senha do cadastro (8 a 72 caracteres). Telas no frontend para as duas ações. Testes de papel, de senha atual errada e de isolamento entre empresas.
```

### Entrega 3: telas de produtos e fornecedores

A API já existe. Esta entrega cobre só as telas e os ajustes que aparecerem nela.
- Lista com busca por nome, cadastro, edição e inativação de fornecedor (com prazo de entrega) e de produto (unidade, código de barras digitado, fornecedor principal).
- Mensagens claras para código de barras duplicado e erros de validação.

**Como testar:** cadastrar fornecedores e produtos pelo celular, buscar, editar e inativar.

```
/entregar Criar as telas de fornecedores e produtos no frontend usando a API que já existe em /api/fornecedores e /api/produtos: listar com busca por nome, cadastrar, editar e inativar. Produto tem unidade, código de barras digitado e fornecedor principal; fornecedor tem telefone e prazo de entrega. Mostrar mensagens claras de erro de validação e de código de barras duplicado. Uso principal no celular.
```

### Entrega 4: entrada de lote

- Tabelas `lote` (produto, data de validade, quantidade inicial, saldo, custo unitário opcional) e `movimentacao` (imutável: tipo, origem, quantidade, lote, usuário, data/hora). Já com todos os tipos (ENTRADA, VENDA, DESCARTE, PROMOCAO, AJUSTE) e origens (MANUAL, IMPORTACAO, AJUSTE) previstos, mesmo que só ENTRADA seja usada agora.
- Registrar entrada: cria o lote e uma movimentação ENTRADA na mesma transação. O saldo é consequência das movimentações.
- Listar os lotes de um produto com saldo e validade, e o saldo total do produto.
- Tela de entrada de lote (escolher produto, validade, quantidade).
- Testes: saldo após entrada, validade no passado rejeitada, isolamento (empresa B não dá entrada em produto da A nem vê os lotes dela).

**Como testar:** dar entrada em 2 lotes do mesmo produto com validades diferentes e ver o saldo por lote e o total.

```
/entregar Registrar entrada de lote. Criar as tabelas lote (produto, validade, quantidade inicial, saldo, custo unitário opcional) e movimentacao (imutável, com tipo ENTRADA/VENDA/DESCARTE/PROMOCAO/AJUSTE, origem MANUAL/IMPORTACAO/AJUSTE, quantidade, lote, usuário e data/hora). A entrada cria o lote e a movimentação ENTRADA na mesma transação; o saldo só muda por movimentação. Listar lotes de um produto com saldo e validade e mostrar o saldo total. Tela de entrada de lote no celular. Testes de saldo, de validação e de isolamento entre empresas.
```

### Entrega 5: baixa por FEFO e ajuste

- Baixa por produto (VENDA, DESCARTE ou PROMOCAO): consome os lotes com saldo do que vence primeiro para o último, gerando uma movimentação por lote afetado.
- Baixa maior que o saldo total é rejeitada inteira, sem baixa parcial.
- Descarte pode ser feito em um lote específico (o vencido), não só por FEFO.
- AJUSTE de um lote específico (para mais ou para menos) com motivo obrigatório. Só o DONO pode fazer.
- Histórico de movimentações por produto. Movimentações não são editadas nem apagadas: erro se corrige com outro ajuste.
- Proteção contra duas baixas simultâneas no mesmo lote (saldo nunca fica negativo).
- Tela de baixa e de histórico.

**Como testar:** com 3 lotes de validades diferentes, dar baixa de uma quantidade que atravesse 2 lotes e conferir quais foram consumidos.

```
/entregar Baixa de estoque por FEFO. Baixa por produto do tipo VENDA, DESCARTE ou PROMOCAO consome os lotes do que vence primeiro para o último, gerando uma movimentação por lote; baixa maior que o saldo é rejeitada inteira. Descarte também pode ser feito num lote específico. AJUSTE de um lote específico, para mais ou para menos, com motivo obrigatório e só para o DONO. Histórico de movimentações por produto; nada é editado nem apagado. Garantir que baixas simultâneas não deixem saldo negativo. Telas de baixa e histórico. Testes unitários do FEFO, de concorrência e de isolamento.
```

### Entrega 6: leitura de código de barras pela câmera

- Componente de leitura pela câmera do celular, reaproveitado no cadastro de produto, na entrada de lote e na baixa.
- Na entrada e na baixa, ler o código abre o produto. Código desconhecido oferece cadastrar o produto já com o código preenchido.
- Alternativa de digitar o código quando a câmera não estiver disponível ou não tiver permissão.

**Como testar:** num celular real (a câmera exige HTTPS ou localhost), ler a embalagem de um produto cadastrado e de um não cadastrado.

```
/entregar Leitura de código de barras pela câmera do celular no frontend, num componente reutilizado no cadastro de produto, na entrada de lote e na baixa. Código lido abre o produto pela API GET /api/produtos/codigo-barras/{codigo}; código desconhecido oferece cadastrar o produto com o código preenchido. Sempre permitir digitar o código quando a câmera não estiver disponível ou sem permissão. Documentar como testar no celular, já que a câmera exige HTTPS.
```

### Entrega 7: painel de vencimentos

- Tela inicial com 4 grupos: vencidos com saldo, vence em até 3, até 7 e até 15 dias. Cada item mostra produto, lote, validade, saldo e valor em risco (se houver custo).
- Ações rápidas a partir do item: descartar ou marcar promoção (reusa a baixa da entrega 5).
- "Hoje" calculado no fuso de São Paulo.

**Como testar:** criar lotes com validades de ontem, +2, +6 e +14 dias e conferir os grupos.

```
/entregar Painel de vencimentos como tela inicial: grupos de vencidos com saldo, vence em até 3, até 7 e até 15 dias, mostrando produto, lote, validade, saldo e valor em risco quando houver custo. A partir de cada item, ações rápidas de descartar ou dar baixa como promoção, reusando a baixa existente. Calcular datas no fuso America/Sao_Paulo. Só lotes com saldo maior que zero. Testes das faixas de dias e de isolamento.
```

### Entrega 8: alerta diário por e-mail

- Tarefa agendada uma vez por dia (horário configurável) que envia a cada empresa um resumo dos vencimentos (mesmos grupos do painel).
- Destinatários: usuários DONO ativos. Empresa sem nada vencendo não recebe e-mail.
- Provedor de e-mail via SMTP configurado por variáveis de ambiente. Em desenvolvimento, usar um servidor de e-mail falso (ex.: Mailpit no docker compose).
- Registro de envio para não mandar em duplicidade se a aplicação reiniciar.

**Como testar:** subir o Mailpit, disparar o job manualmente (endpoint restrito ou perfil de dev) e ver o e-mail.

```
/entregar Alerta diário de vencimento por e-mail. Job agendado uma vez por dia, em horário configurável, que envia para os usuários DONO ativos de cada empresa um resumo com os mesmos grupos do painel de vencimentos; empresa sem itens não recebe. SMTP configurado por variáveis de ambiente e Mailpit no docker compose para desenvolvimento. Registrar envios para não duplicar após reinício. Os dados de uma empresa nunca podem ir no e-mail de outra: testar isso.
```

### Entrega 9: importação de produtos por planilha

- Upload de CSV com modelo para baixar (nome, código de barras, unidade, fornecedor).
- Prévia antes de gravar: linhas válidas, erros por linha e duplicados. O usuário confirma e só então grava.
- Limite de tamanho do arquivo e de linhas. Aceitar separador `;` e acentuação do Excel brasileiro.

**Como testar:** importar uma planilha exportada do Excel com linhas certas, erradas e repetidas.

```
/entregar Importação de produtos por planilha CSV. Disponibilizar modelo para baixar com nome, código de barras, unidade e fornecedor. Upload mostra prévia com linhas válidas, erros por linha e duplicados; só grava após confirmação. Aceitar separador ponto e vírgula e codificação do Excel brasileiro; limitar tamanho e número de linhas. Fornecedor pelo nome, dentro da própria empresa. Testes de validação e de isolamento.
```

### Entrega 10: relatório mensal de perdas

- Por mês: total perdido (descarte) em quantidade e em reais, por produto e por fornecedor, e o que foi vendido em promoção.
- Só DONO. Exportar em CSV.

**Como testar:** registrar descartes em meses diferentes e conferir os totais.

```
/entregar Relatório mensal de perdas, só para o DONO: total descartado em quantidade e em reais por produto e por fornecedor, e total vendido em promoção, filtrando por mês. Calculado a partir das movimentações. Exportar em CSV. Tela no frontend. Testes dos totais e de isolamento.
```

### Entrega 11: preparação para os pilotos

- Dockerfile do backend, build do front e compose de produção com HTTPS.
- Segredos só por variável de ambiente, Swagger desligado em produção.
- Backup diário automático do Postgres, com um teste de restauração documentado.
- Páginas de termos de uso e política de privacidade (o texto é responsabilidade da dupla) e aceite no cadastro.
- Checklist de deploy. O deploy é feito pelo dono.

**Como testar:** subir o compose de produção localmente, fazer backup e restaurar numa base vazia.

```
/entregar Preparar o sistema para os pilotos: Dockerfile do backend, build do frontend e docker compose de produção com HTTPS; segredos só por variáveis de ambiente; Swagger desligado em produção; backup diário automático do Postgres com procedimento de restauração testado e documentado; páginas de termos de uso e política de privacidade com aceite no cadastro da empresa; checklist de deploy. Não fazer deploy: só preparar e documentar.
```

**Marco de piloto:** com a entrega 11 pronta, colocar 2 ou 3 clientes em piloto. As entregas seguintes podem andar em paralelo aos pilotos.

---

## Parte B: giro e compras

### Entrega 12: importação de vendas por CSV

- Upload do CSV de vendas exportado do PDV/ERP do cliente (código de barras ou nome, quantidade, data).
- Cada linha gera baixa FEFO com tipo VENDA e origem IMPORTACAO (reusa a entrega 5).
- Prévia com erros por linha, produto não encontrado e saldo insuficiente. Não importar o mesmo arquivo duas vezes.
- Começar com um formato genérico. Mapeamento por ERP só sob demanda.

```
/entregar Importação de vendas por CSV exportado do PDV/ERP do cliente: código de barras ou nome, quantidade e data. Cada linha vira baixa FEFO do tipo VENDA com origem IMPORTACAO, reusando a baixa existente. Prévia com erros por linha, produto não encontrado e saldo insuficiente, confirmação antes de gravar, e proteção contra importar o mesmo arquivo duas vezes. Formato genérico com modelo para baixar. Testes de validação, de idempotência e de isolamento.
```

### Entrega 13: giro e produtos parados

- Por produto: dias desde a última venda, média de saída diária (últimos 30 e 90 dias) e cobertura em dias (saldo ÷ média).
- Lista de produtos parados (sem venda há X dias, configurável por empresa) com valor parado.
- Produto sem histórico suficiente aparece como "sem dados", não como zero.

```
/entregar Giro de estoque: por produto, dias desde a última venda, média de saída diária nos últimos 30 e 90 dias e cobertura em dias de estoque. Lista de produtos parados há mais de X dias, configurável por empresa, com valor parado. Produto sem histórico suficiente aparece como sem dados. Calcular a partir das movimentações de VENDA. Telas no frontend. Testes dos cálculos e de isolamento.
```

### Entrega 14: curva ABC

- Classificação A/B/C dos produtos pelo valor vendido no período (80/15/5, ajustável).
- Filtro por fornecedor e exportação em CSV.

```
/entregar Curva ABC dos produtos pelo valor vendido num período escolhido, com faixas padrão 80/15/5 ajustáveis, filtro por fornecedor e exportação em CSV. Calculada a partir das movimentações de VENDA. Produto sem custo ou preço deve ser tratado de forma explícita. Tela no frontend. Testes do cálculo e de isolamento.
```

### Entrega 15: sugestão de compras

- Ponto de reposição = média de saída × prazo do fornecedor + estoque de segurança.
- Sugestão de quantidade agrupada por fornecedor, considerando o saldo atual.
- Perecíveis: não sugerir mais do que vende antes de vencer (usar a validade típica dos lotes do produto).
- É só sugestão: o dono ajusta e exporta a lista (CSV ou texto para mandar ao fornecedor). Sem pedido de compra formal no MVP.

```
/entregar Sugestão de compras: ponto de reposição igual a média de saída diária vezes prazo de entrega do fornecedor mais estoque de segurança configurável. Sugerir quantidade por produto agrupada por fornecedor, descontando o saldo atual. Para perecíveis, não sugerir mais do que o produto vende antes de vencer, com base na validade típica dos lotes. Produto sem histórico não recebe sugestão. O dono ajusta as quantidades e exporta a lista em CSV ou texto. Testes unitários das fórmulas e de isolamento.
```

---

## Depois do MVP

- Papel COMPRADOR e permissões mais finas.
- Alertas por WhatsApp (custo da API oficial).
- Alerta de produto parado e de ruptura por e-mail.
- Recuperação de senha por e-mail. No piloto, o suporte redefine.
- Revogação de token / refresh token (hoje o token vale 8h mesmo para usuário desativado).
- Cobrança da assinatura e controle de plano.
- Pedido de compra formal e recebimento conferido contra o pedido.
- Mapeamentos de CSV por ERP específico e integração direta com ERP (Fase 3, só sob demanda paga).
- Imagem de produto, várias lojas por empresa, modo offline (service worker).

## Fora do código, mas necessário antes de cobrar

Acordo de sociedade por escrito (incluindo de quem é o código), termos de uso e política de privacidade revisados, definição de quem faz o suporte, entrevistas com 5 a 10 donos de comércio.

## Pendências técnicas registradas nas entregas

Origem: Entrega 1, `docs/entregas/2026-12-17-gestao-usuarios/seguranca.md` e `qa.md`.

- **Antes de qualquer deploy (Entrega 11):**
  - **S1:** tirar o valor padrão de `JWT_SECRET` do `application.yml`, para a aplicação não subir sem segredo;
  - **S1:** Swagger desligado por padrão.
- **Entrega 2a (senha):**
  - **S3:** senha provisória com troca obrigatória no primeiro login;
  - **S2:** limite de tentativas de login e de cadastro (429);
  - **S5:** tempo de login igual para e-mail existente ou não.
- **Entrega 2 (front): resolvido.** O 400 lista os campos em português e qualquer 401 leva ao login (ver `docs/entregas/2026-12-17-frontend-base/`).
- **Da Entrega 2** (`docs/entregas/2026-12-17-frontend-base/seguranca.md`):
  - **S13 (Entrega 2a):** em `frontend/src/sessao/armazenamento.ts`, dar prioridade ao token em memória e remover o valor antigo quando a gravação no `localStorage` falhar;
  - **S10 (Entrega 11):** CSP no Nginx, porque o token fica no `localStorage`;
  - **Antes do piloto:** aviso de privacidade na tela de criar conta;
  - `title` dos erros ainda vem em inglês ("Bad Request"); o front mostra só o `detail`, em português.
- **Entrega 3 (telas de produto e fornecedor):** o nome de produto e de fornecedor aceita U+0000 (dá 409) e texto só com caracteres invisíveis. Aplicar `@TextoVisivel` e `Texto.aparar`, como já foi feito em usuário.
- **Validação de e-mail (S7, S9) e de nome (S8):**
  - recusar caractere de controle, de formato ou de espaço no meio do e-mail, considerando aceitar só ASCII;
  - recusar controles de direção (U+202A a U+202E, U+2066 a U+2069) no nome.
- **Depois do MVP:**
  - **S6:** auditoria de quem desativou ou reativou usuário;
  - LGPD: base legal, retenção e anonimização de dados de funcionário desligado, definidas com apoio jurídico.
