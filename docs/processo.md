# Entrelinhas — Guia de Processo

Atualizado em 02/12/2026

Como cada passo é feito, para o processo ficar igual em todos os módulos. O objetivo é que o repositório mostre um processo de produto real: rastreabilidade da regra de negócio até o teste.

**A rastreabilidade:** a regra RN07 está em `docs/regras-de-negocio.md` → aparece na issue #12 → é implementada no PR #15, que fecha a issue → tem um teste que cita RN07 no nome.

## 1. Criar o projeto no GitHub (uma vez, no Módulo 0)

### 1.1 Repositório

1. GitHub → **New repository**
2. Nome: `entrelinhas`. Descrição: "Livros conectados por quem os leu"
3. **Public**, sem README, `.gitignore` nem licença (já existem no repositório local)
4. Criar a estrutura de pastas de [stack-e-infra.md](stack-e-infra.md#estrutura-do-repositório) e os modelos em `.github/` e `docs/modelos/`

### 1.2 Labels

Em **Issues → Labels**, apagar as padrão que não forem usadas e criar:

| Label | Cor sugerida | Uso |
| --- | --- | --- |
| `back` | azul | Trabalho no back-end |
| `front` | verde | Trabalho no front-end |
| `infra` | cinza | Docker, CI/CD, deploy |
| `docs` | amarelo | Documentação |
| `epico` | roxo | Issue de módulo (épico) |
| `bug` | vermelho | Algo quebrado |
| `melhoria` | azul-claro | Refatoração ou ajuste |
| `mod-0` … `mod-6` | uma cor neutra | Módulo a que a issue pertence |

Pelo terminal, com o GitHub CLI (`gh`), dentro da pasta do repositório:

```powershell
gh label create back --color 1D76DB --description "Back-end"
```

(repetir para cada label)

### 1.3 Milestones

Em **Issues → Milestones → New milestone**: `MVP`, `v2`, `v3`. Toda issue entra em uma milestone.

### 1.4 Board (GitHub Projects)

1. No seu perfil → **Projects → New project → Board**. Nome: "Entrelinhas"
2. Colunas: **Backlog → Refinado → Em andamento → Em revisão → Pronto**
3. Campos extras (⚙ → New field):
    - **Módulo** (seleção única: 0 a 6)
    - **Tamanho** (seleção única: P, M, G). Uma issue G é sinal de que precisa ser quebrada
4. Ligar o board ao repositório: no repositório → aba **Projects → Link a project**
5. Automações (menu **⋯ → Workflows**), ativar:
    - **Auto-add to project:** issues e PRs do repositório entram sozinhos no board
    - **Item closed:** vai para Pronto
    - **Pull request merged:** vai para Pronto
6. Deixar o board público: **Settings do projeto → Visibility → Public**

### 1.5 Proteção da `main`

Repositório → **Settings → Rules → Rulesets → New branch ruleset**:

- Alvo: branch padrão (`main`)
- Exigir pull request antes do merge (aprovações: 0, já que trabalho sozinha)
- Exigir que os status checks passem (os jobs do CI aparecem na lista depois que rodarem a primeira vez)
- Bloquear force push

## 2. Ciclo de cada módulo

Cada módulo segue os mesmos 4 passos. Não pular nenhum.

### Passo 1 — Planejar

- [ ] Criar o **épico** do módulo no GitHub ([modelo](../.github/ISSUE_TEMPLATE/1-epico.md)): objetivo em uma frase, o que entra e o que fica de fora (com o motivo)
- [ ] Criar `docs/modulos/NN-nome.md` ([modelo](modelos/modulo.md)) com as decisões e o modelo de dados do módulo
- [ ] Cada decisão relevante vira um ADR ([modelo](adr/template.md))
- [ ] Tabelas novas ou alteradas também entram em `docs/modelo-de-dados.md`

O épico é a fonte do acompanhamento; o documento guarda o que não cabe bem numa issue. Um não repete o outro, só se linkam.

**Quando escrever um ADR:** quando a escolha tem alternativas reais e alguém poderia perguntar "por que não fez de outro jeito?". Ex.: Open Library vs. Google Books. Não precisa de ADR para "usei Lombok".

### Passo 2 — Refinar

- [ ] Escrever as regras de negócio do módulo em `docs/regras-de-negocio.md`, numeradas em sequência (RN01, RN02…), sem reiniciar a numeração a cada módulo
- [ ] Completar o épico com os números das RNs e os critérios de aceite do módulo
- [ ] Quebrar o épico em **tarefas** (sub-issues), conforme a [seção 3](#3-issues)
- [ ] Toda tarefa com label de área, label do módulo, milestone e tamanho
- [ ] Tarefas prontas vão para a coluna **Refinado**; o épico fica em **Em andamento** até o módulo fechar

### Passo 3 — Implementar

Para cada tarefa:

1. Mover para **Em andamento**
2. Criar a branch a partir da `main` ([convenções](#5-convenções))
3. Implementar com testes. Teste de regra de negócio cita a RN no nome:
   `deveImpedirVotoNaPropriaLigacao_RN18()`
4. Commits pequenos, no padrão Conventional Commits
5. Abrir o PR com o [modelo](../.github/pull_request_template.md), escrevendo `Closes #N` na descrição
6. Esperar o CI verde. Revisar o próprio PR na aba **Files changed**, como se fosse de outra pessoa
7. Merge com **Squash and merge** (um commit por tarefa na `main`) e apagar a branch

### Passo 4 — Fechar o módulo

- [ ] Todas as tarefas do módulo em **Pronto** e o épico fechado
- [ ] `docs/modulos/NN-nome.md` atualizado com o que mudou em relação ao planejado
- [ ] README atualizado (funcionalidades, prints novos, roadmap)
- [ ] `docker compose up` funcionando do zero
- [ ] Tag de versão `v0.N.0` com uma Release no GitHub listando o que entrou (a partir do Módulo 6, a tag também dispara o deploy)
- [ ] Situação atualizada em [planejamento.md](planejamento.md#situação)

## 3. Issues

### Hierarquia

**Épico = o módulo inteiro. Tarefa = cada task, que vira um PR.**

Por que "épico" e não "história": no vocabulário ágil, épico é o bloco grande quebrado em itens menores; história de usuário é uma fatia pequena com valor para o usuário. Módulos como Fundação e Deploy nem têm "como usuário, quero…".

```
Épico: Módulo 1 — Autenticação             (issue com label epico)
├── Tarefa: Criar entidade e migration de usuário
├── Tarefa: Criar endpoint de cadastro
├── Tarefa: Criar endpoint de login com JWT
├── Tarefa: Tela de cadastro e login
└── Tarefa: Interceptor e guard de rotas
```

No GitHub, as tarefas são **sub-issues** do épico: abrir o épico e usar **Create sub-issue** (ou **Add existing issue**) no fim dele. O épico mostra a barra de progresso das tarefas, e o board pode agrupar por épico.

### Tipos

| Tipo | Quando usar | Modelo |
| --- | --- | --- |
| Épico | Um por módulo: objetivo, escopo, números das RNs, critérios de aceite e fechamento | [1-epico.md](../.github/ISSUE_TEMPLATE/1-epico.md) |
| Tarefa | Cada task de implementação (back, front, infra, docs); sempre sub-issue de um épico | [2-tarefa.md](../.github/ISSUE_TEMPLATE/2-tarefa.md) |
| Bug | Algo que não funciona como a regra diz; vira sub-issue do épico do módulo afetado | [3-bug.md](../.github/ISSUE_TEMPLATE/3-bug.md) |

### Como quebrar o épico em tarefas

- Uma tarefa = um PR = algo que dá para terminar em 1 a 2 dias
- Uma tarefa por área quando ficar grande: o cadastro pode virar uma tarefa `back` e uma `front`
- Título no imperativo e específico: "Criar endpoint de cadastro de usuário", não "Cadastro"
- Fecha o épico quando todas as tarefas fecharem e o checklist de fechamento estiver completo

### Boa tarefa (checklist)

- [ ] Contexto: por que existe e em que parte do épico entra
- [ ] Objetivo: o que muda quando estiver pronta
- [ ] Responsabilidade técnica: onde mexer
- [ ] Regras de negócio citadas por número (RNxx)
- [ ] Edge cases pensados
- [ ] Critérios de aceite verificáveis
- [ ] Definition of Done

### Definition of Done (vale para toda tarefa)

- Código revisado no PR
- Testes cobrindo as regras de negócio citadas
- CI verde
- Documentação atualizada, se a tarefa muda regra, modelo de dados ou decisão
- Endpoint visível e testável no Swagger, quando for back-end

## 4. Fechar o módulo

Ver o [Passo 4](#passo-4--fechar-o-módulo). O módulo só está fechado com o checklist completo.

## 5. Convenções

### Branches

`tipo/numero-descricao-curta`, a partir da `main`:

- `feat/12-user-signup`
- `fix/27-negative-progress`
- `chore/3-ci-backend`
- `docs/8-adr-book-source`

### Commits (Conventional Commits)

`tipo(escopo): description in the imperative mood`, **sempre em inglês** (como o código)

| Tipo | Uso |
| --- | --- |
| `feat` | Funcionalidade nova |
| `fix` | Correção de bug |
| `test` | Só testes |
| `refactor` | Mudança sem alterar comportamento |
| `docs` | Documentação |
| `chore` | Configuração, dependências, build |
| `ci` | Workflows do GitHub Actions |

Exemplos: `feat(auth): add JWT login endpoint`, `test(shelf): cover invalid status transitions`. Branches também em inglês: `feat/12-user-signup`

### Código

- Pacotes por módulo de negócio (`auth`, `livro`, `estante`, `ligacao`, `voto`), não por tipo de classe
- Dentro de cada módulo, dois pacotes:
  - `domain`: entidades, repositórios, services, models e exceções de regra de negócio
  - `web`: controllers e DTOs (requests e responses), e o que for detalhe de HTTP, como cookies
- `web` depende de `domain`, nunca o contrário
- Cada camada tem seu objeto: a entidade fica entre repositório e service; o service devolve um model (record imutável, montado dentro da transação); o controller converte o model no DTO da resposta. A entidade nunca sai do service, e o domínio não conhece o formato da API
- O controller passa ao service os campos do request, e não o request em si
- Migrations do Flyway nunca são editadas depois de entrar na `main`: mudança = migration nova
- Nomes de código em inglês ou em português? **Decidir no Módulo 0 e manter.** Sugestão: código em inglês, documentação em português

## 6. Uso de IA

- IA pode ajudar a refinar, revisar e gerar código, mas eu entendo e consigo explicar cada linha que entra
- Mencionar no README como usei IA no processo (é um diferencial, não algo a esconder)
