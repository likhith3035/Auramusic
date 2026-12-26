import { BRAND } from '../lib/config.mjs';
import { fetchGitHubReleases } from '../lib/github.mjs';
import {
  buildDeepLinks,
  decodeSharedPlaylistToken,
  fetchPlaylistMetadata,
  fetchTrackMetadata,
  sanitizeId,
  sanitizeRoomCode,
  sanitizeSeconds,
  sanitizeText,
} from '../lib/metadata.mjs';
import { generateQrSvg } from '../lib/qr.mjs';
import { renderDocument } from '../lib/template.mjs';

function resolveOrigin(req) {
  const protoHeader = req.headers?.['x-forwarded-proto'];
  const proto = String(Array.isArray(protoHeader) ? protoHeader[0] : protoHeader || 'https')
    .split(',')[0]
    .trim() || 'https';
  const hostHeader = req.headers?.['x-forwarded-host'] || req.headers?.host || 'auramusic.vercel.app';
  const host = String(Array.isArray(hostHeader) ? hostHeader[0] : hostHeader)
    .split(',')[0]
    .trim();
  return `${proto}://${host}`;
}

function getQuery(req) {
  if (req.query && typeof req.query === 'object') return req.query;
  const parsed = new URL(req.url || '/', 'http://localhost');
  return Object.fromEntries(parsed.searchParams.entries());
}

export async function renderPageRequest(req) {
  const q = getQuery(req);
  const origin = resolveOrigin(req);
  const kind = String(q.kind || 'home').toLowerCase();
  const logoAbs = `${origin}${BRAND.logo}`;

  let model = {
    kind: 'home',
    pageTitle: 'AuraMusic by Kami Likhith — Ad-Free Music Player, Offline Downloads & DJ Mode',
    ogTitle: 'AuraMusic by Kami Likhith — No-Ads Music Player for Android, PC & TV',
    ogDescription: 'Download AuraMusic by Kami Likhith (Likhith Kami): free, no-ads music player with offline downloads, Dual-Deck DJ Mode, synced Listen Together rooms, offline Telugu lyrics, and USB DAC audio for Android, Windows, Linux & TV.',
    ogImage: logoAbs,
    canonicalUrl: `${origin}/`,
  };

  if (kind === 'watch') {
    const videoId = sanitizeId(q.v);
    const listId = sanitizeId(q.list);
    const tSec = sanitizeSeconds(q.t);

    if (videoId) {
      const qs = new URLSearchParams({ v: videoId });
      if (tSec > 0) qs.set('t', String(tSec));
      if (listId) qs.set('list', listId);
      const canonical = `${origin}/watch?${qs.toString()}`;
      const { deepLink, intentUri } = buildDeepLinks(`watch?${qs.toString()}`, `${canonical}#downloads`);
      const meta = await fetchTrackMetadata(videoId);

      model = {
        kind: 'watch',
        videoId,
        startSeconds: tSec,
        title: meta?.title || 'Shared Track',
        artist: meta?.artist || 'Listen on AuraMusic',
        thumbnailUrl: meta?.thumbnailUrl || `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg`,
        deepLink,
        intentUri,
        canonicalUrl: canonical,
        pageTitle: `${meta?.title || 'Track'} — AuraMusic`,
        ogTitle: meta?.title ? `${meta.title} · ${meta.artist}` : 'Listen on AuraMusic',
        ogDescription: 'Tap to open directly inside AuraMusic or download the Android APK.',
        ogImage: meta?.thumbnailUrl || logoAbs,
      };
    }
  } else if (kind === 'playlist') {
    const creatorParam = sanitizeText(q.by, 48);
    const shared = decodeSharedPlaylistToken(q.d);
    if (shared) {
      const creatorName = creatorParam || shared.creatorName;
      const qs = new URLSearchParams({ d: shared.token });
      if (creatorParam && creatorParam !== shared.creatorName) qs.set('by', creatorParam);
      const routePath = `playlist?${qs.toString()}`;
      const canonical = `${origin}/${routePath}`;
      const { deepLink, intentUri } = buildDeepLinks(routePath, `${canonical}#downloads`);
      const countText = `${shared.tracks.length} ${shared.tracks.length === 1 ? 'track' : 'tracks'}`;
      const mosaicUrls = shared.tracks.slice(0, 4).map((t) => t.thumbnailUrl);
      const copyTracklist = [
        shared.title,
        [creatorName ? `Curated by ${creatorName}` : '', countText].filter(Boolean).join(' · '),
        '',
        ...shared.tracks.slice(0, 25).map((t, i) => {
          const lineTitle = t.title || `Track ${t.videoId}`;
          return t.artist ? `${i + 1}. ${lineTitle} — ${t.artist}` : `${i + 1}. ${lineTitle}`;
        }),
        '',
        canonical,
      ].join('\n');

      model = {
        kind: 'playlist',
        displayId: countText.toUpperCase(),
        title: shared.title,
        creatorName,
        subtitle: creatorName
          ? `Curated by ${creatorName} · ${countText} ready inside AuraMusic.`
          : `${countText} ready to stream or save inside AuraMusic.`,
        thumbnailUrl: mosaicUrls[0] || logoAbs,
        mosaicUrls,
        tracks: shared.tracks,
        copyTracklist,
        deepLink,
        intentUri,
        canonicalUrl: canonical,
        pageTitle: creatorName ? `${shared.title} by ${creatorName} — AuraMusic` : `${shared.title} — AuraMusic`,
        ogTitle: creatorName ? `${shared.title} · Curated by ${creatorName}` : shared.title,
        ogDescription: `${countText} — Open in AuraMusic to listen & save to your library.`,
        ogImage: mosaicUrls[0] || logoAbs,
      };
    } else {
      const listId = sanitizeId(q.list);
      if (listId) {
        const qs = new URLSearchParams({ list: listId });
        if (creatorParam) qs.set('by', creatorParam);
        const routePath = `playlist?${qs.toString()}`;
        const canonical = `${origin}/${routePath}`;
        const { deepLink, intentUri } = buildDeepLinks(routePath, `${canonical}#downloads`);
        const meta = await fetchPlaylistMetadata(listId);
        const title = meta?.title || 'Shared Playlist';
        const creatorName = creatorParam || meta?.authorName || '';
        const cover = meta?.thumbnailUrl || '';

        model = {
          kind: 'playlist',
          displayId: listId,
          title,
          creatorName,
          subtitle: creatorName
            ? `Curated by ${creatorName} · Open in AuraMusic to queue and mix tracks.`
            : 'Open this playlist in AuraMusic to queue and mix tracks.',
          thumbnailUrl: cover || logoAbs,
          deepLink,
          intentUri,
          canonicalUrl: canonical,
          pageTitle: creatorName ? `${title} by ${creatorName} — AuraMusic` : `${title} — AuraMusic`,
          ogTitle: creatorName ? `${title} · Curated by ${creatorName}` : `${title} — AuraMusic`,
          ogDescription: 'Open directly in AuraMusic or download the Android & Desktop app.',
          ogImage: cover || logoAbs,
        };
      }
    }
  } else if (kind === 'browse' || kind === 'channel') {
    const browseId = sanitizeId(q.id);
    if (browseId) {
      const creatorName = sanitizeText(q.by, 48);
      const route = kind === 'channel' ? 'channel' : 'browse';
      const qs = creatorName ? `?by=${encodeURIComponent(creatorName)}` : '';
      const routePath = `${route}/${encodeURIComponent(browseId)}${qs}`;
      const canonical = `${origin}/${routePath}`;
      const { deepLink, intentUri } = buildDeepLinks(routePath, `${canonical}#downloads`);
      const isArtist = kind === 'channel' || browseId.startsWith('UC');
      model = {
        kind: route,
        displayId: browseId,
        creatorName,
        title: isArtist ? 'Shared Artist' : 'Shared Album / Collection',
        subtitle: creatorName
          ? `${creatorName} · Open directly inside AuraMusic.`
          : isArtist
            ? 'Open this artist profile inside AuraMusic.'
            : 'Open this album or collection inside AuraMusic.',
        deepLink,
        intentUri,
        canonicalUrl: canonical,
        pageTitle: `${isArtist ? 'Artist' : 'Collection'} — AuraMusic`,
        ogTitle: creatorName
          ? `${creatorName} · Shared on AuraMusic`
          : `${isArtist ? 'Artist' : 'Album'} shared on AuraMusic`,
        ogDescription: 'Tap to open directly in AuraMusic.',
        ogImage: logoAbs,
      };
    }
  } else if (kind === 'invite') {
    const code = sanitizeRoomCode(q.code);
    if (code) {
      const canonical = `${origin}/invite/${encodeURIComponent(code)}`;
      const serverParam = encodeURIComponent(BRAND.renderOrigin);
      const { deepLink, intentUri } = buildDeepLinks(
        `party/${encodeURIComponent(code)}?server=${serverParam}`,
        `${canonical}#downloads`,
      );
      const qrSvg = await generateQrSvg(canonical);
      model = {
        kind: 'invite',
        code,
        qrSvg,
        deepLink,
        intentUri,
        canonicalUrl: canonical,
        pageTitle: `Join Party ${code} — AuraMusic`,
        ogTitle: `Listen Together · Room ${code}`,
        ogDescription: 'Join this live synced music room in AuraMusic.',
        ogImage: logoAbs,
      };
    }
  }

  const releases = await fetchGitHubReleases();
  return renderDocument({ model, releases });
}

export default async function handler(req, res) {
  const html = await renderPageRequest(req);
  res.setHeader('Content-Type', 'text/html; charset=utf-8');
  res.setHeader('Cache-Control', 'public, s-maxage=300, stale-while-revalidate=3600');
  res.statusCode = 200;
  res.end(html);
}
