import { readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { getDb } from "./client.js";

const here = dirname(fileURLToPath(import.meta.url));

export async function migrate(): Promise<void> {
  const db = await getDb();
  const sql = readFileSync(resolve(here, "schema.sql"), "utf8");
  await db.exec(sql);
  await db.query(
    "INSERT INTO schema_migrations (id, applied_at) VALUES ($1, $2) ON CONFLICT (id) DO NOTHING",
    ["001_init", Date.now()]
  );
}

const isDirectRun = process.argv[1] && fileURLToPath(import.meta.url) === resolve(process.argv[1]);
if (isDirectRun) {
  migrate()
    .then(async () => {
      const db = await getDb();
      await db.close();
      console.log("Migração concluída.");
    })
    .catch((error) => {
      console.error(error);
      process.exit(1);
    });
}
