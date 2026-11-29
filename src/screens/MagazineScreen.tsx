import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowRight,
  Clock,
  ExternalLink,
  Newspaper,
  RefreshCw,
  Share2,
  Sparkles,
  WifiOff,
} from 'lucide-react';
import { VetDisclaimerBanner } from '../components/CommonComponents';
import { useParrot } from '../context/ParrotContext';
import {
  filterMagazineArticles,
  normalizeMagazineCategory,
} from '../services/magazineService';
import { MagazineArticle } from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';
import { InputSanitizer } from '../utils/sanitizer';

export const MagazineScreen: React.FC = () => {
  const { magazineState, loadDailyMagazine, showToast } = useParrot();
  const [selectedCategory, setSelectedCategory] = useState('همه');
  const [activeArticle, setActiveArticle] = useState<MagazineArticle | null>(null);

  useEffect(() => {
    if (magazineState.status === 'idle') {
      loadDailyMagazine(false);
    }
  }, [magazineState.status, loadDailyMagazine]);

  const handleShare = async (article: MagazineArticle) => {
    const shareText = `${article.titleFa}\n\n${article.summaryFa}\n\nنکته کلیدی: ${article.keyTakeawayFa}${
      article.sourceUrl ? `\nمنبع: ${article.sourceUrl}` : ''
    }`;
    if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
      try {
        await navigator.share({ title: article.titleFa, text: shareText });
        return;
      } catch {
        // Fallback to clipboard
      }
    }
    if (typeof navigator !== 'undefined' && navigator.clipboard) {
      try {
        await navigator.clipboard.writeText(shareText);
        showToast('متن خلاصه مقاله در حافظه کپی شد.');
        return;
      } catch {
        // Ignore
      }
    }
    showToast('امکان اشتراک‌گذاری در این مرورگر در دسترس نیست.');
  };

  if (activeArticle) {
    const safeUrl = InputSanitizer.isSafeHttpsUrl(activeArticle.sourceUrl)
      ? activeArticle.sourceUrl
      : null;
    return (
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <button
            type="button"
            onClick={() => setActiveArticle(null)}
            className="inline-flex items-center gap-1.5 text-xs font-bold text-[var(--primary)] hover:underline cursor-pointer"
          >
            <ArrowRight className="w-4 h-4" />
            <span>بازگشت به فهرست مقالات</span>
          </button>
          <button
            type="button"
            onClick={() => handleShare(activeArticle)}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-[var(--surface-variant)] text-xs font-bold cursor-pointer"
          >
            <Share2 className="w-3.5 h-3.5" />
            <span>اشتراک‌گذاری</span>
          </button>
        </div>

        <article className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 space-y-4">
          <div className="flex flex-wrap items-center gap-2 text-xs">
            <span className="px-2.5 py-0.5 rounded-full bg-[var(--primary-container)] text-[var(--on-primary-container)] font-bold">
              {activeArticle.categoryFa}
            </span>
            <span className="text-[var(--text-secondary)] inline-flex items-center gap-1">
              <Clock className="w-3.5 h-3.5" />
              {PersianDigits.toFaInt(activeArticle.readMinutes)} دقیقه مطالعه
            </span>
            <span className="text-[var(--text-secondary)]">
              · {JalaliUtils.formatJalali(activeArticle.publishedDateISO, 'long')}
            </span>
          </div>

          <h2 className="text-xl font-bold text-[var(--text-primary)] leading-snug">
            {activeArticle.titleFa}
          </h2>

          {activeArticle.summaryFa && (
            <div className="rounded-2xl bg-[var(--surface-variant)]/60 p-4 text-sm text-[var(--text-primary)] leading-relaxed font-medium">
              {activeArticle.summaryFa}
            </div>
          )}

          <div className="space-y-3 text-sm text-[var(--text-primary)] leading-7">
            {activeArticle.bodyParagraphs.map((para, idx) => (
              <p key={idx}>{para}</p>
            ))}
          </div>

          {activeArticle.keyTakeawayFa && (
            <div className="rounded-2xl bg-[var(--tertiary-container)]/60 border border-[var(--tertiary)]/30 p-4 space-y-1">
              <div className="text-xs font-bold text-[var(--on-tertiary-container)] flex items-center gap-1.5">
                <Sparkles className="w-4 h-4" />
                <span>نکته کلیدی و کاربردی</span>
              </div>
              <p className="text-xs text-[var(--on-tertiary-container)] leading-relaxed">
                {activeArticle.keyTakeawayFa}
              </p>
            </div>
          )}

          <div className="pt-3 border-t border-[var(--outline)]/60 flex items-center justify-between gap-3 flex-wrap text-xs text-[var(--text-secondary)]">
            <div>
              منبع: <strong>{activeArticle.sourceName}</strong>
              {activeArticle.sourceDomain ? ` (${activeArticle.sourceDomain})` : ''}
            </div>
            {safeUrl && (
              <a
                href={safeUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1 text-[var(--primary)] font-bold hover:underline"
              >
                <span>مشاهده منبع اصلی</span>
                <ExternalLink className="w-3.5 h-3.5" />
              </a>
            )}
          </div>
        </article>

        <VetDisclaimerBanner />
      </div>
    );
  }

  if (magazineState.status === 'loading') {
    return (
      <div className="space-y-3">
        {[1, 2, 3].map((n) => (
          <div
            key={n}
            className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 space-y-3 animate-shimmer-pulse"
          >
            <div className="h-4 w-24 rounded-full bg-[var(--surface-variant)]" />
            <div className="h-5 w-3/4 rounded-lg bg-[var(--surface-variant)]" />
            <div className="h-3 w-full rounded-lg bg-[var(--surface-variant)]" />
            <div className="h-3 w-2/3 rounded-lg bg-[var(--surface-variant)]" />
          </div>
        ))}
      </div>
    );
  }

  const articles =
    magazineState.status === 'success'
      ? magazineState.articles
      : magazineState.status === 'error'
        ? magazineState.cachedArticles
        : [];

  const dateISO =
    magazineState.status === 'success'
      ? magazineState.dateISO
      : magazineState.status === 'error'
        ? magazineState.cachedDateISO
        : undefined;

  const categories = useMemo(() => {
    const map = new Map<string, string>();
    for (const a of articles) {
      const norm = normalizeMagazineCategory(a.categoryFa);
      if (norm && !map.has(norm)) map.set(norm, a.categoryFa.trim());
    }
    return ['همه', ...Array.from(map.values())];
  }, [articles]);

  const filtered = useMemo(
    () => filterMagazineArticles(articles, selectedCategory),
    [articles, selectedCategory]
  );

  return (
    <div className="space-y-4">
      {magazineState.status === 'error' && (
        <div className="rounded-2xl bg-[var(--error-container)]/60 border border-[var(--error)]/40 p-4 flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5 text-xs text-[var(--on-error-container)]">
            <WifiOff className="w-4 h-4 shrink-0" />
            <span>{magazineState.message}</span>
          </div>
          <button
            type="button"
            onClick={() => loadDailyMagazine(true)}
            className="px-3 py-1.5 rounded-xl bg-[var(--surface)] text-xs font-bold shrink-0 cursor-pointer"
          >
            تلاش مجدد
          </button>
        </div>
      )}

      {magazineState.status === 'success' && magazineState.isStale && (
        <div className="rounded-2xl bg-[var(--secondary-container)]/60 border border-[var(--secondary)]/40 px-4 py-2.5 text-xs text-[var(--on-secondary-container)] flex items-center justify-between">
          <span>نمایش شماره ذخیره‌شده قبلی (حالت آفلاین)</span>
          <button
            type="button"
            onClick={() => loadDailyMagazine(true)}
            className="font-bold underline cursor-pointer"
          >
            به‌روزرسانی
          </button>
        </div>
      )}

      {articles.length === 0 && magazineState.status !== 'error' && (
        <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-6 text-center space-y-3">
          <div className="w-12 h-12 rounded-2xl bg-[var(--primary-container)] text-[var(--on-primary-container)] flex items-center justify-center mx-auto">
            <Newspaper className="w-6 h-6" />
          </div>
          <h3 className="text-base font-bold">
            {magazineState.status === 'empty'
              ? magazineState.message
              : 'شماره امروز مجله هنوز بارگذاری نشده است'}
          </h3>
          <button
            type="button"
            onClick={() => loadDailyMagazine(true)}
            className="inline-flex items-center gap-2 px-5 py-2.5 rounded-2xl bg-[var(--primary)] text-white text-xs font-bold cursor-pointer"
          >
            <RefreshCw className="w-4 h-4" />
            <span>دریافت شماره امروز</span>
          </button>
        </div>
      )}

      {articles.length > 0 && (
        <>
          {dateISO && (
            <div className="text-xs text-[var(--text-secondary)]">
              شماره {JalaliUtils.formatJalali(dateISO, 'long')} ·{' '}
              {PersianDigits.toFaInt(articles.length)} مقاله علمی
            </div>
          )}

          <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
            {categories.map((cat) => {
              const active =
                normalizeMagazineCategory(cat) === normalizeMagazineCategory(selectedCategory);
              return (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setSelectedCategory(cat)}
                  className={`px-3 py-1.5 rounded-full text-xs font-bold border whitespace-nowrap cursor-pointer ${
                    active
                      ? 'bg-[var(--primary)] text-white border-[var(--primary)]'
                      : 'bg-[var(--surface)] text-[var(--text-secondary)] border-[var(--outline)]'
                  }`}
                >
                  {cat}
                </button>
              );
            })}
          </div>

          <div className="space-y-3">
            {filtered.map((art) => (
              <button
                key={art.id}
                type="button"
                onClick={() => setActiveArticle(art)}
                className="w-full text-right rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-2 hover:border-[var(--primary)] transition cursor-pointer"
              >
                <div className="flex items-center justify-between gap-2 text-xs">
                  <span className="px-2.5 py-0.5 rounded-full bg-[var(--primary-container)] text-[var(--on-primary-container)] font-bold">
                    {art.categoryFa}
                  </span>
                  <span className="text-[var(--text-secondary)]">
                    {PersianDigits.toFaInt(art.readMinutes)} دقیقه · {art.sourceDomain || art.sourceName}
                  </span>
                </div>
                <h3 className="text-base font-bold text-[var(--text-primary)] leading-snug">
                  {art.titleFa}
                </h3>
                {art.summaryFa && (
                  <p className="text-xs text-[var(--text-secondary)] line-clamp-2 leading-relaxed">
                    {art.summaryFa}
                  </p>
                )}
              </button>
            ))}
          </div>
        </>
      )}
    </div>
  );
};
