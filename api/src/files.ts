import { createWriteStream, mkdirSync } from "node:fs";
import { extname, join } from "node:path";
import { pipeline } from "node:stream/promises";
import type { MultipartFile } from "@fastify/multipart";
import { env } from "./config.js";
import { HttpError } from "./http.js";
import { newId } from "./security.js";

const ALLOWED = new Set([".jpg", ".jpeg", ".png", ".webp"]);

export async function saveUpload(file: MultipartFile, folder: string): Promise<string> {
  const ext = extname(file.filename || "").toLowerCase() || ".jpg";
  if (!ALLOWED.has(ext)) {
    throw new HttpError(400, "Envie uma imagem JPG, PNG ou WebP.", "invalid_file");
  }
  const relative = `${folder}/${newId()}${ext}`;
  const absolute = join(env.uploadDir, relative);
  mkdirSync(join(env.uploadDir, folder), { recursive: true });
  await pipeline(file.file, createWriteStream(absolute));
  return relative.replaceAll("\\", "/");
}
