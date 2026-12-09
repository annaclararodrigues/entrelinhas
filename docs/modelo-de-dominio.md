# Entrelinhas — Modelo de Domínio

Atualizado em 08/12/2026

As "coisas" do produto, o que cada uma significa e como se relacionam. É a ponte entre a visão do produto e o código: os nomes daqui viram classes, tabelas e endpoints. Cobre o MVP; módulos futuros entram quando chegar a vez deles.

**Por que fazer antes de codar:** um domínio mal entendido vira código confuso, e mudar o modelo depois de ter tabelas e telas custa caro. Aqui, mudar é editar um texto.

## Glossário

A linguagem do produto. Usar sempre esses termos na documentação e nas issues. **No código, os nomes são em inglês**, conforme a coluna "No código".

| Termo | No código | Significado |
| --- | --- | --- |
| **Leitor** | `Reader` | Pessoa com conta no Entrelinhas |
| **Livro** | `Book` | Obra buscada na API externa e guardada localmente quando alguém a usa pela primeira vez |
| **Estante** | — | O conjunto de livros de um leitor. Não é uma entidade própria: é a lista dos itens de estante dele |
| **Item de estante** | `ShelfItem` | Um livro na estante de um leitor, com status, progresso e avaliação |
| **Status de leitura** | `ReadingStatus` (`WANT_TO_READ`, `READING`, `READ`) | Quero ler, Lendo ou Lido |
| **Avaliação** | `rating` | Nota de 1 a 5 que o leitor dá a um livro lido |
| **Ligação** | `Link` | Recomendação "se você gostou de A, leia B". Existe uma só por par de livros (A → B), com pelo menos uma afinidade |
| **Motivo** | `reason` | Texto curto e opcional explicando o que os dois livros têm em comum |
| **Afinidade** | `Affinity` | O que dois livros têm em comum: sensação, ritmo ou característica da história (melancólico, ritmo lento, narrador não confiável…). As afinidades são o "porquê" estruturado da ligação |
| **Voto** | `Vote` (`AGREE`, `DISAGREE`) | Opinião de um leitor sobre uma ligação: "concordo" ou "não vejo a conexão" |
| **Pontuação** | `score` | Saldo dos votos de uma ligação (concordo − não vejo), usado para ordenar |

## Entidades

### Leitor (`Reader`)

- Nome, e-mail (único), senha (guardada com hash), data de cadastro

### Livro (`Book`)

- Identificador na API externa (único), título, autores, número de páginas, capa (URL), ano
- **Por que cópia local:** a estante e as ligações precisam apontar para um livro estável, e não dá para depender da API externa em toda tela

### Item de estante (`ShelfItem`)

- Leitor, livro, status de leitura, página atual, avaliação (opcional), data de início (opcional), data de conclusão (opcional)
- Único por leitor + livro
- Um livro pode entrar **direto como Lido**, sem passar por Quero ler ou Lendo (muita gente vai adicionar livros lidos há anos)
- Ao marcar como Lido: a data de conclusão é sugerida como hoje, mas pode ser apagada ou alterada; a página atual vai para o total de páginas
- Guarda só o estado atual. O histórico de atualizações (registro de leitura) entra na v2, junto com o calendário de leituras: sem usuários reais, nada importante se perde até lá (YAGNI). Livros sem data de conclusão não aparecem no calendário
- **Por que a avaliação fica aqui e não numa entidade própria:** ela só existe para um livro lido na estante de alguém, e cada leitor avalia um livro uma vez. Uma entidade separada só faria sentido se a avaliação tivesse vida própria (resenha, comentários). Isso vai acontecer com as **resenhas (v3)**: aí a avaliação sai daqui e vira parte de uma entidade de opinião

### Ligação (`Link`)

- Autor (leitor), livro de origem, livro de destino, afinidades (pelo menos uma), motivo (opcional), data de criação
- **Mão única:** A → B ("se gostou de A, leia B"). B → A é outra ligação
- **Uma ligação por par A → B, não importa o autor.** Se alguém tenta criar uma ligação que já existe, o sistema recusa e mostra a existente, para a pessoa votar nela
- **Por que uma só por par:** concentra os votos e deixa o ranking confiável. Usar as afinidades como critério de unicidade espalharia os votos entre ligações quase iguais ({melancólico} vs. {melancólico, ritmo lento}) e exigiria comparar conjuntos de afinidades
- **Edição:** o motivo pode ser editado sempre (complementa, não muda o sentido). As afinidades podem ser editadas só até o primeiro voto; depois ficam travadas, porque outras pessoas votaram naquela combinação. Excluir só é possível sem votos
- **v2:** outros leitores sugerem afinidades na ligação existente, e cada uma mostra quantas pessoas concordam com ela ("melancólico (12) · ritmo lento (5)"). Exige uma tabela a mais (leitor + ligação + afinidade)

### Afinidade (`Affinity`)

- Nome (único)
- **Lista fixa** no MVP, cadastrada pelo sistema

### Voto (`Vote`)

- Leitor, ligação, tipo (concordo / não vejo a conexão), data
- Único por leitor + ligação; o leitor pode trocar ou retirar o voto

## Relacionamentos

```mermaid
erDiagram
    READER ||--o{ SHELF_ITEM : "tem na estante"
    BOOK ||--o{ SHELF_ITEM : "aparece em"
    READER ||--o{ LINK : "cria"
    BOOK ||--o{ LINK : "é origem de"
    BOOK ||--o{ LINK : "é destino de"
    LINK }o--|{ AFFINITY : "tem"
    READER ||--o{ VOTE : "dá"
    LINK ||--o{ VOTE : "recebe"
```

Em palavras:

- Um leitor tem vários itens de estante; cada item aponta para um livro
- Um leitor cria várias ligações; cada ligação tem um livro de origem e um de destino, e só existe uma por par
- Uma ligação tem pelo menos uma afinidade, e uma afinidade aparece em várias ligações (muitos para muitos)
- Um leitor vota em várias ligações, no máximo uma vez em cada

## Regras que o modelo já garante

Viram RNs numeradas no refinamento de cada módulo.

**Estante**

- Um livro aparece uma vez na estante de cada leitor (único leitor + livro)
- Avaliação de 1 a 5, só para livros com status Lido
- Livro pode entrar direto como Lido; datas de início e conclusão são opcionais
- Ao marcar como Lido, a página atual vai para o total de páginas

**Ligações**

- Uma ligação por par origem → destino (único origem + destino)
- Tentar criar uma ligação existente: recusar e indicar a existente
- Pelo menos uma afinidade; motivo opcional
- Uma ligação não liga um livro a ele mesmo
- Para criar uma ligação, o autor precisa ter o livro de origem como Lido na estante
- Afinidades editáveis só até o primeiro voto; motivo editável sempre; exclusão só sem votos

**Votos**

- Um voto por leitor por ligação (único leitor + ligação)
- O leitor não vota na própria ligação
- Pontuação = votos "concordo" − votos "não vejo a conexão"; ligações ordenadas pela pontuação

**Leitor**

- E-mail único

## Decisões tomadas

| Decisão | Escolha | Por quê |
| --- | --- | --- |
| Ligação repetida (mesmo par A → B) | Uma só por par; tentativa repetida é recusada e aponta para a existente | Concentra votos; unicidade simples (constraint origem + destino) |
| Motivo e afinidades | Afinidade obrigatória (pelo menos uma), motivo opcional | Menos atrito para criar; as afinidades são o porquê estruturado e pesquisável |
| Edição da ligação | Motivo sempre; afinidades até o primeiro voto; exclusão só sem votos | Não mudar aquilo em que outras pessoas já votaram |
| Pontuação | Saldo no MVP | Simples e suficiente com poucos votos. Problemas conhecidos: não distingue polêmica (100 × 90) de consenso (10 × 0). Evolução: Wilson score, que considera a quantidade de votos (ADR no Módulo 5) |
| Livro lido para ligar | Só a origem precisa estar como Lido | Incentiva a ligação no momento certo, sem exigir demais |
| Livro lido sem data | Permitido; data sugerida como hoje, editável | Muitos livros foram lidos há anos |
| Nomes no código | Inglês; glossário e documentação em português | Padrão de mercado; o glossário faz a tradução |

Duas premissas ainda abertas na [visão do projeto](visao-do-produto.md): **ligação de mão única** e **afinidades fixas**. Se a decisão no Módulo 4 for outra, o modelo muda ali. Viram ADRs no Módulo 4, junto com a decisão de uma ligação por par.
