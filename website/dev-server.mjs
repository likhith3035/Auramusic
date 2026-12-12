import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import assetLinksHandler from './api/assetlinks.mjs';
import releasesHandler from './api/releases.mjs';
import pageHandler from './api/page.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PUBLIC_DIR = path.join(__dirname, 'public');
const PORT = Number(process.env.PORT || 4173);

const MIME = {
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.mp3': 'audio/mpeg',
  '.json': 'application/json; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
};

function attachResHelpers(res) {
  res.setHeader = res.setHeader.bind(res);
  return res;
}

const server = http.createServer(async (req, res) => {
  attachResHelpers(res);
  const url = new URL(req.url || '/', `http://localhost:${PORT}`);
  const pathname = url.pathname;

  if (pathname === '/.well-known/assetlinks.json') {
    return assetLinksHandler(req, res);
  }
  if (pathname === '/api/releases') {
    return releasesHandler(req, res);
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

server.listen(PORT, '127.0.0.1', () => {
  console.log(`AuraMusic web preview listening on http://127.0.0.1:${PORT}`);
});
