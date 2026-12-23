/**
 * Pages shown without the consultant sidebar: the landing redirect, the access page, and the
 * external client and party portals, whose visitors are not staff.
 */
export function isFullWidthPage(url: string): boolean {
  return url === '/' || ['/unauthorized', '/client/', '/party/'].some(prefix => url.startsWith(prefix));
}
