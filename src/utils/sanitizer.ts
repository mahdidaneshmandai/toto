const ISO_DATE_REGEX = /^\d{4}-\d{2}-\d{2}$/;

function isPrivateOrLoopbackHost(host: string): boolean {
  if (host === '127.0.0.1' || host === '::1' || host === '[::1]' || host === '0.0.0.0') return true;
  const ipv4Match = host.match(/^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/);
  if (ipv4Match) {
    const parts = ipv4Match.slice(1).map((p) => Number.parseInt(p, 10));
    if (parts.length !== 4 || parts.some((p) => Number.isNaN(p) || p < 0 || p > 255)) return true;
    const [a, b] = parts;
    if (a === 10 || a === 127 || a === 0) return true;
    if (a === 169 && b === 254) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 192 && b === 168) return true;
  }
  return false;
}

export const InputSanitizer = {
  isSafeHttpsUrl(rawUrl: string | null | undefined): boolean {
    const trimmed = rawUrl?.trim();
    if (!trimmed || trimmed.length > 2048) return false;
    try {
      const parsed = new URL(trimmed);
      if (parsed.protocol.toLowerCase() !== 'https:') return false;
      const host = parsed.hostname.toLowerCase().trim();
      if (!host || host === 'localhost' || host.endsWith('.local')) return false;
      if (isPrivateOrLoopbackHost(host)) return false;
      return true;
    } catch {
      return false;
    }
  },

  isValidIsoDate(value: string | null | undefined): boolean {
    if (!value || !ISO_DATE_REGEX.test(value)) return false;
    const parts = value.split('-');
    const y = Number.parseInt(parts[0], 10);
    const m = Number.parseInt(parts[1], 10);
    const d = Number.parseInt(parts[2], 10);
    return y >= 1990 && y <= 2100 && m >= 1 && m <= 12 && d >= 1 && d <= 31;
  },

  sanitizeSingleLine(raw: string | null | undefined, maxLen = 160): string {
    if (!raw) return '';
    return raw
      .replace(/[\u0000-\u001F\u007F]/g, ' ')
      .replace(/\s+/g, ' ')
      .trim()
      .slice(0, maxLen);
  },

  sanitizeMultiline(raw: string | null | undefined, maxLen = 1000): string {
    if (!raw) return '';
    return raw
      .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, '')
      .trim()
      .slice(0, maxLen);
  },
};
