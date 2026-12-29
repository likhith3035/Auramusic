import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
export const DATA_PATH = path.join(__dirname, '..', 'data', 'announcements.json');
export const LOGS_PATH = path.join(__dirname, '..', 'data', 'admin-logs.json');
const MAX_LOGS = 200;

const EMPTY_CONFIG = {
  version: 1,
  updatedAt: new Date().toISOString(),
  controls: {
    latestVersion: '3.5.0',
    minSupportedVersion: '1.0.0',
    forceUpdateMessage: 'Please update AuraMusic to continue listening smoothly.',
    dailyPopupLimit: 2,
    maintenanceBanner: {
      enabled: false,
      message: '',
      tone: 'info',
    },
    featureFlags: {
      autoSeasonalCardsEnabled: true,
      listenTogetherEnabled: true,
      lyricsTranslationEnabled: true,
    },
  },
  cards: [],
};

export function readAdminLogs() {
  try {
    const raw = fs.readFileSync(LOGS_PATH, 'utf8');
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function appendAdminLog(event, details = '', ip = '') {
  try {
    fs.mkdirSync(path.dirname(LOGS_PATH), { recursive: true });
    const logs = readAdminLogs();
    logs.unshift({
      at: new Date().toISOString(),
      event,
      details: String(details || '').slice(0, 240),
      ip: String(ip || '').replace(/^::ffff:/, ''),
    });
    fs.writeFileSync(LOGS_PATH, JSON.stringify(logs.slice(0, MAX_LOGS), null, 2) + '\n', 'utf8');
  } catch {
    // Non-fatal
  }
}

export function clearAdminLogs(ip = '') {
  fs.mkdirSync(path.dirname(LOGS_PATH), { recursive: true });
  const fresh = [
    {
      at: new Date().toISOString(),
      event: 'LOGS_CLEARED',
      details: 'Activity logs cleared by admin',
      ip: String(ip || '').replace(/^::ffff:/, ''),
    },
  ];
  fs.writeFileSync(LOGS_PATH, JSON.stringify(fresh, null, 2) + '\n', 'utf8');
  return fresh;
}

export function purgeExpiredCards(config) {
  if (!config || !Array.isArray(config.cards)) return { config, removed: [] };
  const now = Date.now();
  const kept = [];
  const removed = [];
  for (const card of config.cards) {
    const endMs = card.endAt ? Date.parse(card.endAt) : NaN;
    if (card.autoDeleteOnExpire !== false && !Number.isNaN(endMs) && now >= endMs) {
      removed.push(card);
    } else {
      kept.push(card);
    }
  }
  if (!removed.length) return { config, removed: [] };
  const next = {
    ...config,
    updatedAt: new Date().toISOString(),
    cards: kept,
  };
  fs.mkdirSync(path.dirname(DATA_PATH), { recursive: true });
  fs.writeFileSync(DATA_PATH, JSON.stringify(next, null, 2) + '\n', 'utf8');
  for (const c of removed) {
    appendAdminLog('CARD_AUTO_DELETED', `Expired card deleted: ${c.id} (${c.title || 'Untitled'})`);
  }
  return { config: next, removed };
}

export function readAnnouncementsConfig() {
  try {
    const raw = fs.readFileSync(DATA_PATH, 'utf8');
    const parsed = JSON.parse(raw);
    return purgeExpiredCards(parsed).config;
  } catch {
    return EMPTY_CONFIG;
  }
}

export function writeAnnouncementsConfig(config) {
  fs.mkdirSync(path.dirname(DATA_PATH), { recursive: true });
  const next = {
    ...config,
    version: 1,
    updatedAt: new Date().toISOString(),
  };
  const purged = purgeExpiredCards(next).config;
  fs.writeFileSync(DATA_PATH, JSON.stringify(purged, null, 2) + '\n', 'utf8');
  return purged;
}

export default function announcementsHandler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, x-admin-pin, x-publish-password');
  res.setHeader('Cache-Control', 'no-store');

  if (req.method === 'OPTIONS') {
    res.statusCode = 204;
    return res.end();
  }

  const config = readAnnouncementsConfig();
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  res.statusCode = 200;
  return res.end(JSON.stringify(config, null, 2));
}
