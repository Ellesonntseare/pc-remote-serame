"use strict";
// Mounted only at /stillwood/v1 on the owner's Hub. No access to Hub
// cookies, identity, files, workspace, pairing or remote-control APIs.
const { DatabaseSync } = require("node:sqlite");
const {
  scrypt,
  randomBytes,
  createHash,
  timingSafeEqual,
} = require("node:crypto");
const { promisify } = require("node:util");
const { mkdirSync } = require("node:fs");
const path = require("node:path");
const derive = promisify(scrypt);
const hash = (token) => createHash("sha256").update(token).digest("hex");
const makeKey = (input, salt) =>
  derive(input, salt, 32, { N: 32768, r: 8, p: 3, maxmem: 64 * 1024 * 1024 });
const origins = new Set([
  "null",
  "https://appassets.androidplatform.net",
  "https://hub.teamtrader.co.za",
]);
const root = "/stillwood/v1/";
const limit = 196608;
function makeService(file) {
  const db = new DatabaseSync(file);
  db.exec(`PRAGMA journal_mode=WAL; PRAGMA busy_timeout=3000;
    CREATE TABLE IF NOT EXISTS players(
      name TEXT PRIMARY KEY, salt TEXT NOT NULL, pass BLOB NOT NULL,
      rev INTEGER NOT NULL DEFAULT 0, doc TEXT, updated INTEGER NOT NULL DEFAULT 0);
    CREATE TABLE IF NOT EXISTS access(
      digest TEXT PRIMARY KEY, name TEXT NOT NULL REFERENCES players(name), until INTEGER NOT NULL);
    CREATE INDEX IF NOT EXISTS byname ON access(name);`);
  const sql = (str) => db.prepare(str);
  const player = sql("SELECT name,salt,pass FROM players WHERE name=?");
  const register = sql(
    "INSERT OR IGNORE INTO players (name,salt,pass) VALUES (?,?,?)",
  );
  const read = sql("SELECT rev,updated,doc FROM players WHERE name=?");
  const write = sql(
    "UPDATE players SET rev=rev+1,doc=?,updated=? WHERE name=? AND rev=?",
  );
  const find = sql("SELECT name FROM access WHERE digest=? AND until>?");
  const issue = sql("INSERT INTO access VALUES (?,?,?)");
  const revoke = sql("DELETE FROM access WHERE digest=?");
  const prune = sql("DELETE FROM access WHERE until<=?");
  const limits = new Map();
  let running = 0;
  function throttle(id, max) {
    const minute = Math.floor(Date.now() / 60000);
    if (limits.size > 2500)
      for (const [key, v] of limits)
        if (v.minute !== minute) limits.delete(key);
    let entry = limits.get(id);
    if (!entry || entry.minute !== minute) {
      if (limits.size > 4096) return true;
      limits.set(id, (entry = { minute, hits: 0 }));
    }
    return ++entry.hits > max;
  }
  async function serve(req, res) {
    const origin = req.headers.origin;
    const reply = (status, data) => {
      res.statusCode = status;
      res.setHeader("Content-Type", "application/json");
      res.setHeader("Cache-Control", "no-store");
      res.setHeader("X-Content-Type-Options", "nosniff");
      res.end(JSON.stringify(data));
    };
    try {
      if (origin && !origins.has(origin))
        return reply(403, { error: "Origin unavailable" });
      if (origin) res.setHeader("Access-Control-Allow-Origin", origin);
      res.setHeader("Vary", "Origin");
      const route = req.url.slice(root.length);
      if (route === "status" && req.method === "GET")
        return reply(200, { stillwood: 1 });
      if (!["create", "login", "save", "logout", "read"].includes(route))
        return reply(404, { error: "Unknown route" });
      if (req.method === "OPTIONS") {
        res.setHeader(
          "Access-Control-Allow-Headers",
          "Content-Type,Authorization",
        );
        res.setHeader("Access-Control-Allow-Methods", "POST,OPTIONS");
        res.setHeader("Access-Control-Max-Age", "600");
        return reply(204, {});
      }
      if (
        req.method !== "POST" ||
        req.headers["content-type"]?.split(";")[0] !== "application/json"
      )
        return reply(415, { error: "JSON required" });
      const ip = String(
        (req.pcrTunnel && req.headers["cf-connecting-ip"]) ||
          req.socket.remoteAddress,
      ).slice(0, 80);
      if (throttle("req:" + ip, 360))
        return reply(429, { error: "Please wait one minute." });
      const auth = route === "login" || route === "create";
      let digest, name;
      if (!auth) {
        digest = hash(
          (req.headers.authorization || "").replace(/^Bearer /, ""),
        );
        name = find.get(digest, Date.now())?.name;
        if (!name)
          return reply(401, {
            error: "Sign in again to sync. Offline saves are safe.",
          });
        if (route === "logout") {
          revoke.run(digest);
          return reply(200, { ok: true });
        }
      }
      const chunks = [];
      let n = 0;
      for await (const chunk of req) {
        n += chunk.length;
        if (n > (auth ? 1024 : limit))
          return reply(413, { error: "Save too large." });
        chunks.push(chunk);
      }
      let input;
      try {
        input = JSON.parse(Buffer.concat(chunks).toString("utf8"));
      } catch {}
      if (!input || typeof input !== "object")
        return reply(400, { error: "Invalid input." });
      if (auth) {
        name = String(input.name || "").toLowerCase();
        const password = input.password;
        if (
          !/^[a-z0-9_-]{3,24}$/.test(name) ||
          typeof password !== "string" ||
          password.length < 12 ||
          password.length > 128
        )
          return reply(400, {
            error:
              "Use 3–24 letters, numbers, _ or - and a password of 12–128 characters.",
          });
        if (
          running >= 2 ||
          throttle("auth:" + ip, 18) ||
          throttle("user:" + name, 10) ||
          throttle("all", 90)
        )
          return reply(429, {
            error: "Too many sign-ins. Try again in one minute.",
          });
        const user = player.get(name),
          salt = user?.salt || randomBytes(16).toString("hex");
        let result;
        running++;
        try {
          result = await makeKey(password, salt);
        } finally {
          running--;
        }
        if (route === "create") {
          if (!register.run(name, salt, result).changes)
            return reply(409, { error: "That player name is taken." });
        } else if (!user || !timingSafeEqual(user.pass, result))
          return reply(401, { error: "Check your player name and password." });
        const token = randomBytes(32).toString("hex");
        prune.run(Date.now());
        issue.run(hash(token), name, Date.now() + 90 * 86400000);
        return reply(200, { name, token, ...read.get(name) });
      }
      if (route === "read") {
        const current = read.get(name);
        if (input.rev === current.rev) delete current.doc;
        return reply(200, current);
      }
      const doc = input.doc;
      if (
        !Number.isSafeInteger(input.rev) ||
        !doc ||
        doc.version !== 1 ||
        !Array.isArray(doc.slots) ||
        doc.slots.length !== 3 ||
        !doc.slots.every(
          (s) =>
            s === null ||
            (typeof s === "string" && s.length < 58000 && validSlot(s)),
        ) ||
        ![1, 2, 3].includes(doc.active) ||
        !Array.isArray(doc.best) ||
        doc.best.length !== 2 ||
        !doc.best.every((n) => Number.isSafeInteger(n) && n >= 0 && n <= 8)
      )
        return reply(400, {
          error: "Unsupported save. Your device copy is unchanged.",
        });
      const updated = Date.now();
      if (!write.run(JSON.stringify(doc), updated, name, input.rev).changes)
        return reply(409, { ...read.get(name), conflict: true });
      return reply(200, { rev: input.rev + 1, updated });
    } catch {
      if (!res.headersSent)
        reply(503, { error: "Hub unavailable. Try later." });
    }
  }
  return { serve, close: () => db.close() };
}
function validSlot(s) {
  try {
    const data = JSON.parse(s),
      cp = data.checkpoint;
    return (
      cp &&
      [cp.x, cp.z, cp.yaw].every(Number.isFinite) &&
      Math.abs(cp.x) <= 500 &&
      Math.abs(cp.z) <= 500 &&
      Number.isInteger(cp.region) &&
      cp.region >= 0 &&
      cp.region < 5 &&
      typeof cp.label === "string" &&
      !/[<>]/.test(s)
    );
  } catch {
    return false;
  }
}
let service;
exports.serve = (req, res) => {
  if (!service) {
    const dir = path.join(
      process.env.LOCALAPPDATA || require("node:os").homedir(),
      "StillwoodHub",
    );
    mkdirSync(dir, { recursive: true });
    service = makeService(path.join(dir, "saves.sqlite"));
  }
  return service.serve(req, res);
};
exports.makeService = makeService;
