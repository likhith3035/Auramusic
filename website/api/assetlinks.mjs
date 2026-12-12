import { ANDROID_APP_LINKS } from '../lib/config.mjs';

export function buildAssetLinksPayload() {
  const seen = new Set();
  const fingerprints = [];
  const addFp = (raw) => {
    const fp = String(raw || '').trim().toUpperCase();
    if (fp && !seen.has(fp)) {
      seen.add(fp);
      fingerprints.push(fp);
    }
  };

  for (const fp of ANDROID_APP_LINKS.defaultFingerprints) addFp(fp);
  for (const extra of String(process.env.ANDROID_SHA256_LIST || '').split(',')) addFp(extra);

  return ANDROID_APP_LINKS.packages.map((pkg) => ({
    relation: ['delegate_permission/common.handle_all_urls'],
    target: {
      namespace: 'android_app',
      package_name: pkg,
      sha256_cert_fingerprints: fingerprints,
    },
  }));
}

export default function handler(req, res) {
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Cache-Control', 'public, s-maxage=3600, stale-while-revalidate=86400');
  res.statusCode = 200;
  res.end(JSON.stringify(buildAssetLinksPayload(), null, 2));
}
