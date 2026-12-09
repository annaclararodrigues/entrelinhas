# ADR 001 — Monorepo

- **Data:** 2026-12-02
- **Situação:** Aceita
- **Módulo:** 00

## Contexto

O projeto tem back-end (Spring Boot) e front-end (Angular), desenvolvidos por uma pessoa só. Ele também é um projeto de portfólio: quem avalia precisa encontrar código, documentação, board e histórico num lugar só, e rodar tudo com poucos comandos.

## Opções consideradas

1. **Monorepo (`backend/` e `frontend/` no mesmo repositório):** um link, um board, um histórico e um CI. Uma mudança que atravessa back e front cabe num só PR. Contra: o CI precisa saber o que mudou para não rodar tudo sempre, e o histórico mistura as duas partes.
2. **Dois repositórios:** cada parte com seu histórico, CI e versão. Contra: duas configurações de CI, duas listas de issues (ou um board apontando para dois lugares), e mudanças de contrato da API divididas em dois PRs que precisam ser sincronizados.

## Decisão

Monorepo, com `backend/`, `frontend/` e `docs/` na raiz e um único `docker-compose.yml`.

## Consequências

- Um `docker compose up` na raiz sobe o projeto inteiro.
- O CI é um workflow só, em que cada job roda apenas quando sua pasta muda, e um job final (`CI OK`) é o único check obrigatório na `main` (ver `docs/stack-e-infra.md`).
- Back e front são versionados juntos: a tag do fechamento de cada módulo (ex.: `v0.1.0`) vale para os dois.
- Se o projeto crescer a ponto de ter times separados, dá para dividir o repositório depois.
