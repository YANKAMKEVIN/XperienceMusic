import assert from "node:assert/strict";
import { generateKeyPairSync, verify } from "node:crypto";
import { test } from "node:test";
import {
  fcmRequest, frenchDay, isDeadToken, isFresh, recipients, setlistMessage, signedAssertion,
} from "./fcm.ts";

const setlist = {
  id: "abc", rehearsal_date: "2026-12-19", service_date: "2026-12-21",
  published_at: "2026-12-17T10:00:00Z", published_by: "me",
};

test("les dates s'écrivent en français", () => {
  assert.equal(frenchDay("2026-12-25"), "25 décembre");
  assert.equal(frenchDay("2026-03-01"), "1er mars");
});

test("le message annonce répétition et culte", () => {
  const m = setlistMessage(setlist);
  assert.equal(m.title, "Nouveau programme");
  assert.equal(m.body, "Répétition le 19 décembre, culte le 21 décembre.");
  assert.equal(m.tag, "setlist-abc");
});

test("un programme n'est annoncé que quelques minutes après sa publication", () => {
  const at = new Date("2026-12-17T10:00:00Z");
  assert.ok(isFresh(setlist.published_at, new Date(at.getTime() + 60_000)));
  assert.ok(!isFresh(setlist.published_at, new Date(at.getTime() + 11 * 60_000)));
  assert.ok(!isFresh(setlist.published_at, new Date(at.getTime() - 1000)));
});

test("celui qui publie n'est pas prévenu", () => {
  const rows = [{ token: "a", member_id: "me" }, { token: "b", member_id: "x" }, { token: "c", member_id: "x" }];
  assert.deepEqual(recipients(rows, "me"), ["b", "c"]);
  assert.deepEqual(recipients(rows, null), ["a", "b", "c"]);
});

test("la requête Firebase ne contient que des données", () => {
  const body = fcmRequest("tok", setlistMessage(setlist)).message as Record<string, unknown>;
  assert.equal(body.token, "tok");
  assert.ok(!("notification" in body));
  assert.deepEqual(Object.keys(body.data as object).sort(), ["body", "tag", "title"]);
});

test("un téléphone désinstallé est reconnu", () => {
  assert.ok(isDeadToken(404, "UNREGISTERED"));
  assert.ok(isDeadToken(400, '{"status":"INVALID_ARGUMENT","message":"token invalid"}'));
  assert.ok(!isDeadToken(500, "oops"));
  assert.ok(!isDeadToken(400, '{"status":"INVALID_ARGUMENT","message":"data too big"}'));
});

test("la demande signée à Google est valide", async () => {
  const { privateKey, publicKey } = generateKeyPairSync("rsa", { modulusLength: 2048 });
  const pem = privateKey.export({ type: "pkcs8", format: "pem" }) as string;
  const jwt = await signedAssertion({ project_id: "p", client_email: "svc@p.iam", private_key: pem }, 1000);
  const [h, c, s] = jwt.split(".");
  const claims = JSON.parse(Buffer.from(c, "base64url").toString());
  assert.equal(claims.iss, "svc@p.iam");
  assert.equal(claims.exp, 4600);
  assert.equal(claims.scope, "https://www.googleapis.com/auth/firebase.messaging");
  assert.ok(verify("sha256", Buffer.from(`${h}.${c}`), publicKey, Buffer.from(s, "base64url")));
});
