# Estoque_SaaS: regras do projeto

Este arquivo é carregado em toda sessão. Mantenha curto e atualizado.

## Produto

SaaS de controle de estoque para pequenos negócios. Cada empresa cliente (tenant) só enxerga os próprios dados.

## Stack

<!-- A PREENCHER: veja o passo 2 do LEIA-ME -->

- Java / Spring Boot: A PREENCHER
- Banco e migrations: A PREENCHER
- Frontend: A PREENCHER
- Isolamento entre empresas: A PREENCHER

## Comandos

- Subir o ambiente: A PREENCHER
- Build: A PREENCHER
- Testes: A PREENCHER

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

<!-- Uma linha por decisão importante: data, decisão, motivo -->
