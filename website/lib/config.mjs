export const BRAND = {
  name: 'AuraMusic',
  byline: 'by Likhith',
  tagline: 'Dual-deck studio mixing, synchronized rooms, USB DAC clarity, and offline lyrics in one obsidian shell.',
  logo: '/logo.png',
  versionFallback: 'v3.6.0',
  githubRepo: 'likhith3035/Auramusic',
  githubReleasesUrl: 'https://github.com/likhith3035/Auramusic/releases',
  renderOrigin: process.env.AURA_JAM_SERVER || 'https://auramusic-kjov.onrender.com',
  copyright: '© 2026 AuraMusic · by Likhith',
};

export const DEVELOPER_CREDITS = {
  name: 'Kami Likhith',
  role: 'Creator & Lead Systems Architect',
  bio: 'Designing and engineering AuraMusic across Android, Desktop, and Android TV: dual-deck real-time DSP, zero-lag Listen Together party rooms, bit-exact audio routing, and gesture-first playback.',
  avatar: '/logo.png',
  portfolio: 'https://devlikhith.vercel.app/',
  github: 'https://github.com/likhith3035/Auramusic',
  socials: [
    { label: 'Portfolio', url: 'https://devlikhith.vercel.app/' },
    { label: 'GitHub', url: 'https://github.com/likhith3035/Auramusic' },
    { label: 'Releases', url: 'https://github.com/likhith3035/Auramusic/releases' },
    { label: 'Contributors', url: 'https://github.com/likhith3035/Auramusic/graphs/contributors' },
  ],
};

export const ANDROID_APP_LINKS = {
  packages: ['com.music.bitchord', 'com.dev.bitchord'],
  defaultFingerprints: [
    'C5:4D:D5:19:D0:73:3B:32:8D:1E:F5:1D:5F:12:5E:83:8F:7C:F9:51:DB:26:5C:2F:DF:ED:93:14:FF:28:2D:83',
    '1D:8E:69:CB:85:FC:E0:D2:0F:B9:32:86:5A:E4:BE:52:07:96:0D:B0:E9:6D:6F:24:F3:88:CF:6D:14:34:4F:54',
    '23:A0:A3:BB:61:A8:14:4E:99:99:91:DE:33:DE:4B:23:4F:91:BB:06:51:75:A8:47:67:8B:D3:53:77:FF:2C:AE',
  ],
};

export const SHOWCASE_PILLARS = [
  {
    id: 'player',
    code: '01 // CONTROL-CENTER PLAYER',
    title: 'Full-Width Player & Custom Quick Tiles',
    summary: 'Zero-clutter Alternative B player gives song titles and artist credits full edge-to-edge breathing room. Below the seekbar, arrange your own Control-Center quick tile rack: pick visible icons, hide what you rarely tap, and reorder tiles in any sequence.',
    highlights: [
      'Full-width marquee typography for long titles & collaborators',
      'User-arranged Control-Center grid (visibility, count, custom order)',
      'Live Dot-Matrix Spectrum Visualizer & adaptive Living Mesh backdrop',
      '1-tap Audio Route Pill switching Bluetooth, Speaker, Headphones, and USB DAC',
    ],
    screenshot: '/screens/screen_fullscreen_player.png',
    screenshotAlt: 'AuraMusic Alternative B full-screen player UI',
    specs: ['Full-Width Credits', 'Custom Tile Order', 'Dot-Matrix Spectrum'],
  },
  {
    id: 'dj',
    code: '02 // PRO DUAL-DECK DJ CONSOLE',
    title: 'Real-Time 3-Band Isolator EQ & Twin Decks',
    summary: 'Built-in DJ mode turns any track or pasted YouTube URL into a live dual-deck performance console with independent pitch, BPM phase sync, stacked waveforms, VU meters, and programmable performance pads.',
    highlights: [
      '3-Band Isolator EQ (Low / Mid / High) + interactive XY FX filter pad',
      '6 Hot Cues per deck, ½× / 2× Beat Loop Scaling & Slip Stutter Rolls',
      'AutoMix transition styles, One-Shot Drop Sampler & Setlist Recorder',
      'Load YouTube or YouTube Music links directly onto Deck A or Deck B',
    ],
    screenshot: '/screens/screen_eq_drag.png',
    altScreenshot: '/screens/screen_manual_eq.png',
    primaryScreenshotLabel: 'Drag Wave EQ',
    altScreenshotLabel: 'Manual Parametric EQ',
    screenshotAlt: 'AuraMusic Equalizer and DSP tuning console',
    specs: ['3-Band Isolator EQ', 'Phase Sync + AutoMix', 'YT Link Deck Load'],
  },
  {
    id: 'social',
    code: '03 // LISTEN TOGETHER ROOMS',
    title: 'Zero-Lag Synced Party Rooms & Voice Notes',
    summary: 'Create a 6-character party room in one tap and listen in tight lockstep across Android and Desktop. Share scannable QR codes or smart AuraMusic links that open friends straight into the party.',
    highlights: [
      'NTP-calibrated playback sync across mobile and desktop listeners',
      'Live Party Chat, Voice Notes, Soundbite Drops & Floating Reactions',
      'Host & Co-Host queue voting, democratic skips, and instant room previews',
      'Smart fallback page lets new friends grab the APK without losing the invite',
    ],
    screenshot: '/screens/screen_listen_together.png',
    screenshotAlt: 'AuraMusic Listen Together synced party room interface',
    specs: ['Clock-Synced Jam', 'Voice Notes + Chat', 'QR + Smart Invites'],
  },
  {
    id: 'lyrics',
    code: '04 // 0MS OFFLINE LYRICS & AUDIO ENGINE',
    title: 'Instant Cached Lyrics, USB DAC & Track Specs',
    summary: 'Synced word-by-word lyrics cache into both RAM and compressed GZIP storage so tracks open in 0ms even mid-flight, paired with bit-exact USB DAC routing and a deep Track Specs sheet.',
    highlights: [
      '2-tier 0ms RAM + GZIP disk lyrics cache saving >85% flash storage',
      'Synchronized karaoke line & syllable timing + instant Lyrics Translation',
      'Android 14+ Bit-Perfect USB DAC output path & codec/sample-rate inspector',
      'Offline Downloads organized into clean Songs, Artists, and Albums tabs',
    ],
    screenshot: '/screens/screen_lyrics_full.png',
    screenshotAlt: 'AuraMusic synchronized full-screen lyrics interface',
    specs: ['0ms GZIP Cache', 'USB DAC Bit-Perfect', 'Lyrics Translation'],
  },
];

export const COMPACT_CAPABILITIES = [
  {
    code: '05 // ATMOSPHERE & NOTHING MODE',
    title: 'Celestial Weather & Nothing OS Glyph UI',
    description: 'Accurate solar/lunar ephemeris curves, twilight sky hues, and keyless Open-Meteo weather tint your player—plus a switchable Nothing OS hardware aesthetic mode.',
    tags: ['Solar & Lunar Sky', 'Nothing OS Theme', 'Keyless Weather'],
  },
  {
    code: '06 // PASSPORT, DNA & SLEEP FADE',
    title: 'Music DNA Passport, Streaks & Sleep Timer',
    description: 'Explore your Music DNA Passport, milestone artist/song cards, and Daily Streaks. Drift off cleanly with a 30-second cosine ease-out fade or 1-tap End-of-Track timer.',
    tags: ['Music DNA Passport', 'Milestone Cards', '30s Cosine Fade'],
  },
  {
    code: '07 // DISCOVERY & HANDS-FREE VOICE',
    title: 'Release Radar, Voice Commands & Instant Queue',
    description: 'Get alerts on fresh artist drops, trigger hands-free voice navigation and sleep timers, or paste YouTube links straight into the active queue or DJ decks.',
    tags: ['Release Radar', 'Voice Control', 'YT Link Queue'],
  },
  {
    code: '08 // SHARE STUDIO & PLAYLIST CARDS',
    title: 'Spotify-Style Playlist Cards & Timestamp Links',
    description: 'Share full playlists with 2×2 mosaic artwork and creator badges, or share songs at an exact timestamp—backed by smart links that open straight inside AuraMusic.',
    tags: ['Playlist Share Cards', 'Exact Timestamp', 'Smart App Links'],
  },
  {
    code: '09 // QUEUE & DSP CONTROLS',
    title: 'Haptic Queue Drag, Tempo/Pitch & Last.fm',
    description: 'Reorder upcoming tracks with fluid haptic feedback, adjust playback tempo & pitch independently, enable Smart Shuffle, and scrobble plays to Last.fm.',
    tags: ['Drag Reorder', 'Speed & Pitch', 'Last.fm Scrobble'],
  },
  {
    code: '10 // NETWORK & OFFLINE LIBRARY',
    title: 'SMB / WebDAV NAS & 3-Tab Downloads',
    description: 'Stream lossless folders directly from your PC or home NAS over SMB and WebDAV alongside offline downloads organized into Songs, Artists, and Albums.',
    tags: ['SMB / WebDAV', 'Local Audio Scan', 'Offline 3-Tab View'],
  },
  {
    code: '11 // PERSONALIZATION & UPDATES',
    title: '5 Liquid Glass Icons & In-App Updater',
    description: 'Switch launcher identity between Azure, Obsidian, Crimson, Amethyst & Prism 3D Liquid Glass icons, pin playlist App Shortcuts, and update APKs inside Settings.',
    tags: ['5 Glass Icons', 'Pinned Shortcuts', 'Auto APK Updater'],
  },
  {
    code: '12 // MULTI-SCREEN & TELUGU',
    title: 'Android, Desktop, TV & 15+ Languages',
    description: 'Runs natively across Android phones, Desktop (including an always-on-top mini-player), and Leanback Android TV—fully translated in 15+ languages including Telugu (తెలుగు).',
    tags: ['Telugu తెలుగు', 'Desktop Mini-Player', 'Android TV'],
  },
];

export const APP_COMPARISON = [
  {
    feature: 'Ad-Free Listening & No Paywall',
    aura: '100% Free & Ad-Free',
    spotify: 'Ads / Premium Plan',
    jiosaavn: 'Ads / Pro Plan',
    amazon: 'Prime / Unlimited',
    others: 'Ads or Subscription',
  },
  {
    feature: 'Offline Downloads & Saving',
    aura: 'Free + 3-Tab Library',
    spotify: 'Paid Only',
    jiosaavn: 'Paid Only',
    amazon: 'Paid Unlimited',
    others: 'Paid Tier Only',
  },
  {
    feature: 'Dual-Deck DJ Mode (3-Band EQ, 6 Hot Cues, Sampler)',
    aura: 'Full Twin Decks + YT Load',
    spotify: 'Basic Crossfade Only',
    jiosaavn: 'No DJ Decks',
    amazon: 'No DJ Decks',
    others: 'No DJ Decks',
  },
  {
    feature: 'Synced Listen Together + Voice Notes',
    aura: 'Free 6-Char Rooms & QR',
    spotify: 'Premium Jam (No Voice)',
    jiosaavn: 'No Live Sync Room',
    amazon: 'No Live Sync Room',
    others: 'None / Limited',
  },
  {
    feature: '0ms Offline Lyrics Cache + Translation',
    aura: 'Free GZIP Cache + Translate',
    spotify: 'Online (Free Limits)',
    jiosaavn: 'Online Basic Lyrics',
    amazon: 'Online Synced',
    others: 'Online / Paid Tier',
  },
  {
    feature: 'Bit-Perfect USB DAC & Drag Parametric EQ',
    aura: 'Android 14+ Hardware Path',
    spotify: 'Standard OS Resampled',
    jiosaavn: 'Basic System EQ',
    amazon: 'Paid Hi-Res Tier',
    others: 'Apple/Tidal Hi-Res Only',
  },
  {
    feature: 'Customizable Quick Tiles & Nothing OS Mode',
    aura: 'User Order, Count & Theme',
    spotify: 'Locked Layout',
    jiosaavn: 'Locked Layout',
    amazon: 'Locked Layout',
    others: 'Locked Layout',
  },
  {
    feature: 'Local Files + SMB / WebDAV NAS Streaming',
    aura: 'Built-In SMB & WebDAV',
    spotify: 'Basic Local Only',
    jiosaavn: 'Cloud Catalog Only',
    amazon: 'Cloud Catalog Only',
    others: 'No NAS Support',
  },
  {
    feature: 'Platforms + Regional Languages (incl. Telugu తెలుగు)',
    aura: 'Android · PC · TV + Telugu',
    spotify: 'All OS · Multi-Lang',
    jiosaavn: 'Mobile · Web · TV + Indic',
    amazon: 'All OS · Multi-Lang',
    others: 'Varies by App',
  },
];

export const FAQ_ITEMS = [
  {
    q: 'Is AuraMusic free with no ads or subscription?',
    a: 'Yes. AuraMusic is a free, open-source music player with no ads, no paywall, and no subscription required — including offline downloads, 0ms cached synced lyrics, Dual-Deck DJ Mode, Listen Together rooms, and USB DAC audio.',
  },
  {
    q: 'Who created AuraMusic?',
    a: 'AuraMusic is created and maintained by Kami Likhith (Likhith Kami). You can explore his other Android, AI, and web projects at https://devlikhith.vercel.app/ and follow development on GitHub (github.com/likhith3035/Auramusic) or Instagram (@lucky__likhith).',
  },
  {
    q: 'Where can I download the official AuraMusic APK safely?',
    a: 'Download the latest signed AuraMusic APK (and older versions) only from this official website (https://auramusic-web-psi.vercel.app/) or GitHub Releases (https://github.com/likhith3035/Auramusic/releases).',
  },
  {
    q: 'Why does AuraMusic download as an APK from GitHub instead of the Play Store?',
    a: 'AuraMusic includes system-level audio features (custom YouTube/YouTube Music stream extraction, local SMB/WebDAV network clients, Bit-Perfect USB DAC routing, custom home icon switching, and direct APK self-updates) published as signed open builds on GitHub without Play Store feature restrictions.',
  },
  {
    q: 'Which APK file should I install on my Android phone?',
    a: 'Tap "arm64-v8a APK (Recommended)" if you use any modern Android phone made in the last 7+ years—it is much smaller (~148 MB) and optimized. Only pick "Universal APK" if you have an unusual 32-bit/x86 device or aren’t sure.',
  },
  {
    q: 'Why did a shared song, playlist, or room link bring me to this website?',
    a: 'When someone shares from AuraMusic, it links to this smart portal instead of throwing you into another app. If AuraMusic is already installed, tapping the link (or "Open in AuraMusic") jumps straight into that song, playlist, artist, or party room. If you don’t have the app yet, you can grab the latest or older APK right here.',
  },
  {
    q: 'How does AuraMusic compare to Spotify, JioSaavn, or Amazon Music?',
    a: 'Unlike subscription-gated streaming apps, AuraMusic combines free ad-free playback, offline downloads, 0ms GZIP cached lyrics with translation, Bit-Perfect USB DAC routing, Dual-Deck DJ mixing, Listen Together rooms with Voice Notes, and SMB/WebDAV streaming in one app.',
  },
  {
    q: 'Do Listen Together party rooms work between Android and Desktop?',
    a: 'Yes. Both Android and Desktop apps connect to the same clock-synced party server using a 6-character code or QR scan—with synced seek/pause, live Party Chat, Voice Notes, and Soundbites.',
  },
  {
    q: 'Can I use AuraMusic offline, or stream music stored on my PC/NAS?',
    a: 'Yes. You can download tracks for offline playback (sorted cleanly into Songs, Artists, and Albums), view 0ms GZIP-cached offline lyrics, and mount SMB or WebDAV shares straight from Settings to stream local lossless files.',
  },
  {
    q: 'Is the app available in regional languages like Telugu?',
    a: 'Yes. AuraMusic includes full native localization across 15+ languages including English, Telugu (తెలుగు), Hindi (हिन्दी), Spanish, Japanese, French, German, Korean, and more—switchable anytime inside Settings.',
  },
];

export const PLATFORM_MATRIX = [
  { feature: 'Stream & Offline Library (Songs / Artists / Albums)', android: true, desktop: true, tv: true },
  { feature: 'Listen Together Synced Rooms + Voice Notes', android: true, desktop: true, tv: false },
  { feature: 'Pro Dual-Deck DJ + 3-Band Isolator EQ + XY FX', android: true, desktop: true, tv: false },
  { feature: '0ms Offline Synced Lyrics + Instant Translation', android: true, desktop: true, tv: true },
  { feature: 'USB DAC Bit-Perfect, Quick Tiles & 5 Glass Icons', android: true, desktop: false, tv: false },
  { feature: 'Celestial Weather, Streak Passport & Nothing Mode', android: true, desktop: true, tv: false },
];

export const LANGUAGES_LIST = [
  'English', 'తెలుగు (Telugu)', 'हिन्दी (Hindi)', 'Español', 'Français', 'Deutsch',
  '日本語', '한국어', 'Português', 'Italiano', 'Русский', 'العربية',
  'Türkçe', 'Bahasa', '中文',
];
