# ADR 002 — Estilo de API: REST

- **Data:** 2026-12-02
- **Situação:** Aceita
- **Módulo:** 00

## Contexto

O front Angular é o único cliente da API. O domínio é formado por recursos bem definidos (leitores, livros, itens da estante, ligações, votos), com operações de criar, ler, atualizar e apagar. A API precisa ser fácil de documentar e de testar sem o front.

## Opções consideradas

1. **REST com JSON:** um recurso por URL e os verbos HTTP para as operações. Padrão de mercado, com suporte nativo no Spring e no Angular, cache HTTP e documentação automática com OpenAPI. Contra: uma tela que junta muitos dados pode precisar de várias chamadas ou de um endpoint específico.
2. **GraphQL:** o cliente pede exatamente os campos de que precisa, numa chamada só. Contra: mais infraestrutura (schema, resolvers, proteção contra consultas caras), e a vantagem aparece com muitos clientes diferentes, o que não é o caso.
3. **gRPC:** contratos fortes e alto desempenho. Contra: feito para comunicação entre serviços; no navegador precisa de um proxy, e as respostas não são legíveis sem ferramentas.

## Decisão

REST com JSON, com todas as rotas sob `/api`.

O prefixo `/api` separa as rotas de dados das rotas de tela do Angular quando os dois são servidos pela mesma origem (como no Docker Compose, em que o Nginx entrega o front e repassa `/api` para o back). Assim, `/livros/42` é uma tela e `/api/books/42` são os dados dela, sem conflito ao recarregar a página. O mesmo prefixo delimita onde valem o CORS, a documentação do Swagger e, no Módulo 1, as regras de autenticação.

## Consequências

- A documentação é gerada pelo springdoc (Swagger UI em `/swagger-ui.html`) e permite testar a API pelo navegador.
- Todo erro segue o formato Problem Details (RFC 9457), com um handler global.
- Telas que agregam muitos dados (ex.: página de um livro com ligações e votos) podem ganhar um endpoint próprio, decidido no módulo em que aparecerem.
- Sem versionamento na URL (`/v1`) por enquanto: com um único cliente, publicado junto com a API, mudanças de contrato saem no mesmo PR.
