# ADR 006 — Front e API na mesma origem em produção

- **Data:** 2026-12-10
- **Situação:** Aceita
- **Módulo:** 01

## Contexto

O token de renovação fica num cookie `httpOnly` com `SameSite=Strict` (ADR 005). Em produção, o back roda no Render e o front vai para Cloudflare Pages ou Vercel (ADR 003), cada um com seu próprio domínio (ex.: `entrelinhas.pages.dev` e `entrelinhas-api.onrender.com`). Para o navegador, esses domínios são sites diferentes, e o cookie da API passa a ser um cookie de terceiros: o `SameSite=Strict` impede o envio, e os navegadores bloqueiam cada vez mais esses cookies (o Safari já bloqueia por padrão). Sem o cookie, a renovação não funciona e o leitor precisa entrar de novo a cada hora.

No Docker Compose isso já está resolvido: o Nginx entrega o front e repassa `/api` para o back (Módulo 0).

## Opções consideradas

1. **Domínios separados com `SameSite=None` e CORS com credenciais:** nenhuma configuração no host do front. Contra: o cookie vira de terceiros e quebra nos navegadores que os bloqueiam, e o `SameSite=None` abre espaço para CSRF.
2. **Domínio próprio com subdomínios** (`app.dominio` e `api.dominio`): mesmo site, cookie de primeira parte. Contra: exige comprar e manter um domínio.
3. **Mesma origem por rewrite no host do front:** o host do front repassa `/api/*` para o back no Render, como o Nginx faz no Compose. Para o navegador, existe uma origem só. Contra: depende de o host escolhido oferecer rewrite para um endereço externo, e cada requisição passa por um salto a mais.

## Decisão

Opção 3: em produção, o front e a API ficam na mesma origem, com o host do front repassando `/api` para o back. A escolha entre Cloudflare Pages e Vercel, no Módulo 6, precisa levar isso em conta (as duas oferecem rewrite).

## Consequências

- O cookie de renovação é de primeira parte e funciona em todos os navegadores, com `SameSite=Strict`.
- O front usa sempre o caminho relativo `/api`, em todos os ambientes.
- Em desenvolvimento, o `ng serve` também repassa `/api` para a API na 8080 (proxy do Angular CLI), e os três ambientes (desenvolvimento, Compose e produção) funcionam do mesmo jeito. O `Secure` do cookie é aceito em `localhost`.
- Sem CORS no uso normal. A configuração de CORS do Módulo 0 continua, para chamadas de outras origens em desenvolvimento, mas sem credenciais.
- Se o host do front não puder repassar `/api`, a alternativa é a opção 2, com um ADR novo.
