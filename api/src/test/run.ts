const base = process.env.API_BASE_URL ?? "http://127.0.0.1:8787";

async function json(path: string, init: RequestInit = {}) {
  const response = await fetch(`${base}${path}`, {
    ...init,
    headers: {
      "content-type": "application/json",
      ...(init.headers ?? {})
    }
  });
  const body = await response.json().catch(() => ({}));
  return { status: response.status, body };
}

function assert(condition: unknown, message: string) {
  if (!condition) throw new Error(message);
}

const stamp = Date.now();
const health = await json("/health");
assert(health.status === 200 && health.body.ok, "health falhou");

const userA = await json("/auth/register", {
  method: "POST",
  body: JSON.stringify({ username: `ana${stamp}`, email: `ana${stamp}@test.local`, password: "senhaforte" })
});
assert(userA.status === 201, `registro A falhou: ${JSON.stringify(userA.body)}`);

const userB = await json("/auth/register", {
  method: "POST",
  body: JSON.stringify({ username: `bia${stamp}`, email: `bia${stamp}@test.local`, password: "senhaforte" })
});
assert(userB.status === 201, `registro B falhou: ${JSON.stringify(userB.body)}`);

const tokenA = userA.body.accessToken as string;
const tokenB = userB.body.accessToken as string;
const codeA = userA.body.user.friendCode as string;
const codeB = userB.body.user.friendCode as string;
const idB = userB.body.user.id as string;

const gameId = crypto.randomUUID();
const sync = await json("/sync/library", {
  method: "POST",
  headers: { authorization: `Bearer ${tokenA}` },
  body: JSON.stringify({
    games: [
      {
        id: gameId,
        title: "Hades",
        platform: "PC",
        status: "PLAYING",
        notes: "Parei no Hades",
        rating: 5,
        downloadUrl: "",
        backupLinks: "",
        createdAt: Date.now(),
        updatedAt: Date.now()
      }
    ]
  })
});
assert(sync.status === 200 && sync.body.games.length === 1, "sync falhou");

const request = await json("/friends/requests", {
  method: "POST",
  headers: { authorization: `Bearer ${tokenA}` },
  body: JSON.stringify({ code: codeB })
});
assert(request.status === 201, `pedido de amizade falhou: ${JSON.stringify(request.body)}`);

const inbox = await json("/friends", { headers: { authorization: `Bearer ${tokenB}` } });
assert(inbox.body.incoming.length === 1, "pedido não chegou");
const accept = await json(`/friends/requests/${inbox.body.incoming[0].requestId}/accept`, {
  method: "POST",
  headers: { authorization: `Bearer ${tokenB}` },
  body: JSON.stringify({})
});
assert(accept.status === 200, `aceite falhou: ${JSON.stringify({ inbox: inbox.body, accept })}`);

const library = await json(`/users/${codeA}/library`, { headers: { authorization: `Bearer ${tokenB}` } });
assert(library.status === 200 && library.body.games[0].title === "Hades", "biblioteca do amigo falhou");
assert(library.body.games[0].downloadUrl === undefined, "link privado vazou");

const comment = await json(`/games/${gameId}/comments`, {
  method: "POST",
  headers: { authorization: `Bearer ${tokenB}` },
  body: JSON.stringify({ body: "Zerei também!" })
});
assert(comment.status === 201, "comentário falhou");

const shared = await json("/shared-libraries", {
  method: "POST",
  headers: { authorization: `Bearer ${tokenA}` },
  body: JSON.stringify({ name: "Noite de co-op", friendId: idB })
});
assert(shared.status === 201, `biblioteca compartilhada falhou: ${JSON.stringify(shared.body)}`);
const sharedId = shared.body.library.id as string;
const added = await json(`/shared-libraries/${sharedId}/games`, {
  method: "POST",
  headers: { authorization: `Bearer ${tokenB}` },
  body: JSON.stringify({ title: "It Takes Two", platform: "PC", status: "PLAYING" })
});
assert(added.status === 201, "jogo compartilhado falhou");

const stranger = await json(`/users/${codeA}/library`, { headers: { authorization: `Bearer ${tokenA}` } });
assert(stranger.status === 200, "dono deveria ver a própria biblioteca");

console.log("API ok", { codeA, codeB, gameId, sharedId });
