# ADR 0001: Usar Spring Boot 4.2 em vez de 3.x

**Data:** 2026-12-17
**Status:** aceita

## Contexto
O plano original previa Spring Boot 3, mas o projeto foi gerado com Spring Boot 4.2.0. A linha 3.x está no fim do suporte gratuito, e começar um produto novo nela implicaria uma migração forçada em pouco tempo.

## Decisão
Manter Spring Boot 4.2 (Java 21, Hibernate 7, Flyway via `spring-boot-starter-flyway`).

## Consequências
- Sem migração de versão maior no curto prazo.
- Boa parte dos tutoriais e respostas na internet ainda é de Boot 3: nomes de starters (`spring-boot-starter-webmvc`, starters `-test` separados), pacotes e APIs de Hibernate/Jackson podem diferir. Conferir sempre a documentação oficial da 4.x.
