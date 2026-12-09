# Entrelinhas — Stack e Infraestrutura

Atualizado em 02/12/2026

Decisões fechadas antes do Módulo 0. Cada uma vira um ADR no `docs/adr/` do repositório.

## Decisões

| # | Decisão | Escolha | Por quê |
| --- | --- | --- | --- |
| 1 | Organização do código | Monorepo | Um link para enviar, um board, um CI que cobre tudo |
| 2 | Hospedagem | Render (back) + Neon (banco) + Cloudflare Pages ou Vercel (front) | Grátis e simples; AWS fica como módulo opcional |
| 3 | UI do front | Angular Material | Componentes prontos e acessíveis; foco na lógica, não no CSS |

## Stack

| Camada | Tecnologia | Por quê |
| --- | --- | --- |
| Back-end | Java 21, Spring Boot (estável mais recente), Spring Web, Spring Security + JWT, Spring Data JPA, Validation | Ecossistema maduro, muito usado no mercado |
| Banco | PostgreSQL + Flyway | Relacional confiável; banco versionado por migrations |
| Documentação da API | springdoc (Swagger UI) | Dá para testar a API sem rodar nada |
| Testes back | JUnit, Mockito, Testcontainers | Testes unitários e de integração com banco real |
| Front-end | Angular (versão atual), standalone + signals, formulários reativos, Angular Material | Fecha a lacuna de Angular |
| Testes front | Runner padrão do Angular (Vitest nas versões novas) | Serviços, guards e interceptors testados |
| Infra local | Docker Compose (Postgres + back + front) | Sobe com um comando |
| Depois | Redis, RabbitMQ, Actuator + logs estruturados | Entram nos módulos de pleno |

## Estrutura do repositório

```
entrelinhas/
├── backend/            ← Spring Boot (Maven)
├── frontend/           ← Angular
├── docs/
│   ├── visao-do-produto.md
│   ├── regras-de-negocio.md
│   ├── modulos/        ← planejamento de cada módulo
│   └── adr/            ← uma decisão por arquivo
├── .github/workflows/  ← CI e CD
├── docker-compose.yml
└── README.md
```

## CI/CD (GitHub Actions)

**CI, em todo pull request**

- Back: build e testes (Testcontainers roda no runner do GitHub)
- Front: lint, testes e build
- Workflows separados por pasta (`backend/**`, `frontend/**`), para não rodar tudo à toa
- Proteção de branch na `main`: o PR só entra com o CI verde

**CD, no merge para a `main`**

- Back: gera a imagem Docker, publica no GitHub Container Registry e dispara o deploy no Render
- Front: deploy automático pelo Cloudflare Pages ou Vercel a cada push na `main`

## Hospedagem

| Parte | Onde | Observação |
| --- | --- | --- |
| Front | Cloudflare Pages ou Vercel | Decidir no Módulo 6 |
| Back | Render, plano grátis | Hiberna sem uso; a primeira requisição demora cerca de 1 minuto. Avisar no README |
| Banco | Neon, Postgres grátis | Separado do back, então os dados não somem quando ele hiberna |

Os planos grátis mudam com frequência: confirmar os limites atuais no momento do deploy.

**AWS (opcional, depois do MVP):** ECS ou EC2 com Terraform, com alerta de custo configurado antes de tudo. O free tier atual funciona por créditos temporários e passa a cobrar quando eles acabam.

## Segredos e configuração

- Nada de segredo no repositório: variáveis de ambiente no Render e secrets no GitHub Actions
- `.env.example` com as variáveis necessárias, sem valores reais
- Perfis do Spring: `dev` (Docker Compose local) e `prod` (Render + Neon)
