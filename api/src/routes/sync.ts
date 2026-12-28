import type { FastifyInstance } from "fastify";
import { getDb } from "../db/client.js";
import { saveUpload } from "../files.js";
import { HttpError, requireUser, sendError } from "../http.js";
import { asInt, asNullableInt, asString, validGameStatus, validRating } from "../validate.js";

type CloudGame = {
  id: string;
  user_id: string;
  title: string;
  platform: string;
  status: string;
  notes: string;
  rating: number;
  download_url: string;
  backup_links: string;
  cover_path: string | null;
  started_at: number | null;
  finished_at: number | null;
  created_at: number;
  updated_at: number;
  deleted_at: number | null;
};

function serializeOwnGame(game: CloudGame) {
  return {
    id: game.id,
    title: game.title,
    platform: game.platform,
    status: game.status,
    notes: game.notes,
    rating: Number(game.rating ?? 0),
    downloadUrl: game.download_url,
    backupLinks: game.backup_links,
    coverUrl: game.cover_path ? `/files/${game.cover_path}` : null,
    startedAt: game.started_at == null ? null : Number(game.started_at),
    finishedAt: game.finished_at == null ? null : Number(game.finished_at),
    createdAt: Number(game.created_at),
    updatedAt: Number(game.updated_at),
    deletedAt: game.deleted_at == null ? null : Number(game.deleted_at)
  };
}

export async function syncRoutes(app: FastifyInstance) {
  app.get("/sync/library", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const db = await getDb();
      const games = await db.query<CloudGame>(
        "SELECT * FROM library_games WHERE user_id = $1 ORDER BY updated_at ASC",
        [me.id]
      );
      return reply.send({
        serverTime: Date.now(),
        games: games.rows.map(serializeOwnGame)
      });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/sync/library", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const body = request.body as { games?: unknown };
      const incoming = Array.isArray(body.games) ? body.games : [];
      const db = await getDb();
      const conflicts: unknown[] = [];

      for (const raw of incoming) {
        if (!raw || typeof raw !== "object") continue;
        const item = raw as Record<string, unknown>;
        const id = asString(item.id, 80);
        const title = asString(item.title, 160);
        const platform = asString(item.platform, 80);
        const status = asString(item.status, 20);
        if (!id || !title || !platform || !validGameStatus(status)) continue;
        const rating = asInt(item.rating, 0);
        if (!validRating(rating)) continue;
        const updatedAt = asInt(item.updatedAt, Date.now());
        const createdAt = asInt(item.createdAt, updatedAt);
        const deletedAt = asNullableInt(item.deletedAt);
        const existing = await db.query<CloudGame>(
          "SELECT * FROM library_games WHERE id = $1",
          [id]
        );
        const current = existing.rows[0];
        if (current && current.user_id !== me.id) {
          throw new HttpError(403, "Esse jogo não pertence à sua biblioteca.", "forbidden");
        }
        if (current && Number(current.updated_at) > updatedAt && current.deleted_at == null && deletedAt == null) {
          conflicts.push(serializeOwnGame(current));
          continue;
        }
        if (!current) {
          await db.query(
            `INSERT INTO library_games (
              id, user_id, title, platform, status, notes, rating, download_url, backup_links,
              started_at, finished_at, created_at, updated_at, deleted_at
            ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14)`,
            [
              id,
              me.id,
              title,
              platform,
              status,
              asString(item.notes, 2000),
              rating,
              asString(item.downloadUrl, 500),
              asString(item.backupLinks, 4000),
              asNullableInt(item.startedAt),
              asNullableInt(item.finishedAt),
              createdAt,
              updatedAt,
              deletedAt
            ]
          );
        } else {
          await db.query(
            `UPDATE library_games SET
              title = $1, platform = $2, status = $3, notes = $4, rating = $5,
              download_url = $6, backup_links = $7, started_at = $8, finished_at = $9,
              updated_at = $10, deleted_at = $11
             WHERE id = $12 AND user_id = $13`,
            [
              title,
              platform,
              status,
              asString(item.notes, 2000),
              rating,
              asString(item.downloadUrl, 500),
              asString(item.backupLinks, 4000),
              asNullableInt(item.startedAt),
              asNullableInt(item.finishedAt),
              updatedAt,
              deletedAt,
              id,
              me.id
            ]
          );
        }
      }

      const games = await db.query<CloudGame>(
        "SELECT * FROM library_games WHERE user_id = $1 ORDER BY updated_at ASC",
        [me.id]
      );
      return reply.send({
        serverTime: Date.now(),
        conflicts,
        games: games.rows.map(serializeOwnGame)
      });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.post("/sync/library/:id/cover", async (request, reply) => {
    try {
      const me = await requireUser(request);
      const id = String((request.params as { id: string }).id);
      const db = await getDb();
      const existing = await db.query<CloudGame>(
        "SELECT * FROM library_games WHERE id = $1 AND user_id = $2",
        [id, me.id]
      );
      if (!existing.rows[0]) throw new HttpError(404, "Jogo não encontrado na nuvem.", "not_found");
      const file = await request.file();
      if (!file) throw new HttpError(400, "Envie a capa do jogo.", "missing_file");
      const path = await saveUpload(file, `covers/${me.id}`);
      await db.query(
        "UPDATE library_games SET cover_path = $1, updated_at = $2 WHERE id = $3 AND user_id = $4",
        [path, Date.now(), id, me.id]
      );
      return reply.send({ coverUrl: `/files/${path}` });
    } catch (error) {
      return sendError(reply, error);
    }
  });
}
