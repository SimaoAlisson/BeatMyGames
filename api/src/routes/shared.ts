import type { FastifyInstance } from "fastify";
import { getDb } from "../db/client.js";
import { saveUpload } from "../files.js";
import { HttpError, requireUser, sendError } from "../http.js";
import { newId } from "../security.js";
import { asInt, asNullableInt, asString, validRating, validSharedStatus } from "../validate.js";
import { areFriends } from "./profile.js";

async function requireMember(libraryId: string, userId: string) {
  const db = await getDb();
  const result = await db.query(
    "SELECT user_id FROM shared_library_members WHERE library_id = $1 AND user_id = $2",
    [libraryId, userId]
  );
  if (result.rows.length === 0) throw new HttpError(403, "Você não participa desta biblioteca.", "forbidden");
}

async function serializeLibrary(libraryId: string) {
  const db = await getDb();
  const libraries = await db.query<Record<string, unknown>>("SELECT * FROM shared_libraries WHERE id = $1", [libraryId]);
  const library = libraries.rows[0];
  if (!library) throw new HttpError(404, "Biblioteca compartilhada não encontrada.", "not_found");
  const members = await db.query(
    `SELECT u.id, u.username, u.friend_code, u.avatar_path, m.role, m.joined_at
     FROM shared_library_members m
     JOIN users u ON u.id = m.user_id
     WHERE m.library_id = $1
     ORDER BY m.joined_at ASC`,
    [libraryId]
  );
  const games = await db.query("SELECT * FROM shared_games WHERE library_id = $1 ORDER BY title ASC", [libraryId]);
  return {
    id: library.id,
    name: library.name,
    iconUrl: library.icon_path ? `/files/${library.icon_path}` : null,
    createdBy: library.created_by,
    createdAt: Number(library.created_at),
    members: members.rows.map((row) => {
      const item = row as Record<string, unknown>;
      return {
        id: item.id,
        username: item.username,
        friendCode: item.friend_code,
        avatarUrl: item.avatar_path ? `/files/${item.avatar_path}` : null,
        role: item.role,
        joinedAt: Number(item.joined_at)
      };
    }),
    games: games.rows.map((row) => serializeSharedGame(row as Record<string, unknown>))
  };
}

function serializeSharedGame(game: Record<string, unknown>) {
  return {
    id: game.id,
    libraryId: game.library_id,
    title: game.title,
    platform: game.platform,
    coverUrl: game.cover_path ? `/files/${game.cover_path}` : null,
    status: game.status,
    startedAt: game.started_at == null ? null : Number(game.started_at),
    finishedAt: game.finished_at == null ? null : Number(game.finished_at),
    playtimeMinutes: game.playtime_minutes == null ? null : Number(game.playtime_minutes),
    createdAt: Number(game.created_at),
    updatedAt: Number(game.updated_at)
  };
}

export async function sharedRoutes(app: FastifyInstance) {
  app.get("/shared-libraries", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const db = await getDb();
      const rows = await db.query<{ id: string }>(
        `SELECT l.id FROM shared_libraries l
         JOIN shared_library_members m ON m.library_id = l.id
         WHERE m.user_id = $1
         ORDER BY l.updated_at DESC`,
        [me.id]
      );
      const libraries = [];
      for (const row of rows.rows) libraries.push(await serializeLibrary(row.id));
      return reply.send({ libraries });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/shared-libraries", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const body = request.body as Record<string, unknown>;
      const name = asString(body.name, 60);
      const friendId = asString(body.friendId, 80);
      if (name.length < 2) throw new HttpError(400, "Dê um nome para a biblioteca compartilhada.", "invalid_name");
      if (!friendId) throw new HttpError(400, "Escolha um amigo para jogar junto.", "missing_friend");
      if (!(await areFriends(me.id, friendId)) || friendId === me.id) {
        throw new HttpError(403, "A biblioteca compartilhada começa com um amigo.", "forbidden");
      }
      const db = await getDb();
      const id = newId();
      const now = Date.now();
      await db.query(
        "INSERT INTO shared_libraries (id, name, created_by, created_at, updated_at) VALUES ($1,$2,$3,$4,$4)",
        [id, name, me.id, now]
      );
      await db.query(
        "INSERT INTO shared_library_members (library_id, user_id, role, joined_at) VALUES ($1,$2,'owner',$3), ($1,$4,'member',$3)",
        [id, me.id, now, friendId]
      );
      return reply.code(201).send({ library: await serializeLibrary(id) });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.get("/shared-libraries/:id", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const id = String((request.params as { id: string }).id);
      await requireMember(id, me.id);
      return reply.send({ library: await serializeLibrary(id) });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.patch("/shared-libraries/:id", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const id = String((request.params as { id: string }).id);
      await requireMember(id, me.id);
      const name = asString((request.body as Record<string, unknown>).name, 60);
      if (name.length < 2) throw new HttpError(400, "Dê um nome para a biblioteca compartilhada.", "invalid_name");
      const db = await getDb();
      await db.query("UPDATE shared_libraries SET name = $1, updated_at = $2 WHERE id = $3", [name, Date.now(), id]);
      return reply.send({ library: await serializeLibrary(id) });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/shared-libraries/:id/icon", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const id = String((request.params as { id: string }).id);
      await requireMember(id, me.id);
      const file = await request.file();
      if (!file) throw new HttpError(400, "Envie uma imagem para a biblioteca.", "missing_file");
      const path = await saveUpload(file, `shared/${id}`);
      const db = await getDb();
      await db.query("UPDATE shared_libraries SET icon_path = $1, updated_at = $2 WHERE id = $3", [path, Date.now(), id]);
      return reply.send({ iconUrl: `/files/${path}` });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/shared-libraries/:id/members", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const id = String((request.params as { id: string }).id);
      await requireMember(id, me.id);
      const friendId = asString((request.body as Record<string, unknown>).friendId, 80);
      if (!(await areFriends(me.id, friendId))) throw new HttpError(403, "Só é possível adicionar amigos.", "forbidden");
      const db = await getDb();
      await db.query(
        `INSERT INTO shared_library_members (library_id, user_id, role, joined_at)
         VALUES ($1,$2,'member',$3)
         ON CONFLICT (library_id, user_id) DO NOTHING`,
        [id, friendId, Date.now()]
      );
      return reply.send({ library: await serializeLibrary(id) });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/shared-libraries/:id/games", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const libraryId = String((request.params as { id: string }).id);
      await requireMember(libraryId, me.id);
      const body = request.body as Record<string, unknown>;
      const title = asString(body.title, 160);
      const platform = asString(body.platform, 80);
      const status = asString(body.status, 20) || "PLANNED";
      if (!title || !platform) throw new HttpError(400, "Informe o título e a plataforma.", "invalid_game");
      if (!validSharedStatus(status)) throw new HttpError(400, "Status inválido.", "invalid_status");
      const db = await getDb();
      const gameId = newId();
      const now = Date.now();
      await db.query(
        `INSERT INTO shared_games (
          id, library_id, title, platform, status, started_at, finished_at, playtime_minutes, created_at, updated_at
        ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$9)`,
        [
          gameId,
          libraryId,
          title,
          platform,
          status,
          asNullableInt(body.startedAt),
          asNullableInt(body.finishedAt),
          asNullableInt(body.playtimeMinutes),
          now
        ]
      );
      await db.query("UPDATE shared_libraries SET updated_at = $1 WHERE id = $2", [now, libraryId]);
      return reply.code(201).send({ library: await serializeLibrary(libraryId) });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.patch("/shared-libraries/:id/games/:gameId", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const { id, gameId } = request.params as { id: string; gameId: string };
      await requireMember(id, me.id);
      const db = await getDb();
      const existing = await db.query<Record<string, unknown>>(
        "SELECT * FROM shared_games WHERE id = $1 AND library_id = $2",
        [gameId, id]
      );
      const game = existing.rows[0];
      if (!game) throw new HttpError(404, "Jogo não encontrado nesta biblioteca.", "not_found");
      const body = request.body as Record<string, unknown>;
      const status = body.status === undefined ? String(game.status) : asString(body.status, 20);
      if (!validSharedStatus(status)) throw new HttpError(400, "Status inválido.", "invalid_status");
      await db.query(
        `UPDATE shared_games SET
          title = $1, platform = $2, status = $3, started_at = $4, finished_at = $5,
          playtime_minutes = $6, updated_at = $7
         WHERE id = $8`,
        [
          body.title === undefined ? game.title : asString(body.title, 160),
          body.platform === undefined ? game.platform : asString(body.platform, 80),
          status,
          body.startedAt === undefined ? game.started_at : asNullableInt(body.startedAt),
          body.finishedAt === undefined ? game.finished_at : asNullableInt(body.finishedAt),
          body.playtimeMinutes === undefined ? game.playtime_minutes : asNullableInt(body.playtimeMinutes),
          Date.now(),
          gameId
        ]
      );
      return reply.send({ library: await serializeLibrary(id) });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.delete("/shared-libraries/:id/games/:gameId", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const { id, gameId } = request.params as { id: string; gameId: string };
      await requireMember(id, me.id);
      const db = await getDb();
      await db.query("DELETE FROM shared_games WHERE id = $1 AND library_id = $2", [gameId, id]);
      return reply.send({ library: await serializeLibrary(id) });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/shared-libraries/:id/games/:gameId/cover", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const { id, gameId } = request.params as { id: string; gameId: string };
      await requireMember(id, me.id);
      const file = await request.file();
      if (!file) throw new HttpError(400, "Envie a capa do jogo.", "missing_file");
      const path = await saveUpload(file, `shared/${id}`);
      const db = await getDb();
      await db.query("UPDATE shared_games SET cover_path = $1, updated_at = $2 WHERE id = $3 AND library_id = $4", [
        path,
        Date.now(),
        gameId,
        id
      ]);
      return reply.send({ coverUrl: `/files/${path}` });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.put("/shared-libraries/:id/games/:gameId/rating", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const { id, gameId } = request.params as { id: string; gameId: string };
      await requireMember(id, me.id);
      const body = request.body as Record<string, unknown>;
      const rating = asInt(body.rating, 0);
      if (!validRating(rating)) throw new HttpError(400, "A nota vai de 0 a 5.", "invalid_rating");
      const db = await getDb();
      await db.query(
        `INSERT INTO shared_game_ratings (shared_game_id, user_id, rating, comment, updated_at)
         VALUES ($1,$2,$3,$4,$5)
         ON CONFLICT (shared_game_id, user_id)
         DO UPDATE SET rating = $3, comment = $4, updated_at = $5`,
        [gameId, me.id, rating, asString(body.comment, 500), Date.now()]
      );
      return reply.send({ ok: true });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.get("/shared-libraries/:id/games/:gameId", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const { id, gameId } = request.params as { id: string; gameId: string };
      await requireMember(id, me.id);
      const db = await getDb();
      const games = await db.query("SELECT * FROM shared_games WHERE id = $1 AND library_id = $2", [gameId, id]);
      const game = games.rows[0] as Record<string, unknown> | undefined;
      if (!game) throw new HttpError(404, "Jogo não encontrado nesta biblioteca.", "not_found");
      const ratings = await db.query(
        `SELECT r.user_id, r.rating, r.comment, r.updated_at, u.username
         FROM shared_game_ratings r JOIN users u ON u.id = r.user_id
         WHERE r.shared_game_id = $1`,
        [gameId]
      );
      const comments = await db.query(
        `SELECT c.id, c.body, c.created_at, c.author_id, u.username
         FROM shared_game_comments c JOIN users u ON u.id = c.author_id
         WHERE c.shared_game_id = $1 AND c.deleted_at IS NULL
         ORDER BY c.created_at ASC`,
        [gameId]
      );
      return reply.send({
        game: serializeSharedGame(game),
        ratings: ratings.rows.map((row) => {
          const item = row as Record<string, unknown>;
          return {
            userId: item.user_id,
            username: item.username,
            rating: Number(item.rating),
            comment: item.comment,
            updatedAt: Number(item.updated_at),
            mine: item.user_id === me.id
          };
        }),
        comments: comments.rows.map((row) => {
          const item = row as Record<string, unknown>;
          return {
            id: item.id,
            body: item.body,
            createdAt: Number(item.created_at),
            mine: item.author_id === me.id,
            author: { id: item.author_id, username: item.username }
          };
        })
      });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/shared-libraries/:id/games/:gameId/comments", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const { id, gameId } = request.params as { id: string; gameId: string };
      await requireMember(id, me.id);
      const text = asString((request.body as Record<string, unknown>).body, 500);
      if (!text) throw new HttpError(400, "Escreva um comentário.", "invalid_comment");
      const db = await getDb();
      const commentId = newId();
      await db.query(
        "INSERT INTO shared_game_comments (id, shared_game_id, author_id, body, created_at) VALUES ($1,$2,$3,$4,$5)",
        [commentId, gameId, me.id, text, Date.now()]
      );
      return reply.code(201).send({
        comment: {
          id: commentId,
          body: text,
          createdAt: Date.now(),
          mine: true,
          author: { id: me.id, username: me.username }
        }
      });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.delete("/shared-comments/:id", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const id = String((request.params as { id: string }).id);
      const db = await getDb();
      const result = await db.query<{ author_id: string }>(
        "SELECT author_id FROM shared_game_comments WHERE id = $1 AND deleted_at IS NULL",
        [id]
      );
      const comment = result.rows[0];
      if (!comment) throw new HttpError(404, "Comentário não encontrado.", "not_found");
      if (comment.author_id !== me.id) throw new HttpError(403, "Você só pode apagar os seus comentários.", "forbidden");
      await db.query("UPDATE shared_game_comments SET deleted_at = $1 WHERE id = $2", [Date.now(), id]);
      return reply.send({ ok: true });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.get("/shared-libraries/:id/history", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const id = String((request.params as { id: string }).id);
      await requireMember(id, me.id);
      const db = await getDb();
      const games = await db.query(
        "SELECT * FROM shared_games WHERE library_id = $1 AND status = 'FINISHED' ORDER BY finished_at DESC NULLS LAST, title ASC",
        [id]
      );
      const history = [];
      for (const row of games.rows) {
        const game = row as Record<string, unknown>;
        const ratings = await db.query(
          `SELECT r.user_id, r.rating, r.comment, u.username
           FROM shared_game_ratings r JOIN users u ON u.id = r.user_id
           WHERE r.shared_game_id = $1`,
          [game.id]
        );
        const comments = await db.query(
          `SELECT c.id, c.body, c.created_at, u.username
           FROM shared_game_comments c JOIN users u ON u.id = c.author_id
           WHERE c.shared_game_id = $1 AND c.deleted_at IS NULL
           ORDER BY c.created_at ASC`,
          [game.id]
        );
        history.push({
          game: serializeSharedGame(game),
          ratings: ratings.rows,
          comments: comments.rows
        });
      }
      return reply.send({ history });
    } catch (error) {
      return sendError(reply, error);
    }
  });
}
