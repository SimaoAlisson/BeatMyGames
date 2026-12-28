import type { FastifyInstance } from "fastify";
import { getDb } from "../db/client.js";
import { saveUpload } from "../files.js";
import { HttpError, requireUser, sendError } from "../http.js";
import { asString, validUsername } from "../validate.js";
import { publicUser } from "./auth.js";

type Stats = {
  total: number;
  playing: number;
  backlog: number;
  beaten: number;
};

async function libraryStats(userId: string): Promise<Stats> {
  const db = await getDb();
  const result = await db.query<{ status: string; total: string }>(
    `SELECT status, COUNT(*)::text AS total
     FROM library_games
     WHERE user_id = $1 AND deleted_at IS NULL
     GROUP BY status`,
    [userId]
  );
  const stats: Stats = { total: 0, playing: 0, backlog: 0, beaten: 0 };
  for (const row of result.rows) {
    const count = Number(row.total);
    stats.total += count;
    if (row.status === "PLAYING" || row.status === "PAUSED") stats.playing += count;
    if (row.status === "BACKLOG") stats.backlog += count;
    if (row.status === "BEATEN") stats.beaten += count;
  }
  return stats;
}

async function areFriends(a: string, b: string): Promise<boolean> {
  if (a === b) return true;
  const db = await getDb();
  const result = await db.query(
    `SELECT id FROM friendships
     WHERE status = 'accepted'
       AND ((requester_id = $1 AND addressee_id = $2) OR (requester_id = $2 AND addressee_id = $1))`,
    [a, b]
  );
  return result.rows.length > 0;
}

export async function profileRoutes(app: FastifyInstance) {
  app.patch("/me", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const body = request.body as Record<string, unknown>;
      const username = body.username === undefined ? me.username : asString(body.username, 24);
      const bio = body.bio === undefined ? me.bio : asString(body.bio, 180);
      if (!validUsername(username)) throw new HttpError(400, "Use um nome de usuário com 3 a 24 letras, números ou _.", "invalid_username");
      const db = await getDb();
      if (username !== me.username) {
        const taken = await db.query("SELECT id FROM users WHERE username = $1 AND id <> $2", [username, me.id]);
        if (taken.rows.length > 0) throw new HttpError(409, "Esse nome de usuário já está em uso.", "taken");
      }
      await db.query("UPDATE users SET username = $1, bio = $2, updated_at = $3 WHERE id = $4", [
        username,
        bio,
        Date.now(),
        me.id
      ]);
      const updated = await requireUser(request);
      return reply.send({ user: publicUser(updated) });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.delete("/me", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const db = await getDb();
      const now = Date.now();
      await db.query("UPDATE users SET deleted_at = $1, updated_at = $1, email = $2, username = $3 WHERE id = $4", [
        now,
        `deleted-${me.id}@invalid.local`,
        `deleted_${me.id.slice(0, 8)}`,
        me.id
      ]);
      await db.query("DELETE FROM refresh_tokens WHERE user_id = $1", [me.id]);
      return reply.send({ ok: true });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/me/avatar", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const file = await request.file();
      if (!file) throw new HttpError(400, "Envie uma imagem de perfil.", "missing_file");
      const path = await saveUpload(file, `avatars/${me.id}`);
      const db = await getDb();
      await db.query("UPDATE users SET avatar_path = $1, updated_at = $2 WHERE id = $3", [path, Date.now(), me.id]);
      return reply.send({ avatarUrl: `/files/${path}` });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/me/cover", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const file = await request.file();
      if (!file) throw new HttpError(400, "Envie uma imagem de capa.", "missing_file");
      const path = await saveUpload(file, `profile-covers/${me.id}`);
      const db = await getDb();
      await db.query("UPDATE users SET cover_path = $1, updated_at = $2 WHERE id = $3", [path, Date.now(), me.id]);
      return reply.send({ coverUrl: `/files/${path}` });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.get("/me/profile", async (request, reply) => {
    try {
      const me = await requireUser(request);
      return reply.send({ user: publicUser(me), stats: await libraryStats(me.id) });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.get("/users/:code", async (request, reply) => {
    try {
      const code = String((request.params as { code: string }).code || "").toUpperCase();
      const db = await getDb();
      const result = await db.query(
        `SELECT id, username, email, friend_code, bio, avatar_path, cover_path, created_at, updated_at
         FROM users WHERE friend_code = $1 AND deleted_at IS NULL`,
        [code]
      );
      const user = result.rows[0] as Record<string, unknown> | undefined;
      if (!user) throw new HttpError(404, "Nenhum jogador encontrado com esse código.", "not_found");
      let viewerId: string | null = null;
      try {
        viewerId = (await requireUser(request)).id;
      } catch {
        viewerId = null;
      }
      const friend = viewerId ? await areFriends(viewerId, String(user.id)) : false;
      return reply.send({
        user: {
          id: user.id,
          username: user.username,
          friendCode: user.friend_code,
          bio: user.bio,
          avatarUrl: user.avatar_path ? `/files/${user.avatar_path}` : null,
          coverUrl: user.cover_path ? `/files/${user.cover_path}` : null,
          createdAt: Number(user.created_at)
        },
        stats: await libraryStats(String(user.id)),
        isSelf: viewerId === user.id,
        isFriend: friend && viewerId !== user.id
      });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.get("/users/:code/library", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const code = String((request.params as { code: string }).code || "").toUpperCase();
      const db = await getDb();
      const users = await db.query<{ id: string }>(
        "SELECT id FROM users WHERE friend_code = $1 AND deleted_at IS NULL",
        [code]
      );
      const owner = users.rows[0];
      if (!owner) throw new HttpError(404, "Nenhum jogador encontrado com esse código.", "not_found");
      if (!(await areFriends(me.id, owner.id))) {
        throw new HttpError(403, "A biblioteca só aparece para amigos.", "forbidden");
      }
      const games = await db.query(
        `SELECT id, title, platform, status, notes, rating, cover_path, started_at, finished_at, created_at, updated_at
         FROM library_games
         WHERE user_id = $1 AND deleted_at IS NULL
         ORDER BY title ASC`,
        [owner.id]
      );
      return reply.send({
        games: games.rows.map((game) => serializePublicGame(game as Record<string, unknown>))
      });
    } catch (error) {
      return sendError(reply, error);
    }
  });
}

export function serializePublicGame(game: Record<string, unknown>) {
  return {
    id: game.id,
    title: game.title,
    platform: game.platform,
    status: game.status,
    notes: game.notes,
    rating: Number(game.rating ?? 0),
    coverUrl: game.cover_path ? `/files/${game.cover_path}` : null,
    startedAt: game.started_at == null ? null : Number(game.started_at),
    finishedAt: game.finished_at == null ? null : Number(game.finished_at),
    createdAt: Number(game.created_at),
    updatedAt: Number(game.updated_at)
  };
}

export { areFriends, libraryStats };
