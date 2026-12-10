# Entrelinhas — Planejamento Geral

Atualizado em 02/12/2026

O mapa do projeto inteiro: módulos em ordem, o que cada um entrega e quais documentos existem. O detalhe de cada módulo (regras de negócio, issues) só é escrito quando chega a vez dele.

- Visão do produto: [visao-do-produto.md](visao-do-produto.md)
- Stack e infraestrutura: [stack-e-infra.md](stack-e-infra.md)
- Modelo de domínio (glossário, entidades): [modelo-de-dominio.md](modelo-de-dominio.md)
- Como trabalhar (GitHub, issues, PRs, documentação): [processo.md](processo.md)
- Modelo de ADR: [adr/template.md](adr/template.md); modelo de módulo: [modelos/modulo.md](modelos/modulo.md); modelos de issue e PR: [.github/](../.github/)

## Roadmap

| # | Módulo | Milestone | Entrega em uma frase |
| --- | --- | --- | --- |
| 0 | Fundação | MVP | Repositório pronto: back e front sobem com Docker Compose e o CI roda em todo PR |
| 1 | Autenticação | MVP | A pessoa cria conta, confirma o e-mail, entra, recupera a senha e acessa telas protegidas |
| 2 | Livros | MVP | A pessoa busca um livro e vê os detalhes dele |
| 3 | Estante | MVP | A pessoa organiza os livros em Quero ler / Lendo / Lido, com progresso e avaliação |
| 4 | Ligações | MVP | A pessoa liga um livro a outro, com afinidades e motivo opcional |
| 5 | Votos | MVP | A comunidade vota nas ligações, e as melhores sobem |
| 6 | Deploy e lançamento | MVP | Demo no ar, README de vitrine e post no LinkedIn |
| 7 | Back-end de pleno | v2 | Concorrência no voto, cache no ranking, evento via RabbitMQ, observabilidade |
| 8+ | Módulos da v2 e v3 | v2 / v3 | Moderação, busca por afinidades, passagens com OCR, trilhas, favoritos, clube sem spoilers |

Regra: um módulo só começa quando o anterior está fechado (checklist de fechamento no [guia de processo](processo.md#4-fechar-o-módulo)).

## Módulos do MVP

### Módulo 0 — Fundação

**Objetivo:** ter o esqueleto do projeto funcionando de ponta a ponta antes de qualquer funcionalidade.

- Repositório no GitHub, board no GitHub Projects, labels, milestones e modelos de issue e PR
- `backend/`: projeto Spring Boot com Web, Data JPA, Validation, Security, Flyway, springdoc e Actuator; endpoint de saúde
- `frontend/`: projeto Angular com Angular Material, roteamento e layout base (barra superior e área de conteúdo)
- `docker-compose.yml` subindo Postgres, back e front
- CI no GitHub Actions para back e front; proteção da branch `main`
- Documentação: README inicial, `docs/visao-do-produto.md`, ADRs 001 a 004 (monorepo, REST, hospedagem, Angular Material)

**Pronto quando:** `docker compose up` sobe tudo, o front chama o endpoint de saúde do back e um PR de teste passa pelo CI.

### Módulo 1 — Autenticação

**Objetivo:** cadastro com confirmação de e-mail, login, recuperação de senha e proteção de rotas.

- Back: cadastro (nome, e-mail, senha), login que devolve um JWT de acesso e um token de renovação com rotação, filtro de autenticação com Spring Security, endpoint "meu usuário", envio de e-mail (Gmail API em produção, Mailpit em desenvolvimento), confirmação de e-mail e recuperação de senha (o tratamento global de erros já foi feito no Módulo 0)
- Front: telas de cadastro, login, esqueci a senha, nova senha e confirmação de e-mail, interceptor que envia o token, guard de rotas protegidas, logout
- Regras a refinar: formato e unicidade do e-mail, força da senha, expiração do token, mensagens de erro que não revelam se o e-mail existe
- Fora do escopo: login com Google, limite de tentativas de login (Módulo 7)

### Módulo 2 — Livros

**Objetivo:** encontrar livros e ter uma cópia local dos que forem usados.

- Decisão a fechar: Open Library ou Google Books (ADR)
- Back: busca na API externa, cópia local do livro quando alguém o usa pela primeira vez, endpoint de detalhes
- Front: barra de busca, lista de resultados, página do livro
- Regras a refinar: identificação única do livro (ISBN ou ID da API), o que guardar localmente, o que fazer quando a API externa cai

### Módulo 3 — Estante

**Objetivo:** organizar a leitura pessoal.

- Back: adicionar livro à estante, mudar status, atualizar progresso, avaliar, remover
- Front: tela da estante com as três abas, ações na página do livro
- Regras já previstas: um livro por usuário na estante, transições de status válidas, progresso que não passa do total de páginas, avaliação de 1 a 5 só para livros lidos
- Gancho para o Módulo 4: ao marcar como lido, perguntar "ele te lembrou de algum outro?" (a tela é feita no Módulo 4)

### Módulo 4 — Ligações

**Objetivo:** o núcleo do produto.

- Decisões a fechar: afinidades fixas ou livres; ligação de mão única ou dupla (ADRs)
- Back: criar ligação (livro A → livro B, afinidades, motivo opcional), recusar repetida apontando para a existente, listar ligações de um livro, editar (motivo sempre, afinidades até o primeiro voto) e excluir sem votos
- Front: formulário de ligação, seção "leitores também indicam" na página do livro, navegação de um livro para o outro, a pergunta ao marcar como lido
- Regras já decididas no [modelo de domínio](modelo-de-dominio.md#regras-que-o-modelo-já-garante); falta refinar: tamanho do motivo e número máximo de afinidades

### Módulo 5 — Votos

**Objetivo:** a comunidade decide quais ligações valem.

- Back: votar "concordo" ou "não vejo a conexão", trocar ou retirar o voto, ordenar ligações pela pontuação
- Front: botões de voto, contagem, ordenação
- Regras já previstas: um voto por pessoa por ligação, sem votar nas próprias ligações
- Já decidido: pontuação por saldo (ADR registrando o Wilson score como evolução); afinidades travadas depois do primeiro voto, então editar a ligação não invalida votos

### Módulo 6 — Deploy e lançamento

**Objetivo:** projeto no ar e apresentável.

- Decisão a fechar: front no Cloudflare Pages ou na Vercel
- Banco no Neon, back no Render, CD por tag de versão no fechamento de cada módulo
- Usuário de teste com dados de exemplo (seed)
- README de vitrine: prints, GIF da funcionalidade principal, link da demo, como rodar, decisões e roadmap
- Post no LinkedIn e projeto fixado no perfil do GitHub

## Módulo 7 — Back-end de pleno (v2)

Tópicos que costumam separar júnior de pleno, aplicados no Entrelinhas:

- Concorrência e idempotência no voto (constraint única, lock otimista, tratamento de conflito)
- Cache do ranking de ligações com Redis
- Evento "livro marcado como lido" via RabbitMQ
- Observabilidade: logs estruturados, métricas do Actuator
- Segurança da autenticação: limite de tentativas de login, consulta à Pwned Passwords no cadastro

## Moderação (v2)

Autorização por papéis, além da autenticação do Módulo 1. Só faz sentido depois que existe conteúdo escrito pelos leitores (ligações e motivos, Módulos 4 e 5).

- Papel `ADMIN` na tabela `readers` (migration com `default 'READER'`) e como claim no JWT
- Rotas de moderação protegidas com `@PreAuthorize`
- Denúncia de ligações pelos leitores e fila de moderação
- Remoção de ligações e motivos, e bloqueio de contas

## Documentação do projeto

| Documento | Onde | Quando nasce | Quando atualiza |
| --- | --- | --- | --- |
| README | raiz | Módulo 0 | Ao fechar cada módulo |
| Visão do produto | `docs/visao-do-produto.md` | Módulo 0 (vem da visão do projeto) | Quando o produto muda |
| Épico do módulo | Issue no GitHub (label `epico`) | Início de cada módulo | Durante o módulo; fecha com o módulo |
| Decisões e modelo de dados do módulo | `docs/modulos/NN-nome.md` | Início de cada módulo | Durante o módulo e no fechamento |
| Regras de negócio | `docs/regras-de-negocio.md` | Módulo 1 | A cada módulo, com RNs novas |
| ADRs | `docs/adr/NNN-titulo.md` | Quando uma decisão é tomada | Nunca: uma decisão nova substitui a antiga |
| Modelo de dados | `docs/modelo-de-dados.md` (parte do [modelo de domínio](modelo-de-dominio.md)) | Módulo 1 | A cada módulo que cria tabelas |
| API | Swagger UI (springdoc) | Módulo 0 | Automático, a partir do código |

## Situação

| # | Módulo | Situação |
| --- | --- | --- |
| 0 | Fundação | Fechado (v0.1.0) |
| 1 | Autenticação | Planejando |
| 2 | Livros | Não iniciado |
| 3 | Estante | Não iniciado |
| 4 | Ligações | Não iniciado |
| 5 | Votos | Não iniciado |
| 6 | Deploy e lançamento | Não iniciado |
