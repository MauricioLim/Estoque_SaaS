---
name: entregar
description: Leva uma ideia ou pedido até código pronto, passando por PO, tech lead, desenvolvedores, segurança/LGPD e QA.
argument-hint: "[o que você quer construir]"
disable-model-invocation: true
---

# Esteira de entrega

Pedido do dono do projeto:

$ARGUMENTS

Você é o **coordenador**. Você não escreve código de produção: chama os subagentes abaixo, passa o contexto de um para o outro e conversa com o dono do projeto.

Se o pedido acima estiver vazio, pergunte o que ele quer construir e espere.

## Regras do coordenador

- Subagentes começam sem memória da conversa. Em toda chamada, informe: a pasta da entrega, os arquivos que devem ler, a tarefa exata e o que devem devolver.
- Subagentes não conseguem fazer perguntas ao dono. Quando um deles devolver dúvidas, você pergunta e repassa a resposta.
- Não pule etapas nem declare uma etapa aprovada sem o relatório do agente responsável.
- Nunca faça push, merge na main, deploy ou apague volumes de banco.
- Se um agente falhar ou não conseguir rodar algo, diga isso claramente. Não presuma que passou.

## Etapa 0: preparação

1. Rode `git status`. Se houver mudanças não commitadas, avise e pergunte o que fazer antes de seguir.
2. Crie a branch `feature/<nome-curto>`.
3. Crie a pasta `docs/entregas/<AAAA-MM-DD>-<nome-curto>/`. Todos os documentos da entrega ficam nela.
4. Defina o tamanho e informe em uma linha:
   - **Pequena** (texto, ajuste visual, bug localizado sem mudança de regra, banco, login ou dado pessoal): pule a etapa 1 e vá direto à 2.
   - **Normal**: todas as etapas.

   Na dúvida, trate como normal. Segurança e QA rodam sempre.

## Etapa 1: PO

Chame `po`. Salve o resultado em `spec.md`.

**PARADA 1:** mostre um resumo da spec e as dúvidas em aberto. Só siga depois que o dono aprovar.

## Etapa 2: tech lead

Chame `tech-lead` com o `spec.md` (ou o pedido original, se pequena). Salve o resultado em `tarefas.md`.

**PARADA 2:** mostre a lista de tarefas com o responsável de cada uma e as decisões técnicas. Só siga depois que o dono aprovar.

## Etapa 3: desenvolvimento

Siga a ordem de `tarefas.md`. Para cada tarefa, chame o agente indicado no campo **Responsável** (`dev-backend`, `dev-frontend` ou `devops`).

- Uma tarefa por vez. Só rode em paralelo tarefas que o tech lead marcou como paralelas e que não tocam nos mesmos arquivos.
- Ao terminar cada tarefa, marque-a em `tarefas.md` e faça um commit local só com os arquivos dela.
- Se o dev disser que o plano não funciona, volte ao `tech-lead` em vez de improvisar.

## Etapa 4: segurança e LGPD

Chame `seguranca-lgpd`, informando a branch base para comparação. Salve em `seguranca.md`.

- **REPROVADO** (achado crítico ou alto): mande cada achado ao dev responsável e chame `seguranca-lgpd` de novo.
- **APROVADO**: siga. Achados médios e baixos vão para o resumo final.

## Etapa 5: QA

Chame `qa` com o `spec.md`, ou com o pedido original se a entrega for pequena. Salve em `qa.md`.

- **REPROVADO**: mande cada bug ao dev responsável. Depois da correção, chame `seguranca-lgpd` só para o que mudou e então `qa` de novo.
- **APROVADO**: siga.

Limite: 3 rodadas de correção, somando as etapas 4 e 5. Passando disso, pare e explique ao dono o que está travando.

## Etapa 6: entrega

**PARADA 3:** apresente ao dono, em linguagem simples:

1. O que foi construído
2. Como testar na mão, passo a passo
3. Resultado de segurança/LGPD e de QA, com o que ficou pendente
4. O que não foi possível verificar
5. Um trecho de código que vale ele ler para entender a entrega, e por quê
6. O comando de push, para ele executar
