import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import assetLinksHandler from './api/assetlinks.mjs';
import releasesHandler from './api/releases.mjs';
import pageHandler from './api/page.mjs';
import announcementsHandler, {
  appendAdminLog,
  clearAdminLogs,
  readAdminLogs,
  readAnnouncementsConfig,
  writeAnnouncementsConfig,
} from './api/announcements.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PUBLIC_DIR = path.join(__dirname, 'public');
const PORT = Number(process.env.PORT || 4173);
const HOST = process.env.HOST || '0.0.0.0';

// Minimal zero-dependency .env loader (for local-only secrets)
function loadLocalEnv() {
  const envPath = path.join(__dirname, '.env');
  if (!fs.existsSync(envPath)) return;
  const lines = fs.readFileSync(envPath, 'utf8').split(/\r?\n/);
  for (const line of lines) {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith('#')) continue;
    const eq = trimmed.indexOf('=');
    if (eq <= 0) continue;
    const key = trimmed.slice(0, eq).trim();
    const val = trimmed.slice(eq + 1).trim();
    if (!(key in process.env)) process.env[key] = val;
  }
}
loadLocalEnv();

const ADMIN_PANEL_PINS = (process.env.ADMIN_PANEL_PINS || '')
  .split(',')
  .map((s) => s.trim())
  .filter(Boolean);
const ADMIN_PUBLISH_PASSWORD = (process.env.ADMIN_PUBLISH_PASSWORD || '').trim();

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.svg': 'image/svg+xml',
  '.mp3': 'audio/mpeg',
  '.json': 'application/json; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
};

function readBody(req, maxBytes = 12 * 1024 * 1024) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (c) => {
      total += c.length;
      if (total > maxBytes) {
        reject(new Error('Payload too large (max 12MB)'));
        req.destroy();
        return;
      }
      chunks.push(c);
    });
    req.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
    req.on('error', reject);
  });
}

function clientIp(req) {
  return String(req.headers['x-forwarded-for'] || req.socket?.remoteAddress || '').split(',')[0].trim();
}

function isValidAdminPin(pin) {
  if (!ADMIN_PANEL_PINS.length) return false;
  return ADMIN_PANEL_PINS.includes(String(pin || '').trim());
}

function isValidPublishPassword(pw) {
  if (!ADMIN_PUBLISH_PASSWORD) return false;
  return String(pw || '').trim() === ADMIN_PUBLISH_PASSWORD;
}

function sendJson(res, status, payload) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  res.setHeader('Cache-Control', 'no-store');
  res.statusCode = status;
  return res.end(JSON.stringify(payload));
}

function attachResHelpers(res) {
  res.setHeader = res.setHeader.bind(res);
  return res;
}

// Background sweep every 30s to auto-delete expired cards and log them
setInterval(() => {
  try {
    readAnnouncementsConfig();
  } catch {
    // Non-fatal
  }
}, 30000).unref();

const server = http.createServer(async (req, res) => {
  attachResHelpers(res);
  const url = new URL(req.url || '/', `http://localhost:${PORT}`);
  const pathname = url.pathname;
  const ip = clientIp(req);

  if (req.method === 'OPTIONS') {
    res.setHeader('Access-Control-Allow-Origin', '*');
    res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
    res.setHeader('Access-Control-Allow-Headers', 'Content-Type, x-admin-pin, x-publish-password');
    res.statusCode = 204;
    return res.end();
  }

  if (pathname === '/.well-known/assetlinks.json') {
    return assetLinksHandler(req, res);
  }
  if (pathname === '/api/releases') {
    return releasesHandler(req, res);
  }

  // Admin PIN Login
  if (pathname === '/api/admin/login' && req.method === 'POST') {
    try {
      const { pin = '' } = JSON.parse(await readBody(req));
      if (!isValidAdminPin(pin)) {
        appendAdminLog('LOGIN_FAIL', `Rejected admin PIN attempt`, ip);
        return sendJson(res, 401, { ok: false, error: 'Invalid admin PIN' });
      }
      appendAdminLog('LOGIN_OK', `Admin panel unlocked`, ip);
      return sendJson(res, 200, { ok: true });
    } catch (err) {
      return sendJson(res, 400, { ok: false, error: String(err?.message || err) });
    }
  }

  // Admin Activity Logs
  if (pathname === '/api/admin/logs' && req.method === 'GET') {
    const pin = req.headers['x-admin-pin'] || '';
    if (!isValidAdminPin(pin)) {
      return sendJson(res, 401, { ok: false, error: 'Admin PIN required' });
    }
    return sendJson(res, 200, { ok: true, logs: readAdminLogs() });
  }

  if (pathname === '/api/admin/logs/clear' && req.method === 'POST') {
    try {
      const body = JSON.parse(await readBody(req) || '{}');
      const pw = req.headers['x-publish-password'] || body.publishPassword || '';
      if (!isValidPublishPassword(pw)) {
        appendAdminLog('PUBLISH_FAIL', 'Rejected log clear attempt (wrong password)', ip);
        return sendJson(res, 401, { ok: false, error: 'Wrong publish password' });
      }
      const logs = clearAdminLogs(ip);
      return sendJson(res, 200, { ok: true, logs });
    } catch (err) {
      return sendJson(res, 400, { ok: false, error: String(err?.message || err) });
    }
  }

  if (pathname === '/api/cards/upload' && req.method === 'POST') {
    try {
      const pin = req.headers['x-admin-pin'] || '';
      if (!isValidAdminPin(pin)) {
        return sendJson(res, 401, { ok: false, error: 'Unlock Admin Studio first' });
      }
      const body = await readBody(req);
      const { filename = 'card.png', dataUrl = '' } = JSON.parse(body);
      const match = /^data:image\/(png|jpeg|jpg|webp);base64,(.+)$/i.exec(dataUrl);
      if (!match) {
        return sendJson(res, 400, { error: 'Only PNG, JPG, or WebP images are supported.' });
      }
      const ext = match[1].toLowerCase() === 'jpeg' ? 'jpg' : match[1].toLowerCase();
      const safeBase = path.basename(filename, path.extname(filename)).replace(/[^a-zA-Z0-9_-]/g, '').slice(0, 32) || 'card';
      const outName = `${safeBase}-${Date.now().toString(36)}.${ext}`;
      const cardsDir = path.join(PUBLIC_DIR, 'cards');
      fs.mkdirSync(cardsDir, { recursive: true });
      fs.writeFileSync(path.join(cardsDir, outName), Buffer.from(match[2], 'base64'));
      appendAdminLog('IMAGE_UPLOAD', `Uploaded /cards/${outName}`, ip);
      return sendJson(res, 200, { ok: true, url: `/cards/${outName}` });
    } catch (err) {
      return sendJson(res, 400, { error: String(err?.message || err) });
    }
  }

  if (pathname === '/api/announcements') {
    if (req.method === 'POST') {
      try {
        const body = await readBody(req);
        const parsed = JSON.parse(body);
        const pw = req.headers['x-publish-password'] || parsed.publishPassword || '';
        if (!isValidPublishPassword(pw)) {
          appendAdminLog('PUBLISH_FAIL', 'Rejected publish attempt (wrong password)', ip);
          return sendJson(res, 401, { ok: false, error: 'Wrong publish password' });
        }
        const configPayload = parsed.config || parsed;
        if (!configPayload || !Array.isArray(configPayload.cards)) {
          return sendJson(res, 400, { ok: false, error: 'Invalid config: cards array required' });
        }
        const saved = writeAnnouncementsConfig(configPayload);
        const enabledIds = saved.cards.filter((c) => c.enabled).map((c) => c.id);
        appendAdminLog(
          'PUBLISH_OK',
          enabledIds.length ? `Published (${enabledIds.length} active): ${enabledIds.join(', ')}` : 'Published (0 active cards)',
          ip,
        );
        return sendJson(res, 200, { ok: true, config: saved });
      } catch (err) {
        return sendJson(res, 400, { ok: false, error: String(err?.message || err) });
      }
    }
    return announcementsHandler(req, res);
  }

  if (pathname === '/admin' || pathname === '/admin/') {
    const adminHtml = path.join(__dirname, 'local-admin', 'index.html');
    if (fs.existsSync(adminHtml)) {
      res.setHeader('Content-Type', 'text/html; charset=utf-8');
      res.statusCode = 200;
      return fs.createReadStream(adminHtml).pipe(res);
    }
  }
  if (pathname === '/new-year-2027' || pathname === '/new-year-2027/' || pathname === '/wishes') {
    const nyHtml = path.join(PUBLIC_DIR, 'new-year-2027', 'index.html');
    if (fs.existsSync(nyHtml)) {
      res.setHeader('Content-Type', 'text/html; charset=utf-8');
      res.statusCode = 200;
      return fs.createReadStream(nyHtml).pipe(res);
    }
  }

  const staticCandidate = path.normalize(path.join(PUBLIC_DIR, pathname));
  if (
    staticCandidate.startsWith(PUBLIC_DIR) &&
    fs.existsSync(staticCandidate) &&
    fs.statSync(staticCandidate).isFile()
  ) {
    const ext = path.extname(staticCandidate).toLowerCase();
    res.setHeader('Content-Type', MIME[ext] || 'application/octet-stream');
    res.statusCode = 200;
    return fs.createReadStream(staticCandidate).pipe(res);
  }

  const q = Object.fromEntries(url.searchParams.entries());
  if (pathname === '/') q.kind = 'home';
  else if (pathname === '/watch') q.kind = 'watch';
  else if (pathname === '/playlist') q.kind = 'playlist';
  else if (pathname.startsWith('/browse/')) {
    q.kind = 'browse';
    q.id = decodeURIComponent(pathname.slice('/browse/'.length));
  } else if (pathname.startsWith('/channel/')) {
    q.kind = 'channel';
    q.id = decodeURIComponent(pathname.slice('/channel/'.length));
  } else if (pathname.startsWith('/invite/')) {
    q.kind = 'invite';
    q.code = decodeURIComponent(pathname.slice('/invite/'.length));
  }

  req.query = q;
  return pageHandler(req, res);
});

server.listen(PORT, HOST, () => {
  console.log(`AuraMusic web preview listening on http://${HOST}:${PORT}`);
  console.log(`Admin panel: http://127.0.0.1:${PORT}/admin (PIN lock enabled: ${ADMIN_PANEL_PINS.length > 0})`);
  console.log(`Announcements API: http://127.0.0.1:${PORT}/api/announcements`);
});
