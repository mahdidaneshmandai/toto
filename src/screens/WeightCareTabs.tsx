import React, { useMemo, useState } from 'react';
import {
  Camera,
  Check,
  Crown,
  Flame,
  NotebookPen,
  Plus,
  Trash2,
} from 'lucide-react';
import { CareCalendarView } from '../components/CareCalendarView';
import {
  ConfirmActionDialog,
  SummaryPill,
  VetDisclaimerBanner,
  VetTriageAlertCard,
} from '../components/CommonComponents';
import { CareTypeIcon } from '../components/Icons';
import { JalaliDateField } from '../components/JalaliDateField';
import { WeightChart } from '../components/WeightChart';
import { useParrot } from '../context/ParrotContext';
import { findSpeciesById } from '../data/species';
import { WeightService } from '../services/weightService';
import {
  Bird,
  CARE_TYPE_META,
  CareType,
  WEIGHT_RANGE_META,
  WeightAlertLevel,
  WeightEntry,
  WeightRange,
} from '../types/models';
import { compressImageFileToBase64 } from '../utils/imageUtils';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

export const WeightTabContent: React.FC<{
  bird: Bird;
  onOpenChecklist: () => void;
  onOpenPremium: () => void;
}> = ({ bird, onOpenChecklist, onOpenPremium }) => {
  const { db, settings, saveWeight, deleteWeight, showToast } = useParrot();
  const [range, setRange] = useState<WeightRange>(WeightRange.DAYS_90);
  const [showModal, setShowModal] = useState(false);
  const [editingEntry, setEditingEntry] = useState<WeightEntry | null>(null);
  const [gramsInput, setGramsInput] = useState('');
  const [dateISO, setDateISO] = useState(JalaliUtils.todayISO());
  const [noteInput, setNoteInput] = useState('');
  const [formErr, setFormErr] = useState<string | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<WeightEntry | null>(null);

  const species = findSpeciesById(bird.speciesId);

  const allBirdWeights = useMemo(
    () =>
      db.weights
        .filter((w) => w.birdId === bird.id)
        .sort((a, b) => b.date.localeCompare(a.date)),
    [db.weights, bird.id]
  );

  const filteredWeights = useMemo(
    () => WeightService.filterEntries(allBirdWeights, range, settings.isPremium),
    [allBirdWeights, range, settings.isPremium]
  );

  const stats = useMemo(() => WeightService.computeStats(allBirdWeights), [allBirdWeights]);

  const openAdd = () => {
    setEditingEntry(null);
    setGramsInput(stats.latestGrams !== null ? String(stats.latestGrams) : '');
    setDateISO(JalaliUtils.todayISO());
    setNoteInput('');
    setFormErr(null);
    setShowModal(true);
  };

  const openEdit = (w: WeightEntry) => {
    setEditingEntry(w);
    setGramsInput(String(w.grams));
    setDateISO(w.date);
    setNoteInput(w.note ?? '');
    setFormErr(null);
    setShowModal(true);
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const grams = Number.parseFloat(PersianDigits.toEn(gramsInput).trim());
    if (!Number.isFinite(grams) || grams < 10 || grams > 2500) {
      setFormErr('لطفاً وزن معتبر بین ۱۰ تا ۲۵۰۰ گرم وارد کنید.');
      return;
    }
    const sameDay = !editingEntry
      ? allBirdWeights.find((w) => w.date === dateISO)
      : undefined;

    saveWeight(
      {
        id: editingEntry?.id,
        createdAt: editingEntry?.createdAt,
        birdId: bird.id,
        grams,
        date: dateISO,
        note: noteInput.trim() || null,
      },
      sameDay?.id ?? null
    );
    showToast('وزن ذخیره شد.');
    setShowModal(false);
  };

  return (
    <div className="space-y-4">
      {stats.alert && (
        <VetTriageAlertCard
          title="هشدار کاهش وزن"
          message={stats.alert.messageFa}
          urgent={stats.alert.level === WeightAlertLevel.URGENT_RED}
          onOpenChecklist={onOpenChecklist}
        />
      )}

      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
        <SummaryPill
          label="آخرین وزن"
          value={
            stats.latestGrams !== null ? `${PersianDigits.toFa(stats.latestGrams, 1)} گ` : '—'
          }
          tone="primary"
        />
        <SummaryPill
          label="کمینه / بیشینه"
          value={
            stats.minGrams !== null && stats.maxGrams !== null
              ? `${PersianDigits.toFa(stats.minGrams, 0)} - ${PersianDigits.toFa(stats.maxGrams, 0)}`
              : '—'
          }
          tone="tertiary"
        />
        <SummaryPill
          label="تغییر ۷ روزه"
          value={
            stats.sevenDayChangePercent !== null
              ? `${stats.sevenDayChangePercent >= 0 ? '+' : ''}${PersianDigits.toFa(stats.sevenDayChangePercent, 1)}٪`
              : '—'
          }
          tone={
            stats.sevenDayChangePercent !== null && stats.sevenDayChangePercent <= -5
              ? 'error'
              : 'primary'
          }
        />
        <SummaryPill
          label="بازه سالم گونه"
          value={
            species
              ? `${PersianDigits.toFaInt(species.weightRange[0])}-${PersianDigits.toFaInt(species.weightRange[1])} گ`
              : '—'
          }
          tone="tertiary"
        />
      </div>

      {/* Range Filter Chips */}
      <div className="flex items-center justify-between gap-2 flex-wrap">
        <div className="flex items-center gap-1.5 flex-wrap">
          {Object.values(WeightRange).map((r) => {
            const locked =
              !settings.isPremium && (r === WeightRange.YEAR_1 || r === WeightRange.ALL);
            const selected = range === r;
            return (
              <button
                key={r}
                type="button"
                onClick={() => (locked ? onOpenPremium() : setRange(r))}
                className={`inline-flex items-center gap-1 px-3 py-1.5 rounded-full text-xs font-bold border transition cursor-pointer ${
                  selected
                    ? 'bg-[var(--primary)] text-white border-[var(--primary)]'
                    : 'bg-[var(--surface)] text-[var(--text-secondary)] border-[var(--outline)]'
                }`}
              >
                {locked && <Crown className="w-3 h-3 text-[var(--secondary)]" />}
                <span>{WEIGHT_RANGE_META[r].labelFa}</span>
              </button>
            );
          })}
        </div>

        <button
          type="button"
          onClick={openAdd}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-2xl bg-[var(--primary)] text-white text-xs font-bold hover:opacity-90 cursor-pointer"
        >
          <Plus className="w-4 h-4" />
          <span>ثبت وزن</span>
        </button>
      </div>

      <WeightChart entries={filteredWeights} healthyRange={species?.weightRange ?? null} />

      {/* History List */}
      <div className="space-y-2">
        <div className="text-sm font-bold text-[var(--text-primary)]">تاریخچه ثبت وزن</div>
        {allBirdWeights.length === 0 ? (
          <div className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 text-center text-xs text-[var(--text-secondary)]">
            هنوز وزنی ثبت نشده است.
          </div>
        ) : (
          allBirdWeights.map((w) => (
            <div
              key={w.id}
              onClick={() => openEdit(w)}
              className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] px-4 py-3 flex items-center justify-between gap-3 hover:border-[var(--primary)] cursor-pointer"
            >
              <div>
                <div className="text-sm font-bold text-[var(--text-primary)]">
                  {PersianDigits.toFa(w.grams, 1)} گرم
                </div>
                <div className="text-xs text-[var(--text-secondary)]">
                  {JalaliUtils.formatJalali(w.date, 'long')}
                  {w.note ? ` · ${w.note}` : ''}
                </div>
              </div>
              <button
                type="button"
                onClick={(e) => {
                  e.stopPropagation();
                  setDeleteTarget(w);
                }}
                aria-label="حذف وزن"
                className="p-2 rounded-xl text-[var(--text-secondary)] hover:text-[var(--error)] hover:bg-[var(--error-container)]/40 cursor-pointer"
              >
                <Trash2 className="w-4 h-4" />
              </button>
            </div>
          ))
        )}
      </div>

      <VetDisclaimerBanner />

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <form
            onSubmit={handleSave}
            className="w-full max-w-sm rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 space-y-4 shadow-xl"
          >
            <h3 className="text-base font-bold text-[var(--text-primary)]">
              {editingEntry ? 'ویرایش وزن' : `ثبت وزن ${bird.name}`}
            </h3>
            <div>
              <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
                وزن (گرم)
              </label>
              <input
                type="text"
                inputMode="decimal"
                value={gramsInput}
                onChange={(e) => {
                  setGramsInput(e.target.value);
                  setFormErr(null);
                }}
                className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)]"
                autoFocus
              />
            </div>
            <JalaliDateField label="تاریخ" valueISO={dateISO} onChangeISO={setDateISO} />
            <div>
              <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
                یادداشت (اختیاری)
              </label>
              <input
                type="text"
                value={noteInput}
                onChange={(e) => setNoteInput(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)]"
              />
            </div>
            {formErr && <div className="text-xs font-bold text-[var(--error)]">{formErr}</div>}
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowModal(false)}
                className="px-4 py-2 rounded-xl bg-[var(--surface-variant)] text-sm font-semibold cursor-pointer"
              >
                انصراف
              </button>
              <button
                type="submit"
                className="px-5 py-2 rounded-xl bg-[var(--primary)] text-white text-sm font-bold cursor-pointer"
              >
                ذخیره
              </button>
            </div>
          </form>
        </div>
      )}

      <ConfirmActionDialog
        open={Boolean(deleteTarget)}
        title="حذف رکورد وزن"
        message="آیا از حذف این رکورد وزن مطمئن هستید؟"
        confirmLabel="حذف"
        destructive
        onConfirm={() => {
          if (deleteTarget) {
            deleteWeight(deleteTarget.id);
            showToast('رکورد وزن حذف شد.');
          }
          setDeleteTarget(null);
        }}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
};

export const CareLogTabContent: React.FC<{ bird: Bird }> = ({ bird }) => {
  const {
    db,
    toggleCareLog,
    saveCareLogWithDetails,
    computeCareStreak,
    showToast,
  } = useParrot();

  const [selectedDateISO, setSelectedDateISO] = useState(JalaliUtils.todayISO());
  const [detailModalType, setDetailModalType] = useState<CareType | null>(null);
  const [detailNote, setDetailNote] = useState('');
  const [detailPhoto, setDetailPhoto] = useState<string | null>(null);

  const birdLogs = useMemo(
    () => db.careLogs.filter((c) => c.birdId === bird.id),
    [db.careLogs, bird.id]
  );

  const dayLogs = useMemo(
    () => birdLogs.filter((c) => c.date === selectedDateISO),
    [birdLogs, selectedDateISO]
  );

  const streak = computeCareStreak(bird.id);

  const openDetails = (type: CareType) => {
    const existing = dayLogs.find((c) => c.type === type);
    setDetailModalType(type);
    setDetailNote(existing?.note ?? '');
    setDetailPhoto(existing?.photo ?? null);
  };

  const handleDetailPhoto = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const b64 = await compressImageFileToBase64(file, 512, 0.7);
    if (b64) setDetailPhoto(b64);
  };

  const handleSaveDetails = (e: React.FormEvent) => {
    e.preventDefault();
    if (!detailModalType) return;
    saveCareLogWithDetails(
      bird.id,
      selectedDateISO,
      detailModalType,
      detailNote.trim() || null,
      detailPhoto
    );
    showToast(`جزئیات «${CARE_TYPE_META[detailModalType].labelFa}» ذخیره شد.`);
    setDetailModalType(null);
  };

  return (
    <div className="space-y-4">
      <div className="rounded-3xl bg-[var(--tertiary-container)]/55 border border-[var(--tertiary)]/30 p-4 flex items-center justify-between">
        <div className="flex items-center gap-2.5">
          <Flame className="w-5 h-5 text-[var(--tertiary)]" />
          <div>
            <div className="text-sm font-bold text-[var(--on-tertiary-container)]">
              تداوم مراقبت روزانه: {PersianDigits.toFaInt(streak)} روز پیاپی
            </div>
            <div className="text-xs text-[var(--text-secondary)]">
              تاریخ انتخاب‌شده: {JalaliUtils.formatJalali(selectedDateISO, 'long')}
            </div>
          </div>
        </div>
      </div>

      <CareCalendarView
        careLogs={birdLogs}
        selectedDateISO={selectedDateISO}
        onSelectDate={setSelectedDateISO}
      />

      <div>
        <div className="text-xs text-[var(--text-secondary)] mb-2">
          برای ثبت یا حذف روی هر مورد بزنید و برای افزودن یادداشت یا عکس، دکمه یادداشت گوشه کارت را لمس کنید.
        </div>
        <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
          {Object.values(CareType).map((type) => {
            const meta = CARE_TYPE_META[type];
            const existing = dayLogs.find((c) => c.type === type);
            const active = Boolean(existing);

            const activeClasses = meta.isWarning
              ? 'bg-[var(--error-container)] border-[var(--error)]/50 text-[var(--on-error-container)]'
              : 'bg-[var(--tertiary-container)] border-[var(--tertiary)]/50 text-[var(--on-tertiary-container)]';

            return (
              <div
                key={type}
                className={`rounded-2xl border p-3 flex flex-col justify-between gap-2 transition ${
                  active
                    ? activeClasses
                    : 'bg-[var(--surface)] border-[var(--outline)] text-[var(--text-primary)]'
                }`}
              >
                <div className="flex items-start justify-between gap-1">
                  <button
                    type="button"
                    onClick={() => {
                      const msg = toggleCareLog(bird.id, selectedDateISO, type);
                      showToast(msg);
                    }}
                    className="flex items-center gap-2 text-right flex-1 cursor-pointer"
                  >
                    <CareTypeIcon type={type} className="w-4 h-4 shrink-0" />
                    <span className="text-xs font-bold leading-snug">{meta.labelFa}</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => openDetails(type)}
                    aria-label={`یادداشت ${meta.labelFa}`}
                    className="p-1 rounded-lg hover:bg-black/10 shrink-0 cursor-pointer"
                  >
                    <NotebookPen className="w-3.5 h-3.5 opacity-75" />
                  </button>
                </div>

                {(active || existing?.note) && (
                  <div className="flex items-center justify-between text-[10px] opacity-85">
                    <span className="truncate">{existing?.note || 'ثبت شده'}</span>
                    {active && <Check className="w-3.5 h-3.5 shrink-0" />}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      </div>

      {detailModalType && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <form
            onSubmit={handleSaveDetails}
            className="w-full max-w-sm rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 space-y-4 shadow-xl"
          >
            <h3 className="text-base font-bold text-[var(--text-primary)]">
              جزئیات «{CARE_TYPE_META[detailModalType].labelFa}»
            </h3>

            <div>
              <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
                یادداشت یا توضیح
              </label>
              <textarea
                rows={3}
                value={detailNote}
                onChange={(e) => setDetailNote(e.target.value)}
                placeholder="توضیحات مشاهده‌شده..."
                className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)]"
              />
            </div>

            <div className="flex items-center gap-3">
              <label className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl bg-[var(--primary-container)] text-[var(--on-primary-container)] text-xs font-bold cursor-pointer">
                <Camera className="w-4 h-4" />
                <span>افزودن عکس</span>
                <input
                  type="file"
                  accept="image/*"
                  onChange={handleDetailPhoto}
                  className="hidden"
                />
              </label>
              {detailPhoto && (
                <button
                  type="button"
                  onClick={() => setDetailPhoto(null)}
                  className="text-xs font-bold text-[var(--error)] cursor-pointer"
                >
                  حذف عکس
                </button>
              )}
            </div>

            {detailPhoto && (
              <img
                src={detailPhoto}
                alt="پیوست مراقبت"
                className="w-full h-36 object-cover rounded-2xl border border-[var(--outline)]"
              />
            )}

            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setDetailModalType(null)}
                className="px-4 py-2 rounded-xl bg-[var(--surface-variant)] text-sm font-semibold cursor-pointer"
              >
                انصراف
              </button>
              <button
                type="submit"
                className="px-5 py-2 rounded-xl bg-[var(--primary)] text-white text-sm font-bold cursor-pointer"
              >
                ذخیره
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
