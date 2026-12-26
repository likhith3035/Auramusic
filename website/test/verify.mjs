import assert from 'node:assert/strict';
import { buildAssetLinksPayload } from '../api/assetlinks.mjs';
import { renderPageRequest } from '../api/page.mjs';

async function runTests() {
  // 1. AssetLinks JSON contract
  const links = buildAssetLinksPayload();
  assert.equal(links.length, 2, 'Should declare both com.music.bitchord and com.dev.bitchord');
  const pkgNames = links.map((e) => e.target.package_name);
  assert.ok(pkgNames.includes('com.music.bitchord'));
  assert.ok(pkgNames.includes('com.dev.bitchord'));
  for (const entry of links) {
    assert.deepEqual(entry.relation, ['delegate_permission/common.handle_all_urls']);
    assert.ok(entry.target.sha256_cert_fingerprints.length >= 3);
    assert.ok(
      entry.target.sha256_cert_fingerprints.includes(
        'C5:4D:D5:19:D0:73:3B:32:8D:1E:F5:1D:5F:12:5E:83:8F:7C:F9:51:DB:26:5C:2F:DF:ED:93:14:FF:28:2D:83',
      ),
      'AssetLinks must include the AuraMusic release signing certificate SHA-256',
    );
  }

  const mockHeaders = {
    'x-forwarded-proto': 'https',
    'x-forwarded-host': 'auramusic-demo.vercel.app',
  };

  // 2. Homepage renders releases + full 8-pillar showcase + comparison + Q&A + credits + lightbox (and NO audio beat)
  const homeHtml = await renderPageRequest({ headers: mockHeaders, query: { kind: 'home' } });
  assert.ok(homeHtml.includes('Get AuraMusic'), 'Home should render Downloads Hub');
  assert.ok(homeHtml.includes('ABI GUIDE'), 'Home should include ABI download guide');
  assert.ok(homeHtml.includes('OLDER RELEASES ARCHIVE') || homeHtml.includes('GITHUB RELEASES'), 'Home should include releases archive');
  assert.ok(homeHtml.includes('Kami Likhith'), 'Home should render developer credits');
  assert.ok(homeHtml.includes('/screens/screen_fullscreen_player.png'), 'Home should reference real app screenshot');
  assert.ok(homeHtml.includes('/screens/screen_manual_eq.png'), 'Home should reference manual EQ screenshot');
  assert.ok(!homeHtml.includes('promo_beat.mp3'), 'Background beat audio should be completely removed');
  assert.ok(!homeHtml.includes('audio-dock'), 'Audio mute dock should be completely removed');
  assert.ok(homeHtml.includes('AuraMusic vs Spotify, JioSaavn, Amazon Music'), 'Home should compare with Spotify, JioSaavn, Amazon Music');
  assert.ok(homeHtml.includes('by Likhith'), 'Home should render by Likhith signature below AuraMusic');
  assert.ok(homeHtml.includes('VERIFIED DOWNLOADS'), 'Home should render total GitHub downloads counter');
  assert.ok(homeHtml.includes('12 // MULTI-SCREEN'), 'Home should include all 12 capability sections');
  assert.ok(homeHtml.includes('Common Questions'), 'Home should include Q&A section');
  assert.ok(homeHtml.includes('lightbox-trigger'), 'Screenshots should open fullscreen lightbox on tap');
  assert.ok(homeHtml.includes('ANDROID TV'), 'Home should render platform matrix');
  assert.ok(homeHtml.includes('rel="canonical"'), 'Home should emit canonical link');
  assert.ok(homeHtml.includes('property="og:type" content="website"'), 'Home should emit og:type=website');
  assert.ok(homeHtml.includes('application/ld+json'), 'Home should emit JSON-LD structured data');
  const ldMatch = homeHtml.match(/<script type="application\/ld\+json">([\s\S]*?)<\/script>/);
  assert.ok(ldMatch, 'JSON-LD script tag should be present');
  const ldData = JSON.parse(ldMatch[1]);
  const appNode = ldData['@graph'].find((n) => n['@type'] === 'SoftwareApplication');
  assert.ok(homeHtml.includes('AuraMusic by Kami Likhith'), 'Home title should include brand and creator');
  assert.ok(homeHtml.includes('Ad-Free Music Player'), 'Home title should include ad-free phrasing');
  assert.ok(appNode && appNode.operatingSystem, 'SoftwareApplication must declare operatingSystem');
  assert.ok(Array.isArray(appNode.alternateName) && appNode.alternateName.includes('AuraMusic by Likhith'), 'SoftwareApplication should include alternateName aliases');
  assert.equal(appNode.offers?.price, '0', 'SoftwareApplication must declare free Offer');
  assert.ok(ldData['@graph'].some((n) => n['@type'] === 'FAQPage'), 'Home should emit FAQPage schema');

  // 3. Watch route renders OG tags + auramusic:// intent + thumbnail
  const watchHtml = await renderPageRequest({
    headers: mockHeaders,
    query: { kind: 'watch', v: 'dQw4w9WgXcQ', t: '90' },
  });
  assert.ok(watchHtml.includes('og:title'), 'Watch should emit Open Graph title');
  assert.ok(watchHtml.includes('auramusic://watch?v=dQw4w9WgXcQ&amp;t=90'), 'Watch should render scheme link');
  assert.ok(watchHtml.includes('intent://watch?v=dQw4w9WgXcQ'), 'Watch should render Android intent fallback');
  assert.ok(watchHtml.includes('START @ 1:30'), 'Watch should render parsed timestamp');

  // 4. Playlist route renders collection card + creator attribution + local mosaic & tracklist + XSS defense
  const playlistHtml = await renderPageRequest({
    headers: mockHeaders,
    query: { kind: 'playlist', list: 'PLabcdef123', by: 'Likhith' },
  });
  assert.ok(playlistHtml.includes('auramusic://playlist?list=PLabcdef123'));
  assert.ok(playlistHtml.includes('CURATED BY LIKHITH'), 'Remote playlist should display creator attribution');

  const localToken = Buffer.from(JSON.stringify({
    t: 'Midnight Mix <bad>',
    b: 'Kami Likhith',
    s: [
      ['dQw4w9WgXcQ', 'Samajavaragamana', 'Sid Sriram'],
      ['kJQP7kiw5Fk', 'Despacito', 'Luis Fonsi'],
      ['3JZ_D3ELwOQ', 'Track 3', 'Artist 3'],
      ['9bZkp7q19f0', 'Track 4', 'Artist 4'],
    ],
  }), 'utf8').toString('base64url');
  const localPlaylistHtml = await renderPageRequest({
    headers: mockHeaders,
    query: { kind: 'playlist', d: localToken },
  });
  assert.ok(localPlaylistHtml.includes('CURATED BY KAMI LIKHITH'), 'Local playlist should show creator badge');
  assert.ok(localPlaylistHtml.includes('mosaic-grid'), '4+ tracks should render 2x2 cover mosaic');
  assert.ok(localPlaylistHtml.includes('Samajavaragamana'), 'Local playlist should render track preview');
  assert.ok(localPlaylistHtml.includes('Copy Tracklist'), 'Local playlist should render Copy Tracklist button');
  assert.ok(!localPlaylistHtml.includes('<bad>'), 'HTML inside playlist title must be escaped');

  // 5. Invite route normalizes code, embeds real SVG QR, and targets Render party origin
  const inviteHtml = await renderPageRequest({
    headers: mockHeaders,
    query: { kind: 'invite', code: 'aur492' },
  });
  assert.ok(inviteHtml.includes('>AUR492<'), 'Invite code should be uppercased');
  assert.ok(inviteHtml.includes('<svg '), 'Invite should render genuine SVG QR code');
  assert.ok(inviteHtml.includes('auramusic://party/AUR492?server='), 'Invite should encode server origin');

  // 6. Malicious / invalid ID sanitization prevents HTML injection
  const xssHtml = await renderPageRequest({
    headers: mockHeaders,
    query: { kind: 'watch', v: '"><script>alert(1)</script>' },
  });
  assert.ok(!xssHtml.includes('<script>alert(1)</script>'), 'Invalid videoId must be rejected safely');

  console.log('ALL WEBSITE VERIFICATION CHECKS PASSED (6 suites)');
}

runTests().catch((err) => {
  console.error(err);
  process.exit(1);
});
