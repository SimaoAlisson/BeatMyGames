import { mkdirSync, writeFileSync } from "node:fs";
import { resolve } from "node:path";
import nodemailer from "nodemailer";
import { env } from "./config.js";

export async function sendPasswordReset(email: string, token: string): Promise<void> {
  const resetHint = `Use este código no app para redefinir a senha: ${token}`;
  if (!env.smtpHost) {
    if (env.isDev) {
      mkdirSync(resolve("./data"), { recursive: true });
      writeFileSync(resolve("./data/last-reset-token.txt"), `${email}\n${token}\n`, "utf8");
      console.log(`[dev] reset de senha para ${email}: ${token}`);
    }
    return;
  }

  const transporter = nodemailer.createTransport({
    host: env.smtpHost,
    port: env.smtpPort,
    secure: env.smtpPort === 465,
    auth: env.smtpUser ? { user: env.smtpUser, pass: env.smtpPass } : undefined
  });
  await transporter.sendMail({
    from: env.smtpFrom,
    to: email,
    subject: "Redefinir senha do Beat My Games",
    text: resetHint
  });
}
