import { mkdirSync } from "node:fs";
import { join } from "node:path";
import cors from "@fastify/cors";
import multipart from "@fastify/multipart";
import rateLimit from "@fastify/rate-limit";
import fastifyStatic from "@fastify/static";
import Fastify from "fastify";
import { env } from "./config.js";
import { migrate } from "./db/migrate.js";
import { appRoutes } from "./routes/app.js";
import { authRoutes } from "./routes/auth.js";
import { commentRoutes } from "./routes/comments.js";
import { friendRoutes } from "./routes/friends.js";
import { profileRoutes } from "./routes/profile.js";
import { sharedRoutes } from "./routes/shared.js";
import { syncRoutes } from "./routes/sync.js";

mkdirSync(env.uploadDir, { recursive: true });
mkdirSync(env.releaseDir, { recursive: true });
mkdirSync("./data", { recursive: true });

const app = Fastify({ logger: true, bodyLimit: 8 * 1024 * 1024, trustProxy: env.trustProxy });
app.addContentTypeParser("application/json", { parseAs: "string" }, (request, body, done) => {
  if (!body || body === "") {
    done(null, {});
    return;
  }
  try {
    done(null, JSON.parse(String(body)));
  } catch (error) {
    done(error as Error, undefined);
  }
});

await app.register(cors, {
  origin: env.corsOrigins.length > 0 ? env.corsOrigins : true
});
await app.register(rateLimit, {
  max: 400,
  timeWindow: "1 minute",
  allowList: (request) =>
    request.url.startsWith("/files/") ||
    request.url.startsWith("/app/") ||
    request.url === "/health"
});
await app.register(multipart, {
  limits: { fileSize: 6 * 1024 * 1024, files: 1 }
});
await app.register(fastifyStatic, {
  root: env.uploadDir,
  prefix: "/files/"
});

app.get("/health", async () => ({ ok: true, service: "beatmygames-api" }));
await appRoutes(app);

await app.register(async (scoped) => {
  await scoped.register(rateLimit, { max: 20, timeWindow: "1 minute" });
  await authRoutes(scoped);
});
await profileRoutes(app);
await syncRoutes(app);
await friendRoutes(app);
await commentRoutes(app);
await sharedRoutes(app);

await migrate();
await app.listen({ port: env.port, host: env.host });
console.log(`BeatMyGames API em ${env.publicBaseUrl} (arquivos em ${join(env.uploadDir)})`);
