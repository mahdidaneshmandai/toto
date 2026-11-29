import React, { useState } from 'react';
import {
  Check,
  ClipboardList,
  Edit3,
  Egg,
  GraduationCap,
  Hospital,
  Pill,
  Plus,
  Stethoscope,
  Trash2,
} from 'lucide-react';
import {
  BirdAvatar,
  ConfirmActionDialog,
  EmptyStateCard,
  SectionHeader,
  SummaryPill,
  VetDisclaimerBanner,
} from '../components/CommonComponents';
import { ParrotFootIcon } from '../components/Icons';
import { useParrot } from '../context/ParrotContext';
import { findSpeciesById } from '../data/species';
import { CareLogTabContent, WeightTabContent } from './WeightCareTabs';
import { WeightService } from '../services/weightService';
import {
  GENDER_LABELS,
  MED_TIME_SLOT_META,
  VET_ORDER_CATEGORY_LABELS,
} from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

export type BirdDetailTab = 'overview' | 'weight' | 'care' | 'health';

interface BirdDetailScreenProps {
  birdId: string;
  initialTab?: BirdDetailTab;
  onEditBird: (birdId: string) => void;
  onDeleted: () => void;
  onAddVetVisit: (birdId: string) => void;
  onAddMedication: (birdId: string) => void;
  onAddVetOrder: (birdId: string) => void;
  onOpenChecklist: () => void;
  onOpenTraining: (birdId: string) => void;
  onOpenBreeding: (birdId: string) => void;
  onOpenReports: (birdId: string) => void;
  onOpenPremium: () => void;
}

export const BirdDetailScreen: React.FC<BirdDetailScreenProps> = ({
  birdId,
  initialTab = 'overview',
  onEditBird,
  onDeleted,
  onAddVetVisit,
  onAddMedication,
  onAddVetOrder,
  onOpenChecklist,
  onOpenTraining,
  onOpenBreeding,
  onOpenReports,
  onOpenPremium,
}) => {
  const {
    db,
    deleteBird,
    toggleVetOrderCompleted,
    deleteVetVisit,
    deleteMedication,
    deleteVetOrder,
    showToast,
  } = useParrot();

  const [tab, setTab] = useState<BirdDetailTab>(initialTab);
  const [confirmDeleteBird, setConfirmDeleteBird] = useState(false);

  const bird = db.birds.find((b) => b.id === birdId);
  if (!bird) {
    return (
      <EmptyStateCard
        icon={<ParrotFootIcon className="w-6 h-6" />}
        title="پروفایل پرنده یافت نشد"
        subtitle="ممکن است این پرنده حذف شده باشد."
      />
    );
  }

  const species = findSpeciesById(bird.speciesId);
  const weights = db.weights.filter((w) => w.birdId === bird.id);
  const weightStats = WeightService.computeStats(weights);
  const visits = db.vetVisits
    .filter((v) => v.birdId === bird.id)
    .sort((a, b) => b.date.localeCompare(a.date));
  const medications = db.medications
    .filter((m) => m.birdId === bird.id)
    .sort((a, b) => b.startDate.localeCompare(a.startDate));
  const vetOrders = db.vetOrders
    .filter((o) => o.birdId === bird.id)
    .sort((a, b) => Number(a.completed) - Number(b.completed));

  const tabs: { key: BirdDetailTab; label: string }[] = [
    { key: 'overview', label: 'نمای کلی' },
    { key: 'weight', label: 'وزن' },
    { key: 'care', label: 'مراقبت روزانه' },
    { key: 'health', label: 'سلامت و ویزیت' },
  ];

  return (
    <div className="space-y-4">
      {/* Header Card */}
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3">
        <div className="flex items-center gap-3 min-w-0">
          <BirdAvatar bird={bird} sizeClass="w-16 h-16" iconClass="w-8 h-8" />
          <div className="min-w-0">
            <h2 className="text-lg font-bold text-[var(--text-primary)] truncate">{bird.name}</h2>
            <div className="text-xs text-[var(--text-secondary)]">
              {species?.nameFa ?? 'گونه نامشخص'} · {GENDER_LABELS[bird.gender]}
            </div>
            <div className="text-xs text-[var(--text-secondary)] mt-0.5">
              سن: {JalaliUtils.ageText(bird.birthday)}
            </div>
          </div>
        </div>
        <div className="flex items-center gap-1.5 shrink-0">
          <button
            type="button"
            onClick={() => onEditBird(bird.id)}
            aria-label="ویرایش پروفایل"
            className="p-2.5 rounded-xl bg-[var(--surface-variant)] text-[var(--text-primary)] hover:opacity-80 cursor-pointer"
          >
            <Edit3 className="w-4 h-4" />
          </button>
          <button
            type="button"
            onClick={() => setConfirmDeleteBird(true)}
            aria-label="حذف پرنده"
            className="p-2.5 rounded-xl bg-[var(--error-container)] text-[var(--on-error-container)] hover:opacity-80 cursor-pointer"
          >
            <Trash2 className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* Tab Switcher */}
      <div className="grid grid-cols-4 gap-1.5 p-1 rounded-2xl bg-[var(--surface-variant)]/70 border border-[var(--outline)]/50">
        {tabs.map((t) => (
          <button
            key={t.key}
            type="button"
            onClick={() => setTab(t.key)}
            className={`py-2 rounded-xl text-xs font-bold transition cursor-pointer ${
              tab === t.key
                ? 'bg-[var(--surface)] text-[var(--primary)] shadow-sm'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab === 'overview' && (
        <div className="space-y-4">
          <div className="grid grid-cols-3 gap-2.5">
            <SummaryPill
              label="آخرین وزن"
              value={
                weightStats.latestGrams !== null
                  ? `${PersianDigits.toFa(weightStats.latestGrams, 1)} گرم`
                  : 'ثبت نشده'
              }
              tone="primary"
            />
            <SummaryPill
              label="ویزیت‌ها"
              value={`${PersianDigits.toFaInt(visits.length)} بار`}
              tone="tertiary"
            />
            <SummaryPill
              label="دستورات پزشک"
              value={`${PersianDigits.toFaInt(vetOrders.filter((o) => !o.completed).length)} فعال`}
              tone="secondary"
            />
          </div>

          <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-2.5 text-sm">
            <div className="font-bold text-[var(--text-primary)]">مشخصات نگهداری</div>
            {bird.adoptionDate && (
              <div className="text-xs text-[var(--text-secondary)]">
                تاریخ ورود به خانه: {JalaliUtils.formatJalali(bird.adoptionDate, 'long')}
              </div>
            )}
            {bird.cageNote && (
              <div className="text-xs text-[var(--text-secondary)]">قفس: {bird.cageNote}</div>
            )}
            {bird.notes && (
              <div className="text-xs text-[var(--text-primary)] leading-relaxed pt-1 border-t border-[var(--outline)]/50">
                {bird.notes}
              </div>
            )}
            {species && (
              <div className="text-xs text-[var(--text-secondary)] pt-1 border-t border-[var(--outline)]/50">
                بازه وزن سالم گونه: {PersianDigits.toFaInt(species.weightRange[0])} تا{' '}
                {PersianDigits.toFaInt(species.weightRange[1])} گرم · حداقل ابعاد قفس:{' '}
                {species.minCageSizeCm}
              </div>
            )}
          </div>

          <div className="grid grid-cols-3 gap-2">
            <button
              type="button"
              onClick={() => onOpenTraining(bird.id)}
              className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-3 flex flex-col items-center gap-1.5 text-xs font-bold hover:border-[var(--primary)] cursor-pointer"
            >
              <GraduationCap className="w-5 h-5 text-[var(--primary)]" />
              <span>آموزش و کلمات</span>
            </button>
            <button
              type="button"
              onClick={() => onOpenBreeding(bird.id)}
              className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-3 flex flex-col items-center gap-1.5 text-xs font-bold hover:border-[var(--primary)] cursor-pointer"
            >
              <Egg className="w-5 h-5 text-[var(--secondary)]" />
              <span>تولیدمثل</span>
            </button>
            <button
              type="button"
              onClick={() => onOpenReports(bird.id)}
              className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-3 flex flex-col items-center gap-1.5 text-xs font-bold hover:border-[var(--primary)] cursor-pointer"
            >
              <Stethoscope className="w-5 h-5 text-[var(--tertiary)]" />
              <span>گزارش PDF</span>
            </button>
          </div>
        </div>
      )}

      {tab === 'weight' && (
        <WeightTabContent
          bird={bird}
          onOpenChecklist={onOpenChecklist}
          onOpenPremium={onOpenPremium}
        />
      )}

      {tab === 'care' && <CareLogTabContent bird={bird} />}

      {tab === 'health' && (
        <div className="space-y-5">
          {/* Vet Orders */}
          <div>
            <SectionHeader
              title="دستورات و توصیه‌های پزشک"
              actionLabel="+ دستور جدید"
              onAction={() => onAddVetOrder(bird.id)}
            />
            {vetOrders.length === 0 ? (
              <div className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 text-xs text-[var(--text-secondary)] text-center">
                دستوری ثبت نشده است.
              </div>
            ) : (
              <div className="space-y-2">
                {vetOrders.map((order) => (
                  <div
                    key={order.id}
                    className={`rounded-2xl border p-3.5 flex items-center justify-between gap-3 ${
                      order.completed
                        ? 'bg-[var(--surface-variant)]/45 border-[var(--outline)]/50 opacity-75'
                        : 'bg-[var(--surface)] border-[var(--outline)]'
                    }`}
                  >
                    <div className="flex items-center gap-3 min-w-0 flex-1">
                      <button
                        type="button"
                        onClick={() => toggleVetOrderCompleted(order)}
                        className={`w-6 h-6 rounded-lg border-2 flex items-center justify-center shrink-0 cursor-pointer ${
                          order.completed
                            ? 'bg-[var(--tertiary)] border-[var(--tertiary)] text-white'
                            : 'border-[var(--primary)]'
                        }`}
                      >
                        {order.completed && <Check className="w-3.5 h-3.5" />}
                      </button>
                      <div className="min-w-0">
                        <div
                          className={`text-sm font-semibold ${
                            order.completed ? 'line-through text-[var(--text-secondary)]' : ''
                          }`}
                        >
                          {order.instruction}
                        </div>
                        <div className="text-[11px] text-[var(--text-secondary)] mt-0.5">
                          {VET_ORDER_CATEGORY_LABELS[order.category]}
                          {order.dueDate
                            ? ` · مهلت: ${JalaliUtils.formatJalali(order.dueDate, 'short')}`
                            : ''}
                        </div>
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        deleteVetOrder(order.id);
                        showToast('دستور حذف شد.');
                      }}
                      className="p-1.5 text-[var(--text-secondary)] hover:text-[var(--error)] cursor-pointer"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Medications */}
          <div>
            <SectionHeader
              title="داروها و مکمل‌ها"
              actionLabel="+ داروی جدید"
              onAction={() => onAddMedication(bird.id)}
            />
            {medications.length === 0 ? (
              <div className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 text-xs text-[var(--text-secondary)] text-center">
                دارویی ثبت نشده است.
              </div>
            ) : (
              <div className="space-y-2">
                {medications.map((med) => (
                  <div
                    key={med.id}
                    className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-3.5 flex items-start justify-between gap-3"
                  >
                    <div className="flex items-start gap-3">
                      <div className="w-9 h-9 rounded-xl bg-[var(--primary-container)] text-[var(--on-primary-container)] flex items-center justify-center shrink-0">
                        <Pill className="w-4 h-4" />
                      </div>
                      <div>
                        <div className="text-sm font-bold text-[var(--text-primary)]">{med.name}</div>
                        <div className="text-xs text-[var(--text-secondary)] mt-0.5">
                          {med.dose ? `${med.dose} · ` : ''}
                          نوبت:{' '}
                          {med.times.map((t) => MED_TIME_SLOT_META[t].labelFa).join('، ')}
                        </div>
                        <div className="text-[11px] text-[var(--text-secondary)] mt-0.5">
                          شروع: {JalaliUtils.formatJalali(med.startDate, 'short')}
                          {med.endDate
                            ? ` تا ${JalaliUtils.formatJalali(med.endDate, 'short')}`
                            : ' (ادامه‌دار)'}
                        </div>
                        {med.notes && (
                          <div className="text-xs text-[var(--text-secondary)] mt-1">
                            {med.notes}
                          </div>
                        )}
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        deleteMedication(med.id);
                        showToast('دارو حذف شد.');
                      }}
                      className="p-1.5 text-[var(--text-secondary)] hover:text-[var(--error)] cursor-pointer"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Vet Visits */}
          <div>
            <SectionHeader
              title="تاریخچه ویزیت‌های دامپزشک"
              actionLabel="+ ثبت ویزیت"
              onAction={() => onAddVetVisit(bird.id)}
            />
            {visits.length === 0 ? (
              <div className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 text-xs text-[var(--text-secondary)] text-center">
                هنوز ویزیتی ثبت نشده است.
              </div>
            ) : (
              <div className="space-y-2.5">
                {visits.map((v) => (
                  <div
                    key={v.id}
                    className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-1.5"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <Hospital className="w-4 h-4 text-[var(--primary)] shrink-0" />
                        <span className="text-sm font-bold text-[var(--text-primary)]">
                          {v.reason}
                        </span>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          deleteVetVisit(v.id);
                          showToast('رکورد ویزیت حذف شد.');
                        }}
                        className="p-1 text-[var(--text-secondary)] hover:text-[var(--error)] cursor-pointer"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                    <div className="text-xs text-[var(--text-secondary)]">
                      {JalaliUtils.formatJalali(v.date, 'long')}
                      {v.clinic ? ` · ${v.clinic}` : ''}
                      {v.vetName ? ` · ${v.vetName}` : ''}
                    </div>
                    {v.diagnosis && (
                      <div className="text-xs text-[var(--text-primary)]">
                        <strong>تشخیص:</strong> {v.diagnosis}
                      </div>
                    )}
                    {v.treatment && (
                      <div className="text-xs text-[var(--text-primary)]">
                        <strong>درمان:</strong> {v.treatment}
                      </div>
                    )}
                    {v.nextVisitDate && (
                      <div className="text-xs font-semibold text-[var(--primary)]">
                        مراجعه بعدی: {JalaliUtils.formatJalali(v.nextVisitDate, 'long')}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="grid grid-cols-3 gap-2">
            <button
              type="button"
              onClick={() => onAddVetVisit(bird.id)}
              className="py-2.5 px-2 rounded-2xl bg-[var(--primary)] text-white text-xs font-bold flex items-center justify-center gap-1 cursor-pointer"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>ویزیت</span>
            </button>
            <button
              type="button"
              onClick={() => onAddMedication(bird.id)}
              className="py-2.5 px-2 rounded-2xl bg-[var(--primary-container)] text-[var(--on-primary-container)] text-xs font-bold flex items-center justify-center gap-1 cursor-pointer"
            >
              <Pill className="w-3.5 h-3.5" />
              <span>دارو</span>
            </button>
            <button
              type="button"
              onClick={() => onAddVetOrder(bird.id)}
              className="py-2.5 px-2 rounded-2xl bg-[var(--surface-variant)] text-[var(--text-primary)] text-xs font-bold flex items-center justify-center gap-1 cursor-pointer"
            >
              <ClipboardList className="w-3.5 h-3.5" />
              <span>دستور پزشک</span>
            </button>
          </div>

          <VetDisclaimerBanner />
        </div>
      )}

      <ConfirmActionDialog
        open={confirmDeleteBird}
        title={`حذف پروفایل ${bird.name}`}
        message="با حذف این پرنده، تمام وزن‌ها، سوابق مراقبت، داروها و ویزیت‌های مربوط به آن نیز پاک می‌شوند. مطمئن هستید؟"
        confirmLabel="حذف کامل"
        destructive
        onConfirm={() => {
          deleteBird(bird.id);
          showToast(`پروفایل ${bird.name} حذف شد.`);
          setConfirmDeleteBird(false);
          onDeleted();
        }}
        onCancel={() => setConfirmDeleteBird(false)}
      />
    </div>
  );
};
