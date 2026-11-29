import { MagazineArticle, MagazineUiState } from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { InputSanitizer } from '../utils/sanitizer';

export const MAGAZINE_BASE_URL = 'https://elara.addresskekey.workers.dev';
const MAGAZINE_CACHE_KEY = 'parrotyar_magazine_cache_v1';
const REQUEST_TIMEOUT_MS = 20_000;
const RETRY_DELAY_MS = 2_000;
const DEFAULT_RETRY_AFTER_SEC = 30;

interface CachedMagazinePayload {
  dateISO: string;
  jsonPayload: string;
  updatedAt: number;
}

interface CooldownEntry {
  untilMs: number;
  statusCode: number;
  messageFa: string;
}

const cooldowns = new Map<string, CooldownEntry>();
const DEFAULT_CACHE_KEY = 'default';

export function normalizeMagazineCategory(raw: string): string {
  return raw
    .trim()
    .replace(/\u200C/g, ' ')
    .replace(/ي/g, 'ی')
    .replace(/ى/g, 'ی')
    .replace(/ك/g, 'ک')
    .replace(/\s+/g, ' ')
    .trim();
}

export function filterMagazineArticles(
  articles: MagazineArticle[],
  selectedCategory: string
): MagazineArticle[] {
  if (selectedCategory === 'همه') return articles;
  const target = normalizeMagazineCategory(selectedCategory);
  return articles.filter((a) => normalizeMagazineCategory(a.categoryFa) === target);
}

function parseArticlesJson(jsonString: string, dateISO: string): MagazineArticle[] {
  const root = JSON.parse(jsonString) as Record<string, unknown>;
  const arr = Array.isArray(root.articles) ? root.articles : [];
  const results: MagazineArticle[] = [];

  arr.forEach((raw, idx) => {
    if (!raw || typeof raw !== 'object') return;
    const o = raw as Record<string, unknown>;
    const title = typeof o.titleFa === 'string' ? o.titleFa.trim() : '';
    if (!title) return;

    const bodyParagraphs = Array.isArray(o.bodyParagraphs)
      ? o.bodyParagraphs
          .map((p) => (typeof p === 'string' ? p.trim() : ''))
          .filter((p) => p.length > 0)
      : [];

    const rawUrl = typeof o.sourceUrl === 'string' ? o.sourceUrl.trim() : '';
    const safeSourceUrl = InputSanitizer.isSafeHttpsUrl(rawUrl) ? rawUrl : null;

    const rawMinutes = typeof o.readMinutes === 'number' ? o.readMinutes : 4;
    const readMinutes = Math.min(30, Math.max(1, Math.trunc(rawMinutes)));

    results.push({
      id:
        typeof o.id === 'string' && o.id.trim() ? o.id.trim() : `mag_${dateISO}_${idx}`,
      titleFa: title,
      categoryFa:
        typeof o.categoryFa === 'string' && o.categoryFa.trim()
          ? o.categoryFa.trim()
          : 'دانش طوطی‌شناسی',
      sourceName:
        typeof o.sourceName === 'string' && o.sourceName.trim()
          ? o.sourceName.trim()
          : 'منبع علمی معتبر',
      sourceDomain: typeof o.sourceDomain === 'string' ? o.sourceDomain.trim() : '',
      sourceUrl: safeSourceUrl,
      originalTitle:
        typeof o.originalTitle === 'string' && o.originalTitle.trim()
          ? o.originalTitle.trim()
          : null,
      readMinutes,
      summaryFa: typeof o.summaryFa === 'string' ? o.summaryFa.trim() : '',
      bodyParagraphs,
      keyTakeawayFa: typeof o.keyTakeawayFa === 'string' ? o.keyTakeawayFa.trim() : '',
      publishedDateISO: dateISO,
    });
  });

  return results;
}

function getCachedEdition(): { dateISO: string; articles: MagazineArticle[] } | null {
  try {
    const raw = localStorage.getItem(MAGAZINE_CACHE_KEY);
    if (!raw) return null;
    const entry = JSON.parse(raw) as CachedMagazinePayload;
    if (!entry.jsonPayload || !entry.dateISO) return null;
    const articles = parseArticlesJson(entry.jsonPayload, entry.dateISO);
    if (articles.length === 0) return null;
    return { dateISO: entry.dateISO, articles };
  } catch {
    return null;
  }
}

function saveCachedEdition(dateISO: string, jsonPayload: string): void {
  try {
    const payload: CachedMagazinePayload = {
      dateISO,
      jsonPayload,
      updatedAt: Date.now(),
    };
    localStorage.setItem(MAGAZINE_CACHE_KEY, JSON.stringify(payload));
  } catch {
    // Ignore quota errors
  }
}

function parseServerError(body: string): string | null {
  if (!body || !body.trim()) return null;
  try {
    const obj = JSON.parse(body) as Record<string, unknown>;
    return typeof obj.error === 'string' && obj.error.trim() ? obj.error.trim() : null;
  } catch {
    return null;
  }
}

function parseRetryAfterSeconds(rawHeader: string | null): number {
  if (!rawHeader) return DEFAULT_RETRY_AFTER_SEC;
  const parsed = Number.parseInt(rawHeader.trim(), 10);
  if (!Number.isFinite(parsed)) return DEFAULT_RETRY_AFTER_SEC;
  return Math.min(3600, Math.max(1, parsed));
}

async function fetchWithTimeout(
  url: string,
  timeoutMs: number
): Promise<{ status: number; body: string; headers: Headers } | null> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(url, {
      method: 'GET',
      headers: { Accept: 'application/json' },
      signal: controller.signal,
    });
    const body = await res.text();
    return { status: res.status, body, headers: res.headers };
  } catch {
    return null;
  } finally {
    clearTimeout(timer);
  }
}

async function executeWithSingleRetry(
  url: string
): Promise<{ status: number; body: string; headers: Headers } | null> {
  for (let attempt = 0; attempt < 2; attempt++) {
    const res = await fetchWithTimeout(url, REQUEST_TIMEOUT_MS);
    if (res && !(res.status >= 500 && res.status <= 599 && res.status !== 503)) {
      return res;
    }
    if (attempt === 0) {
      await new Promise((r) => setTimeout(r, RETRY_DELAY_MS));
    }
  }
  return null;
}

export const MagazineService = {
  getCachedState(): MagazineUiState | null {
    const cached = getCachedEdition();
    if (!cached) return null;
    return {
      status: 'success',
      articles: cached.articles,
      dateISO: cached.dateISO,
      fromCache: true,
      isStale: cached.dateISO !== JalaliUtils.todayISO(),
    };
  },

  async fetchDailyMagazine(forceRefresh = false): Promise<MagazineUiState> {
    const todayISO = JalaliUtils.todayISO();
    const cached = getCachedEdition();

    if (!forceRefresh && cached && cached.dateISO === todayISO) {
      return {
        status: 'success',
        articles: cached.articles,
        dateISO: cached.dateISO,
        fromCache: true,
        isStale: false,
      };
    }

    const cooldown = cooldowns.get(DEFAULT_CACHE_KEY);
    if (cooldown && Date.now() < cooldown.untilMs) {
      if (cooldown.statusCode === 503 && !cached) {
        return { status: 'empty', message: 'مجله در حال آماده‌سازی است' };
      }
      return {
        status: 'error',
        message: cooldown.messageFa,
        cachedArticles: cached?.articles ?? [],
        cachedDateISO: cached?.dateISO,
      };
    }

    const requestUrl = `${MAGAZINE_BASE_URL}/daily?date=${encodeURIComponent(todayISO)}`;
    const response = await executeWithSingleRetry(requestUrl);

    if (!response) {
      if (cached) {
        return {
          status: 'success',
          articles: cached.articles,
          dateISO: cached.dateISO,
          fromCache: true,
          isStale: true,
        };
      }
      return {
        status: 'error',
        message: 'اتصال اینترنت برقرار نشد. لطفاً پس از اتصال دوباره تلاش کنید.',
        cachedArticles: [],
      };
    }

    const code = response.status;

    if (code === 503) {
      const waitSec = parseRetryAfterSeconds(response.headers.get('Retry-After'));
      const msg = parseServerError(response.body) ?? 'شماره امروز مجله در حال آماده‌سازی است.';
      cooldowns.set(DEFAULT_CACHE_KEY, {
        untilMs: Date.now() + waitSec * 1000,
        statusCode: 503,
        messageFa: msg,
      });
      if (cached) {
        return {
          status: 'error',
          message: msg,
          cachedArticles: cached.articles,
          cachedDateISO: cached.dateISO,
        };
      }
      return { status: 'empty', message: 'مجله در حال آماده‌سازی است' };
    }

    if (code === 429) {
      const waitSec = parseRetryAfterSeconds(response.headers.get('Retry-After'));
      const msg =
        parseServerError(response.body) ??
        'تعداد درخواست‌ها بیش از حد مجاز است. لطفاً دقایقی دیگر دوباره تلاش کنید.';
      cooldowns.set(DEFAULT_CACHE_KEY, {
        untilMs: Date.now() + waitSec * 1000,
        statusCode: 429,
        messageFa: msg,
      });
      return {
        status: 'error',
        message: msg,
        cachedArticles: cached?.articles ?? [],
        cachedDateISO: cached?.dateISO,
      };
    }

    if (code >= 500 && code <= 599) {
      if (cached) {
        return {
          status: 'success',
          articles: cached.articles,
          dateISO: cached.dateISO,
          fromCache: true,
          isStale: true,
        };
      }
      return { status: 'empty', message: 'مجله در حال آماده‌سازی است' };
    }

    if (code < 200 || code > 299) {
      const msg = parseServerError(response.body) ?? 'امکان دریافت شماره امروز مجله وجود نداشت.';
      if (cached) {
        return {
          status: 'error',
          message: msg,
          cachedArticles: cached.articles,
          cachedDateISO: cached.dateISO,
        };
      }
      return { status: 'empty', message: 'مجله در حال آماده‌سازی است' };
    }

    let root: Record<string, unknown> | null = null;
    try {
      root = JSON.parse(response.body) as Record<string, unknown>;
    } catch {
      root = null;
    }

    if (!root) {
      if (cached) {
        return {
          status: 'success',
          articles: cached.articles,
          dateISO: cached.dateISO,
          fromCache: true,
          isStale: true,
        };
      }
      return { status: 'empty', message: 'مجله در حال آماده‌سازی است' };
    }

    if (root.ok === false) {
      const msg =
        typeof root.error === 'string' && root.error.trim()
          ? root.error.trim()
          : 'مجله در حال آماده‌سازی است';
      if (cached) {
        return {
          status: 'error',
          message: msg,
          cachedArticles: cached.articles,
          cachedDateISO: cached.dateISO,
        };
      }
      return { status: 'empty', message: msg };
    }

    const editionDate =
      typeof root.dateISO === 'string' && root.dateISO.trim() ? root.dateISO.trim() : todayISO;
    const articles = parseArticlesJson(response.body, editionDate);

    if (articles.length === 0) {
      if (cached) {
        return {
          status: 'success',
          articles: cached.articles,
          dateISO: cached.dateISO,
          fromCache: true,
          isStale: true,
        };
      }
      return { status: 'empty', message: 'مجله در حال آماده‌سازی است' };
    }

    const xCache = (response.headers.get('X-Cache') ?? '').trim().toUpperCase();
    const isStale = xCache === 'STALE';

    saveCachedEdition(editionDate, response.body);
    cooldowns.delete(DEFAULT_CACHE_KEY);

    return {
      status: 'success',
      articles,
      dateISO: editionDate,
      fromCache: false,
      isStale,
    };
  },
};
