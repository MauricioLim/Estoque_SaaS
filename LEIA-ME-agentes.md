# Agentes do Estoque_SaaS

## Instalar

1. Extraia o zip na raiz do projeto, onde fica a pasta `.git`. Se já existir `.claude/settings.json`, não sobrescreva: copie só os itens de `deny` para o seu.
2. Abra o Claude Code nessa pasta e peça:

   > Analise o projeto e preencha os campos "A PREENCHER" de .claude/rules/projeto.md. O que não der para descobrir no código, me pergunte.

3. Faça commit dessa configuração.

## Usar

```
/entregar quero registrar perdas de produto vencido, com motivo e relatório por mês
```

## Caminho

```
/entregar
  -> po                  spec.md        [você aprova]
  -> tech-lead           tarefas.md     [você aprova]
  -> dev-backend / dev-frontend / devops
  -> seguranca-lgpd      seguranca.md   reprovou? volta ao dev
  -> qa                  qa.md          reprovou? volta ao dev
  -> resumo final        [você testa e faz o push]
```

Os documentos ficam em `docs/entregas/<data>-<nome>/`.

## Chamar um agente sozinho

> Use o agente seguranca-lgpd para revisar o projeto inteiro

## Ajustar

Cada agente é um arquivo em `.claude/agents/`. Quando um deles errar duas vezes a mesma coisa, escreva a regra no arquivo dele, ou em `.claude/rules/projeto.md` se valer para todos.

Para gastar menos, troque `model: inherit` por `model: sonnet` nos desenvolvedores.
