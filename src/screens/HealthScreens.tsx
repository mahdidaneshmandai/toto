import React, { useMemo, useState } from 'react';
import { AlertOctagon, Check, HeartPulse, ShieldAlert } from 'lucide-react';
import { VetDisclaimerBanner } from '../components/CommonComponents';
import { JalaliDateField } from '../components/JalaliDateField';
import { useParrot } from '../context/ParrotContext';
import { FIRST_AID_CARDS, ILLNESS_SIGNS, evaluateIllnessUrgency } from '../data/health';
import {
  ILLNESS_URGENCY_META,
  IllnessUrgency,
  MED_TIME_SLOT_META,
  MedTimeSlot,
  VET_ORDER_CATEGORY_LABELS,
  VetOrderCategory,
} from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

export const HealthChecklistScreen: React.FC<{ onOpenFirstAid: () => void }> = ({
  onOpenFirstAid,
}) => {
  const [selectedIds, setSelectedIds] = useState<Set<string>>(new Set());

  const toggleSign = (id: string) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const urgency = useMemo(() => evaluateIllnessUrgency(selectedIds), [selectedIds]);
  const meta = ILLNESS_URGENCY_META[urgency];

  const urgencyStyle = {
    [IllnessUrgency.NONE]: 'bg-[var(--surface-variant)] border-[var(--outline)] text-[var(--text-primary)]',
    [IllnessUrgency.LOW]: 'bg-[var(--primary-container)] border-[var(--primary)]/40 text-[var(--on-primary-container)]',
    [IllnessUrgency.MEDIUM]: 'bg-[var(--secondary-container)] border-[var(--secondary)]/50 text-[var(--on-secondary-container)]',
    [IllnessUrgency.URGENT]: 'bg-[var(--error-container)] border-[var(--error)]/50 text-[var(--on-error-container)]',
  }[urgency];

  return (
    <div className="space-y-4">
      <div className={`rounded-3xl border p-4 space-y-2 ${urgencyStyle}`}>
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2 font-bold text-sm">
            <ShieldAlert className="w-5 h-5 shrink-0" />
            <span>{meta.labelFa}</span>
          </div>
          {selectedIds.size > 0 && (
            <button
              type="button"
              onClick={() => setSelectedIds(new Set())}
              className="text-xs underline cursor-pointer"
            >
              پاک کردن
            </button>
          )}
        </div>
        <p className="text-xs leading-relaxed opacity-90">{meta.adviceFa}</p>
        {urgency === IllnessUrgency.URGENT && (
          <button
            type="button"
            onClick={onOpenFirstAid}
            className="mt-1 inline-flex items-center gap-1.5 text-xs font-bold underline cursor-pointer"
          >
            <HeartPulse className="w-4 h-4" />
            <span>مشاهده راهنمای کمک‌های اولیه اورژانسی</span>
          </button>
        )}
      </div>

      <div className="space-y-2">
        {ILLNESS_SIGNS.map((sign) => {
          const checked = selectedIds.has(sign.id);
          return (
            <button
              key={sign.id}
              type="button"
              onClick={() => toggleSign(sign.id)}
              className={`w-full text-right rounded-2xl border p-3.5 flex items-start gap-3 transition cursor-pointer ${
                checked
                  ? 'bg-[var(--primary-container)]/50 border-[var(--primary)]'
                  : 'bg-[var(--surface)] border-[var(--outline)]'
              }`}
            >
              <div
                className={`w-6 h-6 rounded-lg border-2 flex items-center justify-center shrink-0 mt-0.5 ${
                  checked
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-white'
                    : 'border-[var(--outline)]'
                }`}
              >
                {checked && <Check className="w-3.5 h-3.5" />}
              </div>
              <div className="min-w-0 flex-1">
                <div className="text-sm font-bold text-[var(--text-primary)]">{sign.titleFa}</div>
                <div className="text-xs text-[var(--text-secondary)] mt-0.5 leading-relaxed">
                  {sign.description}
                </div>
              </div>
            </button>
          );
        })}
      </div>

      <VetDisclaimerBanner />
    </div>
  );
};

export const FirstAidScreen: React.FC = () => (
  <div className="space-y-3">
    <VetDisclaimerBanner text="در شرایط اورژانسی پرندگان، زمان بسیار حیاتی است؛ هم‌زمان با اجرای اقدامات اولیه ایمن، فوراً با کلینیک پرندگان تماس بگیرید." />

    {FIRST_AID_CARDS.map((card) => (
      <div
        key={card.id}
        className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-2.5"
      >
        <div className="flex items-center gap-2 text-[var(--error)]">
          <AlertOctagon className="w-5 h-5 shrink-0" />
          <h3 className="text-base font-bold text-[var(--text-primary)]">{card.titleFa}</h3>
        </div>
        <div className="rounded-xl bg-[var(--error-container)]/60 text-[var(--on-error-container)] px-3 py-2 text-xs font-semibold">
          {card.urgencyNote}
        </div>
        <ol className="list-decimal pr-5 space-y-1 text-xs text-[var(--text-primary)] leading-relaxed">
          {card.steps.map((step) => (
            <li key={step}>{step}</li>
          ))}
        </ol>
        <div className="rounded-xl bg-[var(--secondary-container)]/60 text-[var(--on-secondary-container)] px-3 py-2 text-xs">
          <strong>هرگز انجام ندهید:</strong> {card.doNotDo}
        </div>
      </div>
    ))}
  </div>
);

export const VetVisitFormScreen: React.FC<{
  birdId: string;
  onSaved: () => void;
  onCancel: () => void;
}> = ({ birdId, onSaved, onCancel }) => {
  const { saveVetVisit, showToast } = useParrot();
  const [date, setDate] = useState(JalaliUtils.todayISO());
  const [clinic, setClinic] = useState('');
  const [vetName, setVetName] = useState('');
  const [clinicPhone, setClinicPhone] = useState('');
  const [weightAtVisit, setWeightAtVisit] = useState('');
  const [reason, setReason] = useState('');
  const [testsPerformed, setTestsPerformed] = useState('');
  const [diagnosis, setDiagnosis] = useState('');
  const [treatment, setTreatment] = useState('');
  const [vetOrdersText, setVetOrdersText] = useState('');
  const [costInput, setCostInput] = useState('');
  const [notes, setNotes] = useState('');
  const [nextVisitDate, setNextVisitDate] = useState<string | null>(null);
  const [autoReminder, setAutoReminder] = useState(true);
  const [createOrderLines, setCreateOrderLines] = useState(true);
  const [err, setErr] = useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!reason.trim()) {
      setErr('علت مراجعه به دامپزشک را وارد کنید.');
      return;
    }
    const wt = weightAtVisit.trim()
      ? Number.parseFloat(PersianDigits.toEn(weightAtVisit))
      : null;
    const cost = costInput.trim() ? Number.parseInt(PersianDigits.toEn(costInput), 10) : null;

    saveVetVisit(
      {
        birdId,
        date,
        clinic: clinic.trim() || null,
        vetName: vetName.trim() || null,
        clinicPhone: clinicPhone.trim() || null,
        weightAtVisitGrams: wt && Number.isFinite(wt) ? wt : null,
        reason: reason.trim(),
        testsPerformed: testsPerformed.trim() || null,
        diagnosis: diagnosis.trim() || null,
        treatment: treatment.trim() || null,
        vetOrders: vetOrdersText.trim() || null,
        cost: cost && Number.isFinite(cost) ? Math.max(0, cost) : null,
        notes: notes.trim() || null,
        nextVisitDate,
      },
      autoReminder,
      createOrderLines
    );
    showToast('ویزیت دامپزشک ثبت شد.');
    onSaved();
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-3">
        <JalaliDateField label="تاریخ ویزیت" valueISO={date} onChangeISO={setDate} />

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            علت مراجعه *
          </label>
          <input
            type="text"
            value={reason}
            onChange={(e) => {
              setReason(e.target.value);
              setErr(null);
            }}
            placeholder="مثلاً چکاپ دوره‌ای، کاهش اشتها..."
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
        </div>

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
              نام کلینیک
            </label>
            <input
              type="text"
              value={clinic}
              onChange={(e) => setClinic(e.target.value)}
              className="w-full px-3 py-2 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
              نام دامپزشک
            </label>
            <input
              type="text"
              value={vetName}
              onChange={(e) => setVetName(e.target.value)}
              className="w-full px-3 py-2 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
            />
          </div>
        </div>

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
              تلفن کلینیک
            </label>
            <input
              type="tel"
              value={clinicPhone}
              onChange={(e) => setClinicPhone(e.target.value)}
              className="w-full px-3 py-2 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
              وزن در مطب (گرم)
            </label>
            <input
              type="text"
              inputMode="decimal"
              value={weightAtVisit}
              onChange={(e) => setWeightAtVisit(e.target.value)}
              className="w-full px-3 py-2 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
            />
          </div>
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            آزمایش‌های انجام‌شده
          </label>
          <input
            type="text"
            value={testsPerformed}
            onChange={(e) => setTestsPerformed(e.target.value)}
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            تشخیص پزشک
          </label>
          <textarea
            rows={2}
            value={diagnosis}
            onChange={(e) => setDiagnosis(e.target.value)}
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            درمان و نسخه
          </label>
          <textarea
            rows={2}
            value={treatment}
            onChange={(e) => setTreatment(e.target.value)}
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            دستورات مراقبتی پزشک (هر خط به‌صورت چک‌لیست تبدیل می‌شود)
          </label>
          <textarea
            rows={2}
            value={vetOrdersText}
            onChange={(e) => setVetOrdersText(e.target.value)}
            placeholder="مثال: توزین صبحگاهی؛ افزودن بروکلی به جیره"
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
          <label className="flex items-center gap-2 text-xs text-[var(--text-secondary)] mt-1.5 cursor-pointer">
            <input
              type="checkbox"
              checked={createOrderLines}
              onChange={(e) => setCreateOrderLines(e.target.checked)}
            />
            <span>ایجاد خودکار چک‌لیست از خطوط دستور پزشک</span>
          </label>
        </div>

        <JalaliDateField
          label="تاریخ مراجعه بعدی (اختیاری)"
          valueISO={nextVisitDate}
          onChangeISO={(iso) => setNextVisitDate(iso)}
          onClear={() => setNextVisitDate(null)}
          placeholder="انتخاب تاریخ پیگیری"
        />

        {nextVisitDate && (
          <label className="flex items-center gap-2 text-xs text-[var(--text-secondary)] cursor-pointer">
            <input
              type="checkbox"
              checked={autoReminder}
              onChange={(e) => setAutoReminder(e.target.checked)}
            />
            <span>ساخت یادآور خودکار برای تاریخ مراجعه بعدی</span>
          </label>
        )}

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            هزینه ویزیت (تومان - اختیاری)
          </label>
          <input
            type="text"
            inputMode="numeric"
            value={costInput}
            onChange={(e) => setCostInput(e.target.value)}
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            یادداشت‌های تکمیلی
          </label>
          <textarea
            rows={2}
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
        </div>
      </div>

      {err && <div className="text-xs font-bold text-[var(--error)]">{err}</div>}

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onCancel}
          className="px-5 py-3 rounded-2xl bg-[var(--surface-variant)] text-sm font-semibold cursor-pointer"
        >
          انصراف
        </button>
        <button
          type="submit"
          className="flex-1 py-3 rounded-2xl bg-[var(--primary)] text-white text-sm font-bold cursor-pointer"
        >
          ذخیره ویزیت
        </button>
      </div>
    </form>
  );
};

export const MedicationFormScreen: React.FC<{
  birdId: string;
  onSaved: () => void;
  onCancel: () => void;
}> = ({ birdId, onSaved, onCancel }) => {
  const { saveMedication, showToast } = useParrot();
  const [name, setName] = useState('');
  const [dose, setDose] = useState('');
  const [times, setTimes] = useState<MedTimeSlot[]>([MedTimeSlot.MORNING]);
  const [startDate, setStartDate] = useState(JalaliUtils.todayISO());
  const [endDate, setEndDate] = useState<string | null>(null);
  const [notes, setNotes] = useState('');
  const [err, setErr] = useState<string | null>(null);

  const toggleSlot = (slot: MedTimeSlot) => {
    setTimes((prev) =>
      prev.includes(slot) ? prev.filter((s) => s !== slot) : [...prev, slot]
    );
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      setErr('نام دارو یا مکمل را وارد کنید.');
      return;
    }
    saveMedication({
      birdId,
      name: name.trim(),
      dose: dose.trim() || null,
      times: times.length > 0 ? times : [MedTimeSlot.MORNING],
      startDate,
      endDate,
      notes: notes.trim() || null,
    });
    showToast('دارو ثبت شد و به یادآورهای روزانه اضافه گردید.');
    onSaved();
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-3.5">
        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            نام دارو یا مکمل *
          </label>
          <input
            type="text"
            value={name}
            onChange={(e) => {
              setName(e.target.value);
              setErr(null);
            }}
            placeholder="مثلاً کلسیم و ویتامین D3"
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            دوز و مقدار مصرف
          </label>
          <input
            type="text"
            value={dose}
            onChange={(e) => setDose(e.target.value)}
            placeholder="مثلاً ۲ قطره در ۳۰ سی‌سی آب"
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-2">
            نوبت‌های مصرف در روز
          </label>
          <div className="grid grid-cols-3 gap-2">
            {Object.values(MedTimeSlot).map((slot) => {
              const selected = times.includes(slot);
              return (
                <button
                  key={slot}
                  type="button"
                  onClick={() => toggleSlot(slot)}
                  className={`py-2 rounded-xl border text-xs font-bold cursor-pointer ${
                    selected
                      ? 'bg-[var(--primary-container)] border-[var(--primary)] text-[var(--on-primary-container)]'
                      : 'bg-[var(--bg)] border-[var(--outline)] text-[var(--text-secondary)]'
                  }`}
                >
                  {MED_TIME_SLOT_META[slot].labelFa}
                </button>
              );
            })}
          </div>
        </div>

        <JalaliDateField label="تاریخ شروع" valueISO={startDate} onChangeISO={setStartDate} />
        <JalaliDateField
          label="تاریخ پایان (اختیاری)"
          valueISO={endDate}
          onChangeISO={(iso) => setEndDate(iso)}
          onClear={() => setEndDate(null)}
          placeholder="ادامه‌دار"
        />

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            توضیحات پزشک
          </label>
          <textarea
            rows={2}
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
        </div>
      </div>

      {err && <div className="text-xs font-bold text-[var(--error)]">{err}</div>}

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onCancel}
          className="px-5 py-3 rounded-2xl bg-[var(--surface-variant)] text-sm font-semibold cursor-pointer"
        >
          انصراف
        </button>
        <button
          type="submit"
          className="flex-1 py-3 rounded-2xl bg-[var(--primary)] text-white text-sm font-bold cursor-pointer"
        >
          ذخیره دارو
        </button>
      </div>
    </form>
  );
};

export const VetOrderFormScreen: React.FC<{
  birdId: string;
  onSaved: () => void;
  onCancel: () => void;
}> = ({ birdId, onSaved, onCancel }) => {
  const { saveVetOrder, showToast } = useParrot();
  const [instruction, setInstruction] = useState('');
  const [category, setCategory] = useState<VetOrderCategory>(VetOrderCategory.GENERAL);
  const [dueDate, setDueDate] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!instruction.trim()) {
      setErr('متن دستور یا توصیه پزشک را بنویسید.');
      return;
    }
    saveVetOrder({
      birdId,
      visitId: null,
      instruction: instruction.trim(),
      category,
      dueDate,
      completed: false,
    });
    showToast('دستور پزشک ثبت شد.');
    onSaved();
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-3.5">
        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            دستور یا توصیه دامپزشک *
          </label>
          <textarea
            rows={3}
            value={instruction}
            onChange={(e) => {
              setInstruction(e.target.value);
              setErr(null);
            }}
            placeholder="مثلاً افزایش رطوبت محیط یا تکرار آزمایش مدفوع..."
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-2">
            دسته‌بندی
          </label>
          <div className="flex flex-wrap gap-2">
            {Object.values(VetOrderCategory).map((cat) => (
              <button
                key={cat}
                type="button"
                onClick={() => setCategory(cat)}
                className={`px-3 py-1.5 rounded-xl border text-xs font-bold cursor-pointer ${
                  category === cat
                    ? 'bg-[var(--primary-container)] border-[var(--primary)] text-[var(--on-primary-container)]'
                    : 'bg-[var(--bg)] border-[var(--outline)] text-[var(--text-secondary)]'
                }`}
              >
                {VET_ORDER_CATEGORY_LABELS[cat]}
              </button>
            ))}
          </div>
        </div>

        <JalaliDateField
          label="مهلت پیگیری (اختیاری)"
          valueISO={dueDate}
          onChangeISO={(iso) => setDueDate(iso)}
          onClear={() => setDueDate(null)}
          placeholder="بدون مهلت مشخص"
        />
      </div>

      {err && <div className="text-xs font-bold text-[var(--error)]">{err}</div>}

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onCancel}
          className="px-5 py-3 rounded-2xl bg-[var(--surface-variant)] text-sm font-semibold cursor-pointer"
        >
          انصراف
        </button>
        <button
          type="submit"
          className="flex-1 py-3 rounded-2xl bg-[var(--primary)] text-white text-sm font-bold cursor-pointer"
        >
          ذخیره دستور
        </button>
      </div>
    </form>
  );
};
