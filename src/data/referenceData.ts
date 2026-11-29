export interface ScientificSourceItem {
  id: string;
  name: string;
  domain: string;
  url: string;
  descriptionFa: string;
}

export const SCIENTIFIC_SOURCES: ScientificSourceItem[] = [
  {
    id: 'aav',
    name: 'انجمن دامپزشکان پرندگان (AAV)',
    domain: 'aav.org',
    url: 'https://www.aav.org',
    descriptionFa: 'منبع مرجع دامپزشکی بالینی پرندگان برای تشخیص زودهنگام علائم بیماری، ایمنی دارو و مراقبت‌های اورژانسی.',
  },
  {
    id: 'lafeber',
    name: 'پایگاه علمی LafeberVet',
    domain: 'lafeber.com/vet',
    url: 'https://lafeber.com/vet/',
    descriptionFa: 'راهنماهای دامپزشکی تخصصی تغذیه طوطی‌سانان، مسمومیت‌های غذایی و خانگی و اصول معاینه پرندگان.',
  },
  {
    id: 'wpt',
    name: 'بنیاد جهانی طوطی‌ها (World Parrot Trust)',
    domain: 'parrots.org',
    url: 'https://www.parrots.org',
    descriptionFa: 'دانشنامه زیست‌شناسی و نگهداری گونه‌های طوطی، استانداردهای قفس، غنی‌سازی محیطی و رفتارشناسی.',
  },
  {
    id: 'cornell',
    name: 'آزمایشگاه پرنده‌شناسی کرنل (Cornell Lab of Ornithology)',
    domain: 'birds.cornell.edu',
    url: 'https://www.birds.cornell.edu',
    descriptionFa: 'منابع پژوهشی پرنده‌شناسی، رده‌بندی زیستی و بوم‌شناسی گونه‌های پرندگان.',
  },
  {
    id: 'merck',
    name: 'راهنمای دامپزشکی مرک (Merck Veterinary Manual)',
    domain: 'merckvetmanual.com',
    url: 'https://www.merckvetmanual.com/exotic-and-laboratory-animals/pet-birds',
    descriptionFa: 'مرجع علمی بیماری‌های متابولیک، مسمومیت‌های فلزات سنگین، تنفسی و مدیریت پرندگان زینتی.',
  },
];

export interface BrandBatteryGuide {
  brandFa: string;
  steps: string[];
}

export const BRAND_BATTERY_GUIDES: BrandBatteryGuide[] = [
  {
    brandFa: 'شیائومی، ردمی و پوکو (MIUI / HyperOS)',
    steps: [
      'وارد تنظیمات گوشی ← برنامه‌ها (Apps) ← مدیریت برنامه‌ها (Manage apps) ← طوطی‌یار شوید.',
      'گزینه «شروع خودکار» (Autostart) را روشن کنید.',
      'در بخش «صرفه‌جویی باتری» (Battery saver)، گزینه «بدون محدودیت» (No restrictions) را انتخاب کنید.',
    ],
  },
  {
    brandFa: 'سامسونگ (One UI)',
    steps: [
      'وارد تنظیمات گوشی ← برنامه‌ها (Apps) ← طوطی‌یار ← باتری (Battery) شوید و حالت «نامحدود» (Unrestricted) را انتخاب کنید.',
      'در مسیر تنظیمات ← مراقبت از دستگاه (Device care) ← باتری ← محدودیت‌های استفاده در پس‌زمینه، طوطی‌یار را به فهرست «برنامه‌های هرگز نخوابنده» (Never sleeping apps) اضافه کنید.',
    ],
  },
  {
    brandFa: 'هواوی و آنر (EMUI / MagicOS)',
    steps: [
      'وارد تنظیمات ← باتری (Battery) ← راه‌اندازی برنامه‌ها (App launch) شوید.',
      'طوطی‌یار را پیدا کرده، حالت «مدیریت خودکار» را خاموش کنید و هر سه گزینه «راه‌اندازی خودکار»، «راه‌اندازی ثانویه» و «اجرا در پس‌زمینه» را روشن بگذارید.',
    ],
  },
  {
    brandFa: 'اوپو، ریلمی و وان‌پلاس (ColorOS / Realme UI)',
    steps: [
      'وارد تنظیمات ← مدیریت برنامه (App Management) ← طوطی‌یار ← مصرف باتری شوید.',
      'گزینه‌های «اجازه فعالیت در پس‌زمینه» (Allow background activity) و «شروع خودکار» (Auto-launch) را فعال کنید.',
    ],
  },
];
