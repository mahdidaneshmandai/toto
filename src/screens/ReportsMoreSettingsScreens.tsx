import React, { useRef, useState } from 'react';
import {
  BatteryCharging,
  CheckCircle2,
  ChevronLeft,
  Crown,
  Download,
  Egg,
  FileDown,
  FileText,
  GraduationCap,
  Printer,
  Settings as SettingsIcon,
  ShieldCheck,
  Upload,
} from 'lucide-react';
import {
  ConfirmActionDialog,
  EmptyStateCard,
  PremiumGate,
  VetDisclaimerBanner,
} from '../components/CommonComponents';
import { useParrot } from '../context/ParrotContext';
import { BRAND_BATTERY_GUIDES } from '../data/referenceData';
import { findSpeciesById } from '../data/species';
import { PREMIUM_PRICE_TEXT } from '../services/premiumService';
import { ReportService } from '../services/reportService';
import { WeightService } from '../services/weightService';
import { DARK_MODE_LABELS, DarkModePref } from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

export const ReportsScreen: React.FC<{
  initialBirdId?: string | null;
  onUpgradeClick: () => void;
}> = ({ initialBirdId, onUpgradeClick }) => {
  const {
    db,
    limits,
    selectedBird,
    exportBackupZipBytes,
    restoreBackupBytes,
    showToast,
  } = useParrot();

  const [chosenBirdId, setChosenBirdId] = useState<string | null>(
    initialBirdId ?? selectedBird?.id ?? db.birds[0]?.id ?? null
  );
  const [pendingRestoreBytes, setPendingRestoreBytes] = useState<Uint8Array | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const bird = db.birds.find((b) => b.id === chosenBirdId) ?? db.birds[0] ?? null;

  const handlePrint = () => {
    if (!bird) return;
    const html = ReportService.buildReportHtml(
      bird,
      db.weights.filter((w) => w.birdId === bird.id),
      db.careLogs.filter((c) => c.birdId === bird.id),
      db.medications.filter((m) => m.birdId === bird.id),
      db.vetVisits.filter((v) => v.birdId === bird.id),
      db.vetOrders.filter((o) => o.birdId === bird.id)
    );
    const ok = ReportService.printReportHtml(html);
    if (!ok) {
      ReportService.downloadReportHtml(bird.name, html);
      showToast('فایل HTML گزارش A4 دانلود شد.');
    }
  };

  const handleDownloadHtml = () => {
    if (!bird) return;
    const html = ReportService.buildReportHtml(
      bird,
      db.weights.filter((w) => w.birdId === bird.id),
      db.careLogs.filter((c) => c.birdId === bird.id),
      db.medications.filter((m) => m.birdId === bird.id),
      db.vetVisits.filter((v) => v.birdId === bird.id),
      db.vetOrders.filter((o) => o.birdId === bird.id)
    );
    ReportService.downloadReportHtml(bird.name, html);
    showToast('فایل گزارش A4 دانلود شد.');
  };

  const handleExportZip = async () => {
    try {
      const bytes = await exportBackupZipBytes();
      const copy = new Uint8Array(bytes.byteLength);
      copy.set(bytes);
      const blob = new Blob([copy.buffer], { type: 'application/zip' });
      const url = URL.createObjectURL(blob);
      const dateStamp = JalaliUtils.todayISO().replace(/-/g, '');
      const a = document.createElement('a');
      a.href = url;
      a.download = `parrotyar-backup-${dateStamp}.zip`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
      showToast('فایل پشتیبان ZIP با موفقیت ذخیره شد.');
    } catch {
      showToast('خطا در ساخت فایل پشتیبان.');
    }
  };

  const handleImportFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    try {
      const buf = await file.arrayBuffer();
      const bytes = new Uint8Array(buf);
      if (bytes.length === 0) {
        showToast('فایل انتخاب‌شده خالی است.');
        return;
      }
      setPendingRestoreBytes(bytes);
    } catch {
      showToast('خطا در خواندن فایل انتخاب‌شده.');
    }
  };

  return (
    <div className="space-y-4">
      <PremiumGate
        isPremium={limits.canExportPdf && limits.canBackup}
        featureName="گزارش PDF دامپزشکی و پشتیبان‌گیری ZIP / JSON"
        description="خروجی حرفه‌ای A4 با نمودار وزن، دارو و ویزیت‌ها و همچنین پشتیبان‌گیری کامل اطلاعات در نسخه کامل فعال است."
        onUpgradeClick={onUpgradeClick}
      >
        <div className="space-y-4">
          {!bird ? (
            <EmptyStateCard
              icon={<FileText className="w-6 h-6" />}
              title="پرنده‌ای برای گزارش وجود ندارد"
              subtitle="ابتدا یک پرنده اضافه کنید یا از بخش تنظیمات داده‌ی نمونه را بارگذاری کنید."
            />
          ) : (
            <>
              <div className="flex flex-wrap gap-2">
                {db.birds.map((b) => (
                  <button
                    key={b.id}
                    type="button"
                    onClick={() => setChosenBirdId(b.id)}
                    className={`px-3.5 py-1.5 rounded-full text-xs font-bold border cursor-pointer ${
                      b.id === bird.id
                        ? 'bg-[var(--primary)] text-white border-[var(--primary)]'
                        : 'bg-[var(--surface)] text-[var(--text-secondary)] border-[var(--outline)]'
                    }`}
                  >
                    {b.name}
                  </button>
                ))}
              </div>

              {(() => {
                const birdWeights = db.weights.filter((w) => w.birdId === bird.id);
                const stats = WeightService.computeStats(birdWeights);
                const sp = findSpeciesById(bird.speciesId);
                const activeOrdersCount = db.vetOrders.filter(
                  (o) => o.birdId === bird.id && !o.completed
                ).length;

                return (
                  <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-1.5 text-xs text-[var(--text-secondary)]">
                    <div className="text-base font-bold text-[var(--text-primary)]">
                      پیش‌نمایش گزارش {bird.name}
                    </div>
                    <div>
                      گونه: {sp?.nameFa ?? 'نامشخص'} · سن: {JalaliUtils.ageText(bird.birthday)}
                    </div>
                    <div>تاریخ صدور: {JalaliUtils.formatJalali(JalaliUtils.todayISO(), 'long')}</div>
                    <div>
                      تعداد رکوردهای وزن: {PersianDigits.toFaInt(birdWeights.length)} · آخرین وزن:{' '}
                      {stats.latestGrams !== null
                        ? `${PersianDigits.toFa(stats.latestGrams, 1)} گرم`
                        : '—'}
                    </div>
                    <div>
                      ویزیت‌ها:{' '}
                      {PersianDigits.toFaInt(
                        db.vetVisits.filter((v) => v.birdId === bird.id).length
                      )}{' '}
                      · داروها:{' '}
                      {PersianDigits.toFaInt(
                        db.medications.filter((m) => m.birdId === bird.id).length
                      )}{' '}
                      · دستورات فعال پزشک: {PersianDigits.toFaInt(activeOrdersCount)}
                    </div>
                  </div>
                );
              })()}

              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={handlePrint}
                  className="flex-1 py-3 rounded-2xl bg-[var(--primary)] text-white text-sm font-bold flex items-center justify-center gap-2 hover:opacity-90 cursor-pointer"
                >
                  <Printer className="w-4 h-4" />
                  <span>چاپ A4 / ذخیره PDF</span>
                </button>
                <button
                  type="button"
                  onClick={handleDownloadHtml}
                  aria-label="دانلود فایل HTML گزارش"
                  className="px-4 py-3 rounded-2xl border border-[var(--outline)] bg-[var(--surface)] text-xs font-bold flex items-center gap-1.5 hover:bg-[var(--surface-variant)] cursor-pointer"
                >
                  <FileDown className="w-4 h-4" />
                  <span>HTML</span>
                </button>
              </div>
            </>
          )}

          <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-3">
            <h3 className="text-sm font-bold text-[var(--text-primary)]">
              پشتیبان‌گیری آفلاین (ZIP / JSON)
            </h3>
            <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
              تمامی پروفایل‌ها، عکس‌ها، وزن‌ها، یادآورها و سوابق پزشکی به‌صورت بسته فشرده ZIP دارای تایید سلامت فایل (SHA-256) ذخیره و بازیابی می‌شوند (فایل‌های JSON قدیمی هم پشتیبانی می‌شوند).
            </p>
            <div className="grid grid-cols-2 gap-2.5">
              <button
                type="button"
                onClick={handleExportZip}
                className="py-2.5 px-3 rounded-2xl border border-[var(--outline)] bg-[var(--bg)] text-xs font-bold flex items-center justify-center gap-1.5 hover:border-[var(--primary)] cursor-pointer"
              >
                <Download className="w-4 h-4 text-[var(--primary)]" />
                <span>خروجی پشتیبان</span>
              </button>
              <button
                type="button"
                onClick={() => fileInputRef.current?.click()}
                className="py-2.5 px-3 rounded-2xl border border-[var(--outline)] bg-[var(--bg)] text-xs font-bold flex items-center justify-center gap-1.5 hover:border-[var(--primary)] cursor-pointer"
              >
                <Upload className="w-4 h-4 text-[var(--primary)]" />
                <span>بازیابی فایل</span>
              </button>
              <input
                ref={fileInputRef}
                type="file"
                accept=".zip,.json,application/zip,application/json"
                onChange={handleImportFile}
                className="hidden"
              />
            </div>
          </div>
        </div>
      </PremiumGate>

      <VetDisclaimerBanner />

      <ConfirmActionDialog
        open={Boolean(pendingRestoreBytes)}
        title="جایگزینی کل داده‌ها"
        message="با بازیابی این فایل، تمام اطلاعات فعلی جایگزین کل داده‌های فایل پشتیبان می‌شود. ادامه می‌دهید؟"
        confirmLabel="بله، بازیابی شود"
        destructive
        onConfirm={async () => {
          if (pendingRestoreBytes) {
            try {
              await restoreBackupBytes(pendingRestoreBytes);
              showToast('بازیابی فایل پشتیبان با موفقیت انجام شد.');
            } catch (err) {
              const msg = err instanceof Error ? err.message : 'فایل پشتیبان معتبر نیست.';
              showToast(msg);
            }
          }
          setPendingRestoreBytes(null);
        }}
        onCancel={() => setPendingRestoreBytes(null)}
      />
    </div>
  );
};

export const MoreScreen: React.FC<{
  onOpenTraining: (birdId: string) => void;
  onOpenBreeding: (birdId: string) => void;
  onOpenReports: () => void;
  onOpenPremium: () => void;
  onOpenSettings: () => void;
}> = ({ onOpenTraining, onOpenBreeding, onOpenReports, onOpenPremium, onOpenSettings }) => {
  const { settings, selectedBird } = useParrot();

  return (
    <div className="space-y-3">
      <button
        type="button"
        onClick={onOpenPremium}
        className={`w-full text-right rounded-3xl border p-4 flex items-center justify-between gap-3 transition cursor-pointer ${
          settings.isPremium
            ? 'bg-[var(--tertiary-container)]/70 border-[var(--tertiary)]/40'
            : 'bg-[var(--secondary-container)]/70 border-[var(--secondary)]/40'
        }`}
      >
        <div className="flex items-center gap-3">
          <Crown className="w-7 h-7 text-[var(--secondary)] shrink-0" />
          <div>
            <div className="text-sm font-bold text-[var(--text-primary)]">
              {settings.isPremium ? 'نسخه کامل فعال است' : 'ارتقا به طوطی‌یار ویژه'}
            </div>
            <div className="text-xs text-[var(--text-secondary)]">
              {settings.isPremium
                ? 'تمام امکانات نامحدود باز هستند'
                : 'پرداخت یک‌باره · بدون اشتراک ماهانه'}
            </div>
          </div>
        </div>
        <ChevronLeft className="w-5 h-5 text-[var(--text-secondary)] shrink-0" />
      </button>

      {selectedBird && (
        <>
          <button
            type="button"
            onClick={() => onOpenTraining(selectedBird.id)}
            className="w-full text-right rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3 hover:border-[var(--primary)] cursor-pointer"
          >
            <div className="flex items-center gap-3">
              <GraduationCap className="w-5 h-5 text-[var(--primary)] shrink-0" />
              <div>
                <div className="text-sm font-bold">آموزش و دایره لغات</div>
                <div className="text-xs text-[var(--text-secondary)]">
                  ثبت تمرین، کلمات و ۱۲ مقاله آموزشی
                </div>
              </div>
            </div>
            <ChevronLeft className="w-4 h-4 text-[var(--text-secondary)]" />
          </button>

          <button
            type="button"
            onClick={() => onOpenBreeding(selectedBird.id)}
            className="w-full text-right rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3 hover:border-[var(--primary)] cursor-pointer"
          >
            <div className="flex items-center gap-3">
              <Egg className="w-5 h-5 text-[var(--secondary)] shrink-0" />
              <div>
                <div className="text-sm font-bold">ثبت رویدادهای تولیدمثل</div>
                <div className="text-xs text-[var(--text-secondary)]">
                  تخم‌گذاری، جوجه و آمار دوره
                </div>
              </div>
            </div>
            <ChevronLeft className="w-4 h-4 text-[var(--text-secondary)]" />
          </button>
        </>
      )}

      <button
        type="button"
        onClick={onOpenReports}
        className="w-full text-right rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3 hover:border-[var(--primary)] cursor-pointer"
      >
        <div className="flex items-center gap-3">
          <FileText className="w-5 h-5 text-[var(--primary)] shrink-0" />
          <div>
            <div className="text-sm font-bold">گزارش دامپزشک (PDF) و پشتیبان</div>
            <div className="text-xs text-[var(--text-secondary)]">
              چاپ A4 فارسی و خروجی ZIP / JSON
            </div>
          </div>
        </div>
        <ChevronLeft className="w-4 h-4 text-[var(--text-secondary)]" />
      </button>

      <button
        type="button"
        onClick={onOpenSettings}
        className="w-full text-right rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 flex items-center justify-between gap-3 hover:border-[var(--primary)] cursor-pointer"
      >
        <div className="flex items-center gap-3">
          <SettingsIcon className="w-5 h-5 text-[var(--primary)] shrink-0" />
          <div>
            <div className="text-sm font-bold">تنظیمات و حریم خصوصی</div>
            <div className="text-xs text-[var(--text-secondary)]">
              تم تاریک، اعلان‌ها، داده‌های نمونه و نسخه برنامه
            </div>
          </div>
        </div>
        <ChevronLeft className="w-4 h-4 text-[var(--text-secondary)]" />
      </button>
    </div>
  );
};

export const PremiumScreen: React.FC = () => {
  const { settings } = useParrot();
  const [notice, setNotice] = useState<string | null>(null);

  const benefits = [
    'ثبت نامحدود پروفایل طوطی‌ها',
    'یادآورهای نامحدود و نوبت‌دهی هوشمند',
    'دسترسی کامل به تمامی ۱۲ راهنمای جامع گونه‌ها',
    'باز شدن کامل فهرست ۸۵+ خوراکی مجاز و سمی',
    'نمودار وزن نامحدود (۱ سال و تمام تاریخچه)',
    'تولید گزارش PDF آماده چاپ A4 برای دامپزشک',
    'خروجی و بازیابی کامل فایل پشتیبان',
    'مدیریت سوابق تولیدمثل و تخم‌گذاری',
  ];

  return (
    <div className="space-y-4">
      <div className="rounded-3xl bg-[var(--primary-container)] border border-[var(--primary)]/30 p-6 text-center space-y-2">
        <Crown className="w-11 h-11 text-[var(--primary)] mx-auto" />
        <h2 className="text-xl font-bold text-[var(--on-primary-container)]">طوطی‌یار ویژه</h2>
        <p className="text-xs text-[var(--text-secondary)]">
          یک‌بار پرداخت همیشگی، بدون تمدید ماهانه
        </p>
        <div className="text-xl font-extrabold text-[var(--primary-dark)] pt-1">
          {PREMIUM_PRICE_TEXT}
        </div>
      </div>

      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-2.5">
        {benefits.map((b) => (
          <div key={b} className="flex items-center gap-2.5 text-sm">
            <CheckCircle2 className="w-4 h-4 text-[var(--tertiary)] shrink-0" />
            <span>{b}</span>
          </div>
        ))}
      </div>

      {settings.isPremium ? (
        <div className="rounded-2xl bg-[var(--tertiary-container)] text-[var(--on-tertiary-container)] p-4 text-sm font-bold text-center">
          نسخه کامل فعال است.
        </div>
      ) : (
        <div className="space-y-2.5">
          <button
            type="button"
            onClick={() =>
              setNotice(
                'درگاه پرداخت درون‌برنامه‌ای کافه‌بازار فقط در نسخه اندروید فعال است. برای آزمایش امکانات کامل در نسخه وب می‌توانید از بخش تنظیمات ۷ بار روی ردیف نسخه ضربه بزنید.'
              )
            }
            className="w-full py-3.5 rounded-2xl bg-[var(--primary)] text-white text-sm font-bold hover:opacity-90 cursor-pointer"
          >
            خرید نسخه ویژه ({PREMIUM_PRICE_TEXT})
          </button>
          {notice && (
            <div className="rounded-2xl bg-[var(--surface-variant)] border border-[var(--outline)] p-3.5 text-xs text-[var(--text-secondary)] leading-relaxed">
              {notice}
            </div>
          )}
        </div>
      )}
    </div>
  );
};

export const SettingsScreen: React.FC<{
  onOpenReports: () => void;
  onOpenBatteryGuide: () => void;
}> = ({ onOpenReports, onOpenBatteryGuide }) => {
  const {
    settings,
    setDarkMode,
    setNotificationsEnabled,
    loadDemoData,
    clearDemoData,
    toggleDevPremium,
    showToast,
  } = useParrot();

  const [versionTaps, setVersionTaps] = useState(0);

  const handleVersionTap = () => {
    const next = versionTaps + 1;
    if (next >= 7) {
      setVersionTaps(0);
      toggleDevPremium();
    } else {
      setVersionTaps(next);
    }
  };

  return (
    <div className="space-y-4">
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-3">
        <h3 className="text-sm font-bold">ظاهر و حالت تاریک</h3>
        <div className="flex flex-wrap gap-2">
          {Object.values(DarkModePref).map((mode) => (
            <button
              key={mode}
              type="button"
              onClick={() => setDarkMode(mode)}
              className={`px-3.5 py-2 rounded-full text-xs font-bold border cursor-pointer ${
                settings.darkMode === mode
                  ? 'bg-[var(--primary)] text-white border-[var(--primary)]'
                  : 'bg-[var(--bg)] text-[var(--text-secondary)] border-[var(--outline)]'
              }`}
            >
              {DARK_MODE_LABELS[mode]}
            </button>
          ))}
        </div>
      </div>

      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-3">
        <div className="flex items-center justify-between gap-3">
          <div>
            <h3 className="text-sm font-bold">اعلان یادآورها</h3>
            <p className="text-xs text-[var(--text-secondary)] mt-0.5">
              یادآوری زمان تغذیه، تعویض آب و دارو
            </p>
          </div>
          <button
            type="button"
            onClick={() => setNotificationsEnabled(!settings.notificationsEnabled)}
            className={`px-3.5 py-1.5 rounded-full text-xs font-bold cursor-pointer ${
              settings.notificationsEnabled
                ? 'bg-[var(--primary)] text-white'
                : 'bg-[var(--surface-variant)] text-[var(--text-secondary)]'
            }`}
          >
            {settings.notificationsEnabled ? 'فعال' : 'غیرفعال'}
          </button>
        </div>

        <button
          type="button"
          onClick={onOpenBatteryGuide}
          className="w-full py-2.5 px-3 rounded-2xl border border-[var(--outline)] text-xs font-bold flex items-center justify-center gap-2 hover:bg-[var(--surface-variant)] cursor-pointer"
        >
          <BatteryCharging className="w-4 h-4 text-[var(--primary)]" />
          <span>راهنمای تنظیمات باتری (شیائومی، سامسونگ، هواوی...)</span>
        </button>
      </div>

      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-3">
        <h3 className="text-sm font-bold">مدیریت داده‌ها</h3>
        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => {
              loadDemoData(false);
              showToast('داده‌های نمونه (کیوی و سبزی) بارگذاری شد.');
            }}
            className="py-2.5 rounded-2xl border border-[var(--outline)] text-xs font-bold hover:border-[var(--primary)] cursor-pointer"
          >
            بارگذاری نمونه
          </button>
          <button
            type="button"
            onClick={() => {
              clearDemoData();
              showToast('داده‌های نمونه حذف شدند.');
            }}
            className="py-2.5 rounded-2xl border border-[var(--error)]/40 text-xs font-bold text-[var(--error)] hover:bg-[var(--error-container)]/40 cursor-pointer"
          >
            حذف داده نمونه
          </button>
        </div>
        <button
          type="button"
          onClick={onOpenReports}
          className="w-full py-3 rounded-2xl bg-[var(--primary)] text-white text-xs font-bold cursor-pointer"
        >
          پشتیبان‌گیری و گزارش PDF
        </button>
      </div>

      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-3">
        <div className="flex items-center gap-2">
          <ShieldCheck className="w-5 h-5 text-[var(--primary)]" />
          <h3 className="text-sm font-bold">حریم خصوصی و امنیت</h3>
        </div>
        <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
          تمام اطلاعات پرنده‌های شما فقط در مرورگر همین دستگاه ذخیره می‌شود، هیچ حساب کاربری ساخته نمی‌شود و اتصال اینترنت تنها هنگام باز کردن مجله روزانه استفاده می‌گردد.
        </p>

        <button
          type="button"
          onClick={handleVersionTap}
          className="w-full pt-3 border-t border-[var(--outline)]/60 flex items-center justify-between text-xs cursor-pointer"
        >
          <span className="font-semibold">درباره طوطی‌یار · نسخه ۱٫۰٫۰</span>
          <span className="font-bold text-[var(--primary)]">
            {settings.isPremium ? 'نسخه ویژه' : 'نسخه رایگان'}
          </span>
        </button>
      </div>
    </div>
  );
};

export const BatteryGuideScreen: React.FC = () => (
  <div className="space-y-3">
    <div className="rounded-2xl bg-[var(--primary-container)]/60 p-4 text-xs text-[var(--on-primary-container)] leading-relaxed">
      در گوشی‌های اندرویدی، سیستم مدیریت باتری ممکن است یادآورهای پس‌زمینه را به تأخیر بیندازد. مراحل زیر را بر اساس برند گوشی خود انجام دهید:
    </div>
    {BRAND_BATTERY_GUIDES.map((g) => (
      <div
        key={g.brandFa}
        className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-2"
      >
        <h3 className="text-sm font-bold text-[var(--text-primary)]">{g.brandFa}</h3>
        <ol className="list-decimal pr-5 space-y-1 text-xs text-[var(--text-secondary)] leading-relaxed">
          {g.steps.map((s) => (
            <li key={s}>{s}</li>
          ))}
        </ol>
      </div>
    ))}
  </div>
);
