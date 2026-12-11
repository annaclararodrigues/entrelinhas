# Modelo de dados

As tabelas do banco, módulo a módulo. Os conceitos e as regras ficam no [modelo de domínio](modelo-de-dominio.md). As migrations ficam em `backend/src/main/resources/db/migration`.

## Convenções

- Nomes de tabelas e colunas em inglês, no plural e em `snake_case`.
- Chaves primárias `uuid`.
- Datas em `timestamptz`.

## Diagrama

```mermaid
erDiagram
    readers ||--o{ refresh_tokens : "tem"
    readers ||--o{ one_time_tokens : "tem"
    readers {
        uuid id PK
        varchar name
        varchar email UK
        varchar password_hash
        timestamptz email_verified_at
        timestamptz created_at
    }
    refresh_tokens {
        uuid id PK
        uuid reader_id FK
        char token_hash UK
        uuid family_id
        timestamptz expires_at
        timestamptz revoked_at
        varchar revoked_reason
        timestamptz created_at
    }
    one_time_tokens {
        uuid id PK
        uuid reader_id FK
        varchar purpose
        char token_hash UK
        timestamptz expires_at
        timestamptz used_at
        timestamptz created_at
    }
```

## Tabelas

| Tabela | Módulo | Migration | Detalhes |
| --- | --- | --- | --- |
| `readers` | 1 | V2 | [01-autenticacao.md](modulos/01-autenticacao.md#modelo-de-dados) |
| `refresh_tokens` | 1 | V3 | [01-autenticacao.md](modulos/01-autenticacao.md#modelo-de-dados) |
| `one_time_tokens` | 1 | V4 | [01-autenticacao.md](modulos/01-autenticacao.md#modelo-de-dados) |
