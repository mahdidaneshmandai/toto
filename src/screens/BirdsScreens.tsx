import React, { useState } from 'react';
import { Camera, Crown, Plus, Trash2 } from 'lucide-react';
import {
  BirdAvatar,
  EmptyStateCard,
  SummaryPill,
} from '../components/CommonComponents';
import { ParrotFootIcon } from '../components/Icons';
import { JalaliDateField } from '../components/JalaliDateField';
import { useParrot } from '../context/ParrotContext';
import { SPECIES_LIST, findSpeciesById } from '../data/species';
import { WeightService } from '../services/weightService';
import { GENDER_LABELS, Gender, WeightAlertLevel } from '../types/models';
import { compressImageFileToBase64 } from '../utils/imageUtils';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

export const BirdsScreen: React.FC<{
  onOpenBirdDetail: (birdId: string) => void;
  onAddBird: () => void;
  onOpenPremium: () => void;
}> = ({ onOpenBirdDetail, onAddBird, onOpenPremium }) => {
  const { db, limits, selectBird } = useParrot();
  const canAddMore = db.birds.length < limits.maxBirds;

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold text-[var(--text-primary)]">پرنده‌های من</h2>
          <p className="text-xs text-[var(--text-secondary)]">
            {PersianDigits.toFaInt(db.birds.length)} پروفایل ثبت‌شده
          </p>
        </div>
        <button
          type="button"
          onClick={() => (canAddMore ? onAddBird() : onOpenPremium())}
          className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-2xl bg-[var(--primary)] text-white text-xs font-bold hover:opacity-90 cursor-pointer"
        >
          {canAddMore ? <Plus className="w-4 h-4" /> : <Crown className="w-4 h-4" />}
          <span>{canAddMore ? 'افزودن پرنده' : 'نامحدود در ویژه'}</span>
        </button>
      </div>

      {db.birds.length === 0 ? (
        <EmptyStateCard
          icon={<ParrotFootIcon className="w-6 h-6" />}
          title="پرنده‌ای ثبت نشده است"
          subtitle="با ساخت پروفایل پرنده، وزن، تغذیه و سوابق پزشکی را به تفکیک هر طوطی ثبت کنید."
          buttonText="افزودن اولین پرنده"
          onAction={onAddBird}
        />
      ) : (
        <div className="space-y-3">
          {db.birds.map((bird) => {
            const species = findSpeciesById(bird.speciesId);
            const birdWeights = db.weights.filter((w) => w.birdId === bird.id);
            const stats = WeightService.computeStats(birdWeights);
            return (
              <button
                key={bird.id}
                type="button"
                onClick={() => {
                  selectBird(bird.id);
                  onOpenBirdDetail(bird.id);
                }}
                className="w-full text-right rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 hover:border-[var(--primary)] transition cursor-pointer space-y-3"
              >
                <div className="flex items-center justify-between gap-3">
                  <div className="flex items-center gap-3 min-w-0">
                    <BirdAvatar bird={bird} sizeClass="w-14 h-14" iconClass="w-7 h-7" />
                    <div className="min-w-0">
                      <div className="text-base font-bold text-[var(--text-primary)] truncate">
                        {bird.name}
                      </div>
                      <div className="text-xs text-[var(--text-secondary)] truncate">
                        {species?.nameFa ?? 'گونه نامشخص'} · {GENDER_LABELS[bird.gender]}
                      </div>
                    </div>
                  </div>
                  <span className="text-xs font-bold text-[var(--primary)] shrink-0">
                    مشاهده ←
                  </span>
                </div>

                <div className="grid grid-cols-3 gap-2">
                  <SummaryPill
                    label="سن"
                    value={JalaliUtils.ageText(bird.birthday)}
                    tone="primary"
                  />
                  <SummaryPill
                    label="آخرین وزن"
                    value={
                      stats.latestGrams !== null
                        ? `${PersianDigits.toFa(stats.latestGrams, 1)} گرم`
                        : '—'
                    }
                    tone={
                      stats.alert?.level === WeightAlertLevel.URGENT_RED
                        ? 'error'
                        : stats.alert?.level === WeightAlertLevel.WARNING_YELLOW
                          ? 'secondary'
                          : 'tertiary'
                    }
                  />
                  <SummaryPill
                    label="ویزیت‌ها"
                    value={`${PersianDigits.toFaInt(
                      db.vetVisits.filter((v) => v.birdId === bird.id).length
                    )} مورد`}
                    tone="primary"
                  />
                </div>
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
};

export const BirdFormScreen: React.FC<{
  birdId?: string | null;
  onSaved: (savedId: string) => void;
  onCancel: () => void;
}> = ({ birdId, onSaved, onCancel }) => {
  const { db, saveBird, showToast } = useParrot();
  const existing = birdId ? db.birds.find((b) => b.id === birdId) : undefined;

  const [name, setName] = useState(existing?.name ?? '');
  const [speciesId, setSpeciesId] = useState(existing?.speciesId ?? SPECIES_LIST[0].id);
  const [gender, setGender] = useState<Gender>(existing?.gender ?? Gender.UNKNOWN);
  const [birthday, setBirthday] = useState<string | null>(existing?.birthday ?? null);
  const [adoptionDate, setAdoptionDate] = useState<string | null>(existing?.adoptionDate ?? null);
  const [photo, setPhoto] = useState<string | null>(existing?.photo ?? null);
  const [cageNote, setCageNote] = useState(existing?.cageNote ?? '');
  const [notes, setNotes] = useState(existing?.notes ?? '');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handlePhotoChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const base64 = await compressImageFileToBase64(file, 512, 0.72);
    if (base64) {
      setPhoto(base64);
    } else {
      showToast('امکان پردازش تصویر وجود نداشت.');
    }
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanName = name.trim();
    if (!cleanName) {
      setErrorMsg('لطفاً نام پرنده را وارد کنید.');
      return;
    }
    const id = saveBird({
      id: existing?.id,
      createdAt: existing?.createdAt,
      name: cleanName,
      speciesId,
      gender,
      birthday,
      adoptionDate,
      photo,
      cageNote: cageNote.trim() || null,
      notes: notes.trim() || null,
    });
    showToast(existing ? 'تغییرات پرنده ذخیره شد.' : 'پروفایل پرنده جدید ساخته شد.');
    onSaved(id);
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {/* Photo Picker */}
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center gap-4">
        <BirdAvatar
          bird={{
            id: 'preview',
            name: name || 'طوطی',
            speciesId,
            gender,
            photo,
            createdAt: 0,
          }}
          sizeClass="w-16 h-16"
          iconClass="w-8 h-8"
        />
        <div className="flex-1 space-y-2">
          <div className="text-sm font-bold text-[var(--text-primary)]">تصویر پروفایل</div>
          <div className="flex flex-wrap items-center gap-2">
            <label className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-[var(--primary-container)] text-[var(--on-primary-container)] text-xs font-bold cursor-pointer hover:opacity-90">
              <Camera className="w-3.5 h-3.5" />
              <span>انتخاب تصویر</span>
              <input
                type="file"
                accept="image/*"
                onChange={handlePhotoChange}
                className="hidden"
              />
            </label>
            {photo && (
              <button
                type="button"
                onClick={() => setPhoto(null)}
                className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-[var(--error-container)] text-[var(--on-error-container)] text-xs font-bold cursor-pointer"
              >
                <Trash2 className="w-3.5 h-3.5" />
                <span>حذف</span>
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Core Fields */}
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-3.5">
        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            نام طوطی *
          </label>
          <input
            type="text"
            value={name}
            onChange={(e) => {
              setName(e.target.value);
              setErrorMsg(null);
            }}
            placeholder="مثلاً کیوی یا فندق"
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            گونه پرنده
          </label>
          <select
            value={speciesId}
            onChange={(e) => setSpeciesId(e.target.value)}
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
          >
            {SPECIES_LIST.map((sp) => (
              <option key={sp.id} value={sp.id}>
                {sp.nameFa} ({sp.nameEn})
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1.5">
            جنسیت
          </label>
          <div className="grid grid-cols-3 gap-2">
            {Object.values(Gender).map((g) => (
              <button
                key={g}
                type="button"
                onClick={() => setGender(g)}
                className={`py-2 rounded-xl border text-xs font-bold transition cursor-pointer ${
                  gender === g
                    ? 'bg-[var(--primary-container)] border-[var(--primary)] text-[var(--on-primary-container)]'
                    : 'bg-[var(--bg)] border-[var(--outline)] text-[var(--text-secondary)]'
                }`}
              >
                {GENDER_LABELS[g]}
              </button>
            ))}
          </div>
        </div>

        <JalaliDateField
          label="تاریخ تولد تقریبی (اختیاری)"
          valueISO={birthday}
          onChangeISO={(iso) => setBirthday(iso)}
          onClear={() => setBirthday(null)}
          placeholder="انتخاب تاریخ تولد"
        />

        <JalaliDateField
          label="تاریخ ورود به خانه (اختیاری)"
          valueISO={adoptionDate}
          onChangeISO={(iso) => setAdoptionDate(iso)}
          onClear={() => setAdoptionDate(null)}
          placeholder="انتخاب تاریخ ورود"
        />

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            مشخصات قفس و محل نگهداری (اختیاری)
          </label>
          <input
            type="text"
            value={cageNote}
            onChange={(e) => setCageNote(e.target.value)}
            placeholder="مثلاً قفس بزرگ کنار پنجره شرقی"
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            یادداشت‌های ویژه (اختیاری)
          </label>
          <textarea
            rows={3}
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="عادات غذایی، صداهای مورد علاقه و نکات مهم..."
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
          />
        </div>
      </div>

      {errorMsg && <div className="text-xs font-bold text-[var(--error)]">{errorMsg}</div>}

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onCancel}
          className="px-5 py-3 rounded-2xl bg-[var(--surface-variant)] text-sm font-semibold text-[var(--text-primary)] cursor-pointer"
        >
          انصراف
        </button>
        <button
          type="submit"
          className="flex-1 py-3 rounded-2xl bg-[var(--primary)] text-white text-sm font-bold hover:opacity-90 cursor-pointer"
        >
          {existing ? 'ذخیره تغییرات' : 'ساخت پروفایل پرنده'}
        </button>
      </div>
    </form>
  );
};
