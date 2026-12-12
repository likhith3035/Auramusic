const SAFE_ID_REGEX = /^[A-Za-z0-9_-]{3,80}$/;

export function sanitizeId(raw) {
  const value = String(raw || '').trim();
  return SAFE_ID_REGEX.test(value) ? value : '';
}

export function sanitizeRoomCode(raw) {
  const cleaned = String(raw || '')
    .toUpperCase()
    .replace(/[^A-Z0-9]/g, '');
  return cleaned.length >= 4 && cleaned.length <= 12 ? cleaned : '';
}

export function sanitizeSeconds(raw) {
  const value = String(raw || '').trim();
  if (!value) return 0;
  if (/^\d+$/.test(value)) return Math.max(0, Number(value));
  let total = 0;
  let matched = false;
  for (const m of value.toLowerCase().matchAll(/(\d+)([hms])/g)) {
    matched = true;
    const n = Number(m[1]);
    if (m[2] === 'h') total += n * 3600;
    else if (m[2] === 'm') total += n * 60;
    else if (m[2] === 's') total += n;
  }
  return matched ? total : 0;
}

export function formatTimestamp(sec) {
  if (!sec || sec <= 0) return '';
  const h = Math.floor(sec / 3600);
  const m = Math.floor((sec % 3600) / 60);
  const s = sec % 60;
  const pad = (v) => String(v).padStart(2, '0');
  return h > 0 ? `${h}:${pad(m)}:${pad(s)}` : `${m}:${pad(s)}`;
}

export function escapeHtml(input) {
  return String(input ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

export async function fetchTrackMetadata(videoId) {
  if (!videoId) return null;
  const fallbackThumb = `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg`;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 2200);

  try {
    const targetUrl = encodeURIComponent(`https://www.youtube.com/watch?v=${videoId}`);
    const res = await fetch(`https://www.youtube.com/oembed?url=${targetUrl}&format=json`, {
      signal: controller.signal,
      headers: { 'User-Agent': 'AuraMusic-Web/1.0' },
    });
    clearTimeout(timer);
    if (!res.ok) {
      return {
        title: 'Shared Track',
        artist: 'Stream on AuraMusic',
        thumbnailUrl: fallbackThumb,
      };
    }
    const data = await res.json();
    return {
      title: String(data?.title || 'Shared Track').trim(),
      artist: String(data?.author_name || 'Shared via AuraMusic').trim(),
      thumbnailUrl: String(data?.thumbnail_url || fallbackThumb),
    };
  } catch {
    clearTimeout(timer);
    return {
      title: 'Shared Track',
      artist: 'Stream on AuraMusic',
      thumbnailUrl: fallbackThumb,
    };
  }
}

export function sanitizeText(raw, maxLen = 64) {
  return String(raw || '')
    .replace(/[\r\n\t]+/g, ' ')
    .trim()
    .slice(0, maxLen);
}

export function decodeSharedPlaylistToken(rawToken) {
  const token = String(rawToken || '').trim();
  if (!token || token.length > 4096) return null;
  try {
    const jsonText = Buffer.from(token, 'base64url').toString('utf8');
    const parsed = JSON.parse(jsonText);
    if (!parsed || typeof parsed !== 'object' || !Array.isArray(parsed.s)) return null;
    const seen = new Set();
    const tracks = [];
    for (const row of parsed.s) {
      if (!Array.isArray(row) || row.length === 0) continue;
      const videoId = sanitizeId(row[0]);
      if (!videoId || seen.has(videoId)) continue;
      seen.add(videoId);
      tracks.push({
        videoId,
        title: sanitizeText(row[1] || '', 64),
        artist: sanitizeText(row[2] || '', 48),
        thumbnailUrl: `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg`,
      });
      if (tracks.length >= 80) break;
    }
    if (tracks.length === 0) return null;
    return {
      token,
      title: sanitizeText(parsed.t || 'Shared Playlist', 80) || 'Shared Playlist',
      creatorName: sanitizeText(parsed.b || '', 48),
      tracks,
    };
  } catch {
    return null;
  }
}

export async function fetchPlaylistMetadata(listId) {
  if (!listId) return null;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 2200);
  try {
    const cleanList = String(listId).replace(/^VL/, '');
    const targetUrl = encodeURIComponent(`https://www.youtube.com/playlist?list=${cleanList}`);
    const res = await fetch(`https://www.youtube.com/oembed?url=${targetUrl}&format=json`, {
      signal: controller.signal,
      headers: { 'User-Agent': 'AuraMusic-Web/1.0' },
    });
    clearTimeout(timer);
    if (!res.ok) return null;
    const data = await res.json();
    return {
      title: sanitizeText(data?.title || '', 80),
      authorName: sanitizeText(data?.author_name || '', 48),
      thumbnailUrl: typeof data?.thumbnail_url === 'string' && data.thumbnail_url.startsWith('http')
        ? data.thumbnail_url
        : '',
    };
  } catch {
    clearTimeout(timer);
    return null;
  }
}

export function buildDeepLinks(schemePath, fallbackWebUrl) {
  const safePath = String(schemePath || '').replace(/^\/+/, '');
  const deepLink = `auramusic://${safePath}`;
  const intentUri = `intent://${safePath}#Intent;scheme=auramusic;S.browser_fallback_url=${encodeURIComponent(fallbackWebUrl)};end`;
  return { deepLink, intentUri };
}
