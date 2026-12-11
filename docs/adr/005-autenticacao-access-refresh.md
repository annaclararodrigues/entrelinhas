# ADR 005 — Autenticação: token de acesso + token de renovação

- **Data:** 2026-12-10
- **Situação:** Aceita
- **Módulo:** 01

## Contexto

A API precisa saber quem é o leitor em cada requisição. O front é uma SPA em Angular, e a API é REST e sem estado (ADR 002). A solução precisa resistir aos dois ataques mais comuns em SPAs: XSS (um script malicioso roda na página e lê o que estiver ao alcance do JavaScript) e CSRF (outro site faz o navegador enviar uma requisição com os cookies do leitor). Também precisa permitir encerrar uma sessão de verdade, no servidor, e não só apagar um token no navegador.

## Opções consideradas

1. **Sessão clássica no servidor** (cookie com id de sessão): simples e revogável na hora. Contra: guarda estado no servidor a cada requisição, exige proteção contra CSRF em todas as rotas que alteram dados e foge do modelo sem estado da API.
2. **JWT de longa duração no `localStorage`:** o mais simples de implementar. Contra: qualquer XSS lê o token, e um token roubado vale até expirar, sem como revogar.
3. **JWT de acesso curto na memória + token de renovação em cookie `httpOnly`:** o token de acesso, que vai em toda requisição, vive pouco e não fica em nenhum armazenamento do navegador. O de renovação, que vive mais, fica fora do alcance do JavaScript e só vai para as rotas de autenticação. Contra: mais peças (rotação, tabela de tokens, renovação automática no front).

## Decisão

Opção 3.

- **Token de acesso:** JWT assinado com HS256 (segredo em `JWT_SECRET`), válido por 1 hora, guardado na memória do Angular e enviado no cabeçalho `Authorization: Bearer`. Gerado e validado pelo OAuth2 Resource Server do Spring Security (`JwtEncoder` e `JwtDecoder`), sem biblioteca extra.
- **Token de renovação:** valor aleatório e opaco (não é JWT), válido por 7 dias, num cookie `httpOnly; Secure; SameSite=Strict; Path=/api/auth`. O banco guarda só o hash SHA-256 dele.
- **Rotação:** cada token de renovação vale uma vez. Ao renovar, ele é revogado e nasce outro, com mais 7 dias de validade (sessão deslizante, sem prazo máximo).
- **Família e detecção de reuso:** todos os tokens nascidos de um mesmo login têm o mesmo `family_id`. Se um token já usado aparece de novo, alguém tem uma cópia dele, e não dá para saber se é o leitor ou o ladrão. Por isso a família inteira é revogada, e quem estiver com o token mais novo também perde a sessão. O leitor entra de novo com a senha, que o ladrão não tem. As sessões de outros dispositivos (outras famílias) continuam valendo.
- **Janela de tolerância:** um token substituído por rotação há até 30 segundos que aparece de novo é tratado como corrida, e não como roubo: duas abas renovando juntas ou uma resposta perdida na rede. A API responde 401 sem revogar a família, e o front tenta renovar mais uma vez, já com o cookie novo. Por isso o banco guarda o motivo da revogação (`ROTATED`, `LOGOUT`, `REUSE`).
- **Logout:** revoga o token de renovação no servidor e apaga o cookie.
- **Senhas:** regras da revisão 4 do NIST SP 800-63B (julho de 2025): mínimo de 15 caracteres, sem regras de composição e com lista de senhas proibidas. Hash com BCrypt, por meio do `DelegatingPasswordEncoder` do Spring, que guarda o algoritmo junto com o hash (`{bcrypt}...`).

## Consequências

- Um XSS não consegue ler o token de renovação, e o token de acesso que ele conseguir usar expira em até 1 hora.
- O CSRF fica contido: rotas comuns exigem o cabeçalho `Authorization`, que outro site não consegue enviar, e o cookie só vai para `/api/auth` com `SameSite=Strict`.
- O token de acesso não é revogado antes de expirar. Depois do logout, uma cópia dele ainda vale por até 1 hora. É o preço de não consultar o banco em toda requisição.
- O cookie com `SameSite=Strict` exige que front e API estejam no mesmo site em produção (ADR 006).
- Ao recarregar a página, o token de acesso some da memória. O front chama a renovação na inicialização para recuperar a sessão.
- Os tokens revogados precisam ficar no banco até expirar, porque são eles que permitem detectar o reuso. Uma tarefa diária apaga os expirados, e a tabela guarda no máximo cerca de 7 dias de histórico.
- Sem prazo máximo, uma família roubada e não detectada pode durar enquanto for renovada. É uma escolha consciente: o Entrelinhas não guarda dados sensíveis, e a conveniência pesa mais. Um limite absoluto por família seria uma coluna a mais.
- Ficam de fora, por não resolverem problemas que o projeto tem: tela de sessões ativas, lista negra de tokens de acesso, chaves assimétricas (RS256) com JWKS e identificação de dispositivos.
- O BCrypt só usa os primeiros 72 bytes da senha e ignora o resto, e o NIST proíbe truncar. Por isso, senhas acima de 72 bytes são recusadas, com o máximo em 64 caracteres.
- Trocar o BCrypt pelo Argon2 no futuro não exige migração: com o `DelegatingPasswordEncoder`, os hashes antigos continuam válidos e cada senha é recalculada com o algoritmo novo no próximo login. O Argon2 ficou de fora agora porque consome dezenas de MB por hash, o que pesa no plano grátis do Render.
- A família já deixa pronta, se um dia for necessária, uma tela de "sessões ativas" com a opção de sair de um dispositivo.
