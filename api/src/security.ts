import { createHash, randomBytes, scrypt as scryptCallback, timingSafeEqual } from "node:crypto";
import { promisify } from "node:util";
import jwt from "jsonwebtoken";
import { env } from "./config.js";

const scrypt = promisify(scryptCallback);
const FRIEND_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

export async function hashPassword(password: string): Promise<string> {
  const salt = randomBytes(16).toString("hex");
  const derived = (await scrypt(password, salt, 64)) as Buffer;
  return `scrypt$${salt}$${derived.toString("hex")}`;
}

export async function verifyPassword(password: string, stored: string): Promise<boolean> {
  const [scheme, salt, hash] = stored.split("$");
  if (scheme !== "scrypt" || !salt || !hash) return false;
  const derived = (await scrypt(password, salt, 64)) as Buffer;
  const expected = Buffer.from(hash, "hex");
  if (derived.length !== expected.length) return false;
  return timingSafeEqual(derived, expected);
}

export function hashToken(token: string): string {
  return createHash("sha256").update(token).digest("hex");
}

export function randomToken(): string {
  return randomBytes(32).toString("hex");
}

export function newId(): string {
  return crypto.randomUUID();
}

export function newFriendCode(): string {
  const bytes = randomBytes(8);
  let code = "";
  for (const byte of bytes) {
    code += FRIEND_ALPHABET[byte % FRIEND_ALPHABET.length];
  }
  return code;
}

export type AccessClaims = { sub: string; typ: "access" };

export function signAccessToken(userId: string): string {
  return jwt.sign({ sub: userId, typ: "access" } satisfies AccessClaims, env.jwtAccessSecret, {
    expiresIn: env.accessTokenTtlSeconds
  });
}

export function verifyAccessToken(token: string): AccessClaims {
  const payload = jwt.verify(token, env.jwtAccessSecret) as AccessClaims;
  if (payload.typ !== "access" || !payload.sub) {
    throw new Error("invalid token");
  }
  return payload;
}

export function refreshExpiry(): number {
  return Date.now() + env.refreshTokenTtlDays * 24 * 60 * 60 * 1000;
}
