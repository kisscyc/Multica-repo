export function getSafeRedirect(search: string, fallback = '/'): string {
  const candidate = new URLSearchParams(search).get('redirect');

  if (!candidate || !candidate.startsWith('/') || candidate.startsWith('//')) {
    return fallback;
  }

  try {
    const decoded = decodeURIComponent(candidate);
    return decoded.startsWith('/') && !decoded.startsWith('//') ? decoded : fallback;
  } catch {
    return fallback;
  }
}
