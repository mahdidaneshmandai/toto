import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  BookOpen,
  ChevronLeft,
  Crown,
  ExternalLink,
  HeartPulse,
  Newspaper,
  Search,
  Stethoscope,
} from 'lucide-react';
import { FoodStatusBadge, VetDisclaimerBanner } from '../components/CommonComponents';
import { useParrot } from '../context/ParrotContext';
import { FOODS_LIST } from '../data/foods';
import { SCIENTIFIC_SOURCES } from '../data/referenceData';
import { SPECIES_LIST, findSpeciesById } from '../data/species';
import { TOXIC_HOUSEHOLD_LIST } from '../data/toxicHousehold';
import { FOOD_CATEGORY_LABELS, FOOD_STATUS_LABELS, FoodCategory, FoodStatus } from '../types/models';
import { PersianDigits } from '../utils/persianDigits';
import { InputSanitizer } from '../utils/sanitizer';

export type GuidesInitialTab = 'species' | 'foods' | 'hazards' | 'health';

export const GuidesScreen: React.FC<{
  initialTab?: GuidesInitialTab;
  onOpenSpecies: (speciesId: string) => void;
  onOpenFood: (foodId: string) => void;
  onOpenChecklist: () => void;
  onOpenFirstAid: () => void;
  onOpenMagazine: () => void;
  onOpenSources: () => void;
  onOpenPremium: () => void;
}> = ({
  initialTab = 'species',
  onOpenSpecies,
  onOpenFood,
  onOpenChecklist,
  onOpenFirstAid,
  onOpenMagazine,
  onOpenSources,
  onOpenPremium,
}) => {
  const { settings } = useParrot();
  const [tab, setTab] = useState<GuidesInitialTab>(initialTab);
  const [foodQuery, setFoodQuery] = useState('');
  const [foodStatusFilter, setFoodStatusFilter] = useState<FoodStatus | 'ALL'>('ALL');

  const filteredFoods = useMemo(() => {
    const q = foodQuery.trim().toLowerCase();
    return FOODS_LIST.filter((f) => {
      const statusOk = foodStatusFilter === 'ALL' || f.status === foodStatusFilter;
      if (!statusOk) return false;
      if (!q) return true;
      return f.nameFa.toLowerCase().includes(q) || f.nameEn.toLowerCase().includes(q);
    });
  }, [foodQuery, foodStatusFilter]);

  const tabs: { key: GuidesInitialTab; label: string }[] = [
    { key: 'species', label: 'گونه‌ها' },
    { key: 'foods', label: 'خوراکی‌ها' },
    { key: 'hazards', label: 'خطرات خانه' },
    { key: 'health', label: 'فوریت و منابع' },
  ];

  return (
    <div className="space-y-4">
      {/* Magazine Banner */}
      <button
        type="button"
        onClick={onOpenMagazine}
        className="w-full text-right rounded-3xl bg-[var(--primary-container)]/70 border border-[var(--primary)]/30 p-4 flex items-center justify-between gap-3 hover:opacity-95 transition cursor-pointer"
      >
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-2xl bg-[var(--primary)] text-white flex items-center justify-center shrink-0">
            <Newspaper className="w-5 h-5" />
          </div>
          <div>
            <div className="text-sm font-bold text-[var(--on-primary-container)]">
              مجله روزانه طوطی‌سانان
            </div>
            <div className="text-xs text-[var(--text-secondary)]">
              ترجمه و خلاصه مقالات علمی روز دنیا درباره نگهداری و تغذیه
            </div>
          </div>
        </div>
        <ChevronLeft className="w-5 h-5 text-[var(--primary-dark)] shrink-0" />
      </button>

      {/* Tabs */}
      <div className="grid grid-cols-4 gap-1.5 p-1 rounded-2xl bg-[var(--surface-variant)]/70 border border-[var(--outline)]/50">
        {tabs.map((t) => (
          <button
            key={t.key}
            type="button"
            onClick={() => setTab(t.key)}
            className={`py-2 rounded-xl text-xs font-bold transition cursor-pointer ${
              tab === t.key
                ? 'bg-[var(--surface)] text-[var(--primary)] shadow-sm'
                : 'text-[var(--text-secondary)]'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Species Tab */}
      {tab === 'species' && (
        <div className="space-y-2.5">
          {SPECIES_LIST.map((sp) => {
            const locked = !sp.freeTier && !settings.isPremium;
            return (
              <button
                key={sp.id}
                type="button"
                onClick={() => (locked ? onOpenPremium() : onOpenSpecies(sp.id))}
                className="w-full text-right rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3 hover:border-[var(--primary)] transition cursor-pointer"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="text-sm font-bold text-[var(--text-primary)]">{sp.nameFa}</span>
                    {locked && <Crown className="w-3.5 h-3.5 text-[var(--secondary)] shrink-0" />}
                  </div>
                  <div className="text-xs text-[var(--text-secondary)] mt-0.5">
                    {sp.nameEn} · وزن سالم {PersianDigits.toFaInt(sp.weightRange[0])} تا{' '}
                    {PersianDigits.toFaInt(sp.weightRange[1])} گرم · طول عمر {sp.lifespanYears}
                  </div>
                </div>
                <ChevronLeft className="w-4 h-4 text-[var(--text-secondary)] shrink-0" />
              </button>
            );
          })}
        </div>
      )}

      {/* Foods Tab */}
      {tab === 'foods' && (
        <div className="space-y-3">
          <div className="relative">
            <Search className="w-4 h-4 text-[var(--text-secondary)] absolute right-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={foodQuery}
              onChange={(e) => setFoodQuery(e.target.value)}
              placeholder="جستجوی نام غذا (مثلاً آووکادو، سیب، بادام)..."
              className="w-full pr-10 pl-4 py-2.5 rounded-2xl bg-[var(--surface)] border border-[var(--outline)] text-sm text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
            />
          </div>

          <div className="flex items-center gap-1.5 flex-wrap">
            {(['ALL', FoodStatus.SAFE, FoodStatus.CAUTION, FoodStatus.TOXIC] as const).map(
              (st) => (
                <button
                  key={st}
                  type="button"
                  onClick={() => setFoodStatusFilter(st)}
                  className={`px-3 py-1.5 rounded-full text-xs font-bold border transition cursor-pointer ${
                    foodStatusFilter === st
                      ? 'bg-[var(--primary)] text-white border-[var(--primary)]'
                      : 'bg-[var(--surface)] text-[var(--text-secondary)] border-[var(--outline)]'
                  }`}
                >
                  {st === 'ALL' ? 'همه' : FOOD_STATUS_LABELS[st]}
                </button>
              )
            )}
          </div>

          <div className="space-y-2">
            {filteredFoods.map((food) => {
              const locked = !food.freeTier && !settings.isPremium;
              return (
                <button
                  key={food.id}
                  type="button"
                  onClick={() => (locked ? onOpenPremium() : onOpenFood(food.id))}
                  className="w-full text-right rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-3.5 flex items-center justify-between gap-3 hover:border-[var(--primary)] transition cursor-pointer"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2 flex-wrap">
                      <span className="text-sm font-bold text-[var(--text-primary)]">
                        {food.nameFa}
                      </span>
                      <span className="text-[11px] text-[var(--text-secondary)]">
                        ({FOOD_CATEGORY_LABELS[food.category as FoodCategory]})
                      </span>
                      {locked && <Crown className="w-3.5 h-3.5 text-[var(--secondary)]" />}
                    </div>
                    <div className="text-xs text-[var(--text-secondary)] truncate mt-0.5">
                      {locked ? 'در نسخه کامل باز می‌شود' : food.reason}
                    </div>
                  </div>
                  <FoodStatusBadge status={food.status} />
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* Household Hazards Tab */}
      {tab === 'hazards' && (
        <div className="space-y-3">
          {TOXIC_HOUSEHOLD_LIST.map((haz) => (
            <div
              key={haz.id}
              className={`rounded-2xl border p-4 space-y-2 ${
                haz.severity === FoodStatus.TOXIC
                  ? 'bg-[var(--error-container)]/35 border-[var(--error)]/40'
                  : 'bg-[var(--secondary-container)]/35 border-[var(--secondary)]/40'
              }`}
            >
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <AlertTriangle
                    className={`w-4 h-4 shrink-0 ${
                      haz.severity === FoodStatus.TOXIC
                        ? 'text-[var(--error)]'
                        : 'text-[var(--secondary)]'
                    }`}
                  />
                  <h4 className="text-sm font-bold text-[var(--text-primary)]">{haz.titleFa}</h4>
                </div>
                <FoodStatusBadge status={haz.severity} />
              </div>
              <p className="text-xs text-[var(--text-primary)] leading-relaxed">{haz.description}</p>
              <div className="text-xs font-semibold text-[var(--primary-dark)] bg-[var(--surface)]/80 rounded-xl p-2.5">
                پیشگیری: {haz.prevention}
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Health & Sources Tab */}
      {tab === 'health' && (
        <div className="space-y-3">
          <button
            type="button"
            onClick={onOpenChecklist}
            className="w-full text-right rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3 hover:border-[var(--primary)] cursor-pointer"
          >
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-[var(--error-container)] text-[var(--error)] flex items-center justify-center">
                <Stethoscope className="w-5 h-5" />
              </div>
              <div>
                <div className="text-sm font-bold">چک‌لیست تشخیص علائم بیماری</div>
                <div className="text-xs text-[var(--text-secondary)]">
                  ارزیابی ۱۴ نشانه بالینی و سطح فوریت مراجعه به دامپزشک
                </div>
              </div>
            </div>
            <ChevronLeft className="w-4 h-4 text-[var(--text-secondary)]" />
          </button>

          <button
            type="button"
            onClick={onOpenFirstAid}
            className="w-full text-right rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3 hover:border-[var(--primary)] cursor-pointer"
          >
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-[var(--secondary-container)] text-[var(--on-secondary-container)] flex items-center justify-center">
                <HeartPulse className="w-5 h-5" />
              </div>
              <div>
                <div className="text-sm font-bold">کمک‌های اولیه اورژانسی پرندگان</div>
                <div className="text-xs text-[var(--text-secondary)]">
                  اقدامات فوری در خونریزی، مسمومیت، گرمازدگی، دود تفلون و...
                </div>
              </div>
            </div>
            <ChevronLeft className="w-4 h-4 text-[var(--text-secondary)]" />
          </button>

          <button
            type="button"
            onClick={onOpenSources}
            className="w-full text-right rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3 hover:border-[var(--primary)] cursor-pointer"
          >
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-[var(--primary-container)] text-[var(--on-primary-container)] flex items-center justify-center">
                <BookOpen className="w-5 h-5" />
              </div>
              <div>
                <div className="text-sm font-bold">منابع علمی و دامپزشکی</div>
                <div className="text-xs text-[var(--text-secondary)]">
                  آشنایی با پایگاه‌های مرجع علمی طوطی‌یار (AAV، Lafeber، WPT...)
                </div>
              </div>
            </div>
            <ChevronLeft className="w-4 h-4 text-[var(--text-secondary)]" />
          </button>

          <VetDisclaimerBanner />
        </div>
      )}
    </div>
  );
};

export const SpeciesDetailScreen: React.FC<{ speciesId: string }> = ({ speciesId }) => {
  const sp = findSpeciesById(speciesId);
  if (!sp) {
    return (
      <div className="p-6 text-center text-sm text-[var(--text-secondary)]">گونه یافت نشد.</div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 space-y-2">
        <h2 className="text-xl font-bold text-[var(--text-primary)]">{sp.nameFa}</h2>
        <div className="text-xs font-semibold text-[var(--primary)]">{sp.nameEn}</div>
        <p className="text-sm text-[var(--text-secondary)] leading-relaxed pt-1">{sp.temperament}</p>
      </div>

      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 grid grid-cols-2 gap-3 text-xs">
        <div>
          <span className="text-[var(--text-secondary)]">وزن سالم:</span>
          <div className="font-bold mt-0.5">
            {PersianDigits.toFaInt(sp.weightRange[0])} تا {PersianDigits.toFaInt(sp.weightRange[1])}{' '}
            گرم
          </div>
        </div>
        <div>
          <span className="text-[var(--text-secondary)]">طول عمر:</span>
          <div className="font-bold mt-0.5">{sp.lifespanYears}</div>
        </div>
        <div>
          <span className="text-[var(--text-secondary)]">ابعاد جثه:</span>
          <div className="font-bold mt-0.5">{sp.sizeCm}</div>
        </div>
        <div>
          <span className="text-[var(--text-secondary)]">خواب شبانه:</span>
          <div className="font-bold mt-0.5">{sp.sleepHours}</div>
        </div>
        <div className="col-span-2">
          <span className="text-[var(--text-secondary)]">حداقل ابعاد قفس:</span>
          <div className="font-bold mt-0.5">{sp.minCageSizeCm}</div>
        </div>
        <div className="col-span-2">
          <span className="text-[var(--text-secondary)]">دمای مطلوب:</span>
          <div className="font-bold mt-0.5">{sp.temperatureC}</div>
        </div>
      </div>

      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-2">
        <h3 className="text-sm font-bold text-[var(--text-primary)]">ترکیب پیشنهادی جیره روزانه</h3>
        <div className="grid grid-cols-5 gap-1.5 text-center text-[11px]">
          <div className="rounded-xl bg-[var(--primary-container)]/60 p-2">
            <div className="font-bold">{PersianDigits.toFaInt(sp.dietPercent.pellets)}٪</div>
            <div>پلت</div>
          </div>
          <div className="rounded-xl bg-[var(--tertiary-container)]/60 p-2">
            <div className="font-bold">{PersianDigits.toFaInt(sp.dietPercent.vegetables)}٪</div>
            <div>سبزی</div>
          </div>
          <div className="rounded-xl bg-[var(--secondary-container)]/60 p-2">
            <div className="font-bold">{PersianDigits.toFaInt(sp.dietPercent.fruit)}٪</div>
            <div>میوه</div>
          </div>
          <div className="rounded-xl bg-[var(--surface-variant)] p-2">
            <div className="font-bold">{PersianDigits.toFaInt(sp.dietPercent.seeds)}٪</div>
            <div>دانه</div>
          </div>
          <div className="rounded-xl bg-[var(--surface-variant)] p-2">
            <div className="font-bold">{PersianDigits.toFaInt(sp.dietPercent.treats)}٪</div>
            <div>تشویقی</div>
          </div>
        </div>
        <p className="text-xs text-[var(--text-secondary)] leading-relaxed pt-1">{sp.dietNotes}</p>
      </div>

      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-2">
        <h3 className="text-sm font-bold text-[var(--text-primary)]">بیماری‌های شایع</h3>
        <ul className="list-disc pr-5 space-y-1 text-xs text-[var(--text-secondary)]">
          {sp.commonDiseases.map((d) => (
            <li key={d}>{d}</li>
          ))}
        </ul>
      </div>

      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-2">
        <h3 className="text-sm font-bold text-[var(--text-primary)]">غنی‌سازی محیط و نکات طلایی</h3>
        <ul className="list-disc pr-5 space-y-1 text-xs text-[var(--text-secondary)]">
          {[...sp.enrichment, ...sp.careTips].map((tip) => (
            <li key={tip}>{tip}</li>
          ))}
        </ul>
      </div>

      <VetDisclaimerBanner />
    </div>
  );
};

export const FoodDetailScreen: React.FC<{ foodId: string }> = ({ foodId }) => {
  const food = FOODS_LIST.find((f) => f.id === foodId);
  if (!food) {
    return (
      <div className="p-6 text-center text-sm text-[var(--text-secondary)]">خوراکی یافت نشد.</div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 space-y-3">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h2 className="text-xl font-bold text-[var(--text-primary)]">{food.nameFa}</h2>
            <div className="text-xs text-[var(--text-secondary)] mt-0.5">
              {food.nameEn} · {FOOD_CATEGORY_LABELS[food.category]}
            </div>
          </div>
          <FoodStatusBadge status={food.status} />
        </div>

        <div className="rounded-2xl bg-[var(--surface-variant)]/60 p-4 text-sm text-[var(--text-primary)] leading-relaxed">
          {food.reason}
        </div>

        {food.servingTip && (
          <div className="rounded-2xl bg-[var(--primary-container)]/45 border border-[var(--primary)]/25 p-4 text-xs text-[var(--on-primary-container)] leading-relaxed">
            <strong>نکته مصرف:</strong> {food.servingTip}
          </div>
        )}
      </div>

      <VetDisclaimerBanner />
    </div>
  );
};

export const ScientificSourcesScreen: React.FC = () => (
  <div className="space-y-3">
    <VetDisclaimerBanner text="اطلاعات علمی طوطی‌یار با تکیه بر منابع بین‌المللی دامپزشکی پرندگان تدوین شده و جایگزین معاینه تخصصی نیست." />

    {SCIENTIFIC_SOURCES.map((src) => {
      const safe = InputSanitizer.isSafeHttpsUrl(src.url);
      return (
        <div
          key={src.id}
          className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-2"
        >
          <div className="flex items-start justify-between gap-2">
            <div>
              <h3 className="text-sm font-bold text-[var(--text-primary)]">{src.name}</h3>
              <div className="text-xs text-[var(--primary)]">{src.domain}</div>
            </div>
            {safe && (
              <a
                href={src.url}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-[var(--primary-container)] text-[var(--on-primary-container)] text-xs font-bold hover:opacity-90"
              >
                <span>مشاهده</span>
                <ExternalLink className="w-3.5 h-3.5" />
              </a>
            )}
          </div>
          <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
            {src.descriptionFa}
          </p>
        </div>
      );
    })}
  </div>
);
