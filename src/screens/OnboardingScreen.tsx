import React, { useState } from 'react';
import { Bell, ChevronLeft, ChevronRight, FlaskConical, Plus, ShieldCheck } from 'lucide-react';
import { ParrotFootIcon } from '../components/Icons';
import { useParrot } from '../context/ParrotContext';

interface OnboardingScreenProps {
  onAddFirstBird: () => void;
  onFinishDemo: () => void;
}

const SLIDES = [
  {
    title: 'پروفایل و پایش وزن دقیق',
    description:
      'وزن و رفتار روزانه طوطی خود را با تقویم شمسی ثبت کنید تا کوچک‌ترین نشانه بیماری را پیش از بحران تشخیص دهید.',
    kind: 'foot' as const,
  },
  {
    title: 'یادآور هوشمند و بدون فراموشی',
    description:
      'زمان تغذیه، تعویض آب تازه، نظافت قفس و نوبت دارو را با یک لمس ثبت و مدیریت کنید.',
    kind: 'bell' as const,
  },
  {
    title: 'تشخیص فوری خوراکی سمی',
    description:
      'پیش از دادن هر میوه یا سبزی، در کمتر از ۲ ثانیه از مجاز یا سمی بودن آن برای طوطی‌تان مطمئن شوید.',
    kind: 'shield' as const,
  },
];

export const OnboardingScreen: React.FC<OnboardingScreenProps> = ({
  onAddFirstBird,
  onFinishDemo,
}) => {
  const { loadDemoData, showToast } = useParrot();
  const [page, setPage] = useState(0);

  const handleDemo = () => {
    loadDemoData(true);
    showToast('داده‌های نمونه (کیوی و سبزی) بارگذاری شد.');
    onFinishDemo();
  };

  const slide = SLIDES[page];
  const isLast = page === SLIDES.length - 1;

  return (
    <div className="min-h-screen bg-[var(--bg)] text-[var(--text-primary)] flex flex-col items-center justify-between p-5 max-w-lg mx-auto">
      <div className="w-full flex items-center justify-between">
        <span className="text-2xl font-extrabold text-[var(--primary)]">طوطی‌یار</span>
        <button
          type="button"
          onClick={handleDemo}
          className="text-xs font-bold text-[var(--primary)] hover:underline px-2 py-1.5 cursor-pointer"
        >
          امتحان با داده نمونه
        </button>
      </div>

      <div className="w-full my-3">
        <img
          src="/assets/img_parrot_hero.jpg"
          alt="تصویر طوطی‌یار"
          className="w-full h-52 object-cover rounded-3xl border border-[var(--outline)]"
        />
      </div>

      <div className="flex-1 flex flex-col items-center justify-center text-center px-2 py-4">
        <div className="w-16 h-16 rounded-full bg-[var(--primary-container)] text-[var(--primary)] flex items-center justify-center mb-4">
          {slide.kind === 'foot' && <ParrotFootIcon className="w-8 h-8" />}
          {slide.kind === 'bell' && <Bell className="w-8 h-8" />}
          {slide.kind === 'shield' && <ShieldCheck className="w-8 h-8" />}
        </div>
        <h2 className="text-xl font-bold text-[var(--text-primary)] mb-2">{slide.title}</h2>
        <p className="text-sm text-[var(--text-secondary)] leading-relaxed max-w-sm">
          {slide.description}
        </p>
      </div>

      <div className="w-full space-y-3">
        <div className="flex items-center justify-center gap-2 mb-3">
          <button
            type="button"
            onClick={() => setPage((p) => Math.max(0, p - 1))}
            disabled={page === 0}
            aria-label="اسلاید قبل"
            className="p-1.5 rounded-xl text-[var(--text-secondary)] disabled:opacity-30 cursor-pointer"
          >
            <ChevronRight className="w-4 h-4" />
          </button>
          {SLIDES.map((_, idx) => (
            <button
              key={idx}
              type="button"
              onClick={() => setPage(idx)}
              aria-label={`اسلاید ${idx + 1}`}
              className={`h-2 rounded-full transition-all cursor-pointer ${
                page === idx ? 'w-6 bg-[var(--primary)]' : 'w-2 bg-[var(--outline)]'
              }`}
            />
          ))}
          <button
            type="button"
            onClick={() => setPage((p) => Math.min(SLIDES.length - 1, p + 1))}
            disabled={isLast}
            aria-label="اسلاید بعد"
            className="p-1.5 rounded-xl text-[var(--text-secondary)] disabled:opacity-30 cursor-pointer"
          >
            <ChevronLeft className="w-4 h-4" />
          </button>
        </div>

        {!isLast ? (
          <button
            type="button"
            onClick={() => setPage((p) => p + 1)}
            className="w-full h-12 rounded-2xl bg-[var(--primary)] text-white font-bold text-sm hover:opacity-95 transition cursor-pointer"
          >
            ادامه
          </button>
        ) : (
          <button
            type="button"
            onClick={onAddFirstBird}
            className="w-full h-12 rounded-2xl bg-[var(--primary)] text-white font-bold text-sm flex items-center justify-center gap-2 hover:opacity-95 transition cursor-pointer"
          >
            <Plus className="w-4 h-4" />
            <span>افزودن اولین پرنده</span>
          </button>
        )}

        <button
          type="button"
          onClick={handleDemo}
          className="w-full h-12 rounded-2xl border border-[var(--outline)] bg-[var(--surface)] text-[var(--text-primary)] font-semibold text-sm flex items-center justify-center gap-2 hover:bg-[var(--surface-variant)] transition cursor-pointer"
        >
          <FlaskConical className="w-4 h-4 text-[var(--primary)]" />
          <span>امتحان با داده‌ی نمونه (کیوی و سبزی)</span>
        </button>
      </div>
    </div>
  );
};
