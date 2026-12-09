# ADR 003 — Hospedagem: Render + Neon

- **Data:** 2026-12-02
- **Situação:** Aceita
- **Módulo:** 00

## Contexto

O projeto precisa ficar no ar para ser mostrado, sem custo e sem infraestrutura para administrar. O back roda como container Docker e precisa de um PostgreSQL. O tráfego esperado é baixo (avaliação do portfólio), então demora no primeiro acesso é aceitável, mas perder dados não é.

## Opções consideradas

1. **Render (back) + Neon (banco):** o Render faz deploy de um container de graça e o Neon oferece Postgres gerenciado grátis, sem prazo de expiração. Contra: o plano grátis do Render hiberna sem uso (o primeiro acesso demora cerca de 1 minuto) e são dois fornecedores para configurar.
2. **Render para back e banco:** um fornecedor só. Contra: o Postgres grátis do Render expira depois de um período, e os dados se perdem.
3. **AWS (ECS ou EC2 + RDS):** o mais pedido em vagas. Contra: mais configuração (rede, permissões, Terraform), e o free tier atual funciona por créditos temporários, com risco de cobrança quando acabam.
4. **Railway ou Fly.io:** experiência parecida com a do Render. Contra: os planos grátis foram reduzidos ou exigem cartão, e as condições mudam com frequência.

## Decisão

Back no Render (plano grátis, a partir da imagem Docker) e banco no Neon (Postgres grátis). O front vai para Cloudflare Pages ou Vercel, decisão do Módulo 6.

## Consequências

- O banco fica separado do back, então os dados continuam salvos quando o back hiberna.
- O README precisa avisar que o primeiro acesso à demo pode demorar cerca de 1 minuto.
- A configuração de produção vem toda de variáveis de ambiente (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ALLOWED_ORIGINS`; ver `.env.example`).
- Como o back é uma imagem Docker, mudar para AWS depois (módulo opcional, depois do MVP) não exige mudar o código.
- Os planos grátis mudam com frequência: os limites devem ser confirmados no momento do deploy.
