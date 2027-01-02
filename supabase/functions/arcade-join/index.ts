// Gives a player the secret they send their scores with, once Mojang confirms that the account is theirs.
// Called once per player and not for every score, so that it hardly counts on the free plan.

const url = Deno.env.get("SUPABASE_URL")!;
const key = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;

const hex = (bytes: ArrayBuffer) => [...new Uint8Array(bytes)].map((one) => one.toString(16).padStart(2, "0")).join("");
const answer = (status: number, body: unknown) => new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });

Deno.serve(async (request: Request) => {
  const { name, nonce } = await request.json().catch(() => ({}));
  if (!/^\w{1,16}$/.test(name ?? "") || !/^[0-9a-f]{32}$/.test(nonce ?? "")) return answer(400, { error: "A name and a nonce are needed" });
  const text = new TextEncoder();
  // Hashed with our own words, or a server the player joins could use its own login to speak for them here.
  const server = hex(await crypto.subtle.digest("SHA-1", text.encode("eclipse-arcade:" + nonce)));
  const mojang = await fetch(`https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${name}&serverId=${server}`);
  if (mojang.status === 204) return answer(403, { error: "Mojang does not know this login" });
  if (mojang.status !== 200) return answer(502, { error: "Mojang answered " + mojang.status });
  const profile = await mojang.json();
  // Always the same for a player, so that a second computer does not lock out the first one.
  const mac = await crypto.subtle.importKey("raw", text.encode(key), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const secret = hex(await crypto.subtle.sign("HMAC", mac, text.encode("arcade:" + profile.id)));
  const saved = await fetch(`${url}/rest/v1/rpc/arcade_join`, {
    method: "POST",
    headers: { apikey: key, Authorization: `Bearer ${key}`, "Content-Type": "application/json" },
    body: JSON.stringify({ player: profile.id, name: profile.name, secret }),
  });
  return saved.ok ? answer(200, { secret }) : answer(502, { error: "Could not save you" });
});
