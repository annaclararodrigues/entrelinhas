# ADR 004 — UI do front: Angular Material

- **Data:** 2026-12-02
- **Situação:** Aceita
- **Módulo:** 00

## Contexto

O front precisa de uma interface consistente e acessível sem que o tempo do projeto vá para CSS. O foco de aprendizado é Angular (componentes, signals, formulários reativos, integração com a API), não design visual.

## Opções consideradas

1. **Angular Material:** biblioteca oficial do time do Angular, segue o Material Design 3, com componentes acessíveis (teclado, leitores de tela) e tema por variáveis CSS. Contra: visual com cara de Google, difícil de fugir sem muita customização.
2. **PrimeNG:** muitos componentes prontos, inclusive tabelas e gráficos avançados. Contra: biblioteca de terceiros, com mudanças grandes entre versões e mais coisa do que o projeto precisa.
3. **Tailwind CSS (ou CSS próprio):** liberdade total de visual. Contra: os componentes (diálogos, menus, campos com validação) e a acessibilidade ficam por conta própria, o que tira tempo do foco do projeto.
4. **Bootstrap:** conhecido e simples. Contra: pensado para HTML e jQuery; no Angular depende de bibliotecas de adaptação.

## Decisão

Angular Material, com o tema base gerado pelo `ng add` e ajustes só por variáveis do tema (`mat.theme`).

## Consequências

- Formulários, diálogos, menus, tabelas e mensagens já vêm prontos e acessíveis.
- O visual segue o Material Design, que é genérico. Um redesign com identidade própria está planejado para depois do MVP, começando pelo tema e reavaliando a biblioteca nesse momento.
- Os componentes acompanham as versões do Angular, então atualizar o Angular atualiza a UI junto.
