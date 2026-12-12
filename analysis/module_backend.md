# Module: BACKEND

## Go Party Server (`backend/`)
**Purpose:** WebSocket server for Listen Together party synchronization.
**Language:** Go 1.27 + gorilla/websocket
**Hosting:** Render.com (default) — single instance, free tier

### Endpoints
- `POST /api/parties` — Create party
- `POST /api/parties/{code}/join` — Join party
- `GET /api/parties/{code}` — Get party state
- `GET /api/parties/{code}/preview` — Preview (non-joining)
- `POST /api/parties/{code}/leave` — Leave party
- `GET /ws/parties/{code}` — WebSocket connection
- `POST /api/presence` — Presence ping
- `GET /api/stats/live` — Live user count
- `GET /api/stats/live/badge.svg` — Live badge
- `GET /stats` — Stats dashboard
- `GET /invite/{code}` — Web invite landing page
- `GET /.well-known/assetlinks.json` — Android App Links

### Features
- Rate limiting: IP-based fixed-window for create/join/presence ✅
- CORS origin check ✅
- Clock sync endpoint (`/api/time`) ✅
- Party TTL / expiry ✅
- Live stats tracking ✅
- Presence tracking (open-app counter) ✅

### Issues
- **Render free tier cold start**: ~30s delay when server sleeps after inactivity — worst UX for party creation
- **In-memory store**: Party state lost on restart; no Redis/DB backend
- **No horizontal scaling**: Single instance, no load balancer
- **No authentication**: Any valid code = join; no password protection
- **totalPartiesCreated is an atomic counter that resets on restart** — not persistent

## Node.js Stats Server (`server/`)
**Purpose:** Install counter, daily stats dashboard, presence pings from app.
**Tech:** Express.js, flat JSON file (`stats.json`)
**Features:** Per-IP rate limiting, UUID device tracking, daily/weekly/monthly aggregation, admin token for resets.

### Issues
- Stats stored in a flat JSON file — will not scale past ~10k devices writing simultaneously
- Admin token from env var — OK for small scale but no audit log
- No database — data loss on server restart without persistent disk

## Score: 7/10
Party server is well-architected for its scale. Free tier cold start and in-memory party state are the main production risks.
