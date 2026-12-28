import type { FastifyInstance } from "fastify";
import { getDb } from "../db/client.js";
import { HttpError, requireUser, sendError } from "../http.js";
import { sendPasswordReset } from "../mail.js";
import {
  hashPassword,
  hashToken,
  newFriendCode,
  newId,
  randomToken,
  refreshExpiry,
  signAccessToken,
  verifyPassword
} from "../security.js";
import { asString, validEmail, validPassword, validUsername } from "../validate.js";

type UserRow = {
  id: string;
  username: string;
  email: string;
  password_hash: string;
  friend_code: string;
  bio: string;
  avatar_path: string | null;
  cover_path: string | null;
  created_at: number;
  updated_at: number;
};

async function uniqueFriendCode(): Promise<string> {
  const db = await getDb();
  for (let attempt = 0; attempt < 12; attempt += 1) {
    const code = newFriendCode();
    const existing = await db.query("SELECT id FROM users WHERE friend_code = $1", [code]);
    if (existing.rows.length === 0) return code;
  }
  throw new HttpError(500, "Não foi possível gerar o código de amigo.", "code_failed");
}

async function issueSession(user: UserRow) {
  const db = await getDb();
  const refresh = randomToken();
  await db.query(
    "INSERT INTO refresh_tokens (id, user_id, token_hash, expires_at, created_at) VALUES ($1, $2, $3, $4, $5)",
    [newId(), user.id, hashToken(refresh), refreshExpiry(), Date.now()]
  );
  return {
    accessToken: signAccessToken(user.id),
    refreshToken: refresh,
    user: publicUser(user)
  };
}

export function publicUser(user: UserRow | Record<string, unknown>) {
  return {
    id: user.id,
    username: user.username,
    email: user.email,
    friendCode: user.friend_code,
    bio: user.bio,
    avatarUrl: user.avatar_path ? `/files/${user.avatar_path}` : null,
    coverUrl: user.cover_path ? `/files/${user.cover_path}` : null,
    createdAt: Number(user.created_at)
  };
}

export async function authRoutes(app: FastifyInstance) {
  app.post("/auth/register", async (request, reply) => {
    try {
      const body = request.body as Record<string, unknown>;
      const username = asString(body.username, 24);
      const email = asString(body.email, 120).toLowerCase();
      const password = typeof body.password === "string" ? body.password : "";
      if (!validUsername(username)) throw new HttpError(400, "Use um nome de usuário com 3 a 24 letras, números ou _.", "invalid_username");
      if (!validEmail(email)) throw new HttpError(400, "Informe um e-mail válido.", "invalid_email");
      if (!validPassword(password)) throw new HttpError(400, "A senha precisa ter pelo menos 8 caracteres.", "invalid_password");

      const db = await getDb();
      const taken = await db.query(
        "SELECT id FROM users WHERE username = $1 OR email = $2",
        [username, email]
      );
      if (taken.rows.length > 0) throw new HttpError(409, "Esse usuário ou e-mail já está em uso.", "taken");

      const now = Date.now();
      const user: UserRow = {
        id: newId(),
        username,
        email,
        password_hash: await hashPassword(password),
        friend_code: await uniqueFriendCode(),
        bio: "",
        avatar_path: null,
        cover_path: null,
        created_at: now,
        updated_at: now
      };
      await db.query(
        `INSERT INTO users (id, username, email, password_hash, friend_code, bio, created_at, updated_at)
         VALUES ($1, $2, $3, $4, $5, '', $6, $7)`,
        [user.id, user.username, user.email, user.password_hash, user.friend_code, now, now]
      );
      return reply.code(201).send(await issueSession(user));
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/auth/login", async (request, reply) => {
    try {
      const body = request.body as Record<string, unknown>;
      const login = asString(body.login ?? body.email ?? body.username, 120);
      const password = typeof body.password === "string" ? body.password : "";
      const db = await getDb();
      const result = await db.query<UserRow>(
        "SELECT * FROM users WHERE deleted_at IS NULL AND (email = $1 OR username = $2)",
        [login.toLowerCase(), login]
      );
      const user = result.rows[0];
      if (!user || !(await verifyPassword(password, user.password_hash))) {
        throw new HttpError(401, "Usuário ou senha incorretos.", "invalid_credentials");
      }
      return reply.send(await issueSession(user));
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/auth/refresh", async (request, reply) => {
    try {
      const body = request.body as Record<string, unknown>;
      const refreshToken = asString(body.refreshToken, 200);
      if (!refreshToken) throw new HttpError(401, "Sessão inválida.", "unauthorized");
      const db = await getDb();
      const stored = await db.query<{ id: string; user_id: string; expires_at: number }>(
        "SELECT id, user_id, expires_at FROM refresh_tokens WHERE token_hash = $1",
        [hashToken(refreshToken)]
      );
      const row = stored.rows[0];
      if (!row || Number(row.expires_at) < Date.now()) {
        throw new HttpError(401, "Sessão expirada. Entre de novo.", "unauthorized");
      }
      await db.query("DELETE FROM refresh_tokens WHERE id = $1", [row.id]);
      const users = await db.query<UserRow>("SELECT * FROM users WHERE id = $1 AND deleted_at IS NULL", [row.user_id]);
      const user = users.rows[0];
      if (!user) throw new HttpError(401, "Sessão inválida.", "unauthorized");
      return reply.send(await issueSession(user));
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/auth/logout", async (request, reply) => {
    try {
      const body = request.body as Record<string, unknown>;
      const refreshToken = asString(body.refreshToken, 200);
      if (refreshToken) {
        const db = await getDb();
        await db.query("DELETE FROM refresh_tokens WHERE token_hash = $1", [hashToken(refreshToken)]);
      }
      return reply.send({ ok: true });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/auth/forgot-password", async (request, reply) => {
    try {
      const body = request.body as Record<string, unknown>;
      const email = asString(body.email, 120).toLowerCase();
      if (validEmail(email)) {
        const db = await getDb();
        const users = await db.query<UserRow>("SELECT * FROM users WHERE email = $1 AND deleted_at IS NULL", [email]);
        const user = users.rows[0];
        if (user) {
          const token = randomToken();
          await db.query(
            "INSERT INTO password_resets (id, user_id, token_hash, expires_at, created_at) VALUES ($1, $2, $3, $4, $5)",
            [newId(), user.id, hashToken(token), Date.now() + 60 * 60 * 1000, Date.now()]
          );
          await sendPasswordReset(email, token);
        }
      }
      return reply.send({ ok: true });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/auth/reset-password", async (request, reply) => {
    try {
      const body = request.body as Record<string, unknown>;
      const token = asString(body.token, 200);
      const password = typeof body.password === "string" ? body.password : "";
      if (!validPassword(password)) throw new HttpError(400, "A senha precisa ter pelo menos 8 caracteres.", "invalid_password");
      const db = await getDb();
      const resets = await db.query<{ id: string; user_id: string; expires_at: number; used_at: number | null }>(
        "SELECT id, user_id, expires_at, used_at FROM password_resets WHERE token_hash = $1",
        [hashToken(token)]
      );
      const reset = resets.rows[0];
      if (!reset || reset.used_at || Number(reset.expires_at) < Date.now()) {
        throw new HttpError(400, "Esse código de recuperação é inválido ou expirou.", "invalid_reset");
      }
      await db.query("UPDATE users SET password_hash = $1, updated_at = $2 WHERE id = $3", [
        await hashPassword(password),
        Date.now(),
        reset.user_id
      ]);
      await db.query("UPDATE password_resets SET used_at = $1 WHERE id = $2", [Date.now(), reset.id]);
      await db.query("DELETE FROM refresh_tokens WHERE user_id = $1", [reset.user_id]);
      return reply.send({ ok: true });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.get("/auth/me", async (request, reply) => {
    try {
      const user = await requireUser(request);
      return reply.send({ user: publicUser(user) });
    } catch (error) {
      return sendError(reply, error);
    }
  });
}
