# Entrelinhas — Visão do Projeto

Atualizado em 02/12/2026

## Visão geral

Um app para leitores descobrirem o próximo livro por indicação de outros leitores, e não por algoritmo. Cada recomendação liga um livro a outro e explica o que eles têm em comum.

- **Problema:** recomendações automáticas sugerem livros do mesmo gênero ou autor, mas não captam o que torna uma leitura especial (o ritmo, o clima, o sentimento que fica no final)
- **Para quem:** leitores que terminam um livro e querem algo que dê a mesma sensação
- **Nome:** Entrelinhas (o que liga um livro a outro está nas entrelinhas)
- **Stack:** Angular no front-end e Java com Spring Boot no back-end

## Diferencial

As recomendações são criadas pelos próprios usuários, sempre explicadas por afinidades, e a comunidade decide quais valem a pena.

- **Ligação com porquê:** "se você gostou de A, leia B" sempre vem com pelo menos uma afinidade, que diz o que os livros têm em comum; um motivo em texto é opcional, para quem quiser explicar mais
- **Uma ligação por par:** se alguém tenta ligar A → B e a ligação já existe, o app mostra a existente para a pessoa votar nela. Na v2, os leitores também sugerem afinidades na ligação existente
- **Afinidades:** além do gênero, o que os livros têm em comum, como melancólico, ritmo lento, narrador não confiável ou final que te deixa vazio
- **Votos:** os leitores marcam "concordo" ou "não vejo a conexão", e as melhores ligações sobem sem algoritmo
- **Navegação em cadeia:** de um livro para os recomendados, e deles para os próximos, formando um caminho de leitura

O projeto se explica em uma frase: "livros conectados por quem os leu".

## Módulos

O núcleo é o módulo de recomendações; os outros alimentam ou usam as ligações entre livros.

### 1. Recomendações (núcleo)

- Criar uma ligação entre dois livros, com afinidades e motivo opcional (uma ligação por par; tentativa repetida aponta para a existente)
- Votar nas ligações dos outros (um voto por pessoa, sem votar nas próprias)
- Página do livro com "leitores também indicam", ordenada por votos
- Buscar livros por combinação de afinidades (ex.: melancólico + ritmo lento)
- Depois: trilhas de leitura montadas por usuários e um grafo visual para navegar entre livros

### 2. Estante pessoal

- Busca de livros por uma API pública (Open Library ou Google Books)
- Estantes "Quero ler", "Lendo" e "Lido", com progresso por página
- Avaliação de 1 a 5 estrelas, liberada só para livros marcados como lidos
- Ao marcar um livro como lido, o app pergunta: "ele te lembrou de algum outro?", o melhor momento para gerar recomendações
- Regras: um livro por usuário na estante, transições de status válidas, progresso que não passa do total de páginas
- Depois: favoritos, separados da avaliação. Um livro favorito nem sempre é 5 estrelas: pode não ser tão bom no geral, mas é um livro de que a pessoa gosta muito
- Depois (v2): calendário de leituras no estilo do gráfico de contribuições do GitHub. Cada atualização de leitura entra no dia em que aconteceu, e dá para ver quais livros a pessoa leu em cada dia
    - Exige uma entidade de histórico, o **registro de leitura** (só recebe inserções: item de estante, data, página, mudança de status), criada junto com o calendário. No MVP o item de estante guarda só o estado atual
    - Por que não agora: não há usuários reais, então nenhum histórico importante se perde (YAGNI). Na demo, o seed gera um histórico de exemplo
- Depois (v2): meta anual e estatísticas de leitura, usando o mesmo histórico
- Depois (v3): resenhas completas de um livro lido, complementando as discussões por capítulo do clube
    - Ligadas à avaliação: a resenha e a nota são a opinião do leitor sobre o livro. Quando entrarem, a avaliação provavelmente sai do item de estante e vira parte de uma entidade de opinião (nota + resenha)
    - Aviso de spoiler obrigatório (a resenha é marcada como "com spoiler" e fica oculta até a pessoa escolher ler), coerente com a proposta sem spoilers do clube
    - Uma resenha pode virar o motivo de uma ligação, como as passagens favoritas

### 3. Passagens favoritas

- Salvar trechos de um livro, com página e uma nota opcional
- Facilitar com foto: a pessoa fotografa a página, seleciona o trecho e o texto é extraído (OCR), sempre num campo editável antes de salvar
- A foto é usada só no momento e descartada; apenas o texto é guardado
- Seleção do trecho, em duas versões:
    - v1: retângulo sobre a foto (simples)
    - v2: arrastar o dedo sobre as palavras, como um marca-texto
- Trechos salvos podem virar o motivo de uma recomendação

### 4. Clube do livro sem spoilers (módulo extra)

- Grupos com leitura em conjunto
- Comentários presos ao capítulo: quem ainda não chegou lá vê só um aviso bloqueado
- O progresso da estante é o mesmo que libera os comentários
- Linha do tempo mostrando onde cada membro está
- Ao fim da leitura, o grupo vota no próximo livro usando as ligações existentes

## Fases

O MVP precisa estar completo e no ar antes de qualquer módulo novo; cada fase seguinte só começa quando a anterior está apresentável.

| MVP: o núcleo | v2: ampliar | v3: diferenciais |
| --- | --- | --- |
| *Precisa estar no ar* | *Depois do MVP pronto* | *Se houver tempo* |
| Login e cadastro | Busca por afinidades | Clube sem spoilers |
| Busca de livros | Passagens por foto (OCR) | Seleção como marca-texto |
| Estante com progresso e avaliação | Seleção por retângulo | Avisos em tempo real |
| Ligações com afinidades (e motivo opcional) | Trilhas de leitura | Grafo visual de livros |
| Votos nas ligações | Favoritos | |
| | Calendário de leituras | Resenhas |

O clube e a seleção como marca-texto ficam por último porque são os mais complexos, e o projeto já se sustenta sem eles.

### Ordem de construção e processo

A ordem dos módulos, o que cada um entrega e o processo de trabalho estão em [planejamento.md](planejamento.md) e [processo.md](processo.md).

O projeto só é divulgado com as ligações prontas: sem elas, a estante sozinha parece mais um clone de Skoob ou Goodreads.


## Mapa de complexidade

O que é simples entra cedo; o que depende de interação fina, tempo real ou visualização fica para depois.

| Funcionalidade | Complexidade | Fase | Por quê |
| --- | --- | --- | --- |
| Login e cadastro | Baixa | MVP | Base de tudo; padrão bem documentado |
| Busca de livros por API pública | Baixa | MVP | Integração simples com Open Library |
| Estante com progresso e avaliação | Baixa | MVP | Cadastro com estados e regras simples |
| Favoritos | Baixa | v2 | Simples; separado da avaliação |
| Ligações com afinidades (e motivo opcional) | Média | MVP | É o núcleo; exige pensar bem na relação livro ↔ livro |
| Votos com regras anti-abuso | Média | MVP | Regra de negócio real: um voto por pessoa, sem votar em si mesmo |
| Busca por combinação de afinidades | Média | v2 | Consultas mais elaboradas |
| Passagens com foto e seleção por retângulo | Média | v2 | OCR pronto (Tesseract), mas precisa de recorte e revisão do texto |
| Trilhas de leitura | Média | v2 | Lista ordenada de livros, criada e votada por usuários |
| Clube sem spoilers | Alta | v3 | Grupos, permissões e filtro de conteúdo pelo progresso de cada um |
| Seleção de palavras como marca-texto | Alta | v3 | Interação de toque, conversão de coordenadas, seleção entre linhas |
| Avisos em tempo real no clube | Alta | v3 | Exige WebSocket |
| Grafo visual de livros | Alta | v3 | Visualização interativa no front-end |
| Calendário de leituras | Média | v2 | Exige criar o histórico de leitura (registro de leitura) junto com ele |
| Meta anual e estatísticas | Baixa | v2 | Usa o mesmo histórico do calendário |
| Resenhas | Média | v3 | Texto longo com aviso de spoiler, ligado à avaliação; muda o modelo de dados |

## Critérios de qualidade

Um projeto pequeno, terminado e bem feito vale mais do que um grande pela metade. O MVP precisa estar completo antes de qualquer módulo extra.

- [ ] Demo no ar, com um usuário de teste
- [ ] Código limpo e organizado em camadas
- [ ] Testes nas regras principais (votos, ligações)
- [ ] Projeto sobe com um único comando
- [ ] README com prints, GIF da funcionalidade principal e as decisões tomadas
- [ ] Commits pequenos e descritivos
- [ ] Roadmap no README mostrando as próximas fases


## Decisões em aberto e banco de ideias

**Decisões em aberto**

- Fonte dos livros: Open Library (gratuita, sem chave) ou Google Books (mais dados, exige chave)?
- afinidades: lista fixa definida por mim ou criadas livremente pelos usuários?
- Ligação de mão única (A leva a B) ou de mão dupla (A e B se parecem)?
- OCR no navegador (mais simples, foto não sai do celular) ou no servidor (mostra mais Java)?

**Banco de ideias (sem compromisso)**

- Perfil de leitor com as afinidades que a pessoa mais curte
- Seguir leitores com gosto parecido
- Desafios de leitura (ex.: um livro por afinidade diferente no mês)
- Compartilhar uma passagem como imagem bonita para redes sociais
