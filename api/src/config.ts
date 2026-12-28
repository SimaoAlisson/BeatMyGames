import { config as loadEnv } from "dotenv";
import { resolve } from "node:path";

loadEnv();

function required(name: string, fallback?: string): string {
  const value = process.env[name] ?? fallback;
  if (!value) {
    throw new Error(`Variável de ambiente ausente: ${name}`);
  }
  return value;
}

export const env = {
  nodeEnv: process.env.NODE_ENV ?? "development",
  host: process.env.HOST ?? "0.0.0.0",
  port: Number(process.env.PORT ?? 8787),
  trustProxy: (process.env.TRUST_PROXY ?? ((process.env.NODE_ENV ?? "development") === "production" ? "true" : "false")) === "true",
  publicBaseUrl: process.env.PUBLIC_BASE_URL ?? "http://127.0.0.1:8787",
  databaseUrl: process.env.DATABASE_URL ?? "pglite:./data/beatmygames",
  jwtAccessSecret: required("JWT_ACCESS_SECRET", "dev-access-secret-change-me"),
  jwtRefreshSecret: required("JWT_REFRESH_SECRET", "dev-refresh-secret-change-me"),
  accessTokenTtlSeconds: Number(process.env.ACCESS_TOKEN_TTL_SECONDS ?? 900),
  refreshTokenTtlDays: Number(process.env.REFRESH_TOKEN_TTL_DAYS ?? 30),
  uploadDir: resolve(process.env.UPLOAD_DIR ?? "./uploads"),
  releaseDir: resolve(process.env.RELEASE_DIR ?? "./releases"),
  smtpHost: process.env.SMTP_HOST ?? "",
  smtpPort: Number(process.env.SMTP_PORT ?? 587),
  smtpUser: process.env.SMTP_USER ?? "",
  smtpPass: process.env.SMTP_PASS ?? "",
  smtpFrom: process.env.SMTP_FROM ?? "BeatMyGames <noreply@localhost>",
  corsOrigins: (process.env.CORS_ORIGINS ?? "")
    .split(",")
    .map((item) => item.trim())
    .filter(Boolean),
  isDev: (process.env.NODE_ENV ?? "development") !== "production"
};
