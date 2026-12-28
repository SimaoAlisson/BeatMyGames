import { mkdirSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { PGlite } from "@electric-sql/pglite";
import pg from "pg";
import { env } from "../config.js";

export type QueryResult<T> = { rows: T[] };

export type DbClient = {
  query: <T = Record<string, unknown>>(sql: string, params?: unknown[]) => Promise<QueryResult<T>>;
  exec: (sql: string) => Promise<void>;
  close: () => Promise<void>;
};

let client: DbClient | null = null;

function isPostgresUrl(url: string): boolean {
  return url.startsWith("postgres://") || url.startsWith("postgresql://");
}

export async function getDb(): Promise<DbClient> {
  if (client) return client;

  if (isPostgresUrl(env.databaseUrl)) {
    const pool = new pg.Pool({ connectionString: env.databaseUrl });
    client = {
      query: async (sql, params = []) => {
        const result = await pool.query(sql, params);
        return { rows: result.rows };
      },
      exec: async (sql) => {
        await pool.query(sql);
      },
      close: async () => {
        await pool.end();
      }
    };
    return client;
  }

  const dataDir = env.databaseUrl.startsWith("pglite:")
    ? resolve(env.databaseUrl.slice("pglite:".length))
    : resolve("./data/beatmygames");
  mkdirSync(dirname(dataDir), { recursive: true });
  const pglite = new PGlite(dataDir);
  await pglite.waitReady;
  client = {
    query: async (sql, params = []) => {
      const result = await pglite.query(sql, params);
      return { rows: result.rows as never };
    },
    exec: async (sql) => {
      await pglite.exec(sql);
    },
    close: async () => {
      await pglite.close();
    }
  };
  return client;
}
