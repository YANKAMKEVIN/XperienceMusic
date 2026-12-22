// Pure helpers of the push sender: no network, no Deno API, so they run under Node in the tests.

export interface ServiceAccount {
  project_id: string;
  client_email: string;
  private_key: string;
}

export interface Setlist {
  id: string;
  rehearsal_date: string; // yyyy-mm-dd
  service_date: string;
  published_at: string;
  published_by: string | null;
}

const FRENCH_MONTHS = [
  "janvier", "février", "mars", "avril", "mai", "juin",
  "juillet", "août", "septembre", "octobre", "novembre", "décembre",
];

/** "2026-12-25" becomes "25 décembre". */
export function frenchDay(isoDate: string): string {
  const [, month, day] = isoDate.split("-").map(Number);
  return `${day === 1 ? "1er" : day} ${FRENCH_MONTHS[month - 1]}`;
}

/** What the phone shows when a new setlist is published. */
export function setlistMessage(setlist: Setlist): { title: string; body: string; tag: string } {
  return {
    title: "Nouveau programme",
    body: `Répétition le ${frenchDay(setlist.rehearsal_date)}, culte le ${frenchDay(setlist.service_date)}.`,
    tag: `setlist-${setlist.id}`,
  };
}

/** A setlist counts as "just published" for a few minutes only, so an old one is never announced again. */
export function isFresh(publishedAt: string, now: Date, windowMinutes = 10): boolean {
  const age = now.getTime() - new Date(publishedAt).getTime();
  return age >= 0 && age <= windowMinutes * 60_000;
}

/** Tokens to notify: everybody but the person who published (they know). */
export function recipients(
  rows: { token: string; member_id: string }[],
  publisher: string | null,
): string[] {
  return rows.filter((r) => r.member_id !== publisher).map((r) => r.token);
}

/** The body of one FCM v1 request. Data only: the app builds the notification itself. */
export function fcmRequest(token: string, message: { title: string; body: string; tag: string }) {
  return {
    message: {
      token,
      data: { title: message.title, body: message.body, tag: message.tag },
      android: { priority: "HIGH" },
    },
  };
}

/** FCM answers 404 UNREGISTERED (or 400 INVALID_ARGUMENT on the token) for a phone that uninstalled the app. */
export function isDeadToken(status: number, body: string): boolean {
  return status === 404 || (status === 400 && body.includes("INVALID_ARGUMENT") && body.includes("token"));
}

function base64Url(bytes: Uint8Array): string {
  let s = "";
  for (const b of bytes) s += String.fromCharCode(b);
  return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function pemToDer(pem: string): Uint8Array {
  const body = pem.replace(/-----[A-Z ]+-----/g, "").replace(/\s+/g, "");
  return Uint8Array.from(atob(body), (c) => c.charCodeAt(0));
}

/** The signed request Google exchanges for a short-lived access token (OAuth2 service-account flow). */
export async function signedAssertion(account: ServiceAccount, nowSeconds: number): Promise<string> {
  const encoder = new TextEncoder();
  const header = base64Url(encoder.encode(JSON.stringify({ alg: "RS256", typ: "JWT" })));
  const claims = base64Url(
    encoder.encode(
      JSON.stringify({
        iss: account.client_email,
        scope: "https://www.googleapis.com/auth/firebase.messaging",
        aud: "https://oauth2.googleapis.com/token",
        iat: nowSeconds,
        exp: nowSeconds + 3600,
      }),
    ),
  );
  const key = await crypto.subtle.importKey(
    "pkcs8",
    pemToDer(account.private_key),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const signature = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, encoder.encode(`${header}.${claims}`));
  return `${header}.${claims}.${base64Url(new Uint8Array(signature))}`;
}
