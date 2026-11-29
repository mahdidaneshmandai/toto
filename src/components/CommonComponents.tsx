import React, { useState } from 'react';
import {
  AlertTriangle,
  Check,
  ChevronDown,
  Clock,
  Crown,
  Lock,
  ShieldAlert,
  Stethoscope,
} from 'lucide-react';
import {
  Bird,
  FOOD_STATUS_LABELS,
  FoodStatus,
  OCCURRENCE_STATE_LABELS,
  OccurrenceState,
  TodayOccurrence,
} from '../types/models';
import { PersianDigits } from '../utils/persianDigits';
import { ParrotFootIcon, ReminderKindIcon } from './Icons';

export const BirdAvatar: React.FC<{
  bird: Bird | null | undefined;
  sizeClass?: string;
  iconClass?: string;
}> = ({ bird, sizeClass = 'w-12 h-12', iconClass = 'w-6 h-6' }) => {
  if (bird?.photo) {
    return (
      <img
        src={bird.photo}
        alt={bird.name}
        className={`${sizeClass} rounded-full object-cover border border-[var(--outline)] shrink-0`}
      />
    );
  }
  return (
    <div
      className={`${sizeClass} rounded-full bg-[var(--primary-container)] text-[var(--on-primary-container)] flex items-center justify-center shrink-0`}
    >
      <ParrotFootIcon className={iconClass} />
    </div>
  );
};

export const BirdSwitcherChip: React.FC<{
  birds: Bird[];
  selectedBird: Bird | null;
  onSelect: (birdId: string) => void;
}> = ({ birds, selectedBird, onSelect }) => {
  const [open, setOpen] = useState(false);

  if (birds.length === 0 || !selectedBird) return null;

  return (
    <div className="relative">
      <button
        type="button"
        onClick={() => birds.length > 1 && setOpen((v) => !v)}
        className="flex items-center gap-2 px-3 py-1.5 rounded-full bg-[var(--primary-container)] text-[var(--on-primary-container)] text-xs font-bold hover:opacity-90 transition cursor-pointer"
      >
        <BirdAvatar bird={selectedBird} sizeClass="w-6 h-6" iconClass="w-3.5 h-3.5" />
        <span className="max-w-[96px] truncate">{selectedBird.name}</span>
        {birds.length > 1 && <ChevronDown className="w-4 h-4 shrink-0" />}
      </button>

      {open && (
        <>
          <div className="fixed inset-0 z-40" onClick={() => setOpen(false)} />
          <div className="absolute left-0 top-full mt-2 w-48 rounded-2xl bg-[var(--surface)] border border-[var(--outline)] shadow-lg z-50 overflow-hidden py-1">
            {birds.map((b) => {
              const isSelected = b.id === selectedBird.id;
              return (
                <button
                  key={b.id}
                  type="button"
                  onClick={() => {
                    onSelect(b.id);
                    setOpen(false);
                  }}
                  className={`w-full flex items-center justify-between gap-2 px-3 py-2.5 text-sm text-right hover:bg-[var(--surface-variant)] transition cursor-pointer ${
                    isSelected
                      ? 'bg-[var(--primary-container)]/50 text-[var(--primary-dark)] font-bold'
                      : 'text-[var(--text-primary)]'
                  }`}
                >
                  <div className="flex items-center gap-2 min-w-0">
                    <BirdAvatar bird={b} sizeClass="w-7 h-7" iconClass="w-4 h-4" />
                    <span className="truncate">{b.name}</span>
                  </div>
                  {isSelected && <Check className="w-4 h-4 text-[var(--primary)] shrink-0" />}
                </button>
              );
            })}
          </div>
        </>
      )}
    </div>
  );
};

export const SectionHeader: React.FC<{
  title: string;
  actionLabel?: string;
  onAction?: () => void;
}> = ({ title, actionLabel, onAction }) => (
  <div className="flex items-center justify-between gap-2 mb-2">
    <h3 className="text-base font-bold text-[var(--text-primary)]">{title}</h3>
    {actionLabel && onAction && (
      <button
        type="button"
        onClick={onAction}
        className="text-xs font-semibold text-[var(--primary)] hover:underline cursor-pointer"
      >
        {actionLabel}
      </button>
    )}
  </div>
);

export const EmptyStateCard: React.FC<{
  icon: React.ReactNode;
  title: string;
  subtitle: string;
  buttonText?: string;
  onAction?: () => void;
}> = ({ icon, title, subtitle, buttonText, onAction }) => (
  <div className="rounded-3xl bg-[var(--surface-variant)]/55 border border-[var(--outline)]/60 p-6 text-center flex flex-col items-center">
    <div className="w-12 h-12 rounded-2xl bg-[var(--primary-container)] text-[var(--on-primary-container)] flex items-center justify-center mb-3">
      {icon}
    </div>
    <h4 className="text-base font-bold text-[var(--text-primary)] mb-1">{title}</h4>
    <p className="text-sm text-[var(--text-secondary)] max-w-sm leading-relaxed">{subtitle}</p>
    {buttonText && onAction && (
      <button
        type="button"
        onClick={onAction}
        className="mt-4 px-5 py-2.5 rounded-2xl bg-[var(--primary)] text-white text-sm font-bold hover:opacity-90 transition cursor-pointer"
      >
        {buttonText}
      </button>
    )}
  </div>
);

export const PremiumGate: React.FC<{
  isPremium: boolean;
  featureName: string;
  description: string;
  onUpgradeClick: () => void;
  children: React.ReactNode;
}> = ({ isPremium, featureName, description, onUpgradeClick, children }) => {
  if (isPremium) return <>{children}</>;
  return (
    <div className="rounded-3xl bg-[var(--secondary-container)]/45 border border-[var(--secondary)]/50 p-6 text-center flex flex-col items-center">
      <div className="w-12 h-12 rounded-2xl bg-[var(--secondary)]/20 text-[var(--on-secondary-container)] flex items-center justify-center mb-3">
        <Lock className="w-6 h-6" />
      </div>
      <h4 className="text-base font-bold text-[var(--text-primary)] mb-1">{featureName}</h4>
      <p className="text-sm text-[var(--text-secondary)] max-w-md leading-relaxed">{description}</p>
      <button
        type="button"
        onClick={onUpgradeClick}
        className="mt-4 inline-flex items-center gap-2 px-5 py-2.5 rounded-2xl bg-[var(--secondary)] text-white text-sm font-bold hover:opacity-90 transition cursor-pointer"
      >
        <Crown className="w-4 h-4" />
        <span>مشاهده نسخه کامل</span>
      </button>
    </div>
  );
};

export const VetDisclaimerBanner: React.FC<{ text?: string }> = ({
  text = 'این ابزار تنها برای ثبت و پایش وضعیت پرنده است و جایگزین معاینه دامپزشک متخصص پرندگان نیست.',
}) => (
  <div className="rounded-2xl bg-[var(--surface-variant)]/70 border border-[var(--outline)] px-3.5 py-2.5 flex items-start gap-2.5 text-xs text-[var(--text-secondary)] leading-relaxed">
    <Stethoscope className="w-4 h-4 text-[var(--primary)] shrink-0 mt-0.5" />
    <span>{text}</span>
  </div>
);

export const VetTriageAlertCard: React.FC<{
  title: string;
  message: string;
  urgent?: boolean;
  onOpenChecklist?: () => void;
}> = ({ title, message, urgent = false, onOpenChecklist }) => (
  <div
    className={`rounded-2xl border p-4 flex items-start gap-3 ${
      urgent
        ? 'bg-[var(--error-container)] border-[var(--error)]/40 text-[var(--on-error-container)]'
        : 'bg-[var(--secondary-container)] border-[var(--secondary)]/45 text-[var(--on-secondary-container)]'
    }`}
  >
    {urgent ? (
      <ShieldAlert className="w-5 h-5 shrink-0 mt-0.5 text-[var(--error)]" />
    ) : (
      <AlertTriangle className="w-5 h-5 shrink-0 mt-0.5 text-[var(--secondary)]" />
    )}
    <div className="flex-1 min-w-0">
      <div className="font-bold text-sm">{title}</div>
      <p className="text-xs mt-1 leading-relaxed opacity-90">{message}</p>
      {onOpenChecklist && (
        <button
          type="button"
          onClick={onOpenChecklist}
          className="mt-2.5 text-xs font-bold underline cursor-pointer"
        >
          بررسی چک‌لیست علائم بیماری ←
        </button>
      )}
    </div>
  </div>
);

export const FoodStatusBadge: React.FC<{ status: FoodStatus }> = ({ status }) => {
  const styles: Record<FoodStatus, string> = {
    [FoodStatus.SAFE]:
      'bg-[var(--tertiary-container)] text-[var(--on-tertiary-container)] border-[var(--tertiary)]/30',
    [FoodStatus.CAUTION]:
      'bg-[var(--secondary-container)] text-[var(--on-secondary-container)] border-[var(--secondary)]/30',
    [FoodStatus.TOXIC]:
      'bg-[var(--error-container)] text-[var(--on-error-container)] border-[var(--error)]/30',
  };
  return (
    <span
      className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-bold border ${styles[status]}`}
    >
      {FOOD_STATUS_LABELS[status]}
    </span>
  );
};

export const SummaryPill: React.FC<{
  label: string;
  value: string;
  tone?: 'primary' | 'secondary' | 'tertiary' | 'error';
}> = ({ label, value, tone = 'primary' }) => {
  const toneClasses = {
    primary: 'bg-[var(--primary-container)]/60 text-[var(--on-primary-container)]',
    secondary: 'bg-[var(--secondary-container)]/60 text-[var(--on-secondary-container)]',
    tertiary: 'bg-[var(--tertiary-container)]/60 text-[var(--on-tertiary-container)]',
    error: 'bg-[var(--error-container)]/60 text-[var(--on-error-container)]',
  }[tone];

  return (
    <div className={`rounded-2xl px-3 py-2.5 ${toneClasses}`}>
      <div className="text-[11px] opacity-80">{label}</div>
      <div className="text-sm font-bold mt-0.5">{value}</div>
    </div>
  );
};

export const TodayOccurrenceRow: React.FC<{
  occurrence: TodayOccurrence;
  birdName?: string | null;
  onToggleDone: () => void;
  onSnooze?: (minutes: number) => void;
}> = ({ occurrence, birdName, onToggleDone, onSnooze }) => {
  const [showSnoozeMenu, setShowSnoozeMenu] = useState(false);
  const isDone = occurrence.state === OccurrenceState.DONE;
  const isOverdue = occurrence.state === OccurrenceState.OVERDUE;
  const isSnoozed = occurrence.state === OccurrenceState.SNOOZED;

  return (
    <div
      className={`rounded-2xl border p-3.5 transition flex items-center justify-between gap-3 ${
        isDone
          ? 'bg-[var(--surface-variant)]/45 border-[var(--outline)]/50 opacity-75'
          : isOverdue
            ? 'bg-[var(--error-container)]/35 border-[var(--error)]/40'
            : 'bg-[var(--surface)] border-[var(--outline)]'
      }`}
    >
      <div className="flex items-center gap-3 min-w-0 flex-1">
        <button
          type="button"
          onClick={onToggleDone}
          aria-label={isDone ? 'لغو انجام' : 'ثبت انجام'}
          className={`w-7 h-7 rounded-xl border-2 flex items-center justify-center shrink-0 transition cursor-pointer ${
            isDone
              ? 'bg-[var(--tertiary)] border-[var(--tertiary)] text-white'
              : 'border-[var(--primary)] bg-transparent text-transparent hover:bg-[var(--primary-container)]/50'
          }`}
        >
          <Check className="w-4 h-4" />
        </button>

        <div className="w-9 h-9 rounded-xl bg-[var(--primary-container)]/70 text-[var(--on-primary-container)] flex items-center justify-center shrink-0">
          <ReminderKindIcon kind={occurrence.kind} className="w-4 h-4" />
        </div>

        <div className="min-w-0 flex-1">
          <div
            className={`text-sm font-bold truncate ${
              isDone ? 'line-through text-[var(--text-secondary)]' : 'text-[var(--text-primary)]'
            }`}
          >
            {occurrence.title}
          </div>
          <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-[var(--text-secondary)] mt-0.5">
            <span>ساعت {PersianDigits.toFa(occurrence.time)}</span>
            {birdName && <span>· {birdName}</span>}
            {occurrence.subtitle && <span>· {occurrence.subtitle}</span>}
            <span
              className={`font-semibold ${
                isOverdue
                  ? 'text-[var(--error)]'
                  : isSnoozed
                    ? 'text-[var(--secondary)]'
                    : isDone
                      ? 'text-[var(--tertiary)]'
                      : 'text-[var(--primary)]'
              }`}
            >
              · {OCCURRENCE_STATE_LABELS[occurrence.state]}
            </span>
          </div>
        </div>
      </div>

      {!isDone && onSnooze && (
        <div className="relative shrink-0">
          <button
            type="button"
            onClick={() => setShowSnoozeMenu((v) => !v)}
            className="px-2.5 py-1.5 rounded-xl bg-[var(--surface-variant)] text-[var(--text-secondary)] text-xs font-semibold hover:bg-[var(--outline)]/40 flex items-center gap-1 cursor-pointer"
          >
            <Clock className="w-3.5 h-3.5" />
            <span>تعویق</span>
          </button>
          {showSnoozeMenu && (
            <>
              <div className="fixed inset-0 z-40" onClick={() => setShowSnoozeMenu(false)} />
              <div className="absolute left-0 top-full mt-1 w-32 rounded-xl bg-[var(--surface)] border border-[var(--outline)] shadow-lg z-50 overflow-hidden py-1">
                {[
                  { mins: 15, label: '۱۵ دقیقه' },
                  { mins: 60, label: '۱ ساعت' },
                  { mins: 180, label: '۳ ساعت' },
                ].map((opt) => (
                  <button
                    key={opt.mins}
                    type="button"
                    onClick={() => {
                      onSnooze(opt.mins);
                      setShowSnoozeMenu(false);
                    }}
                    className="w-full px-3 py-2 text-right text-xs text-[var(--text-primary)] hover:bg-[var(--surface-variant)] cursor-pointer"
                  >
                    {opt.label}
                  </button>
                ))}
              </div>
            </>
          )}
        </div>
      )}
    </div>
  );
};

export const ConfirmActionDialog: React.FC<{
  open: boolean;
  title: string;
  message: string;
  confirmLabel?: string;
  cancelLabel?: string;
  destructive?: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}> = ({
  open,
  title,
  message,
  confirmLabel = 'تایید',
  cancelLabel = 'انصراف',
  destructive = false,
  onConfirm,
  onCancel,
}) => {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="w-full max-w-sm rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 shadow-xl">
        <h3 className="text-base font-bold text-[var(--text-primary)]">{title}</h3>
        <p className="text-sm text-[var(--text-secondary)] mt-2 leading-relaxed">{message}</p>
        <div className="flex items-center justify-end gap-2 mt-5">
          <button
            type="button"
            onClick={onCancel}
            className="px-4 py-2 rounded-xl bg-[var(--surface-variant)] text-[var(--text-primary)] text-sm font-semibold hover:opacity-90 cursor-pointer"
          >
            {cancelLabel}
          </button>
          <button
            type="button"
            onClick={onConfirm}
            className={`px-4 py-2 rounded-xl text-white text-sm font-bold hover:opacity-90 cursor-pointer ${
              destructive ? 'bg-[var(--error)]' : 'bg-[var(--primary)]'
            }`}
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
};
