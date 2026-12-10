# ADR 007 — Envio de e-mail: Gmail API em produção, Mailpit em desenvolvimento

- **Data:** 2026-12-10
- **Situação:** Aceita
- **Módulo:** 01

## Contexto

A confirmação de e-mail e a recuperação de senha precisam enviar e-mails que cheguem à caixa de entrada. O projeto não tem domínio próprio, e os provedores de envio (Resend, Brevo, SendGrid) exigem um domínio verificado (SPF, DKIM e DMARC) para entregar a qualquer destinatário. Sem domínio, os e-mails são bloqueados ou recusados.

Uma conta do Gmail dedicada ao projeto resolve a entrega, porque o e-mail sai dos servidores do Google. Mas o back roda no plano grátis do Render (ADR 003), que bloqueia as portas SMTP (25, 465 e 587) desde setembro de 2025. O SMTP do Gmail funcionaria localmente, mas não em produção.

## Opções consideradas

1. **SMTP do Gmail em todos os ambientes:** o mais simples, com senha de app. Contra: bloqueado no Render grátis.
2. **Provedor de envio por API HTTP sem domínio:** contra: sem domínio verificado, a entrega falha.
3. **Render pago (US$ 7/mês) com SMTP do Gmail:** contra: custo recorrente só para liberar uma porta.
4. **Gmail API por HTTPS:** a mesma conta dedicada, enviando pela API do Gmail na porta 443, que o Render não bloqueia. Contra: configuração inicial no Google Cloud (cliente OAuth e um token de renovação da conta).

## Decisão

Uma interface `EmailSender` no back, com uma implementação por ambiente:

- **Produção:** Gmail API, com uma conta dedicada ao Entrelinhas. O back troca o token de renovação OAuth por um token de acesso e envia a mensagem pela API REST do Gmail (`RestClient`), sem a biblioteca cliente do Google. As credenciais ficam em variáveis de ambiente (`GMAIL_CLIENT_ID`, `GMAIL_CLIENT_SECRET`, `GMAIL_REFRESH_TOKEN`, `MAIL_FROM`).
- **Desenvolvimento e Compose:** SMTP para o **Mailpit**, um servidor de e-mail falso que mostra numa página local os e-mails enviados, sem entregar nada de verdade.
- **Testes:** um `EmailSender` falso, que guarda as mensagens para as asserções.

O envio acontece depois de a transação ser confirmada (`@TransactionalEventListener(phase = AFTER_COMMIT)`) e fora da thread da requisição (`@Async`). Assim, um cadastro desfeito não envia e-mail, e uma lentidão do Gmail não atrasa a resposta.

## Consequências

- O resto do código não sabe como o e-mail sai (padrão porta e adaptador). Trocar para um provedor com domínio próprio no futuro é uma implementação nova, sem mexer nos casos de uso.
- Uma falha no envio não desfaz o cadastro. O erro vai para o log, e o leitor pode pedir o reenvio (RN14).
- O plano grátis do Gmail limita o envio a algumas centenas de e-mails por dia, o bastante para uma demo de portfólio.
- O token de renovação OAuth da conta dedicada é uma credencial sensível: fica só nas variáveis de ambiente do Render, nunca no repositório.
- O Compose ganha o serviço `mailpit` (interface web na porta 8025).
