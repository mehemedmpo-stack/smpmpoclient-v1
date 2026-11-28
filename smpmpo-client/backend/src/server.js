// SmpMPO Client backend.
//
// Two jobs, both intentionally simple (in-memory + flat files, no database):
//   1. Presence: remembers which player UUIDs sent a "heartbeat" recently,
//      so the mod can show a "[SmpMPO]" tag next to other players using it.
//   2. Skins: stores a custom PNG per player UUID that only SmpMPO Client
//      users render (it never touches the player's real Mojang skin).
//
// Deploy this anywhere that runs Node.js (a small VPS, Render, Railway,
// Fly.io, etc.) and put its public URL into BackendClient.BASE_URL in the
// Fabric mod. Without deploying this, the mod's presence tag and skin
// features simply do nothing (they fail silently) - texture packs and the
// mod manager still work fine with no backend at all.

const express = require('express');
const fs = require('fs');
const path = require('path');

const app = express();
const PORT = process.env.PORT || 3000;

const SKINS_DIR = path.join(__dirname, '..', 'data', 'skins');
fs.mkdirSync(SKINS_DIR, { recursive: true });

// uuid -> last heartbeat timestamp (ms). A player "counts" as online if
// their last heartbeat was within PRESENCE_WINDOW_MS.
const lastSeen = new Map();
const PRESENCE_WINDOW_MS = 90 * 1000; // 90s - a little more than the mod's 30s heartbeat interval

app.use(express.json());
app.use('/skins', express.static(SKINS_DIR)); // serves uploaded PNGs at /skins/<uuid>.png

// ---- Presence ----

app.post('/api/presence/heartbeat', (req, res) => {
  const { uuid, name } = req.body || {};
  if (!uuid || typeof uuid !== 'string') {
    return res.status(400).json({ error: 'uuid required' });
  }
  lastSeen.set(uuid, { time: Date.now(), name: name || 'unknown' });
  res.sendStatus(204);
});

app.get('/api/presence/online', (req, res) => {
  const now = Date.now();
  const uuids = [];
  for (const [uuid, info] of lastSeen.entries()) {
    if (now - info.time <= PRESENCE_WINDOW_MS) uuids.push(uuid);
    else lastSeen.delete(uuid); // tidy up stale entries as we go
  }
  res.json({ uuids });
});

// ---- Skins ----

app.get('/api/skins/:uuid', (req, res) => {
  const file = path.join(SKINS_DIR, `${sanitize(req.params.uuid)}.png`);
  if (!fs.existsSync(file)) {
    return res.status(404).json({ error: 'no custom skin for this player' });
  }
  const publicUrl = `${req.protocol}://${req.get('host')}/skins/${sanitize(req.params.uuid)}.png`;
  res.json({ textureUrl: publicUrl });
});

// PUT with a raw PNG body (that's what the mod sends - no multipart/form needed).
app.put('/api/skins/:uuid', express.raw({ type: 'image/png', limit: '200kb' }), (req, res) => {
  const uuid = sanitize(req.params.uuid);
  if (!uuid) return res.status(400).json({ error: 'invalid uuid' });
  if (!Buffer.isBuffer(req.body) || req.body.length === 0) {
    return res.status(400).json({ error: 'expected a PNG body' });
  }
  // Very light validation: PNG files start with this fixed 8-byte signature.
  const pngSignature = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  if (!req.body.subarray(0, 8).equals(pngSignature)) {
    return res.status(400).json({ error: 'not a valid PNG file' });
  }

  fs.writeFileSync(path.join(SKINS_DIR, `${uuid}.png`), req.body);
  res.sendStatus(200);
});

function sanitize(uuid) {
  // UUIDs are hex + dashes only - strip anything else to prevent path traversal.
  return /^[0-9a-fA-F-]{32,36}$/.test(uuid) ? uuid : '';
}

app.listen(PORT, () => {
  console.log(`SmpMPO Client backend listening on port ${PORT}`);
});
