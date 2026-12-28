import type { FastifyInstance } from "fastify";
import { getDb } from "../db/client.js";
import { HttpError, requireUser, sendError } from "../http.js";
import { newId } from "../security.js";
import { asString } from "../validate.js";
import { areFriends } from "./profile.js";

async function loadGameForViewer(gameId: string, viewerId: string) {
  const db = await getDb();
  const games = await db.query<{ id: string; user_id: string; deleted_at: number | null }>(
    "SELECT id, user_id, deleted_at FROM library_games WHERE id = $1",
    [gameId]
  );
  const game = games.rows[0];
  if (!game || game.deleted_at) throw new HttpError(404, "Jogo não encontrado.", "not_found");
  if (!(await areFriends(viewerId, game.user_id))) {
    throw new HttpError(403, "Só amigos podem interagir com essa avaliação.", "forbidden");
  }
  return game;
}

export async function commentRoutes(app: FastifyInstance) {
  app.get("/games/:id/comments", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const gameId = String((request.params as { id: string }).id);
      await loadGameForViewer(gameId, me.id);
      const db = await getDb();
      const comments = await db.query(
        `SELECT c.id, c.game_id, c.author_id, c.parent_id, c.body, c.created_at,
                u.username, u.friend_code, u.avatar_path
         FROM review_comments c
         JOIN users u ON u.id = c.author_id
         WHERE c.game_id = $1 AND c.deleted_at IS NULL
         ORDER BY c.created_at ASC`,
        [gameId]
      );
      return reply.send({
        comments: comments.rows.map((row) => {
          const item = row as Record<string, unknown>;
          return {
            id: item.id,
            gameId: item.game_id,
            parentId: item.parent_id,
            body: item.body,
            createdAt: Number(item.created_at),
            mine: item.author_id === me.id,
            author: {
              id: item.author_id,
              username: item.username,
              friendCode: item.friend_code,
              avatarUrl: item.avatar_path ? `/files/${item.avatar_path}` : null
            }
          };
        })
      });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/games/:id/comments", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const gameId = String((request.params as { id: string }).id);
      await loadGameForViewer(gameId, me.id);
      const body = request.body as Record<string, unknown>;
      const text = asString(body.body, 500);
      const parentId = asString(body.parentId, 80) || null;
      if (text.length < 1) throw new HttpError(400, "Escreva um comentário.", "invalid_comment");
      const db = await getDb();
      if (parentId) {
        const parent = await db.query(
          "SELECT id FROM review_comments WHERE id = $1 AND game_id = $2 AND deleted_at IS NULL",
          [parentId, gameId]
        );
        if (parent.rows.length === 0) throw new HttpError(404, "Comentário original não encontrado.", "not_found");
      }
      const id = newId();
      const createdAt = Date.now();
      await db.query(
        "INSERT INTO review_comments (id, game_id, author_id, parent_id, body, created_at) VALUES ($1,$2,$3,$4,$5,$6)",
        [id, gameId, me.id, parentId, text, createdAt]
      );
      return reply.code(201).send({
        comment: {
          id,
          gameId,
          parentId,
          body: text,
          createdAt,
          mine: true,
          author: {
            id: me.id,
            username: me.username,
            friendCode: me.friend_code,
            avatarUrl: me.avatar_path ? `/files/${me.avatar_path}` : null
          }
        }
      });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.delete("/comments/:id", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const id = String((request.params as { id: string }).id);
      const db = await getDb();
      const result = await db.query<{ author_id: string }>(
        "SELECT author_id FROM review_comments WHERE id = $1 AND deleted_at IS NULL",
        [id]
      );
      const comment = result.rows[0];
      if (!comment) throw new HttpError(404, "Comentário não encontrado.", "not_found");
      if (comment.author_id !== me.id) throw new HttpError(403, "Você só pode apagar os seus comentários.", "forbidden");
      await db.query("UPDATE review_comments SET deleted_at = $1 WHERE id = $2", [Date.now(), id]);
      return reply.send({ ok: true });
    } catch (error) {
      return sendError(reply, error);
    }
  });
}
