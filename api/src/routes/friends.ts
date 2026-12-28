import type { FastifyInstance } from "fastify";
import { getDb } from "../db/client.js";
import { HttpError, requireUser, sendError } from "../http.js";
import { newId } from "../security.js";
import { asString, validFriendCode } from "../validate.js";

type FriendUser = {
  id: string;
  username: string;
  friend_code: string;
  bio: string;
  avatar_path: string | null;
  cover_path: string | null;
  created_at: number;
};

function serializeFriend(user: FriendUser) {
  return {
    id: user.id,
    username: user.username,
    friendCode: user.friend_code,
    bio: user.bio,
    avatarUrl: user.avatar_path ? `/files/${user.avatar_path}` : null,
    coverUrl: user.cover_path ? `/files/${user.cover_path}` : null,
    createdAt: Number(user.created_at)
  };
}

export async function friendRoutes(app: FastifyInstance) {
  app.get("/friends", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const db = await getDb();
      const accepted = await db.query<FriendUser>(
        `SELECT u.id, u.username, u.friend_code, u.bio, u.avatar_path, u.cover_path, u.created_at
         FROM friendships f
         JOIN users u ON u.id = CASE WHEN f.requester_id = $1 THEN f.addressee_id ELSE f.requester_id END
         WHERE f.status = 'accepted' AND (f.requester_id = $1 OR f.addressee_id = $1) AND u.deleted_at IS NULL
         ORDER BY u.username ASC`,
        [me.id]
      );
      const incoming = await db.query<FriendUser & { request_id: string }>(
        `SELECT f.id AS request_id, u.id, u.username, u.friend_code, u.bio, u.avatar_path, u.cover_path, u.created_at
         FROM friendships f
         JOIN users u ON u.id = f.requester_id
         WHERE f.addressee_id = $1 AND f.status = 'pending' AND u.deleted_at IS NULL
         ORDER BY f.created_at DESC`,
        [me.id]
      );
      const outgoing = await db.query<FriendUser & { request_id: string }>(
        `SELECT f.id AS request_id, u.id, u.username, u.friend_code, u.bio, u.avatar_path, u.cover_path, u.created_at
         FROM friendships f
         JOIN users u ON u.id = f.addressee_id
         WHERE f.requester_id = $1 AND f.status = 'pending' AND u.deleted_at IS NULL
         ORDER BY f.created_at DESC`,
        [me.id]
      );
      return reply.send({
        friends: accepted.rows.map(serializeFriend),
        incoming: incoming.rows.map((row) => ({ requestId: row.request_id, user: serializeFriend(row) })),
        outgoing: outgoing.rows.map((row) => ({ requestId: row.request_id, user: serializeFriend(row) }))
      });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/friends/requests", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const body = request.body as Record<string, unknown>;
      const code = asString(body.code, 8).toUpperCase();
      if (!validFriendCode(code)) throw new HttpError(400, "Informe um código de amigo válido.", "invalid_code");
      const db = await getDb();
      const users = await db.query<FriendUser>(
        "SELECT id, username, friend_code, bio, avatar_path, cover_path, created_at FROM users WHERE friend_code = $1 AND deleted_at IS NULL",
        [code]
      );
      const target = users.rows[0];
      if (!target) throw new HttpError(404, "Nenhum jogador encontrado com esse código.", "not_found");
      if (target.id === me.id) throw new HttpError(400, "Você não pode adicionar a si mesmo.", "self_friend");

      const existing = await db.query<{ id: string; requester_id: string; addressee_id: string; status: string }>(
        `SELECT id, requester_id, addressee_id, status FROM friendships
         WHERE (requester_id = $1 AND addressee_id = $2) OR (requester_id = $2 AND addressee_id = $1)`,
        [me.id, target.id]
      );
      const current = existing.rows[0];
      if (current?.status === "accepted") throw new HttpError(409, "Vocês já são amigos.", "already_friends");
      if (current?.status === "pending" && current.requester_id === me.id) {
        throw new HttpError(409, "O pedido de amizade já foi enviado.", "already_sent");
      }
      if (current?.status === "pending" && current.addressee_id === me.id) {
        await db.query("UPDATE friendships SET status = 'accepted', updated_at = $1 WHERE id = $2", [Date.now(), current.id]);
        return reply.send({ status: "accepted", user: serializeFriend(target) });
      }
      if (current) {
        await db.query(
          "UPDATE friendships SET requester_id = $1, addressee_id = $2, status = 'pending', updated_at = $3 WHERE id = $4",
          [me.id, target.id, Date.now(), current.id]
        );
      } else {
        await db.query(
          "INSERT INTO friendships (id, requester_id, addressee_id, status, created_at, updated_at) VALUES ($1,$2,$3,'pending',$4,$4)",
          [newId(), me.id, target.id, Date.now()]
        );
      }
      return reply.code(201).send({ status: "pending", user: serializeFriend(target) });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/friends/requests/:id/accept", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const id = String((request.params as { id: string }).id);
      const db = await getDb();
      const result = await db.query<{ id: string; addressee_id: string; status: string }>(
        "SELECT id, addressee_id, status FROM friendships WHERE id = $1",
        [id]
      );
      const row = result.rows[0];
      if (!row || row.addressee_id !== me.id || row.status !== "pending") {
        throw new HttpError(404, "Pedido de amizade não encontrado.", "not_found");
      }
      await db.query("UPDATE friendships SET status = 'accepted', updated_at = $1 WHERE id = $2", [Date.now(), id]);
      return reply.send({ ok: true });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/friends/requests/:id/decline", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const id = String((request.params as { id: string }).id);
      const db = await getDb();
      const result = await db.query<{ id: string; requester_id: string; addressee_id: string; status: string }>(
        "SELECT id, requester_id, addressee_id, status FROM friendships WHERE id = $1",
        [id]
      );
      const row = result.rows[0];
      if (!row || row.status !== "pending" || (row.addressee_id !== me.id && row.requester_id !== me.id)) {
        throw new HttpError(404, "Pedido de amizade não encontrado.", "not_found");
      }
      await db.query("UPDATE friendships SET status = 'declined', updated_at = $1 WHERE id = $2", [Date.now(), id]);
      return reply.send({ ok: true });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.delete("/friends/:userId", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const userId = String((request.params as { userId: string }).userId);
      const db = await getDb();
      const result = await db.query(
        `DELETE FROM friendships
         WHERE status = 'accepted'
           AND ((requester_id = $1 AND addressee_id = $2) OR (requester_id = $2 AND addressee_id = $1))
         RETURNING id`,
        [me.id, userId]
      );
      if (result.rows.length === 0) throw new HttpError(404, "Amizade não encontrada.", "not_found");
      return reply.send({ ok: true });
    } catch (error) {
      return sendError(reply, error);
    }
  });
}
