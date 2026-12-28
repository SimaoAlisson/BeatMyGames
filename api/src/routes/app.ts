import { createReadStream, existsSync, readFileSync, statSync } from "node:fs";
import { join } from "node:path";
import type { FastifyInstance } from "fastify";
import { env } from "../config.js";
import { HttpError, sendError } from "../http.js";

type ReleaseInfo = {
  versionCode: number;
  versionName: string;
  notes: string;
  apkFile: string;
};

function readRelease(): ReleaseInfo | null {
  const metaPath = join(env.releaseDir, "latest.json");
  if (!existsSync(metaPath)) return null;
  const raw = JSON.parse(readFileSync(metaPath, "utf8")) as Partial<ReleaseInfo>;
  const versionCode = Number(raw.versionCode);
  const versionName = String(raw.versionName ?? "").trim();
  const apkFile = String(raw.apkFile ?? "BeatMyGames.apk").trim();
  if (!Number.isInteger(versionCode) || versionCode <= 0 || !versionName) return null;
  if (apkFile.includes("..") || apkFile.includes("/") || apkFile.includes("\\")) return null;
  return {
    versionCode,
    versionName,
    notes: String(raw.notes ?? "").trim(),
    apkFile
  };
}

export async function appRoutes(app: FastifyInstance) {
  app.get("/app/update", async (_request, reply) => {
    try {
      const release = readRelease();
      if (!release) throw new HttpError(404, "Nenhuma atualização publicada.", "no_release");
      const apkPath = join(env.releaseDir, release.apkFile);
      if (!existsSync(apkPath)) throw new HttpError(404, "O APK da atualização não está no servidor.", "apk_missing");
      return reply.send({
        versionCode: release.versionCode,
        versionName: release.versionName,
        notes: release.notes,
        apkUrl: "/app/download",
        size: statSync(apkPath).size
      });
    } catch (error) {
      return sendError(reply, error);
    }
  });

  app.get("/app/download", async (_request, reply) => {
    try {
      const release = readRelease();
      if (!release) throw new HttpError(404, "Nenhuma atualização publicada.", "no_release");
      const apkPath = join(env.releaseDir, release.apkFile);
      if (!existsSync(apkPath)) throw new HttpError(404, "O APK da atualização não está no servidor.", "apk_missing");
      return reply
        .header("Content-Type", "application/vnd.android.package-archive")
        .header("Content-Disposition", `attachment; filename="BeatMyGames-${release.versionName}.apk"`)
        .header("Content-Length", statSync(apkPath).size)
        .send(createReadStream(apkPath));
    } catch (error) {
      return sendError(reply, error);
    }
  });
}
