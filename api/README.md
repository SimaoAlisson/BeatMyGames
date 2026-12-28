# BeatMyGames API

Backend da plataforma BeatMyGames: contas, sincronização, perfis, amizades, comentários e bibliotecas compartilhadas.

## Arquitetura

O app Android continua sendo a fonte local da biblioteca. A API é uma camada opcional:

- sem conta, o aplicativo funciona só no aparelho;
- com conta, a biblioteca é copiada para o servidor e pode voltar em outro dispositivo;
- recursos sociais só existem depois do login.

Stack:

- Node.js 20+
- Fastify
- PostgreSQL em produção
- PGlite (PostgreSQL embutido) no desenvolvimento local
- senhas com scrypt
- sessão com access token JWT e refresh token opaco

## Pastas

```text
api/
  src/index.ts          sobe o servidor
  src/config.ts         variáveis de ambiente
  src/db/schema.sql     modelo do banco
  src/db/client.ts      PGlite ou PostgreSQL
  src/routes/           endpoints
  uploads/              arquivos enviados
  data/                 banco local do PGlite
```

## Banco

Tabelas principais:

- `users`: conta, código de amigo, bio, avatar e capa
- `refresh_tokens` e `password_resets`
- `library_games`: backup da biblioteca pessoal
- `friendships`: pedidos e amizades
- `review_comments`: comentários e respostas nas avaliações
- `shared_libraries`, `shared_library_members`, `shared_games`
- `shared_game_ratings` e `shared_game_comments`

A biblioteca compartilhada é independente da biblioteca pessoal. Adicionar um jogo em “Jogando juntos” não altera o status na estante de ninguém.

## Autenticação

1. `POST /auth/register` ou `POST /auth/login` devolve `accessToken`, `refreshToken` e `user`.
2. Rotas privadas exigem `Authorization: Bearer <accessToken>`.
3. `POST /auth/refresh` troca o refresh token.
4. `POST /auth/logout` invalida o refresh token.
5. Recuperação: `POST /auth/forgot-password` e `POST /auth/reset-password`. Sem SMTP, em development o código fica em `data/last-reset-token.txt`.

## Sincronização

1. O app envia jogos com `id` estável (`cloudId`), `updatedAt` e `deletedAt`.
2. `POST /sync/library` grava o que for mais novo e devolve a biblioteca completa.
3. Se o servidor tiver uma versão mais nova, o cliente recebe o conflito e não sobrescreve.
4. Na primeira sincronização, se as duas bibliotecas tiverem jogos, o app pergunta se deve juntar, manter o aparelho ou usar a nuvem.
5. Capas sobem em `POST /sync/library/:id/cover`.
6. Sem internet, o app continua local e sincroniza depois.

Links de download ficam no backup da conta, mas não aparecem na biblioteca vista por um amigo.

## Endpoints

Públicos:

- `GET /health`
- `GET /app/update`
- `GET /app/download`
- `POST /auth/register`
- `POST /auth/login`
- `POST /auth/refresh`
- `POST /auth/logout`
- `POST /auth/forgot-password`
- `POST /auth/reset-password`
- `GET /users/:code` perfil público

Privados:

- `GET /auth/me`, `PATCH /me`, `DELETE /me`
- `POST /me/avatar`, `POST /me/cover`, `GET /me/profile`
- `GET /sync/library`, `POST /sync/library`, `POST /sync/library/:id/cover`
- `GET /friends`, `POST /friends/requests`
- `POST /friends/requests/:id/accept`, `POST /friends/requests/:id/decline`
- `DELETE /friends/:userId`
- `GET /users/:code/library` só para amigos
- `GET /games/:id/comments`, `POST /games/:id/comments`, `DELETE /comments/:id`
- `GET/POST /shared-libraries`
- `GET/PATCH /shared-libraries/:id`
- `POST /shared-libraries/:id/games`
- `PATCH/DELETE /shared-libraries/:id/games/:gameId`
- `GET /shared-libraries/:id/games/:gameId`
- `PUT /shared-libraries/:id/games/:gameId/rating`
- `POST /shared-libraries/:id/games/:gameId/comments`
- `GET /shared-libraries/:id/history`

## Desenvolvimento local

```bat
cd api
copy .env.example .env
npm install
npm run dev
```

A API sobe em `http://127.0.0.1:8787`. Para testar contra o servidor local, informe esse endereço na tela de conta. O app, por padrão, usa a API publicada na VPS.

Teste rápido:

```bat
npm test
```

## Produção em VPS

A API de produção fica em `/root/sites/BeatMyGames` e responde em `https://beatmygames.31.97.167.15.sslip.io`.

1. Instale Node.js 20+ e PostgreSQL.
2. Crie o banco `beatmygames`.
3. Copie `.env.example` para `.env` e preencha `DATABASE_URL=postgres://...`, segredos JWT, `HOST=127.0.0.1`, `TRUST_PROXY=true` e `PUBLIC_BASE_URL`.
4. `npm install`
5. Mantenha o processo com PM2: `pm2 start npm --name beatmygames-api -- start`
6. Coloque o Nginx na frente da porta 8787, com HTTPS.
7. O app Android usa esse endereço HTTPS por padrão. O campo de servidor na tela de conta continua disponível para apontar a um backend local.
8. Para publicar uma atualização, coloque o APK em `releases/BeatMyGames.apk` e grave `releases/latest.json` com `versionCode`, `versionName` e `notes`. O `versionCode` precisa ser maior que o do app instalado.

Não coloque `.env`, senhas ou tokens no repositório nem no aplicativo Android.
