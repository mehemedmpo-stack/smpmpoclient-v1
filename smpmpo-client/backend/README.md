# SmpMPO Client Backend

Tiny Node.js/Express service that powers two features of the SmpMPO Client
Fabric mod:

1. **Presence** - lets the mod show a `[SmpMPO]` tag next to players who are
   also running the client, even on a different server.
2. **Custom skins** - lets players upload a skin that only renders for other
   SmpMPO Client users (doesn't touch their real Mojang-account skin).

No database - presence is kept in memory (resets if the server restarts,
which is fine, it's just a live "who's online" cache) and skins are saved as
plain PNG files on disk.

## Run locally

```bash
cd backend
npm install
npm start
```

Runs on `http://localhost:3000` by default (set `PORT` env var to change it).

## Deploy somewhere public

The mod needs a **public URL** to reach this - localhost only works for
testing on your own machine. Cheapest/easiest options:

- **Render.com** (free tier available) - connect this repo, set the root
  directory to `backend`, build command `npm install`, start command
  `npm start`.
- **Railway.app** - similar, auto-detects Node.js.
- A small VPS (DigitalOcean, Hetzner, etc.) - `npm install && npm start`,
  keep it running with `pm2` or a systemd service, put a reverse proxy
  (nginx/Caddy) in front for HTTPS.

Whichever you pick, once you have a public URL (e.g.
`https://smpmpo-backend.onrender.com`), put it into
`BackendClient.BASE_URL` in the Fabric mod's source and rebuild the mod.

## Endpoints

| Method | Path | Body | Purpose |
|--------|------|------|---------|
| POST | `/api/presence/heartbeat` | `{"uuid": "...", "name": "..."}` | Mod calls this every 30s while in a world |
| GET | `/api/presence/online` | - | Returns `{"uuids": [...]}` of recently-active players |
| GET | `/api/skins/:uuid` | - | Returns `{"textureUrl": "..."}` or 404 |
| PUT | `/api/skins/:uuid` | raw PNG bytes | Uploads/replaces a player's custom skin |

## Known limits (being upfront)

- No authentication on the heartbeat/upload endpoints - anyone who knows a
  player's UUID could technically overwrite their custom skin or spoof
  presence. Fine for a small friend-group server; if this grows, add a
  shared secret or per-player token check before trusting a request.
- In-memory presence means a server restart clears the "who's online" list
  (players just reappear on their next heartbeat, ~30s later - not a real
  problem in practice).
