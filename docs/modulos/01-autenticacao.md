# Módulo 01 — Autenticação

Épico: #18  
Situação: Planejando

O acompanhamento (escopo, tarefas, critérios de aceite, fechamento) fica no épico do GitHub. Este documento guarda o que não cabe bem numa issue.

## Decisões

| Decisão | Escolha | ADR |
| --- | --- | --- |
| Modelo de sessão | Token de acesso JWT (1 h, na memória) + token de renovação opaco (7 dias, cookie `httpOnly`) | [005](../adr/005-autenticacao-access-refresh.md) |
| Renovação | Rotação a cada uso, detecção de reuso e revogação por família | [005](../adr/005-autenticacao-access-refresh.md) |
| Origem em produção | Front e API na mesma origem, por rewrite no host do front | [006](../adr/006-front-e-api-na-mesma-origem.md) |
| Geração do JWT | OAuth2 Resource Server do Spring (`JwtEncoder`/`JwtDecoder`), HS256, segredo em `JWT_SECRET`, sem jjwt | — |
| Hash de senha | BCrypt com `DelegatingPasswordEncoder`; senhas acima de 72 bytes recusadas, sem truncar | [005](../adr/005-autenticacao-access-refresh.md) |
| Regras de senha | 15 a 64 caracteres, sem regras de composição, com lista de senhas proibidas (NIST SP 800-63B-4) | [005](../adr/005-autenticacao-access-refresh.md) |
| Cadastro | Já devolve a sessão; e-mail repetido responde 409 | — |
| Login com erro | Mensagem genérica, igual para e-mail inexistente e senha errada | — |
| Desenvolvimento | Proxy do `ng serve` para `/api`, igual ao Compose e à produção | [006](../adr/006-front-e-api-na-mesma-origem.md) |
| Envio de e-mail | Interface `EmailSender`: Gmail API em produção, Mailpit em desenvolvimento, falso nos testes; envio assíncrono depois do commit | [007](../adr/007-envio-de-email.md) |
| Confirmação de e-mail | Não bloqueia o uso do app; ações públicas (Módulos 4 e 5) vão exigir e-mail confirmado | — |
| Recuperação de senha | Resposta igual exista ou não a conta; link de 1 h e uso único; trocar a senha encerra todas as sessões | — |

Regras de negócio: RN01 a RN16 em [regras-de-negocio.md](../regras-de-negocio.md).

## Modelo de dados

### `readers` (V2)

| Coluna | Tipo | Observação |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `name` | `varchar(100)` | not null |
| `email` | `varchar(254)` | not null, unique, `CHECK (email = lower(btrim(email)))` |
| `password_hash` | `varchar(72)` | not null, hash BCrypt com o prefixo do algoritmo (`{bcrypt}` + 60 caracteres) |
| `email_verified_at` | `timestamptz` | null enquanto o e-mail não foi confirmado; entra na V4, com a confirmação de e-mail (#24) |
| `created_at` | `timestamptz` | not null, default `now()` |

- **E-mail normalizado no banco:** o código normaliza antes de salvar, e a `CHECK` garante no banco que nenhum e-mail fora do padrão entra, mantendo o índice único confiável e as buscas simples (`email = ?`). O custo é exibir o e-mail sempre em minúsculas. Normalizações de provedor (pontos e `+algo` do Gmail) não são aplicadas.
- **UUID nas chaves:** os ids aparecem na API, e um UUID não revela quantos leitores existem nem permite percorrer os ids em sequência.

### `refresh_tokens` (V3)

| Coluna | Tipo | Observação |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `reader_id` | `uuid` | not null, FK → `readers.id`, `on delete cascade` |
| `token_hash` | `char(64)` | not null, unique, SHA-256 em hexadecimal |
| `family_id` | `uuid` | not null, índice; igual para todos os tokens de um login |
| `expires_at` | `timestamptz` | not null |
| `revoked_at` | `timestamptz` | null enquanto o token vale |
| `revoked_reason` | `varchar(20)` | `ROTATED`, `LOGOUT` ou `REUSE`; null enquanto o token vale; uma `CHECK` exige que `revoked_at` e `revoked_reason` sejam nulos ou preenchidos juntos |
| `created_at` | `timestamptz` | not null, default `now()` |

Um token vale se `revoked_at` é nulo e `expires_at` está no futuro. Os revogados ficam até expirar (servem para detectar reuso), e uma tarefa diária (`@Scheduled`) apaga os expirados.

- **SHA-256 e não BCrypt no token de renovação:** o token é aleatório, com 256 bits, e não dá para adivinhar como uma senha. Um hash rápido basta, e permite buscar pelo hash com o índice único.
- **Índice também em `reader_id`:** o Postgres não indexa chaves estrangeiras sozinho, e o índice serve ao `on delete cascade` e à recuperação de senha (#25), que revoga todas as famílias do leitor.

### `one_time_tokens` (V4)

Os links de confirmação de e-mail e de recuperação de senha.

| Coluna | Tipo | Observação |
| --- | --- | --- |
| `id` | `uuid` | PK |
| `reader_id` | `uuid` | not null, FK → `readers.id`, `on delete cascade` |
| `purpose` | `varchar(30)` | not null, `EMAIL_VERIFICATION` ou `PASSWORD_RESET` |
| `token_hash` | `char(64)` | not null, unique, SHA-256 em hexadecimal |
| `expires_at` | `timestamptz` | not null; 24 h para confirmação, 1 h para recuperação |
| `used_at` | `timestamptz` | null enquanto o link não foi usado |
| `created_at` | `timestamptz` | not null, default `now()` |

- **Uma tabela para os dois tipos:** os dois links têm a mesma forma e o mesmo ciclo de vida; o `purpose` separa um do outro, e um link de confirmação nunca serve para trocar a senha.
- **Link novo invalida os anteriores** (RN14, RN15): ao criar um, os links não usados do mesmo leitor e do mesmo tipo são apagados.
- **O intervalo de um minuto entre reenvios** (RN14) usa o `created_at` do último link de confirmação.
- A mesma tarefa diária que limpa os tokens de renovação apaga os links expirados ou usados.

## Notas de design

### Endpoints

| Método e rota | Público | Resposta |
| --- | --- | --- |
| `POST /api/auth/register` | Sim | 201, token de acesso no corpo, cookie de renovação |
| `POST /api/auth/login` | Sim | 200, token de acesso no corpo, cookie de renovação |
| `POST /api/auth/refresh` | Sim (usa o cookie) | 200, mesmo corpo do login e cookie novo; 401 com `code` `INVALID_REFRESH_TOKEN` |
| `POST /api/auth/logout` | Sim (usa o cookie) | 204, cookie apagado; também sem cookie ou com token inválido |
| `GET /api/readers/me` | Não | 200, id, nome, e-mail, e-mail confirmado e data de cadastro |
| `POST /api/auth/email-verification` | Não | 202, reenvia o e-mail de confirmação; 429 se o último foi há menos de 1 minuto |
| `POST /api/auth/email-verification/confirm` | Sim | 204 com o token do link; 400 se inválido, expirado ou usado |
| `POST /api/auth/password-reset` | Sim | 202, sempre, exista ou não a conta |
| `POST /api/auth/password-reset/confirm` | Sim | 204 com o token do link e a nova senha; revoga todas as famílias do leitor |

O token dos links vai no corpo da requisição, e não na URL da API, para não aparecer em logs. O link do e-mail aponta para uma tela do front (`/confirmar-email?token=...`, `/nova-senha?token=...`), e a tela envia o token para a API.

O corpo das respostas de autenticação traz `accessToken`, `expiresIn` (segundos) e o leitor (`id`, `name`, `email` e, a partir da #24, `emailVerified`), para o front não precisar de uma segunda chamada logo depois do login.

Sem token, ou com token inválido ou expirado, a API responde 401 em Problem Details.

Erros de regra de negócio também vêm em Problem Details, com uma propriedade `code` estável (ex.: `EMAIL_ALREADY_REGISTERED`, `PASSWORD_TOO_SHORT`). O `detail` fica em inglês, e o front mostra a mensagem em português a partir do `code`, sem depender do texto.

### Renovação

1. O front chama `POST /api/auth/refresh`, e o navegador envia o cookie sozinho.
2. O back calcula o hash e busca o token.
   - Sem cookie, não encontrado ou expirado: 401.
   - Revogado por rotação há até 30 s: **corrida** (duas abas, resposta perdida). Responde 401 sem revogar nada e **sem apagar o cookie**: o navegador já pode ter o cookie novo, e apagá-lo derrubaria a sessão boa. Nos outros casos de 401, o cookie é apagado. Com duas abas, a segunda tenta de novo e já usa o cookie novo. Com a resposta perdida, o navegador não recebeu o cookie novo: a janela só evita revogar a família, e o leitor entra de novo. Por isso o front tenta de novo uma vez só, e não em laço (depois de 30 s, a nova tentativa seria tratada como reuso).
   - Revogado em qualquer outro caso: **reuso**. Revoga a família inteira (`REUSE`) e responde 401.
   - Válido: revoga o token (`ROTATED`), cria outro na mesma família, com mais 7 dias, e devolve um token de acesso novo e o cookie novo.
3. A revogação e a criação ficam na mesma transação. A revogação é um `UPDATE ... WHERE revoked_at IS NULL`: se duas requisições com o mesmo token chegam juntas, só uma altera a linha, e a outra é tratada como corrida. A detecção de reuso trava antes os tokens da família (`SELECT ... FOR UPDATE`), para esperar uma rotação em andamento e revogar também o token que ela cria.
4. O logout revoga a família do token (`LOGOUT`), mesmo que ele já tenha sido substituído, e apaga o cookie. A família é a sessão do dispositivo: assim também morre um token novo que o navegador não chegou a receber (resposta perdida). Não conta como reuso. Sem cookie ou com token desconhecido, responde 204 do mesmo jeito.
5. A tarefa diária roda às 04:00 UTC (`app.refresh-token.cleanup-cron`). A validade (7 dias) e a janela de tolerância (30 s) também ficam em `app.refresh-token`.

### Front

- **AuthService** com o leitor e o token de acesso em signals, só na memória.
- **Interceptor:** anexa `Authorization: Bearer` nas chamadas para `/api`. Num 401, faz uma única renovação e repete a requisição. Se várias requisições recebem 401 juntas, todas esperam a mesma renovação. Se a renovação recebe 401, espera 300 ms e tenta mais uma vez (cobre a janela de tolerância, porque o cookie novo já está no navegador); se receber 401 de novo, limpa a sessão e leva para o login. Falha de rede ou erro 5xx não encerra a sessão.
- **Inicialização:** o app tenta uma renovação ao abrir, para recuperar a sessão depois de recarregar a página.
- **Guard** nas rotas que exigem login, e telas de cadastro e login que levam para a home quem já está logado.
- **Logout** na barra superior.
- **Aviso de e-mail não confirmado** no topo das telas, com o botão "Reenviar e-mail".
- **Telas públicas** de "esqueci a senha", "nova senha" (com as mesmas validações do cadastro) e "confirmar e-mail" (abre pelo link e confirma sozinha).

### E-mails

- Dois e-mails, em português, com texto simples e HTML: confirmação de e-mail e recuperação de senha.
- O endereço do front usado nos links vem de configuração (`app.frontend-url`), diferente por ambiente.
- Uma falha no envio fica no log e não desfaz o cadastro; o leitor pode pedir o reenvio.
- No Compose, os e-mails aparecem no Mailpit, em `http://localhost:8025`.

### Senhas proibidas (RN12)

Com o mínimo de 15 caracteres, as listas clássicas de senhas comuns quase não servem: quase todas têm menos de 15 e já são recusadas pelo tamanho. A RN12 usa duas fontes:

- **Lista local:** uma lista pública do SecLists (licença MIT), filtrada para senhas de 15 caracteres ou mais, guardada em `resources/`. A fonte e o comando de filtragem ficam registrados na tarefa, para dar para refazer.
- **Regras de contexto:** recusar senhas que contenham "entrelinhas" ou o e-mail do leitor, e senhas formadas por um caractere repetido ou uma sequência de teclado.

A consulta à API Pwned Passwords (Have I Been Pwned), que checa vazamentos sem enviar a senha (k-anonimato), fica para o Módulo 7, junto com o limite de tentativas de login.

### Alternativas descartadas

- **Revogar todos os tokens do leitor ao detectar reuso:** também é seguro, mas derruba todos os dispositivos, e mudar depois para família exigiria uma migration e retrabalho por uma diferença de uma coluna.
- **Token de renovação como JWT:** precisaria da tabela de qualquer jeito, para rotação e revogação. Um valor aleatório é mais simples e não carrega dados.

### Fora do escopo

Login com Google, limite de tentativas de login e consulta à Pwned Passwords (Módulo 7), tela de sessões ativas, prazo máximo de sessão.

## Ao fechar: o que mudou em relação ao planejado

-
