import {
  APP_COMPARISON,
  BRAND,
  COMPACT_CAPABILITIES,
  DEVELOPER_CREDITS,
  FAQ_ITEMS,
  LANGUAGES_LIST,
  PLATFORM_MATRIX,
  SHOWCASE_PILLARS,
} from './config.mjs';
import { escapeHtml, formatTimestamp } from './metadata.mjs';

function buildOpenGraphTags({ kind, title, description, image, canonicalUrl }) {
  const ogType = kind === 'watch'
    ? 'music.song'
    : kind === 'playlist'
      ? 'music.playlist'
      : 'website';
  const robots = kind === 'home' ? 'index, follow' : 'noindex, follow';
  return `
  <meta name="title" content="${escapeHtml(title)}">
  <meta name="description" content="${escapeHtml(description)}">
  <meta name="keywords" content="AuraMusic, Aura Music, AuraMusic by Likhith, AuraMusic by Kami Likhith, Kami Likhith AuraMusic, Likhith AuraMusic, AuraMusic APK download, AuraMusic latest version, AuraMusic GitHub, ad-free music player, no ads music app, free music player no subscription, offline music player Android, DJ mode music player, Listen Together party room, USB DAC music player, offline lyrics Telugu, Spotify alternative no ads">
  <meta name="author" content="${escapeHtml(DEVELOPER_CREDITS.name)}">
  <meta name="application-name" content="${escapeHtml(BRAND.name)}">
  <meta name="apple-mobile-web-app-title" content="${escapeHtml(BRAND.name)}">
  <meta name="robots" content="${robots}">
  <meta name="theme-color" content="#07080b">
  <link rel="canonical" href="${escapeHtml(canonicalUrl)}">
  <meta property="og:site_name" content="${escapeHtml(BRAND.name)}">
  <meta property="og:locale" content="en_US">
  <meta property="og:type" content="${ogType}">
  <meta property="og:title" content="${escapeHtml(title)}">
  <meta property="og:description" content="${escapeHtml(description)}">
  <meta property="og:image" content="${escapeHtml(image)}">
  <meta property="og:url" content="${escapeHtml(canonicalUrl)}">
  <meta name="twitter:card" content="summary_large_image">
  <meta name="twitter:url" content="${escapeHtml(canonicalUrl)}">
  <meta name="twitter:title" content="${escapeHtml(title)}">
  <meta name="twitter:description" content="${escapeHtml(description)}">
  <meta name="twitter:image" content="${escapeHtml(image)}">`;
}

function buildHomeJsonLd({ canonicalUrl, releases }) {
  const latestVersion = String(releases?.latest?.version || BRAND.versionFallback).replace(/^v/i, '');
  const payload = {
    '@context': 'https://schema.org',
    '@graph': [
      {
        '@type': 'WebSite',
        '@id': `${canonicalUrl}#website`,
        name: BRAND.name,
        alternateName: ['Aura Music', 'AuraMusic by Likhith', 'AuraMusic by Kami Likhith', 'AuraMusic APK'],
        url: canonicalUrl,
        inLanguage: 'en',
        description: BRAND.tagline,
        author: { '@id': `${canonicalUrl}#creator` },
      },
      {
        '@type': 'Person',
        '@id': `${canonicalUrl}#creator`,
        name: DEVELOPER_CREDITS.name,
        alternateName: ['Kami Likhith', 'Likhith Kami', 'K Likhith', 'lucky__likhith'],
        url: DEVELOPER_CREDITS.portfolio,
        sameAs: [
          DEVELOPER_CREDITS.portfolio,
          DEVELOPER_CREDITS.github,
          'https://www.instagram.com/lucky__likhith/',
          'https://linkedin.com/in/likhith-kami',
        ],
      },
      {
        '@type': 'SoftwareApplication',
        '@id': `${canonicalUrl}#app`,
        name: BRAND.name,
        alternateName: ['Aura Music', 'AuraMusic by Likhith', 'AuraMusic by Kami Likhith', 'AuraMusic APK'],
        description: BRAND.tagline,
        url: canonicalUrl,
        downloadUrl: BRAND.githubReleasesUrl,
        applicationCategory: 'MultimediaApplication',
        operatingSystem: 'Android, Windows, Linux, Android TV',
        softwareVersion: latestVersion,
        isPartOf: { '@id': `${canonicalUrl}#website` },
        author: { '@id': `${canonicalUrl}#creator` },
        offers: {
          '@type': 'Offer',
          price: '0',
          priceCurrency: 'INR',
        },
      },
      {
        '@type': 'FAQPage',
        mainEntity: FAQ_ITEMS.map((item) => ({
          '@type': 'Question',
          name: item.q,
          acceptedAnswer: {
            '@type': 'Answer',
            text: item.a,
          },
        })),
      },
    ],
  };
  return `<script type="application/ld+json">${JSON.stringify(payload).replace(/</g, '\\u003c')}</script>`;
}

function renderSharedStage(model) {
  const { kind } = model;
  if (kind === 'home') return '';

  if (kind === 'watch') {
    const tsLabel = formatTimestamp(model.startSeconds);
    return `
    <section class="stage">
      <div class="stage-grid glass-panel">
        <div class="sleeve-frame">
          <img class="sleeve-art" src="${escapeHtml(model.thumbnailUrl)}" alt="${escapeHtml(model.title)} cover art" loading="eager">
          ${tsLabel ? `<span class="stamp mono">START @ ${escapeHtml(tsLabel)}</span>` : `<span class="stamp mono">TRACK // YT</span>`}
        </div>
        <div class="stage-meta">
          <div class="kicker">
            <img src="${BRAND.logo}" alt="" class="mini-mark">
            <span>SHARED VIA AURAMUSIC · ${escapeHtml(BRAND.byline.toUpperCase())}</span>
          </div>
          <h1 class="stage-title">${escapeHtml(model.title)}</h1>
          <p class="stage-sub">${escapeHtml(model.artist)}</p>
          <div class="action-row">
            <a class="btn btn-primary open-app-trigger" data-intent="${escapeHtml(model.intentUri)}" data-scheme="${escapeHtml(model.deepLink)}" href="${escapeHtml(model.deepLink)}">
              Open in AuraMusic
            </a>
            <button type="button" class="btn btn-secondary copy-trigger" data-copy="${escapeHtml(model.canonicalUrl)}" data-label="Link copied">
              Copy Link
            </button>
          </div>
          <div class="sub-actions">
            <a href="#downloads" class="inline-link">Don’t have the app? Download APK ↓</a>
            <span class="sep">·</span>
            <a href="${escapeHtml(model.deepLink)}" class="inline-link mono">auramusic://</a>
          </div>
        </div>
      </div>
    </section>`;
  }

  if (kind === 'playlist' || kind === 'browse' || kind === 'channel') {
    const typeLabel = kind === 'playlist' ? 'PLAYLIST' : kind === 'channel' ? 'ARTIST' : 'ALBUM / COLLECTION';
    const mosaic = Array.isArray(model.mosaicUrls) && model.mosaicUrls.length >= 4
      ? model.mosaicUrls.slice(0, 4)
      : null;
    const hasArt = !mosaic && model.thumbnailUrl && !model.thumbnailUrl.endsWith(BRAND.logo);
    const visualBlock = mosaic
      ? `<div class="sleeve-frame">
          <div class="mosaic-grid">
            ${mosaic.map((u) => `<img class="mosaic-tile" src="${escapeHtml(u)}" alt="" loading="eager">`).join('')}
          </div>
          <span class="stamp mono">${escapeHtml(typeLabel)} · ${escapeHtml(model.displayId)}</span>
        </div>`
      : hasArt
        ? `<div class="sleeve-frame">
          <img class="sleeve-art" src="${escapeHtml(model.thumbnailUrl)}" alt="${escapeHtml(model.title)} cover art" loading="eager">
          <span class="stamp mono">${escapeHtml(typeLabel)}</span>
        </div>`
        : `<div class="sleeve-frame sleeve-emblem">
          <div class="emblem-stage">
            <img src="${BRAND.logo}" alt="AuraMusic" class="emblem-logo">
            <span class="mono emblem-id">${escapeHtml(model.displayId)}</span>
          </div>
          <span class="stamp mono">${escapeHtml(typeLabel)}</span>
        </div>`;

    const creatorHtml = model.creatorName
      ? `<div class="creator-pill mono">CURATED BY ${escapeHtml(model.creatorName.toUpperCase())}</div>`
      : '';

    const tracks = Array.isArray(model.tracks) ? model.tracks : [];
    const shownTracks = tracks.slice(0, 6);
    const remainingTracks = tracks.length - shownTracks.length;
    const tracklistHtml = shownTracks.length > 0
      ? `<div class="track-preview-list">
          ${shownTracks.map((tr, i) => `
            <div class="track-preview-row">
              <span class="mono track-num">${String(i + 1).padStart(2, '0')}</span>
              <div class="track-info">
                <span class="track-name">${escapeHtml(tr.title || `Track ${tr.videoId}`)}</span>
                ${tr.artist ? `<span class="track-artist">${escapeHtml(tr.artist)}</span>` : ''}
              </div>
            </div>
          `).join('')}
          ${remainingTracks > 0 ? `<div class="track-more mono">+ ${remainingTracks} MORE TRACKS IN AURAMUSIC</div>` : ''}
        </div>`
      : '';

    const copyTracklistBtn = model.copyTracklist
      ? `<button type="button" class="btn btn-secondary copy-trigger" data-copy="${escapeHtml(model.copyTracklist)}" data-label="Tracklist copied">
          Copy Tracklist
        </button>`
      : '';

    return `
    <section class="stage">
      <div class="stage-grid glass-panel">
        ${visualBlock}
        <div class="stage-meta">
          <div class="kicker">
            <img src="${BRAND.logo}" alt="" class="mini-mark">
            <span>SHARED VIA AURAMUSIC · ${escapeHtml(BRAND.byline.toUpperCase())}</span>
          </div>
          ${creatorHtml}
          <h1 class="stage-title">${escapeHtml(model.title)}</h1>
          <p class="stage-sub">${escapeHtml(model.subtitle)}</p>
          ${tracklistHtml}
          <div class="action-row">
            <a class="btn btn-primary open-app-trigger" data-intent="${escapeHtml(model.intentUri)}" data-scheme="${escapeHtml(model.deepLink)}" href="${escapeHtml(model.deepLink)}">
              Open in AuraMusic
            </a>
            <button type="button" class="btn btn-secondary copy-trigger" data-copy="${escapeHtml(model.canonicalUrl)}" data-label="Link copied">
              Copy Link
            </button>
            ${copyTracklistBtn}
          </div>
          <div class="sub-actions">
            <a href="#downloads" class="inline-link">Need AuraMusic? Get Latest APK ↓</a>
            <span class="sep">·</span>
            <a href="${escapeHtml(model.deepLink)}" class="inline-link mono">auramusic://</a>
          </div>
        </div>
      </div>
    </section>`;
  }

  if (kind === 'invite') {
    return `
    <section class="stage">
      <div class="stage-grid glass-panel room-panel">
        <div class="qr-column">
          <div class="qr-frame" aria-label="QR code to join room ${escapeHtml(model.code)}">
            ${model.qrSvg || `<span class="mono">${escapeHtml(model.code)}</span>`}
          </div>
          <span class="qr-caption mono">SCAN TO JOIN PARTY</span>
        </div>
        <div class="stage-meta">
          <div class="kicker live-kicker">
            <span class="status-led" aria-hidden="true"></span>
            <span id="room-live-status">LISTEN TOGETHER ROOM</span>
          </div>
          <div class="room-code-block">
            <span class="room-code-label mono">ROOM CODE</span>
            <div class="room-code mono">${escapeHtml(model.code)}</div>
          </div>
          <div id="room-now-playing" class="now-playing-strip" hidden>
            <span class="mono np-label">ON DECK</span>
            <span id="room-track-text" class="np-value"></span>
          </div>
          <div class="action-row">
            <a class="btn btn-primary open-app-trigger" data-intent="${escapeHtml(model.intentUri)}" data-scheme="${escapeHtml(model.deepLink)}" href="${escapeHtml(model.deepLink)}">
              Join Party in AuraMusic
            </a>
            <button type="button" class="btn btn-secondary copy-trigger" data-copy="${escapeHtml(model.code)}" data-label="Room code copied">
              Copy Code
            </button>
          </div>
          <div class="sub-actions">
            <a href="#downloads" class="inline-link">Install AuraMusic first ↓</a>
            <span class="sep">·</span>
            <a href="${escapeHtml(model.deepLink)}" class="inline-link mono">auramusic://party</a>
          </div>
        </div>
      </div>
    </section>`;
  }

  return '';
}

function formatDownloadTotal(count) {
  const n = Number(count || 0);
  if (!Number.isFinite(n) || n <= 0) return '100+';
  if (n >= 1000) return `${(n / 1000).toFixed(1).replace(/\.0$/, '')}K+`;
  return `${n}+`;
}

function renderHero(releases, isHome) {
  if (!isHome) return '';
  const latest = releases.latest;
  const totalDownloads = formatDownloadTotal(releases.totalDownloads);
  return `
  <section class="hero">
    <div class="hero-copy">
      <div class="brand-hero-stack">
        <div class="brand-wordmark">AuraMusic</div>
        <div class="byline-tag mono">by Likhith · ${escapeHtml(latest.version)}</div>
      </div>
      <h1 class="hero-title">Sound, <em>in sync</em> across every room.</h1>
      <p class="hero-desc">${escapeHtml(BRAND.tagline)}</p>
      <div class="hero-actions">
        <a href="#downloads" class="btn btn-primary">Download ${escapeHtml(latest.version)}</a>
        <a href="#features" class="btn btn-secondary">Explore Features</a>
        <a href="/new-year-2027" id="ny2027-btn" class="btn btn-ny2027" hidden>New Year 2027 &rarr;</a>
      </div>
      <div class="hero-metrics mono">
        <span>${escapeHtml(totalDownloads)} DOWNLOADS</span>
        <span>ANDROID + DESKTOP + TV</span>
        <span>DUAL-DECK DJ DSP</span>
        <span>15+ LANGUAGES</span>
      </div>
    </div>
    <div class="hero-visual">
      <div class="chassis-frame">
        <div class="chassis-top mono">
          <span>FULL SCREENSHOT PREVIEW</span>
          <span>TAP TO ZOOM</span>
        </div>
        <button type="button" class="phone-stage lightbox-trigger" data-zoom-src="/screens/screen_fullscreen_player.png" data-zoom-alt="AuraMusic Fullscreen Control-Center Player" aria-label="Zoom fullscreen player screenshot">
          <img src="/screens/screen_fullscreen_player.png" alt="AuraMusic full-screen player interface" loading="eager">
        </button>
        <canvas id="hero-wave" class="wave-canvas" width="520" height="54" aria-hidden="true"></canvas>
      </div>
    </div>
  </section>`;
}

function renderReleases(releases) {
  const latest = releases.latest;
  const previous = releases.previous || [];
  const totalDownloads = formatDownloadTotal(releases.totalDownloads);

  const assetCards = latest.assets
    .map(
      (asset) => `
      <a class="asset-row ${asset.recommended ? 'asset-rec' : ''}" href="${escapeHtml(asset.url)}" rel="noopener">
        <div class="asset-info">
          <div class="asset-title">
            <span>${escapeHtml(asset.label)}</span>
            ${asset.recommended ? '<span class="rec-badge mono">RECOMMENDED</span>' : ''}
          </div>
          <span class="asset-sub">${escapeHtml(asset.sub)}</span>
        </div>
        <div class="asset-dl mono">
          <span>${escapeHtml(asset.size)}</span>
          <span class="arrow">↓</span>
        </div>
      </a>`,
    )
    .join('');

  const notesHtml =
    latest.notes && latest.notes.length > 0
      ? `<details class="release-notes">
           <summary class="mono">RELEASE NOTES (${latest.notes.length})</summary>
           <ul>${latest.notes.map((n) => `<li>${escapeHtml(n)}</li>`).join('')}</ul>
         </details>`
      : '';

  const previousHtml =
    previous.length > 0
      ? `<details class="older-archive">
           <summary>
             <span class="mono">OLDER RELEASES ARCHIVE (${previous.length})</span>
             <span class="archive-hint">Tap to browse previous APK builds</span>
           </summary>
           <div class="archive-list">
             ${previous
               .map((rel) => {
                 const apkLinks = (rel.assets || [])
                   .filter((a) => a.kind === 'apk')
                   .slice(0, 2)
                   .map(
                     (a) =>
                       `<a class="archive-pill mono" href="${escapeHtml(a.url)}" rel="noopener">${escapeHtml(a.shortLabel)} · ${escapeHtml(a.size)}</a>`,
                   )
                   .join('');
                 const fallbackLink = `<a class="archive-pill mono" href="${escapeHtml(rel.url)}" target="_blank" rel="noopener">Release Page ↗</a>`;
                 return `
                 <div class="archive-row">
                   <div>
                     <strong class="mono">${escapeHtml(rel.version)}</strong>
                     <span class="archive-date">${escapeHtml(rel.date)}</span>
                   </div>
                   <div class="archive-actions">${apkLinks || fallbackLink}</div>
                 </div>`;
               })
               .join('')}
           </div>
         </details>`
      : '';

  return `
  <section id="downloads" class="section-block">
    <div class="section-head">
      <div>
        <span class="section-index mono">SECTION 01 // RELEASES HUB</span>
        <h2 class="section-title">Get AuraMusic</h2>
      </div>
      <a class="gh-link mono" href="${escapeHtml(BRAND.githubReleasesUrl)}" target="_blank" rel="noopener">GITHUB RELEASES ↗</a>
    </div>

    <div class="abi-guide">
      <span class="mono guide-tag">ABI GUIDE</span>
      <span>Pick <strong>arm64-v8a</strong> for 99% of Android phones. Unsure or installing on an older device? Pick <strong>Universal APK</strong>.</span>
    </div>

    <div class="release-console">
      <div class="release-meta">
        <div>
          <span class="mono label-dim">CURRENT RELEASE</span>
          <div class="version-display mono">${escapeHtml(latest.version)}</div>
        </div>
        <div class="release-stats">
          <div class="dl-stat mono">${escapeHtml(totalDownloads)} VERIFIED DOWNLOADS</div>
          <div class="release-date mono">PUBLISHED // ${escapeHtml(latest.date)}</div>
        </div>
      </div>
      <div class="asset-grid">
        ${assetCards}
      </div>
      ${notesHtml}
    </div>

    ${previousHtml}
  </section>`;
}

function renderShowcase() {
  const panels = SHOWCASE_PILLARS.map((item, idx) => {
    const highlightsHtml = item.highlights
      .map((line) => `<li>${escapeHtml(line)}</li>`)
      .join('');

    const screenSwitchHtml = item.altScreenshot
      ? `<div class="screen-switch mono" role="group" aria-label="Switch EQ view">
           <button type="button" class="screen-tab is-active" data-target="eq-preview-img" data-src="${escapeHtml(item.screenshot)}">${escapeHtml(item.primaryScreenshotLabel)}</button>
           <button type="button" class="screen-tab" data-target="eq-preview-img" data-src="${escapeHtml(item.altScreenshot)}">${escapeHtml(item.altScreenshotLabel)}</button>
         </div>`
      : '';

    return `
    <article class="monograph-row ${idx % 2 === 1 ? 'monograph-flip' : ''}">
      <div class="monograph-copy">
        <span class="section-index mono">${escapeHtml(item.code)}</span>
        <h3>${escapeHtml(item.title)}</h3>
        <p>${escapeHtml(item.summary)}</p>
        <ul class="highlight-list">${highlightsHtml}</ul>
        <div class="spec-row mono">
          ${item.specs.map((spec) => `<span>${escapeHtml(spec)}</span>`).join('')}
        </div>
      </div>
      <div class="monograph-device">
        ${screenSwitchHtml}
        <button type="button" class="phone-stage phone-stage-lg lightbox-trigger" data-zoom-src="${escapeHtml(item.screenshot)}" data-zoom-alt="${escapeHtml(item.screenshotAlt)}" aria-label="Inspect full screenshot: ${escapeHtml(item.title)}">
          <img ${item.altScreenshot ? 'id="eq-preview-img"' : ''} src="${escapeHtml(item.screenshot)}" alt="${escapeHtml(item.screenshotAlt)}" loading="lazy">
          <span class="zoom-badge mono">TAP TO EXPAND ↗</span>
        </button>
      </div>
    </article>`;
  }).join('');

  const compactGrid = COMPACT_CAPABILITIES.map(
    (cap) => `
    <article class="cap-card">
      <span class="section-index mono">${escapeHtml(cap.code)}</span>
      <h4>${escapeHtml(cap.title)}</h4>
      <p>${escapeHtml(cap.description)}</p>
      <div class="spec-row mono">
        ${cap.tags.map((t) => `<span>${escapeHtml(t)}</span>`).join('')}
      </div>
    </article>`,
  ).join('');

  const matrixRows = PLATFORM_MATRIX.map(
    (row) => `
    <tr>
      <td>${escapeHtml(row.feature)}</td>
      <td class="mono ${row.android ? 'yes' : 'no'}">${row.android ? 'FULL' : '—'}</td>
      <td class="mono ${row.desktop ? 'yes' : 'no'}">${row.desktop ? 'FULL' : '—'}</td>
      <td class="mono ${row.tv ? 'yes' : 'no'}">${row.tv ? 'TV UI' : '—'}</td>
    </tr>`,
  ).join('');

  return `
  <section id="features" class="section-block">
    <div class="section-head">
      <div>
        <span class="section-index mono">SECTION 02 // COMPLETE FEATURE ARCHITECTURE</span>
        <h2 class="section-title">Every engine inside AuraMusic</h2>
      </div>
    </div>

    <div class="monograph-list">
      ${panels}
    </div>

    <div class="cap-grid">
      ${compactGrid}
    </div>

    <div class="matrix-card">
      <div class="matrix-head">
        <span class="section-index mono">PLATFORM PARITY</span>
        <h3>Built across Phone, Desktop & Living Room</h3>
      </div>
      <div class="matrix-scroll">
        <table class="platform-table">
          <thead>
            <tr class="mono">
              <th>CAPABILITY</th>
              <th>ANDROID</th>
              <th>DESKTOP</th>
              <th>ANDROID TV</th>
            </tr>
          </thead>
          <tbody>${matrixRows}</tbody>
        </table>
      </div>
    </div>

    <div class="locale-strip">
      <div class="locale-header">
        <span class="section-index mono">MULTILINGUAL CORE</span>
        <strong>Native across 15+ languages, including Telugu (తెలుగు)</strong>
      </div>
      <div class="locale-tags mono">
        ${LANGUAGES_LIST.map((lang) => `<span>${escapeHtml(lang)}</span>`).join('')}
      </div>
    </div>
  </section>`;
}

function renderComparison() {
  const rows = APP_COMPARISON.map(
    (item) => `
    <tr>
      <td class="cmp-feature">${escapeHtml(item.feature)}</td>
      <td class="cmp-aura"><strong>${escapeHtml(item.aura)}</strong></td>
      <td class="cmp-other">${escapeHtml(item.spotify)}</td>
      <td class="cmp-other">${escapeHtml(item.jiosaavn)}</td>
      <td class="cmp-other">${escapeHtml(item.amazon)}</td>
      <td class="cmp-other">${escapeHtml(item.others)}</td>
    </tr>`,
  ).join('');

  return `
  <section id="compare" class="section-block">
    <div class="section-head">
      <div>
        <span class="section-index mono">SECTION 03 // COMPARISON</span>
        <h2 class="section-title">AuraMusic vs Spotify, JioSaavn, Amazon Music &amp; Others</h2>
      </div>
    </div>
    <div class="matrix-card compare-wrap">
      <div class="matrix-scroll">
        <table class="compare-table compare-wide">
          <thead>
            <tr class="mono">
              <th>CAPABILITY</th>
              <th class="cmp-col-aura">AURAMUSIC <span class="th-sub">BY LIKHITH</span></th>
              <th>SPOTIFY</th>
              <th>JIOSAAVN</th>
              <th>AMAZON MUSIC</th>
              <th>YTM / APPLE / OTHERS</th>
            </tr>
          </thead>
          <tbody>${rows}</tbody>
        </table>
      </div>
      <p class="compare-note mono">Comparison reflects standard free-tier limitations of mainstream streaming services vs AuraMusic capabilities.</p>
    </div>
  </section>`;
}

function renderFaq() {
  const items = FAQ_ITEMS.map(
    (entry, idx) => `
    <details class="faq-item" ${idx === 0 ? 'open' : ''}>
      <summary>
        <span class="mono faq-num">Q.0${idx + 1}</span>
        <span class="faq-q">${escapeHtml(entry.q)}</span>
      </summary>
      <p class="faq-a">${escapeHtml(entry.a)}</p>
    </details>`,
  ).join('');

  return `
  <section id="faq" class="section-block">
    <div class="section-head">
      <div>
        <span class="section-index mono">SECTION 04 // Q &amp; A</span>
        <h2 class="section-title">Common Questions</h2>
      </div>
    </div>
    <div class="faq-list">${items}</div>
  </section>`;
}

function renderCredits() {
  const socialLinks = DEVELOPER_CREDITS.socials
    .filter((s) => s.url)
    .map(
      (s) =>
        `<a class="credit-link mono" href="${escapeHtml(s.url)}" target="_blank" rel="noopener">${escapeHtml(s.label)} ↗</a>`,
    )
    .join('');

  return `
  <section id="credits" class="section-block">
    <div class="credits-card">
      <div class="credits-left">
        <img src="${escapeHtml(DEVELOPER_CREDITS.avatar)}" alt="${escapeHtml(DEVELOPER_CREDITS.name)}" class="credit-avatar">
        <div>
          <span class="section-index mono">CRAFTED BY</span>
          <h3>${escapeHtml(DEVELOPER_CREDITS.name)}</h3>
          <p class="credit-role mono">${escapeHtml(DEVELOPER_CREDITS.role)}</p>
        </div>
      </div>
      <p class="credit-bio">${escapeHtml(DEVELOPER_CREDITS.bio)}</p>
      <div class="credits-links">
        ${socialLinks}
      </div>
    </div>
  </section>`;
}

export function renderDocument({ model, releases }) {
  const isHome = model.kind === 'home';
  const og = buildOpenGraphTags({
    kind: model.kind,
    title: model.ogTitle,
    description: model.ogDescription,
    image: model.ogImage,
    canonicalUrl: model.canonicalUrl,
  });
  const jsonLd = isHome ? buildHomeJsonLd({ canonicalUrl: model.canonicalUrl, releases }) : '';

  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
  <title>${escapeHtml(model.pageTitle)}</title>
  <link rel="icon" type="image/png" href="/favicon-96x96.png" sizes="96x96">
  <link rel="icon" type="image/png" href="${BRAND.logo}" sizes="512x512">
  <link rel="shortcut icon" href="/favicon-96x96.png">
  <link rel="apple-touch-icon" sizes="180x180" href="/apple-touch-icon.png">
  <link rel="manifest" href="/site.webmanifest">
  ${og}
  ${jsonLd}
  <link rel="preconnect" href="https://fonts.googleapis.com">
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
  <link href="https://fonts.googleapis.com/css2?family=Bricolage+Grotesque:opsz,wght@12..96,500;12..96,700;12..96,800&family=Instrument+Serif:ital@1&family=JetBrains+Mono:wght@400;500;700&display=swap" rel="stylesheet">
  <style>
    :root {
      --bg: #07080b;
      --chassis: #0d0f15;
      --surface: #131620;
      --line: rgba(255, 255, 255, 0.09);
      --line-strong: rgba(255, 255, 255, 0.2);
      --text: #f3f4f8;
      --muted: #9aa0b2;
      --dim: #666d80;
      --cyan: #06e6ff;
      --violet: #b66cff;
      --emerald: #10b981;
      --wave: linear-gradient(95deg, #06e6ff 0%, #5b8eff 50%, #c86cff 100%);
    }
    * { box-sizing: border-box; margin: 0; padding: 0; }
    html { scroll-behavior: smooth; }
    body {
      background: var(--bg);
      color: var(--text);
      font-family: 'Bricolage Grotesque', system-ui, sans-serif;
      min-height: 100vh;
      line-height: 1.5;
      overflow-x: hidden;
      -webkit-font-smoothing: antialiased;
    }
    body::before {
      content: "";
      position: fixed;
      inset: 0;
      pointer-events: none;
      opacity: 0.032;
      background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E");
      z-index: 99;
    }
    a { color: inherit; text-decoration: none; }
    button { font: inherit; color: inherit; background: none; border: 0; cursor: pointer; }
    .mono { font-family: 'JetBrains Mono', ui-monospace, monospace; }
    .shell { max-width: 1120px; margin: 0 auto; padding: 0 20px; }

    /* Top Bar */
    .topbar {
      position: sticky;
      top: 0;
      z-index: 40;
      background: rgba(7, 8, 11, 0.86);
      backdrop-filter: blur(14px);
      -webkit-backdrop-filter: blur(14px);
      border-bottom: 1px solid var(--line);
    }
    .topbar-inner {
      max-width: 1120px;
      margin: 0 auto;
      padding: 12px 20px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
    }
    .brand-link { display: inline-flex; align-items: center; gap: 11px; font-weight: 800; font-size: 17px; letter-spacing: -0.02em; line-height: 1.05; }
    .brand-stack { display: flex; flex-direction: column; }
    .brand-by { font-size: 10px; color: var(--cyan); font-weight: 500; letter-spacing: 0.1em; text-transform: uppercase; margin-top: 2px; }
    .brand-logo { width: 34px; height: 34px; border-radius: 50%; object-fit: cover; border: 1px solid var(--line-strong); }
    .brand-hero-stack { display: inline-flex; flex-direction: column; gap: 3px; }
    .brand-wordmark { font-size: 20px; font-weight: 800; letter-spacing: -0.02em; }
    .byline-tag { font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: var(--cyan); }
    .topnav { display: flex; flex-wrap: wrap; gap: 4px; font-size: 13px; color: var(--muted); }
    .topnav a { padding: 7px 10px; border-radius: 8px; transition: color 0.15s, background 0.15s; }
    .topnav a:hover { color: var(--text); background: rgba(255, 255, 255, 0.05); }
    @media (max-width: 640px) { .topnav a.hide-xs { display: none; } }

    /* Buttons */
    .btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 8px;
      padding: 13px 22px;
      border-radius: 10px;
      font-weight: 700;
      font-size: 14px;
      transition: transform 0.14s ease, border-color 0.2s ease, opacity 0.2s ease;
    }
    .btn:active { transform: scale(0.985); }
    .btn-primary {
      background: var(--text);
      color: #07080b;
      box-shadow: 0 0 0 1px rgba(255,255,255,0.12), 0 12px 30px rgba(6, 230, 255, 0.14);
    }
    .btn-primary:hover { opacity: 0.92; }
    .btn-secondary {
      background: var(--surface);
      color: var(--text);
      border: 1px solid var(--line-strong);
    }
    .btn-secondary:hover { border-color: var(--cyan); }

    .index-tag, .section-index {
      display: inline-block;
      font-size: 11px;
      letter-spacing: 0.14em;
      color: var(--dim);
      text-transform: uppercase;
    }

    /* Hero */
    .hero {
      padding: 40px 0 42px;
      border-bottom: 1px solid var(--line);
      display: grid;
      gap: 36px;
      align-items: center;
    }
    @media (min-width: 860px) {
      .hero { grid-template-columns: 1.15fr 0.85fr; padding: 56px 0 52px; }
    }
    .hero-title {
      font-size: clamp(38px, 6.2vw, 66px);
      font-weight: 800;
      line-height: 1.01;
      letter-spacing: -0.03em;
      margin: 14px 0 18px;
    }
    .hero-title em {
      font-family: 'Instrument Serif', Georgia, serif;
      font-style: italic;
      font-weight: 400;
      background: var(--wave);
      -webkit-background-clip: text;
      background-clip: text;
      color: transparent;
      padding-right: 4px;
    }
    .hero-desc { color: var(--muted); font-size: 17px; max-width: 500px; margin-bottom: 26px; }
    .hero-actions { display: flex; flex-wrap: wrap; gap: 12px; margin-bottom: 24px; }
    .btn-ny2027 {
      border: 1px solid rgba(245, 182, 66, 0.45);
      background: linear-gradient(135deg, rgba(245, 182, 66, 0.16), rgba(245, 158, 11, 0.08));
      color: #fde68a;
    }
    .btn-ny2027:hover {
      border-color: rgba(253, 230, 138, 0.78);
      background: linear-gradient(135deg, rgba(245, 182, 66, 0.28), rgba(245, 158, 11, 0.16));
      color: #fffbeb;
    }
    .hero-metrics { display: flex; flex-wrap: wrap; gap: 14px; font-size: 11px; color: var(--dim); letter-spacing: 0.08em; }
    .hero-metrics span { padding-left: 10px; border-left: 1px solid var(--line-strong); }
    .hero-metrics span:first-child { padding-left: 0; border-left: 0; }

    .chassis-frame {
      background: var(--chassis);
      border: 1px solid var(--line-strong);
      border-radius: 20px;
      padding: 16px;
      box-shadow: 0 32px 70px rgba(0, 0, 0, 0.6);
      text-align: center;
    }
    .chassis-top {
      display: flex;
      justify-content: space-between;
      font-size: 10px;
      color: var(--dim);
      letter-spacing: 0.12em;
      padding-bottom: 10px;
      border-bottom: 1px solid var(--line);
      margin-bottom: 16px;
    }
    .wave-canvas { width: 100%; height: 48px; display: block; margin-top: 12px; }

    /* Full Uncropped Phone Screenshot Frames (9:20 mobile aspect preserved!) */
    .phone-stage {
      position: relative;
      display: block;
      width: min(100%, 275px);
      aspect-ratio: 9 / 20;
      margin: 0 auto;
      padding: 8px;
      border-radius: 26px;
      background: linear-gradient(160deg, #1b2030 0%, #090b10 100%);
      border: 1.5px solid rgba(255, 255, 255, 0.2);
      box-shadow: 0 26px 65px rgba(0, 0, 0, 0.7), 0 0 0 1px rgba(0, 0, 0, 0.9);
      overflow: hidden;
      transition: transform 0.2s ease, border-color 0.2s ease;
    }
    .phone-stage-lg { width: min(100%, 305px); }
    .phone-stage:hover { transform: translateY(-3px); border-color: var(--cyan); }
    .phone-stage img {
      width: 100%;
      height: 100%;
      object-fit: contain;
      border-radius: 19px;
      background: #050608;
      display: block;
    }
    .zoom-badge {
      position: absolute;
      left: 50%;
      bottom: 16px;
      transform: translateX(-50%);
      font-size: 10px;
      letter-spacing: 0.1em;
      padding: 5px 10px;
      border-radius: 999px;
      background: rgba(7, 8, 11, 0.88);
      border: 1px solid var(--line-strong);
      color: var(--text);
      white-space: nowrap;
      pointer-events: none;
    }

    /* Shared Stage */
    .stage { padding: 36px 0 18px; }
    .glass-panel {
      background: var(--chassis);
      border: 1px solid var(--line-strong);
      border-radius: 18px;
      padding: 24px;
      display: grid;
      gap: 26px;
      align-items: center;
    }
    @media (min-width: 720px) {
      .glass-panel { grid-template-columns: 270px 1fr; padding: 30px; }
    }
    .sleeve-frame {
      position: relative;
      border-radius: 14px;
      overflow: hidden;
      border: 1px solid var(--line);
      background: #0a0c12;
      aspect-ratio: 1;
    }
    .sleeve-art { width: 100%; height: 100%; object-fit: cover; display: block; }
    .stamp {
      position: absolute;
      left: 10px;
      bottom: 10px;
      font-size: 10px;
      letter-spacing: 0.1em;
      padding: 4px 8px;
      border-radius: 6px;
      background: rgba(7, 8, 11, 0.85);
      border: 1px solid var(--line-strong);
      color: var(--text);
    }
    .sleeve-emblem { display: grid; place-items: center; background: radial-gradient(circle at 50% 45%, rgba(6,230,255,0.11), #0a0c12 72%); }
    .emblem-stage { text-align: center; padding: 20px; }
    .emblem-logo { width: 88px; height: 88px; border-radius: 50%; margin-bottom: 12px; }
    .emblem-id { display: block; font-size: 11px; color: var(--muted); word-break: break-all; }
    .mosaic-grid { display: grid; grid-template-columns: 1fr 1fr; grid-template-rows: 1fr 1fr; width: 100%; height: 100%; gap: 2px; background: #0a0c12; }
    .mosaic-tile { width: 100%; height: 100%; object-fit: cover; display: block; }
    .creator-pill {
      display: inline-flex; align-items: center;
      font-size: 11px; letter-spacing: 0.08em; color: var(--cyan);
      background: rgba(6, 230, 255, 0.12); border: 1px solid rgba(6, 230, 255, 0.34);
      padding: 4px 10px; border-radius: 999px; margin-bottom: 10px;
    }
    .track-preview-list {
      margin: 0 0 18px; padding: 10px 12px; border-radius: 12px;
      background: rgba(255, 255, 255, 0.035); border: 1px solid var(--line);
      display: flex; flex-direction: column; gap: 7px;
    }
    .track-preview-row { display: flex; align-items: baseline; gap: 10px; min-width: 0; }
    .track-num { font-size: 11px; color: var(--dim); flex-shrink: 0; }
    .track-info { display: flex; flex-wrap: wrap; align-items: baseline; gap: 6px; min-width: 0; font-size: 13px; }
    .track-name { font-weight: 600; color: var(--text); }
    .track-artist { color: var(--muted); font-size: 12px; }
    .track-more { font-size: 10px; letter-spacing: 0.09em; color: var(--cyan); padding-top: 2px; }

    .kicker { display: inline-flex; align-items: center; gap: 8px; font-size: 11px; letter-spacing: 0.12em; color: var(--muted); margin-bottom: 10px; }
    .mini-mark { width: 20px; height: 20px; border-radius: 50%; }
    .live-kicker { color: #6ee7b7; }
    .status-led { width: 8px; height: 8px; border-radius: 50%; background: var(--emerald); box-shadow: 0 0 10px var(--emerald); }
    .stage-title { font-size: clamp(24px, 4vw, 36px); font-weight: 800; letter-spacing: -0.025em; line-height: 1.12; margin-bottom: 6px; }
    .stage-sub { color: var(--muted); font-size: 15px; margin-bottom: 20px; }
    .action-row { display: flex; flex-wrap: wrap; gap: 10px; }
    .action-row .btn { min-width: 180px; }
    @media (max-width: 560px) { .action-row .btn { width: 100%; } }
    .sub-actions { margin-top: 14px; display: flex; flex-wrap: wrap; gap: 8px; font-size: 12px; color: var(--muted); }
    .inline-link:hover { color: var(--cyan); }
    .sep { color: var(--dim); }

    /* Party QR */
    .qr-column { text-align: center; }
    .qr-frame {
      background: #f4f6fb;
      border-radius: 14px;
      padding: 14px;
      max-width: 240px;
      margin: 0 auto 10px;
    }
    .qr-frame svg { width: 100%; height: auto; display: block; }
    .qr-caption { font-size: 10px; letter-spacing: 0.12em; color: var(--dim); }
    .room-code-block { margin-bottom: 16px; }
    .room-code-label { display: block; font-size: 10px; color: var(--dim); letter-spacing: 0.12em; margin-bottom: 4px; }
    .room-code { font-size: clamp(32px, 6vw, 46px); font-weight: 700; letter-spacing: 0.16em; color: var(--text); line-height: 1; }
    .now-playing-strip {
      display: flex;
      flex-direction: column;
      gap: 2px;
      padding: 10px 12px;
      border-radius: 8px;
      background: var(--surface);
      border: 1px solid var(--line);
      margin-bottom: 16px;
    }
    .np-label { font-size: 10px; color: var(--cyan); letter-spacing: 0.12em; }
    .np-value { font-size: 14px; font-weight: 600; }

    /* Sections */
    .section-block { padding: 54px 0 0; scroll-margin-top: 72px; }
    .section-head {
      display: flex;
      align-items: flex-end;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 12px;
      padding-bottom: 18px;
      border-bottom: 1px solid var(--line);
      margin-bottom: 22px;
    }
    .section-title { font-size: clamp(26px, 4vw, 36px); font-weight: 800; letter-spacing: -0.025em; margin-top: 4px; }
    .gh-link { font-size: 12px; color: var(--cyan); letter-spacing: 0.08em; }

    /* ABI Guide */
    .abi-guide {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 10px;
      padding: 12px 16px;
      border-radius: 12px;
      background: rgba(6, 230, 255, 0.05);
      border: 1px solid rgba(6, 230, 255, 0.22);
      font-size: 13px;
      color: var(--muted);
      margin-bottom: 16px;
    }
    .abi-guide strong { color: var(--text); }
    .guide-tag {
      font-size: 10px;
      padding: 3px 8px;
      border-radius: 5px;
      background: rgba(6, 230, 255, 0.12);
      color: var(--cyan);
      letter-spacing: 0.1em;
    }

    /* Releases Console */
    .release-console {
      background: var(--chassis);
      border: 1px solid var(--line-strong);
      border-radius: 16px;
      padding: 22px;
    }
    .release-meta {
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: flex-end;
      gap: 12px;
      margin-bottom: 18px;
    }
    .label-dim { font-size: 10px; letter-spacing: 0.14em; color: var(--dim); }
    .version-display { font-size: 34px; font-weight: 700; letter-spacing: -0.02em; }
    .release-stats { display: flex; flex-direction: column; align-items: flex-end; gap: 4px; }
    .dl-stat {
      font-size: 11px;
      color: #6ee7b7;
      border: 1px solid rgba(16, 185, 129, 0.4);
      background: rgba(16, 185, 129, 0.08);
      padding: 4px 10px;
      border-radius: 6px;
      letter-spacing: 0.08em;
    }
    .release-date { font-size: 12px; color: var(--muted); }
    .asset-grid { display: grid; gap: 10px; }
    .asset-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 14px;
      padding: 14px 16px;
      border-radius: 12px;
      background: var(--surface);
      border: 1px solid var(--line);
      transition: border-color 0.18s ease, background 0.18s ease;
    }
    .asset-row:hover { border-color: var(--line-strong); background: #181c29; }
    .asset-rec { border-color: rgba(16, 185, 129, 0.42); }
    .asset-title { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; font-weight: 700; font-size: 15px; }
    .rec-badge {
      font-size: 10px;
      color: #6ee7b7;
      border: 1px solid rgba(16, 185, 129, 0.45);
      padding: 2px 7px;
      border-radius: 5px;
      letter-spacing: 0.08em;
    }
    .asset-sub { display: block; font-size: 12px; color: var(--muted); margin-top: 2px; }
    .asset-dl { display: inline-flex; align-items: center; gap: 10px; font-size: 12px; color: var(--muted); flex-shrink: 0; }
    .asset-dl .arrow { color: var(--cyan); font-size: 15px; }

    .release-notes { margin-top: 16px; border-top: 1px solid var(--line); padding-top: 14px; }
    .release-notes summary, .older-archive summary { cursor: pointer; font-size: 12px; color: var(--muted); letter-spacing: 0.08em; list-style: none; }
    .release-notes ul { margin-top: 12px; padding-left: 18px; display: grid; gap: 6px; font-size: 14px; color: var(--muted); }

    .older-archive {
      margin-top: 14px;
      background: var(--chassis);
      border: 1px solid var(--line);
      border-radius: 14px;
      padding: 16px 20px;
    }
    .older-archive summary { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 8px; color: var(--text); }
    .archive-hint { font-size: 12px; color: var(--dim); }
    .archive-list { margin-top: 14px; border-top: 1px solid var(--line); padding-top: 10px; display: grid; gap: 8px; }
    .archive-row {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 10px;
      padding: 9px 0;
      border-bottom: 1px solid rgba(255,255,255,0.04);
    }
    .archive-row:last-child { border-bottom: 0; }
    .archive-date { margin-left: 10px; font-size: 12px; color: var(--dim); }
    .archive-actions { display: flex; flex-wrap: wrap; gap: 8px; }
    .archive-pill {
      font-size: 11px;
      padding: 5px 10px;
      border-radius: 7px;
      border: 1px solid var(--line-strong);
      color: var(--cyan);
    }
    .archive-pill:hover { background: rgba(6, 230, 255, 0.08); }

    /* Showcase Monograph */
    .monograph-list { display: grid; gap: 24px; }
    .monograph-row {
      background: var(--chassis);
      border: 1px solid var(--line);
      border-radius: 18px;
      padding: 24px;
      display: grid;
      gap: 28px;
      align-items: center;
    }
    @media (min-width: 820px) {
      .monograph-row { grid-template-columns: 1.15fr 0.85fr; padding: 34px; }
      .monograph-flip .monograph-copy { order: 2; }
    }
    .monograph-copy h3 { font-size: 26px; font-weight: 800; letter-spacing: -0.02em; margin: 6px 0 10px; }
    .monograph-copy p { color: var(--muted); font-size: 15px; line-height: 1.6; margin-bottom: 14px; }
    .highlight-list {
      list-style: none;
      display: grid;
      gap: 8px;
      margin-bottom: 18px;
      font-size: 14px;
      color: #d6dae6;
    }
    .highlight-list li { position: relative; padding-left: 16px; }
    .highlight-list li::before {
      content: "";
      position: absolute;
      left: 0;
      top: 8px;
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: var(--cyan);
    }
    .spec-row { display: flex; flex-wrap: wrap; gap: 8px; }
    .spec-row span {
      font-size: 11px;
      padding: 5px 10px;
      border-radius: 6px;
      background: var(--surface);
      border: 1px solid var(--line);
      color: #d6dae6;
    }
    .monograph-device { display: flex; flex-direction: column; align-items: center; gap: 12px; }
    .screen-switch { display: flex; gap: 6px; justify-content: center; }
    .screen-tab {
      font-size: 11px;
      padding: 6px 11px;
      border-radius: 7px;
      border: 1px solid var(--line);
      color: var(--muted);
      background: var(--surface);
    }
    .screen-tab.is-active { border-color: var(--cyan); color: var(--text); background: rgba(6, 230, 255, 0.1); }

    /* Compact Capabilities 05..08 */
    .cap-grid {
      margin-top: 22px;
      display: grid;
      gap: 16px;
      grid-template-columns: 1fr;
    }
    @media (min-width: 720px) { .cap-grid { grid-template-columns: repeat(2, 1fr); } }
    .cap-card {
      background: var(--chassis);
      border: 1px solid var(--line);
      border-radius: 16px;
      padding: 22px;
      display: flex;
      flex-direction: column;
      gap: 10px;
    }
    .cap-card h4 { font-size: 20px; font-weight: 800; letter-spacing: -0.015em; }
    .cap-card p { font-size: 14px; color: var(--muted); line-height: 1.55; margin-bottom: 4px; }

    /* Platform Matrix & Comparison Table */
    .matrix-card {
      margin-top: 22px;
      background: var(--chassis);
      border: 1px solid var(--line);
      border-radius: 16px;
      padding: 22px;
    }
    .compare-wrap { margin-top: 0; }
    .matrix-head h3 { font-size: 22px; font-weight: 800; margin: 4px 0 14px; }
    .matrix-scroll { overflow-x: auto; }
    .platform-table, .compare-table { width: 100%; border-collapse: collapse; min-width: 540px; font-size: 14px; }
    .compare-wide { min-width: 780px; }
    .th-sub { display: block; font-size: 9px; color: var(--muted); letter-spacing: 0.1em; margin-top: 2px; }
    .compare-note { margin-top: 14px; font-size: 11px; color: var(--dim); }
    .platform-table th, .platform-table td, .compare-table th, .compare-table td {
      text-align: left;
      padding: 13px 12px;
      border-bottom: 1px solid var(--line);
    }
    .platform-table th, .compare-table th { font-size: 11px; letter-spacing: 0.1em; color: var(--dim); }
    .platform-table tr:last-child td, .compare-table tr:last-child td { border-bottom: 0; }
    .platform-table td.yes { color: #6ee7b7; font-size: 12px; }
    .platform-table td.no { color: var(--dim); font-size: 12px; }

    .cmp-col-aura { color: var(--cyan) !important; }
    .cmp-feature { font-weight: 600; color: var(--text); }
    .cmp-aura { color: #6ee7b7; background: rgba(16, 185, 129, 0.05); }
    .cmp-other { color: var(--muted); font-size: 13px; }

    /* FAQ / Q&A */
    .faq-list { display: grid; gap: 10px; }
    .faq-item {
      background: var(--chassis);
      border: 1px solid var(--line);
      border-radius: 14px;
      padding: 16px 20px;
      transition: border-color 0.2s ease;
    }
    .faq-item[open] { border-color: var(--line-strong); }
    .faq-item summary {
      cursor: pointer;
      list-style: none;
      display: flex;
      align-items: baseline;
      gap: 12px;
      font-weight: 700;
      font-size: 16px;
    }
    .faq-item summary::-webkit-details-marker { display: none; }
    .faq-num { font-size: 11px; color: var(--cyan); flex-shrink: 0; }
    .faq-q { flex: 1; }
    .faq-item summary::after { content: "+"; font-family: 'JetBrains Mono', monospace; color: var(--muted); }
    .faq-item[open] summary::after { content: "−"; color: var(--cyan); }
    .faq-a { margin-top: 12px; padding-left: 42px; color: var(--muted); font-size: 14px; line-height: 1.65; }
    @media (max-width: 560px) { .faq-a { padding-left: 0; } }

    .locale-strip {
      margin-top: 22px;
      background: var(--chassis);
      border: 1px solid var(--line);
      border-radius: 16px;
      padding: 22px;
    }
    .locale-header { display: flex; flex-direction: column; gap: 4px; margin-bottom: 14px; }
    .locale-header strong { font-size: 18px; }
    .locale-tags { display: flex; flex-wrap: wrap; gap: 8px; }
    .locale-tags span { font-size: 12px; padding: 6px 10px; border-radius: 7px; border: 1px solid var(--line); color: var(--muted); }

    /* Credits */
    .credits-card {
      background: var(--chassis);
      border: 1px solid var(--line-strong);
      border-radius: 18px;
      padding: 26px;
    }
    .credits-left { display: flex; align-items: center; gap: 16px; margin-bottom: 14px; }
    .credit-avatar { width: 58px; height: 58px; border-radius: 50%; border: 1px solid var(--line-strong); object-fit: cover; }
    .credits-left h3 { font-size: 22px; font-weight: 800; }
    .credit-role { font-size: 12px; color: var(--cyan); }
    .credit-bio { color: var(--muted); font-size: 14px; max-width: 700px; margin-bottom: 18px; }
    .credits-links { display: flex; flex-wrap: wrap; gap: 8px; }
    .credit-link {
      font-size: 12px;
      padding: 8px 13px;
      border-radius: 8px;
      background: var(--surface);
      border: 1px solid var(--line);
    }
    .credit-link:hover { border-color: var(--cyan); }

    /* Fullscreen Lightbox Modal */
    .lightbox {
      position: fixed;
      inset: 0;
      z-index: 90;
      background: rgba(5, 6, 9, 0.92);
      backdrop-filter: blur(12px);
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      padding: 20px;
    }
    .lightbox[hidden] { display: none; }
    .lightbox-img {
      max-height: 84vh;
      max-width: 92vw;
      width: auto;
      height: auto;
      border-radius: 20px;
      border: 1.5px solid var(--line-strong);
      box-shadow: 0 30px 90px rgba(0, 0, 0, 0.8);
    }
    .lightbox-bar {
      margin-top: 14px;
      display: flex;
      align-items: center;
      gap: 14px;
      font-size: 12px;
      color: var(--muted);
    }
    .lightbox-close {
      padding: 7px 14px;
      border-radius: 999px;
      background: var(--surface);
      border: 1px solid var(--line-strong);
      color: var(--text);
    }
    .lightbox-close:hover { border-color: var(--cyan); }

    /* Footer */
    .site-footer {
      margin: 44px 0 36px;
      padding-top: 20px;
      border-top: 1px solid var(--line);
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      font-size: 12px;
      color: var(--dim);
    }
    .site-footer a:hover { color: var(--text); }

    .toast {
      position: fixed;
      left: 50%;
      bottom: 24px;
      transform: translateX(-50%);
      padding: 10px 16px;
      border-radius: 9px;
      background: #141824;
      border: 1px solid var(--line-strong);
      font-size: 12px;
      opacity: 0;
      pointer-events: none;
      transition: opacity 0.2s ease;
      z-index: 80;
    }
    .toast.show { opacity: 1; }
    @media (prefers-reduced-motion: reduce) {
      * { animation: none !important; transition: none !important; scroll-behavior: auto !important; }
    }
  </style>
  ${isHome ? `<script>
    (function () {
      try {
        var ua = navigator.userAgent || '';
        if (/bot|crawl|spider|slurp|mediapartners|facebookexternalhit|twitterbot|whatsapp|telegram|discord|lighthouse|headless/i.test(ua)) return;
        if (window.location.search.indexOf('home=1') !== -1 || window.location.hash) return;
        var d = new Date();
        if (d.getFullYear() === 2027 && d.getMonth() === 0 && d.getDate() === 1) {
          if (localStorage.getItem('aura_ny2027_seen') !== '1') {
            localStorage.setItem('aura_ny2027_seen', '1');
            window.location.replace('/new-year-2027');
          }
        }
      } catch (e) {}
    })();
  </script>` : ''}
</head>
<body>
  <header class="topbar">
    <div class="topbar-inner">
      <a class="brand-link" href="/">
        <img class="brand-logo" src="${BRAND.logo}" alt="${escapeHtml(BRAND.name)}">
        <span class="brand-stack">
          <span>${escapeHtml(BRAND.name)}</span>
          <span class="brand-by mono">${escapeHtml(BRAND.byline)}</span>
        </span>
      </a>
      <nav class="topnav">
        <a href="#downloads">Downloads</a>
        <a href="#features" class="hide-xs">Features</a>
        <a href="#compare" class="hide-xs">Compare</a>
        <a href="#faq" class="hide-xs">Q&amp;A</a>
        <a href="${escapeHtml(BRAND.githubReleasesUrl)}" target="_blank" rel="noopener">GitHub</a>
      </nav>
    </div>
  </header>

  <main class="shell">
    ${renderSharedStage(model)}
    ${renderHero(releases, isHome)}
    ${renderReleases(releases)}
    ${renderShowcase()}
    ${renderComparison()}
    ${renderFaq()}
    ${renderCredits()}

    <footer class="site-footer mono">
      <span>${escapeHtml(BRAND.copyright)} · ${escapeHtml(releases.latest.version)}</span>
      <span>Developed by <a href="${escapeHtml(DEVELOPER_CREDITS.portfolio)}" target="_blank" rel="noopener">${escapeHtml(DEVELOPER_CREDITS.name)}</a></span>
    </footer>
  </main>

  <div id="lightbox" class="lightbox" hidden role="dialog" aria-modal="true" aria-label="Full-screen screenshot preview">
    <img id="lightbox-img" class="lightbox-img" src="" alt="">
    <div class="lightbox-bar mono">
      <span id="lightbox-caption"></span>
      <button type="button" id="lightbox-close" class="lightbox-close">Close [ESC]</button>
    </div>
  </div>

  <div id="toast" class="toast mono" role="status"></div>

  <script>
    (function () {
      var toastEl = document.getElementById('toast');
      var toastTimer;
      function showToast(msg) {
        if (!toastEl) return;
        toastEl.textContent = msg;
        toastEl.classList.add('show');
        clearTimeout(toastTimer);
        toastTimer = setTimeout(function () { toastEl.classList.remove('show'); }, 2200);
      }

      document.querySelectorAll('.copy-trigger').forEach(function (btn) {
        btn.addEventListener('click', function () {
          var val = btn.getAttribute('data-copy') || '';
          var label = btn.getAttribute('data-label') || 'Copied';
          if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(val).then(function () { showToast(label); }).catch(function () { showToast(val); });
          } else {
            showToast(val);
          }
        });
      });

      var isAndroid = /Android/i.test(navigator.userAgent);
      document.querySelectorAll('.open-app-trigger').forEach(function (link) {
        var target = isAndroid ? link.getAttribute('data-intent') : link.getAttribute('data-scheme');
        if (target) link.setAttribute('href', target);
      });

      /* EQ screenshot mode toggle (Drag EQ / Manual Parametric EQ) */
      document.querySelectorAll('.screen-tab').forEach(function (tab) {
        tab.addEventListener('click', function () {
          var targetId = tab.getAttribute('data-target');
          var src = tab.getAttribute('data-src');
          var img = targetId ? document.getElementById(targetId) : null;
          if (img && src) {
            img.setAttribute('src', src);
            var btn = img.closest('.lightbox-trigger');
            if (btn) btn.setAttribute('data-zoom-src', src);
          }
          var group = tab.parentElement;
          if (group) {
            group.querySelectorAll('.screen-tab').forEach(function (b) { b.classList.remove('is-active'); });
          }
          tab.classList.add('is-active');
        });
      });

      /* Fullscreen screenshot lightbox */
      var lightbox = document.getElementById('lightbox');
      var lightboxImg = document.getElementById('lightbox-img');
      var lightboxCaption = document.getElementById('lightbox-caption');
      var lightboxClose = document.getElementById('lightbox-close');
      function closeLightbox() {
        if (!lightbox) return;
        lightbox.hidden = true;
        if (lightboxImg) lightboxImg.src = '';
      }
      document.querySelectorAll('.lightbox-trigger').forEach(function (trigger) {
        trigger.addEventListener('click', function () {
          if (!lightbox || !lightboxImg) return;
          var src = trigger.getAttribute('data-zoom-src') || '';
          var alt = trigger.getAttribute('data-zoom-alt') || '';
          lightboxImg.src = src;
          lightboxImg.alt = alt;
          if (lightboxCaption) lightboxCaption.textContent = alt;
          lightbox.hidden = false;
        });
      });
      if (lightboxClose) lightboxClose.addEventListener('click', closeLightbox);
      if (lightbox) {
        lightbox.addEventListener('click', function (e) {
          if (e.target === lightbox) closeLightbox();
        });
      }
      window.addEventListener('keydown', function (e) {
        if (e.key === 'Escape') closeLightbox();
      });

      /* Live Party Preview (non-blocking Render fetch) */
      ${
        model.kind === 'invite' && model.code
          ? `
      var previewUrl = ${JSON.stringify(`${BRAND.renderOrigin}/api/parties/${model.code}/preview`)};
      fetch(previewUrl).then(function (r) { return r.ok ? r.json() : null; }).then(function (data) {
        if (!data) return;
        var statusEl = document.getElementById('room-live-status');
        if (statusEl && typeof data.memberCount === 'number') {
          statusEl.textContent = 'LIVE PARTY · ' + data.memberCount + ' LISTENING';
        }
        if (data.currentSongTitle) {
          var box = document.getElementById('room-now-playing');
          var txt = document.getElementById('room-track-text');
          if (box && txt) {
            txt.textContent = data.currentSongArtist ? data.currentSongTitle + ' — ' + data.currentSongArtist : data.currentSongTitle;
            box.hidden = false;
          }
        }
      }).catch(function () {});`
          : ''
      }

      /* Ambient oscilloscope signature wave (silent visual only) */
      var waveCanvas = document.getElementById('hero-wave');
      if (waveCanvas && !window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
        var ctx = waveCanvas.getContext('2d');
        var t = 0;
        function drawWave() {
          if (!ctx) return;
          var w = waveCanvas.width;
          var h = waveCanvas.height;
          ctx.clearRect(0, 0, w, h);
          var grad = ctx.createLinearGradient(0, 0, w, 0);
          grad.addColorStop(0, '#06e6ff');
          grad.addColorStop(0.5, '#5b8eff');
          grad.addColorStop(1, '#c86cff');
          for (var layer = 0; layer < 3; layer++) {
            ctx.beginPath();
            ctx.lineWidth = layer === 0 ? 2.4 : 1.3;
            ctx.globalAlpha = layer === 0 ? 0.92 : 0.42 - layer * 0.12;
            ctx.strokeStyle = grad;
            for (var x = 0; x <= w; x += 6) {
              var n = x / w;
              var env = Math.sin(n * Math.PI);
              var y = h / 2 + Math.sin(n * 9 + t + layer * 0.45) * (13 - layer * 2.5) * env;
              if (x === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
            }
            ctx.stroke();
          }
          t += 0.028;
          requestAnimationFrame(drawWave);
        }
        requestAnimationFrame(drawWave);
      }
      var nyBtn = document.getElementById('ny2027-btn');
      if (nyBtn) {
        var now = new Date();
        var yy = now.getFullYear(), mm = now.getMonth(), dd = now.getDate();
        var showNy = (yy === 2026 && mm === 11 && dd >= 29) || (yy === 2027 && mm === 0 && dd <= 2);
        if (showNy) {
          if (yy === 2026 && mm === 11 && dd === 31) {
            nyBtn.textContent = 'Advance Happy New Year 2027 \u2192';
          } else if (yy === 2027 && mm === 0) {
            nyBtn.textContent = 'Happy New Year 2027 \u2192';
          } else {
            nyBtn.textContent = 'New Year 2027 Wishes \u2192';
          }
          nyBtn.hidden = false;
        }
      }
    })();
  </script>
</body>
</html>`;
}
