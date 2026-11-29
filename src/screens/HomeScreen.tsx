import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Check,
  ChevronLeft,
  Flame,
  Newspaper,
  Plus,
  Scale,
  Stethoscope,
  Utensils,
} from 'lucide-react';
import {
  BirdAvatar,
  EmptyStateCard,
  SectionHeader,
  SummaryPill,
  TodayOccurrenceRow,
  VetTriageAlertCard,
} from '../components/CommonComponents';
import { ParrotFootIcon } from '../components/Icons';
import { JalaliDateField } from '../components/JalaliDateField';
import { useParrot } from '../context/ParrotContext';
import { findSpeciesById } from '../data/species';
import { WeightService } from '../services/weightService';
import {
  CARE_TYPE_META,
  CareType,
  OccurrenceState,
  WeightAlertLevel,
} from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

interface HomeScreenProps {
  onOpenBirdDetail: (birdId: string) => void;
  onAddBird: () => void;
  onOpenGuidesFood: () => void;
  onOpenChecklist: () => void;
  onOpenReminders: () => void;
  onOpenMagazine: () => void;
}

export const HomeScreen: React.FC<HomeScreenProps> = ({
  onOpenBirdDetail,
  onAddBird,
  onOpenGuidesFood,
  onOpenChecklist,
  onOpenReminders,
  onOpenMagazine,
}) => {
  const {
    db,
    selectedBird,
    todayOccurrences,
    careStreak,
    magazineState,
    markOccurrenceDone,
    snoozeOccurrence,
    saveWeight,
    toggleCareLog,
    loadDemoData,
    showToast,
  } = useParrot();

  const [showWeightModal, setShowWeightModal] = useState(false);
  const [weightGramsInput, setWeightGramsInput] = useState('');
  const [weightDateISO, setWeightDateISO] = useState(JalaliUtils.todayISO());
  const [weightNote, setWeightNote] = useState('');
  const [weightError, setWeightError] = useState<string | null>(null);

  const todayISO = JalaliUtils.todayISO();

  const birdWeights = useMemo(
    () => (selectedBird ? db.weights.filter((w) => w.birdId === selectedBird.id) : []),
    [db.weights, selectedBird]
  );

  const weightStats = useMemo(() => WeightService.computeStats(birdWeights), [birdWeights]);

  const todayCareLogs = useMemo(
    () =>
      selectedBird
        ? db.careLogs.filter((c) => c.birdId === selectedBird.id && c.date === todayISO)
        : [],
    [db.careLogs, selectedBird, todayISO]
  );

  const openQuickWeight = () => {
    if (!selectedBird) {
      onAddBird();
      return;
    }
    setWeightGramsInput(
      weightStats.latestGrams !== null ? String(weightStats.latestGrams) : ''
    );
    setWeightDateISO(todayISO);
    setWeightNote('');
    setWeightError(null);
    setShowWeightModal(true);
  };

  const handleSaveWeight = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedBird) return;
    const normalized = PersianDigits.toEn(weightGramsInput).trim();
    const grams = Number.parseFloat(normalized);
    if (!Number.isFinite(grams) || grams < 10 || grams > 2500) {
      setWeightError('وزن معتبر بین ۱۰ تا ۲۵۰۰ گرم وارد کنید.');
      return;
    }
    const existingSameDay = db.weights.find(
      (w) => w.birdId === selectedBird.id && w.date === weightDateISO
    );
    saveWeight(
      {
        birdId: selectedBird.id,
        grams,
        date: weightDateISO,
        note: weightNote.trim() || null,
      },
      existingSameDay?.id ?? null
    );
    showToast('وزن با موفقیت ثبت شد.');
    setShowWeightModal(false);
  };

  const pendingOccurrences = todayOccurrences.filter((o) => o.state !== OccurrenceState.DONE);
  const displayedOccurrences = todayOccurrences.slice(0, 3);
  const species = selectedBird ? findSpeciesById(selectedBird.speciesId) : undefined;

  const latestMagArticle =
    magazineState.status === 'success' && magazineState.articles.length > 0
      ? magazineState.articles[0]
      : null;

  return (
    <div className="space-y-4">
      {/* Greeting & Active Bird Header */}
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3">
        <div className="flex items-center gap-3 min-w-0">
          <BirdAvatar bird={selectedBird} sizeClass="w-12 h-12" iconClass="w-6 h-6" />
          <div className="min-w-0">
            <div className="text-xs text-[var(--text-secondary)]">
              امروز · {JalaliUtils.formatJalali(todayISO, 'long')}
            </div>
            <h2 className="text-base font-bold text-[var(--text-primary)] truncate mt-0.5">
              {selectedBird ? `سلام! حال ${selectedBird.name} چطوره؟` : 'خوش آمدید به طوطی‌یار'}
            </h2>
            {selectedBird && species && (
              <div className="text-xs text-[var(--text-secondary)] truncate">
                {species.nameFa} · سن: {JalaliUtils.ageText(selectedBird.birthday)}
              </div>
            )}
          </div>
        </div>

        {selectedBird && (
          <button
            type="button"
            onClick={() => onOpenBirdDetail(selectedBird.id)}
            className="px-3 py-2 rounded-xl bg-[var(--primary-container)] text-[var(--on-primary-container)] text-xs font-bold flex items-center gap-1 shrink-0 hover:opacity-90 cursor-pointer"
          >
            <span>پرونده</span>
            <ArrowLeft className="w-3.5 h-3.5" />
          </button>
        )}
      </div>

      {/* Empty Bird Onboarding Prompt */}
      {!selectedBird && (
        <EmptyStateCard
          icon={<ParrotFootIcon className="w-6 h-6" />}
          title="هنوز پرنده‌ای ثبت نکرده‌اید"
          subtitle="پروفایل اولین طوطی خود را بسازید یا با داده نمونه محیط برنامه را امتحان کنید."
          buttonText="افزودن اولین پرنده"
          onAction={onAddBird}
        />
      )}

      {!selectedBird && (
        <button
          type="button"
          onClick={() => {
            loadDemoData(true);
            showToast('داده‌های نمونه (کیوی و سبزی) بارگذاری شد.');
          }}
          className="w-full py-3 rounded-2xl border border-[var(--outline)] bg-[var(--surface)] text-sm font-semibold text-[var(--primary)] hover:bg-[var(--surface-variant)] transition cursor-pointer"
        >
          بارگذاری داده‌های نمونه (کیوی و سبزی)
        </button>
      )}

      {/* Weight Drop Alert if Active */}
      {weightStats.alert && (
        <VetTriageAlertCard
          title="هشدار پایش وزن"
          message={weightStats.alert.messageFa}
          urgent={weightStats.alert.level === WeightAlertLevel.URGENT_RED}
          onOpenChecklist={onOpenChecklist}
        />
      )}

      {/* One Row of Summary Tiles */}
      {selectedBird && (
        <div className="grid grid-cols-3 gap-2.5">
          <SummaryPill
            label="آخرین وزن"
            value={
              weightStats.latestGrams !== null
                ? `${PersianDigits.toFa(weightStats.latestGrams, 1)} گرم`
                : 'ثبت نشده'
            }
            tone={
              weightStats.alert?.level === WeightAlertLevel.URGENT_RED
                ? 'error'
                : weightStats.alert?.level === WeightAlertLevel.WARNING_YELLOW
                  ? 'secondary'
                  : 'primary'
            }
          />
          <SummaryPill
            label="یادآور باقی‌مانده"
            value={`${PersianDigits.toFaInt(pendingOccurrences.length)} مورد`}
            tone={pendingOccurrences.length > 0 ? 'secondary' : 'tertiary'}
          />
          <SummaryPill
            label="تداوم مراقبت"
            value={`${PersianDigits.toFaInt(careStreak)} روز`}
            tone="tertiary"
          />
        </div>
      )}

      {/* Today's Reminders (max 3 + "مشاهده همه") */}
      <div>
        <SectionHeader
          title="یادآورهای امروز"
          actionLabel={todayOccurrences.length > 0 ? 'مشاهده همه' : undefined}
          onAction={onOpenReminders}
        />
        {displayedOccurrences.length === 0 ? (
          <div className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 text-center text-xs text-[var(--text-secondary)]">
            برای امروز یادآوری تنظیم نشده است.{' '}
            <button
              type="button"
              onClick={onOpenReminders}
              className="text-[var(--primary)] font-bold hover:underline cursor-pointer"
            >
              مدیریت یادآورها
            </button>
          </div>
        ) : (
          <div className="space-y-2.5">
            {displayedOccurrences.map((occ) => {
              const bName = occ.birdId
                ? db.birds.find((b) => b.id === occ.birdId)?.name ?? null
                : null;
              return (
                <TodayOccurrenceRow
                  key={occ.id}
                  occurrence={occ}
                  birdName={bName}
                  onToggleDone={() => markOccurrenceDone(occ)}
                  onSnooze={(mins) => snoozeOccurrence(occ, mins)}
                />
              );
            })}
          </div>
        )}
      </div>

      {/* Quick Actions & Today's Care Toggles */}
      {selectedBird && (
        <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-sm font-bold text-[var(--text-primary)]">ثبت سریع امروز</span>
            <button
              type="button"
              onClick={openQuickWeight}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-[var(--primary)] text-white text-xs font-bold hover:opacity-90 cursor-pointer"
            >
              <Scale className="w-3.5 h-3.5" />
              <span>ثبت وزن</span>
            </button>
          </div>

          <div className="grid grid-cols-3 gap-2">
            {[CareType.FED, CareType.WATER, CareType.OUT_OF_CAGE].map((cType) => {
              const logged = todayCareLogs.some((c) => c.type === cType);
              return (
                <button
                  key={cType}
                  type="button"
                  onClick={() => {
                    const msg = toggleCareLog(selectedBird.id, todayISO, cType);
                    showToast(msg);
                  }}
                  className={`py-2.5 px-2 rounded-2xl border text-xs font-bold flex items-center justify-center gap-1.5 transition cursor-pointer ${
                    logged
                      ? 'bg-[var(--tertiary-container)] border-[var(--tertiary)]/50 text-[var(--on-tertiary-container)]'
                      : 'bg-[var(--surface-variant)]/50 border-[var(--outline)] text-[var(--text-primary)]'
                  }`}
                >
                  {logged && <Check className="w-3.5 h-3.5 shrink-0" />}
                  <span className="truncate">{CARE_TYPE_META[cType].labelFa}</span>
                </button>
              );
            })}
          </div>

          <div className="grid grid-cols-2 gap-2 pt-1">
            <button
              type="button"
              onClick={onOpenGuidesFood}
              className="py-2.5 px-3 rounded-2xl bg-[var(--surface-variant)]/70 text-[var(--text-primary)] text-xs font-bold flex items-center justify-center gap-2 hover:bg-[var(--surface-variant)] cursor-pointer"
            >
              <Utensils className="w-4 h-4 text-[var(--primary)]" />
              <span>این غذا مجازه؟</span>
            </button>
            <button
              type="button"
              onClick={onOpenChecklist}
              className="py-2.5 px-3 rounded-2xl bg-[var(--error-container)]/60 text-[var(--on-error-container)] text-xs font-bold flex items-center justify-center gap-2 hover:opacity-90 cursor-pointer"
            >
              <Stethoscope className="w-4 h-4 text-[var(--error)]" />
              <span>بررسی علائم بیماری</span>
            </button>
          </div>
        </div>
      )}

      {/* Magazine Teaser */}
      <button
        type="button"
        onClick={onOpenMagazine}
        className="w-full text-right rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3 hover:border-[var(--primary)] transition cursor-pointer"
      >
        <div className="flex items-center gap-3 min-w-0">
          <div className="w-11 h-11 rounded-2xl bg-[var(--primary-container)] text-[var(--on-primary-container)] flex items-center justify-center shrink-0">
            <Newspaper className="w-5 h-5" />
          </div>
          <div className="min-w-0">
            <div className="text-xs font-bold text-[var(--primary)] flex items-center gap-1">
              <Flame className="w-3.5 h-3.5" />
              <span>مجله روزانه طوطی‌سانان</span>
            </div>
            <div className="text-sm font-bold text-[var(--text-primary)] truncate mt-0.5">
              {latestMagArticle
                ? latestMagArticle.titleFa
                : 'مطالعه مقالات علمی روزانه نگهداری و رفتارشناسی'}
            </div>
          </div>
        </div>
        <ChevronLeft className="w-5 h-5 text-[var(--text-secondary)] shrink-0" />
      </button>

      {/* Quick Weight Modal */}
      {showWeightModal && selectedBird && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <form
            onSubmit={handleSaveWeight}
            className="w-full max-w-sm rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 space-y-4 shadow-xl"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-base font-bold text-[var(--text-primary)]">
                ثبت وزن {selectedBird.name}
              </h3>
              <AlertTriangle className="w-4 h-4 text-[var(--secondary)]" />
            </div>

            <div>
              <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
                وزن به گرم (مثلاً ۹۵٫۵)
              </label>
              <input
                type="text"
                inputMode="decimal"
                value={weightGramsInput}
                onChange={(e) => {
                  setWeightGramsInput(e.target.value);
                  setWeightError(null);
                }}
                placeholder="مثلاً 95"
                className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
                autoFocus
              />
            </div>

            <JalaliDateField
              label="تاریخ وزن‌کشی"
              valueISO={weightDateISO}
              onChangeISO={setWeightDateISO}
            />

            <div>
              <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
                یادداشت (اختیاری)
              </label>
              <input
                type="text"
                value={weightNote}
                onChange={(e) => setWeightNote(e.target.value)}
                placeholder="مثلاً صبح قبل از غذا"
                className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
              />
            </div>

            {weightError && (
              <div className="text-xs font-semibold text-[var(--error)]">{weightError}</div>
            )}

            <div className="flex items-center justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={() => setShowWeightModal(false)}
                className="px-4 py-2 rounded-xl bg-[var(--surface-variant)] text-sm font-semibold text-[var(--text-primary)] cursor-pointer"
              >
                انصراف
              </button>
              <button
                type="submit"
                className="px-5 py-2 rounded-xl bg-[var(--primary)] text-white text-sm font-bold hover:opacity-90 cursor-pointer flex items-center gap-1"
              >
                <Plus className="w-4 h-4" />
                <span>ذخیره وزن</span>
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
