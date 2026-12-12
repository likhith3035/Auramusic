import { BRAND } from './config.mjs';

const CACHE_TTL_MS = 15 * 60 * 1000;
let cachedResult = null;
let cachedAt = 0;

function formatBytesToMb(bytes) {
  if (!Number.isFinite(bytes) || bytes <= 0) return null;
  const mb = bytes / (1024 * 1024);
  return `${mb >= 100 ? Math.round(mb) : mb.toFixed(1)} MB`;
}

function formatDateLabel(iso) {
  if (!iso) return 'Recent';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return 'Recent';
  return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
}

function classifyAsset(asset) {
  const name = String(asset?.name || '');
  const lower = name.toLowerCase();
  const size = formatBytesToMb(asset?.size);
  const url = String(asset?.browser_download_url || BRAND.githubReleasesUrl);

  if (lower.endsWith('.apk')) {
    if (lower.includes('arm64')) {
      return {
        label: 'Android ARM64 (arm64-v8a)',
        shortLabel: 'arm64-v8a APK',
        sub: 'Recommended for modern Android phones',
        size: size || 'APK',
        url,
        fileName: name,
        recommended: true,
        kind: 'apk',
        order: 0,
      };
    }
    if (lower.includes('universal')) {
      return {
        label: 'Android Universal APK',
        shortLabel: 'Universal APK',
        sub: 'Single build compatible with all ABIs',
        size: size || 'APK',
        url,
        fileName: name,
        recommended: false,
        kind: 'apk',
        order: 1,
      };
    }
    if (lower.includes('armeabi') || lower.includes('v7a')) {
      return {
        label: 'Android 32-bit (armeabi-v7a)',
        shortLabel: 'armeabi-v7a APK',
        sub: 'Legacy 32-bit Android devices',
        size: size || 'APK',
        url,
        fileName: name,
        recommended: false,
        kind: 'apk',
        order: 2,
      };
    }
    if (lower.includes('x86_64')) {
      return {
        label: 'Android x86_64 APK',
        shortLabel: 'x86_64 APK',
        sub: 'Emulators, Chromebooks, & x86 tablets',
        size: size || 'APK',
        url,
        fileName: name,
        recommended: false,
        kind: 'apk',
        order: 3,
      };
    }
    return {
      label: name,
      shortLabel: 'APK',
      sub: 'Android installer package',
      size: size || 'APK',
      url,
      fileName: name,
      recommended: false,
      kind: 'apk',
      order: 4,
    };
  }

  if (/\.(exe|msi|dmg|pkg|appimage|deb|zip)$/i.test(lower)) {
    return {
      label: name,
      shortLabel: name.split('.').pop()?.toUpperCase() || 'Desktop',
      sub: 'Desktop release build',
      size: size || 'Build',
      url,
      fileName: name,
      recommended: false,
      kind: 'desktop',
      order: 5,
    };
  }

  return null;
}

function parseReleaseNotes(body) {
  if (!body || typeof body !== 'string') return [];
  return body
    .split(/\r?\n/)
    .map((line) => line.replace(/^[-*•#>\s]+/, '').trim())
    .filter((line) => line.length >= 6 && !/^full changelog:/i.test(line))
    .slice(0, 6);
}

const FALLBACK_RELEASES = {
  source: 'fallback',
  totalDownloads: 101,
  latest: {
    version: BRAND.versionFallback,
    name: `AuraMusic ${BRAND.versionFallback}`,
    date: 'Latest Release',
    url: BRAND.githubReleasesUrl,
    notes: [
      'Alternative B Control-Center player with full-width track typography & customizable Quick Tiles',
      'Dual-Deck DJ Mode with 3-Band Isolator EQ, Phase Sync, 6 Hot Cues, XY FX & YouTube link loading',
      'Full Telugu (తెలుగు) language support & Listen Together voice notes',
    ],
    assets: [
      {
        label: 'Download on GitHub Releases',
        shortLabel: 'GitHub Releases',
        sub: 'Pick arm64-v8a (Recommended), Universal APK, or Desktop build',
        size: 'All ABIs',
        url: BRAND.githubReleasesUrl,
        fileName: 'releases',
        recommended: true,
        kind: 'apk',
      },
    ],
  },
  previous: [
    {
      version: 'Previous Versions Archive',
      name: 'Older AuraMusic APK Builds',
      date: 'GitHub Releases',
      url: BRAND.githubReleasesUrl,
      primaryAsset: {
        shortLabel: 'Browse All Builds',
        size: 'GitHub',
        url: BRAND.githubReleasesUrl,
      },
      assets: [],
    },
  ],
};

export async function fetchGitHubReleases() {
  const now = Date.now();
  if (cachedResult && now - cachedAt < CACHE_TTL_MS) {
    return cachedResult;
  }

  const endpoint = `https://api.github.com/repos/${BRAND.githubRepo}/releases?per_page=15`;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 3200);

  try {
    const headers = {
      Accept: 'application/vnd.github+json',
      'User-Agent': 'AuraMusic-Web/1.0',
    };
    if (process.env.GITHUB_TOKEN) {
      headers.Authorization = `Bearer ${process.env.GITHUB_TOKEN}`;
    }

    const res = await fetch(endpoint, { headers, signal: controller.signal });
    clearTimeout(timer);
    if (!res.ok) {
      return cachedResult || FALLBACK_RELEASES;
    }

    const raw = await res.json();
    if (!Array.isArray(raw) || raw.length === 0) {
      return cachedResult || FALLBACK_RELEASES;
    }

    const normalized = raw
      .filter((rel) => rel && !rel.draft)
      .map((rel) => {
        const rawAssets = Array.isArray(rel.assets) ? rel.assets : [];
        const downloadCount = rawAssets.reduce(
          (sum, item) => sum + (Number.isFinite(item?.download_count) ? Number(item.download_count) : 0),
          0,
        );
        const assets = rawAssets
          .map(classifyAsset)
          .filter(Boolean)
          .sort((a, b) => a.order - b.order);

        const primaryApk =
          assets.find((a) => a.recommended) ||
          assets.find((a) => a.kind === 'apk') ||
          assets[0] || {
            label: 'Release Assets on GitHub',
            shortLabel: 'GitHub APK',
            sub: 'View release downloads on GitHub',
            size: 'GitHub',
            url: rel.html_url || BRAND.githubReleasesUrl,
            recommended: true,
            kind: 'apk',
          };

        return {
          version: String(rel.tag_name || rel.name || 'Release').trim(),
          name: String(rel.name || rel.tag_name || 'AuraMusic Release').trim(),
          date: formatDateLabel(rel.published_at || rel.created_at),
          url: String(rel.html_url || BRAND.githubReleasesUrl),
          prerelease: Boolean(rel.prerelease),
          downloadCount,
          notes: parseReleaseNotes(rel.body),
          assets: assets.length > 0 ? assets : [primaryApk],
          primaryAsset: primaryApk,
        };
      });

    if (normalized.length === 0) {
      return cachedResult || FALLBACK_RELEASES;
    }

    const totalDownloads = normalized.reduce((sum, rel) => sum + (rel.downloadCount || 0), 0);
    const stableIndex = normalized.findIndex((r) => !r.prerelease);
    const latestIdx = stableIndex >= 0 ? stableIndex : 0;
    const latest = normalized[latestIdx];
    const previous = normalized.filter((_, idx) => idx !== latestIdx);

    cachedResult = {
      source: 'github',
      totalDownloads,
      latest,
      previous,
    };
    cachedAt = now;
    return cachedResult;
  } catch {
    clearTimeout(timer);
    return cachedResult || FALLBACK_RELEASES;
  }
}
