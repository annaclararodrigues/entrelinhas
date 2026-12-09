# Módulo 00 — Fundação

Épico: #1  
Situação: Fechado (v0.1.0)

O acompanhamento (escopo, tarefas, critérios de aceite, fechamento) fica no épico do GitHub. Este documento guarda o que não cabe bem numa issue.

## Decisões

| Decisão | Escolha | ADR |
| --- | --- | --- |
| Organização do código | Monorepo | [001](../adr/001-monorepo.md) |
| Estilo de API | REST com JSON, rotas sob `/api` | [002](../adr/002-api-rest.md) |
| Hospedagem | Render (back) + Neon (banco) | [003](../adr/003-hospedagem-render-neon.md) |
| UI do front | Angular Material, redesign depois do MVP | [004](../adr/004-ui-angular-material.md) |
| Branches | Sem `develop`; a `main` é a única branch de longa duração | — |
| Deploy | Por tag de versão no fechamento de cada módulo, não a cada merge | — |
| CI | Um workflow só; cada job roda quando sua pasta muda, e o job `CI OK` é o único check obrigatório | — |
| Erros da API | Problem Details (RFC 9457), mensagens sempre em inglês | — |

## Modelo de dados

Nenhuma tabela de domínio. A `V1__init.sql` só valida o Flyway.

## Notas de design

- **Compose sem `.env`:** os valores locais ficam no `docker-compose.yml`, para `docker compose up` funcionar logo depois do clone. O `.env.example` é só para produção, e assim um `.env` com dados de produção nunca é usado pelo Compose local.
- **Nginx na frente do front:** entrega o Angular e repassa `/api` para o back. Front e back ficam na mesma origem, sem CORS. Rotas desconhecidas voltam para o `index.html`, porque o Angular resolve as rotas no navegador.
- **Ordem de subida:** Postgres → back → front, cada um esperando o anterior ficar saudável (healthchecks), para a página não abrir antes da API estar pronta.
- **Postgres na porta 5433 da máquina:** evita conflito com um Postgres instalado localmente na 5432.

## Ao fechar: o que mudou em relação ao planejado

- **Spring Security não entrou.** Estava no planejamento do Módulo 0, mas sem autenticação ele só bloquearia tudo. Entra no Módulo 1, junto com o JWT.
- **Tratamento global de erros foi antecipado** do Módulo 1 para cá (tarefa #4).
- **CI com um workflow só**, em vez de um por pasta: com workflows separados, um PR só de documentação ficaria travado esperando um check obrigatório que nunca roda.
- **CD por tag**, e não a cada merge na `main`; decidido junto com a ausência da `develop`.
- **Quatro ADRs em vez de três:** entrou a de REST.
- **O job do front no CI** saiu da tarefa #7 para a #5, porque o front ainda não existia.
- **Licença MIT removida:** todos os direitos reservados, com o código público para consulta.

### Aprendizados

- Um job de CI pulado conta como sucesso no `CI OK`. Ao mexer no workflow, conferir se o job esperado **rodou**, e não só se ficou verde (um erro de aspas fez o job do front pular sem ninguém perceber).
- O `package-lock.json` gerado no Windows ao longo de várias instalações pode ficar sem os pacotes nativos de outras plataformas, e o `npm ci` do CI falha. Solução: regenerar o lock do zero.
- O Maven Central pode limitar downloads (HTTP 429) quando o cache do CI não serve: basta rodar o job de novo.
- No Linux, o `mvnw` precisa de permissão de execução no Git (`git update-index --chmod=+x`).
- Do zero (clone novo, sem imagens nem cache), `docker compose up` leva cerca de 4 minutos e meio.
