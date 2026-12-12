import { fetchGitHubReleases } from '../lib/github.mjs';

export default async function handler(req, res) {
  const releases = await fetchGitHubReleases();
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  res.setHeader('Cache-Control', 'public, s-maxage=900, stale-while-revalidate=3600');
  res.statusCode = 200;
  res.end(JSON.stringify(releases));
}
