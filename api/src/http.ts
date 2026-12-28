import type { FastifyReply, FastifyRequest } from "fastify";
import { getDb } from "./db/client.js";
import { verifyAccessToken } from "./security.js";

export class HttpError extends Error {
  constructor(
    public status: number,
    message: string,
    public code = "error"
  ) {
    super(message);
  }
}

export type AuthUser = {
  id: string;
  username: string;
  email: string;
  friend_code: string;
  bio: string;
  avatar_path: string | null;
  cover_path: string | null;
  created_at: number;
  updated_at: number;
};

export async function requireUser(request: FastifyRequest): Promise<AuthUser> {
  const header = request.headers.authorization;
  if (!header?.startsWith("Bearer ")) {
    throw new HttpError(401, "Faça login para continuar.", "unauthorized");
  }
  try {
    const claims = verifyAccessToken(header.slice(7));
    const db = await getDb();
    const result = await db.query<AuthUser>(
      `SELECT id, username, email, friend_code, bio, avatar_path, cover_path, created_at, updated_at
       FROM users WHERE id = $1 AND deleted_at IS NULL`,
      [claims.sub]
    );
    const user = result.rows[0];
    if (!user) throw new HttpError(401, "Sessão inválida.", "unauthorized");
    return user;
  } catch (error) {
    if (error instanceof HttpError) throw error;
    throw new HttpError(401, "Sessão expirada. Entre de novo.", "unauthorized");
  }
}

export function sendError(reply: FastifyReply, error: unknown) {
  if (error instanceof HttpError) {
    return reply.code(error.status).send({ error: error.message, code: error.code });
  }
  requestLog(error);
  return reply.code(500).send({ error: "Não foi possível concluir agora.", code: "internal" });
}

function requestLog(error: unknown) {
  console.error(error);
}

export function publicFileUrl(path: string | null | undefined): string | null {
  if (!path) return null;
  return `/files/${path.replaceAll("\\", "/")}`;
}
