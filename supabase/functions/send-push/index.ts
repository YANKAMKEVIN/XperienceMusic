// Sends a notification to every phone when a setlist has just been published.
//
// Called by the database (trigger on public.setlists, see 20261222010000_push_notifications.sql). The call
// carries nothing the function trusts: it looks at the latest setlist itself, and sends it only if it is
// fresh and not announced yet. So calling it by hand cannot send anything arbitrary, nor twice.
import {
  fcmRequest,
  isDeadToken,
  isFresh,
  recipients,
  ServiceAccount,
  setlistMessage,
  signedAssertion,
  Setlist,
} from "./fcm.ts";

const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
const account: ServiceAccount = JSON.parse(Deno.env.get("FIREBASE_SERVICE_ACCOUNT") ?? "{}");

const rest = (path: string, init: RequestInit = {}) =>
  fetch(`${supabaseUrl}/rest/v1/${path}`, {
    ...init,
    headers: {
      apikey: serviceKey,
      Authorization: `Bearer ${serviceKey}`,
      "Content-Type": "application/json",
      ...init.headers,
    },
  });

async function accessToken(): Promise<string> {
  const assertion = await signedAssertion(account, Math.floor(Date.now() / 1000));
  const response = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }),
  });
  if (!response.ok) throw new Error(`token ${response.status}`);
  return (await response.json()).access_token;
}

Deno.serve(async () => {
  if (!account.project_id) return new Response("not configured", { status: 500 });

  const latest: Setlist[] = await (await rest("setlists?select=*&order=published_at.desc&limit=1")).json();
  const setlist = latest[0];
  if (!setlist || !isFresh(setlist.published_at, new Date())) return new Response("nothing to send");

  // One row per announced publication: the insert fails the second time, which stops a double send.
  const claim = await rest("push_sent", {
    method: "POST",
    headers: { Prefer: "resolution=ignore-duplicates,return=representation" },
    body: JSON.stringify({ setlist_id: setlist.id, published_at: setlist.published_at }),
  });
  if ((await claim.json()).length === 0) return new Response("already sent");

  const rows = await (await rest("push_tokens?select=token,member_id")).json();
  const tokens = recipients(rows, setlist.published_by);
  if (tokens.length === 0) return new Response("nobody to notify");

  const bearer = await accessToken();
  const message = setlistMessage(setlist);
  let sent = 0;
  for (const token of tokens) {
    const response = await fetch(`https://fcm.googleapis.com/v1/projects/${account.project_id}/messages:send`, {
      method: "POST",
      headers: { Authorization: `Bearer ${bearer}`, "Content-Type": "application/json" },
      body: JSON.stringify(fcmRequest(token, message)),
    });
    if (response.ok) {
      sent++;
    } else if (isDeadToken(response.status, await response.text())) {
      await rest(`push_tokens?token=eq.${encodeURIComponent(token)}`, { method: "DELETE" });
    }
  }
  return new Response(`sent ${sent}/${tokens.length}`);
});
