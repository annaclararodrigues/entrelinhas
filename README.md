# Entrelinhas

> O que liga um livro a outro está nas entrelinhas.

Recomendações automáticas sugerem livros do mesmo gênero ou autor, mas não captam o que torna uma leitura especial: o ritmo, o clima, o sentimento que fica no final. No Entrelinhas, os próprios leitores ligam um livro a outro ("se você gostou de A, leia B"), explicam a ligação com afinidades, e a comunidade vota nas melhores.

🚧 **Em construção.** Módulo atual: **0 — Fundação**.

## Funcionalidades do MVP

- Cadastro e login
- Busca de livros (Open Library)
- Estante pessoal: Quero ler, Lendo, Lido, com progresso e avaliação
- Ligações entre livros, com afinidades e motivo opcional
- Votos nas ligações, com ranking da comunidade

## Stack

| Camada | Tecnologia |
| --- | --- |
| Back-end | Java 21, Spring Boot, Spring Security + JWT, Spring Data JPA |
| Banco | PostgreSQL, Flyway |
| Front-end | Angular, Angular Material |
| Testes | JUnit, Mockito, Testcontainers |
| Infra | Docker Compose, GitHub Actions, Render, Neon |

## Como o projeto é construído

O projeto é desenvolvido em módulos, cada um com o ciclo completo: **planejar → refinar → implementar → fechar**. Cada módulo é um épico no [board do projeto](https://github.com/users/annaclararodrigues/projects/2), quebrado em tarefas com regras de negócio, critérios de aceite e Definition of Done. As decisões ficam registradas em ADRs.

| Documento | Conteúdo |
| --- | --- |
| [Visão do produto](docs/visao-do-produto.md) | Problema, diferencial, módulos e fases |
| [Planejamento](docs/planejamento.md) | Roadmap dos módulos e o que cada um entrega |
| [Modelo de domínio](docs/modelo-de-dominio.md) | Glossário, entidades, relacionamentos e regras |
| [Regras de negócio](docs/regras-de-negocio.md) | Regras numeradas (RNxx), citadas nas issues e nos testes |
| [Stack e infraestrutura](docs/stack-e-infra.md) | Tecnologias, CI/CD e hospedagem |
| [Processo](docs/processo.md) | Como issues, branches, commits e PRs são feitos |
| [ADRs](docs/adr/) | Decisões de arquitetura e o porquê de cada uma |

## Roadmap

- [x] Módulo 0 — Fundação (v0.1.0)
- [ ] Módulo 1 — Autenticação
- [ ] Módulo 2 — Livros
- [ ] Módulo 3 — Estante
- [ ] Módulo 4 — Ligações
- [ ] Módulo 5 — Votos
- [ ] Módulo 6 — Deploy e lançamento

## Como rodar

Só é preciso ter o [Docker](https://www.docker.com/products/docker-desktop/) instalado.

```bash
git clone https://github.com/annaclararodrigues/entrelinhas.git
cd entrelinhas
docker compose up --build
```

A primeira vez demora alguns minutos (download das imagens e build). Depois:

| O quê | Onde |
| --- | --- |
| Aplicação | http://localhost:8081 |
| Documentação da API (Swagger) | http://localhost:8080/swagger-ui.html |
| Postgres | `localhost:5433`, banco/usuário/senha `entrelinhas` |

Para parar: `docker compose down` (os dados continuam salvos). Para apagar também os dados: `docker compose down -v`.

### Desenvolvimento

Para editar o código com recarga automática, suba só o banco e rode back e front direto na máquina (Java 21 e Node 22.22+):

```bash
docker compose up -d postgres
cd backend && ./mvnw spring-boot:run   # http://localhost:8080
cd frontend && npm install && npm start  # http://localhost:4200
```

## Licença

© 2026 Anna Clara Rodrigues Peres. Todos os direitos reservados.

O código está público para consulta e avaliação. Não é permitido copiar, modificar ou distribuir sem autorização.
