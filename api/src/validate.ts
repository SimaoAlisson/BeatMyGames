const USERNAME = /^[a-zA-Z0-9_]{3,24}$/;
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const FRIEND_CODE = /^[A-Z0-9]{8}$/;
const STATUSES = new Set(["BACKLOG", "PLAYING", "PAUSED", "BEATEN"]);
const SHARED_STATUSES = new Set(["PLANNED", "PLAYING", "FINISHED", "ABANDONED"]);

export function asString(value: unknown, max = 500): string {
  if (typeof value !== "string") return "";
  return value.trim().slice(0, max);
}

export function asInt(value: unknown, fallback = 0): number {
  const parsed = typeof value === "number" ? value : Number(value);
  return Number.isFinite(parsed) ? Math.trunc(parsed) : fallback;
}

export function asNullableInt(value: unknown): number | null {
  if (value === null || value === undefined || value === "") return null;
  const parsed = asInt(value, Number.NaN);
  return Number.isFinite(parsed) ? parsed : null;
}

export function validUsername(value: string): boolean {
  return USERNAME.test(value);
}

export function validEmail(value: string): boolean {
  return EMAIL.test(value) && value.length <= 120;
}

export function validPassword(value: string): boolean {
  return value.length >= 8 && value.length <= 128;
}

export function validFriendCode(value: string): boolean {
  return FRIEND_CODE.test(value);
}

export function validGameStatus(value: string): boolean {
  return STATUSES.has(value);
}

export function validSharedStatus(value: string): boolean {
  return SHARED_STATUSES.has(value);
}

export function validRating(value: number): boolean {
  return Number.isInteger(value) && value >= 0 && value <= 5;
}
