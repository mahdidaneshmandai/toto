import React, { useMemo, useState } from 'react';
import { Egg, GraduationCap, MessageSquare, Plus, Star, Trash2 } from 'lucide-react';
import { EmptyStateCard, PremiumGate, SummaryPill } from '../components/CommonComponents';
import { JalaliDateField } from '../components/JalaliDateField';
import { TrainingChart } from '../components/TrainingChart';
import { useParrot } from '../context/ParrotContext';
import { TRAINING_TIPS_LIST } from '../data/trainingTips';
import { BREEDING_EVENT_LABELS, BreedingEventType } from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

export const TrainingScreen: React.FC<{ birdId: string }> = ({ birdId }) => {
  const {
    db,
    saveTrainingSession,
    deleteTrainingSession,
    saveVocabulary,
    deleteVocabulary,
    showToast,
  } = useParrot();

  const [tab, setTab] = useState<'sessions' | 'vocab' | 'tips'>('sessions');
  const [showSessionModal, setShowSessionModal] = useState(false);
  const [showVocabModal, setShowVocabModal] = useState(false);

  // Session form
  const [skill, setSkill] = useState('');
  const [minutes, setMinutes] = useState('10');
  const [rating, setRating] = useState(4);
  const [sDate, setSDate] = useState(JalaliUtils.todayISO());
  const [sNote, setSNote] = useState('');

  // Vocab form
  const [word, setWord] = useState('');
  const [learnedDate, setLearnedDate] = useState(JalaliUtils.todayISO());
  const [vNote, setVNote] = useState('');

  const bird = db.birds.find((b) => b.id === birdId);
  const sessions = useMemo(
    () =>
      db.training
        .filter((t) => t.birdId === birdId)
        .sort((a, b) => b.date.localeCompare(a.date)),
    [db.training, birdId]
  );
  const vocab = useMemo(
    () =>
      db.vocabulary
        .filter((v) => v.birdId === birdId)
        .sort((a, b) => b.learnedDate.localeCompare(a.learnedDate)),
    [db.vocabulary, birdId]
  );

  const handleAddSession = (e: React.FormEvent) => {
    e.preventDefault();
    if (!skill.trim()) return;
    const mins = Math.min(600, Math.max(1, Number.parseInt(PersianDigits.toEn(minutes), 10) || 10));
    saveTrainingSession({
      birdId,
      date: sDate,
      minutes: mins,
      skill: skill.trim(),
      rating,
      note: sNote.trim() || null,
    });
    showToast('جلسه تمرین ثبت شد.');
    setSkill('');
    setSNote('');
    setShowSessionModal(false);
  };

  const handleAddVocab = (e: React.FormEvent) => {
    e.preventDefault();
    if (!word.trim()) return;
    saveVocabulary({
      birdId,
      word: word.trim(),
      learnedDate,
      note: vNote.trim() || null,
    });
    showToast('واژه جدید ثبت شد.');
    setWord('');
    setVNote('');
    setShowVocabModal(false);
  };

  return (
    <div className="space-y-4">
      {bird && (
        <div className="text-sm font-bold text-[var(--text-secondary)]">
          برنامه آموزش {bird.name}
        </div>
      )}

      <div className="grid grid-cols-3 gap-1.5 p-1 rounded-2xl bg-[var(--surface-variant)]/70 border border-[var(--outline)]/50">
        {[
          { key: 'sessions' as const, label: 'جلسات تمرین' },
          { key: 'vocab' as const, label: 'دایره لغات' },
          { key: 'tips' as const, label: '۱۲ مقاله آموزشی' },
        ].map((t) => (
          <button
            key={t.key}
            type="button"
            onClick={() => setTab(t.key)}
            className={`py-2 rounded-xl text-xs font-bold cursor-pointer ${
              tab === t.key
                ? 'bg-[var(--surface)] text-[var(--primary)] shadow-sm'
                : 'text-[var(--text-secondary)]'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab === 'sessions' && (
        <div className="space-y-3">
          <TrainingChart sessions={sessions} />

          <div className="flex justify-end">
            <button
              type="button"
              onClick={() => setShowSessionModal(true)}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-2xl bg-[var(--primary)] text-white text-xs font-bold cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>ثبت تمرین</span>
            </button>
          </div>

          {sessions.length === 0 ? (
            <EmptyStateCard
              icon={<GraduationCap className="w-6 h-6" />}
              title="تمرینی ثبت نشده است"
              subtitle="جلسات ۵ تا ۱۰ دقیقه‌ای آموزش را برای پیگیری پیشرفت ثبت کنید."
            />
          ) : (
            <div className="space-y-2">
              {sessions.map((s) => (
                <div
                  key={s.id}
                  className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-3.5 flex items-start justify-between gap-3"
                >
                  <div>
                    <div className="text-sm font-bold text-[var(--text-primary)]">{s.skill}</div>
                    <div className="text-xs text-[var(--text-secondary)] mt-0.5">
                      {JalaliUtils.formatJalali(s.date, 'long')} ·{' '}
                      {PersianDigits.toFaInt(s.minutes)} دقیقه · امتیاز{' '}
                      {PersianDigits.toFaInt(s.rating)} از ۵
                    </div>
                    {s.note && (
                      <div className="text-xs text-[var(--text-secondary)] mt-1">{s.note}</div>
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      deleteTrainingSession(s.id);
                      showToast('جلسه تمرین حذف شد.');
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
      )}

      {tab === 'vocab' && (
        <div className="space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-[var(--text-secondary)]">
              {PersianDigits.toFaInt(vocab.length)} واژه یا سوت آموخته‌شده
            </span>
            <button
              type="button"
              onClick={() => setShowVocabModal(true)}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-2xl bg-[var(--primary)] text-white text-xs font-bold cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>افزودن واژه</span>
            </button>
          </div>

          {vocab.length === 0 ? (
            <EmptyStateCard
              icon={<MessageSquare className="w-6 h-6" />}
              title="واژه‌ای ثبت نشده است"
              subtitle="کلمات، جملات و سوت‌هایی که پرنده یاد گرفته را اینجا جمع‌آوری کنید."
            />
          ) : (
            <div className="space-y-2">
              {vocab.map((v) => (
                <div
                  key={v.id}
                  className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-3.5 flex items-center justify-between gap-3"
                >
                  <div>
                    <div className="text-sm font-bold text-[var(--text-primary)]">{v.word}</div>
                    <div className="text-xs text-[var(--text-secondary)] mt-0.5">
                      {JalaliUtils.formatJalali(v.learnedDate, 'long')}
                      {v.note ? ` · ${v.note}` : ''}
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      deleteVocabulary(v.id);
                      showToast('واژه حذف شد.');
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
      )}

      {tab === 'tips' && (
        <div className="space-y-3">
          {TRAINING_TIPS_LIST.map((tip) => (
            <div
              key={tip.id}
              className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-2"
            >
              <div className="flex items-center justify-between gap-2">
                <h3 className="text-sm font-bold text-[var(--text-primary)]">{tip.titleFa}</h3>
                <span className="px-2.5 py-0.5 rounded-full bg-[var(--primary-container)] text-[var(--on-primary-container)] text-[11px] font-bold">
                  {tip.categoryFa}
                </span>
              </div>
              <p className="text-xs text-[var(--text-secondary)] leading-relaxed">{tip.summaryFa}</p>
              <ul className="list-disc pr-5 space-y-1 text-xs text-[var(--text-primary)] leading-relaxed">
                {tip.points.map((pt) => (
                  <li key={pt}>{pt}</li>
                ))}
              </ul>
            </div>
          ))}
        </div>
      )}

      {showSessionModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <form
            onSubmit={handleAddSession}
            className="w-full max-w-sm rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 space-y-3.5 shadow-xl"
          >
            <h3 className="text-base font-bold">ثبت جلسه تمرین</h3>
            <input
              type="text"
              value={skill}
              onChange={(e) => setSkill(e.target.value)}
              placeholder="مهارت تمرین‌شده (مثلاً Step Up)"
              className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
              required
            />
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs text-[var(--text-secondary)] mb-1">مدت (دقیقه)</label>
                <input
                  type="text"
                  inputMode="numeric"
                  value={minutes}
                  onChange={(e) => setMinutes(e.target.value)}
                  className="w-full px-3 py-2 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
                />
              </div>
              <div>
                <label className="block text-xs text-[var(--text-secondary)] mb-1">امتیاز (۱ تا ۵)</label>
                <div className="flex items-center gap-1 pt-1.5">
                  {[1, 2, 3, 4, 5].map((r) => (
                    <button
                      key={r}
                      type="button"
                      onClick={() => setRating(r)}
                      className="cursor-pointer"
                    >
                      <Star
                        className={`w-5 h-5 ${
                          r <= rating
                            ? 'fill-[var(--secondary)] text-[var(--secondary)]'
                            : 'text-[var(--outline)]'
                        }`}
                      />
                    </button>
                  ))}
                </div>
              </div>
            </div>
            <JalaliDateField label="تاریخ" valueISO={sDate} onChangeISO={setSDate} />
            <input
              type="text"
              value={sNote}
              onChange={(e) => setSNote(e.target.value)}
              placeholder="یادداشت (اختیاری)"
              className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowSessionModal(false)}
                className="px-4 py-2 rounded-xl bg-[var(--surface-variant)] text-sm cursor-pointer"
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

      {showVocabModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <form
            onSubmit={handleAddVocab}
            className="w-full max-w-sm rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 space-y-3.5 shadow-xl"
          >
            <h3 className="text-base font-bold">افزودن واژه یا سوت</h3>
            <input
              type="text"
              value={word}
              onChange={(e) => setWord(e.target.value)}
              placeholder="کلمه یا صوت"
              className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
              required
            />
            <JalaliDateField
              label="تاریخ یادگیری"
              valueISO={learnedDate}
              onChangeISO={setLearnedDate}
            />
            <input
              type="text"
              value={vNote}
              onChange={(e) => setVNote(e.target.value)}
              placeholder="یادداشت (اختیاری)"
              className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowVocabModal(false)}
                className="px-4 py-2 rounded-xl bg-[var(--surface-variant)] text-sm cursor-pointer"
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

export const BreedingScreen: React.FC<{
  birdId: string;
  onOpenPremium: () => void;
}> = ({ birdId, onOpenPremium }) => {
  const { db, limits, saveBreedingEvent, deleteBreedingEvent, showToast } = useParrot();
  const [showModal, setShowModal] = useState(false);
  const [eventType, setEventType] = useState<BreedingEventType>(BreedingEventType.EGG_LAID);
  const [date, setDate] = useState(JalaliUtils.todayISO());
  const [countInput, setCountInput] = useState('1');
  const [note, setNote] = useState('');

  const events = useMemo(
    () =>
      db.breeding
        .filter((b) => b.birdId === birdId)
        .sort((a, b) => b.date.localeCompare(a.date)),
    [db.breeding, birdId]
  );

  const totalEggs = events
    .filter((e) => e.type === BreedingEventType.EGG_LAID)
    .reduce((sum, e) => sum + (e.count ?? 1), 0);
  const totalHatched = events
    .filter((e) => e.type === BreedingEventType.HATCHED)
    .reduce((sum, e) => sum + (e.count ?? 1), 0);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const count = countInput.trim()
      ? Math.min(50, Math.max(0, Number.parseInt(PersianDigits.toEn(countInput), 10) || 0))
      : null;
    saveBreedingEvent({
      birdId,
      date,
      type: eventType,
      count,
      note: note.trim() || null,
    });
    showToast('رویداد تولیدمثل ثبت شد.');
    setNote('');
    setShowModal(false);
  };

  return (
    <PremiumGate
      isPremium={limits.canBreeding}
      featureName="دفترچه تولیدمثل و تخم‌گذاری"
      description="ثبت تاریخ تخم‌گذاری، تخم‌های بدون نطفه، خروج جوجه و محاسبه آمار هر دوره در نسخه کامل فعال است."
      onUpgradeClick={onOpenPremium}
    >
      <div className="space-y-4">
        <div className="grid grid-cols-2 gap-2.5">
          <SummaryPill label="مجموع تخم‌ها" value={PersianDigits.toFaInt(totalEggs)} tone="secondary" />
          <SummaryPill label="جوجه‌های متولدشده" value={PersianDigits.toFaInt(totalHatched)} tone="tertiary" />
        </div>

        <div className="flex justify-end">
          <button
            type="button"
            onClick={() => setShowModal(true)}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-2xl bg-[var(--primary)] text-white text-xs font-bold cursor-pointer"
          >
            <Plus className="w-4 h-4" />
            <span>ثبت رویداد</span>
          </button>
        </div>

        {events.length === 0 ? (
          <EmptyStateCard
            icon={<Egg className="w-6 h-6" />}
            title="رویدادی ثبت نشده است"
            subtitle="تخم‌گذاری‌ها و زمان تخمینی جوجه شدن را اینجا پیگیری کنید."
          />
        ) : (
          <div className="space-y-2">
            {events.map((ev) => (
              <div
                key={ev.id}
                className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-3.5 flex items-start justify-between gap-3"
              >
                <div>
                  <div className="text-sm font-bold text-[var(--text-primary)]">
                    {BREEDING_EVENT_LABELS[ev.type]}
                    {ev.count !== null && ev.count !== undefined
                      ? ` (${PersianDigits.toFaInt(ev.count)})`
                      : ''}
                  </div>
                  <div className="text-xs text-[var(--text-secondary)] mt-0.5">
                    {JalaliUtils.formatJalali(ev.date, 'long')}
                    {ev.type === BreedingEventType.EGG_LAID &&
                      ` · تخمین خروج: ${JalaliUtils.formatJalali(
                        JalaliUtils.addDaysISO(ev.date, 19),
                        'short'
                      )}`}
                  </div>
                  {ev.note && (
                    <div className="text-xs text-[var(--text-secondary)] mt-1">{ev.note}</div>
                  )}
                </div>
                <button
                  type="button"
                  onClick={() => {
                    deleteBreedingEvent(ev.id);
                    showToast('رویداد حذف شد.');
                  }}
                  className="p-1.5 text-[var(--text-secondary)] hover:text-[var(--error)] cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        )}

        {showModal && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
            <form
              onSubmit={handleSave}
              className="w-full max-w-sm rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 space-y-3.5 shadow-xl"
            >
              <h3 className="text-base font-bold">ثبت رویداد تولیدمثل</h3>
              <div className="grid grid-cols-2 gap-2">
                {Object.values(BreedingEventType).map((t) => (
                  <button
                    key={t}
                    type="button"
                    onClick={() => setEventType(t)}
                    className={`py-2 px-2 rounded-xl border text-xs font-bold cursor-pointer ${
                      eventType === t
                        ? 'bg-[var(--primary-container)] border-[var(--primary)] text-[var(--on-primary-container)]'
                        : 'bg-[var(--bg)] border-[var(--outline)]'
                    }`}
                  >
                    {BREEDING_EVENT_LABELS[t]}
                  </button>
                ))}
              </div>
              <JalaliDateField label="تاریخ" valueISO={date} onChangeISO={setDate} />
              <div>
                <label className="block text-xs text-[var(--text-secondary)] mb-1">تعداد</label>
                <input
                  type="text"
                  inputMode="numeric"
                  value={countInput}
                  onChange={(e) => setCountInput(e.target.value)}
                  className="w-full px-3 py-2 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
                />
              </div>
              <input
                type="text"
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="یادداشت (اختیاری)"
                className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm"
              />
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setShowModal(false)}
                  className="px-4 py-2 rounded-xl bg-[var(--surface-variant)] text-sm cursor-pointer"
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
    </PremiumGate>
  );
};
