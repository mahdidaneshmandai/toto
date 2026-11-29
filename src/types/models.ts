export enum Gender {
  MALE = 'MALE',
  FEMALE = 'FEMALE',
  UNKNOWN = 'UNKNOWN',
}

export const GENDER_LABELS: Record<Gender, string> = {
  [Gender.MALE]: 'نر',
  [Gender.FEMALE]: 'ماده',
  [Gender.UNKNOWN]: 'نامشخص',
};

export interface Bird {
  id: string;
  name: string;
  speciesId: string;
  gender: Gender;
  birthday?: string | null;
  adoptionDate?: string | null;
  photo?: string | null;
  cageNote?: string | null;
  notes?: string | null;
  createdAt: number;
}

export interface WeightEntry {
  id: string;
  birdId: string;
  grams: number;
  date: string;
  note?: string | null;
  createdAt: number;
}

export enum CareType {
  FED = 'FED',
  WATER = 'WATER',
  CAGE_CLEANED = 'CAGE_CLEANED',
  OUT_OF_CAGE = 'OUT_OF_CAGE',
  BATH = 'BATH',
  MEDICATION = 'MEDICATION',
  NORMAL_DROPPINGS = 'NORMAL_DROPPINGS',
  ATE_WELL = 'ATE_WELL',
  ACTIVE = 'ACTIVE',
  LETHARGIC = 'LETHARGIC',
  ABNORMAL_DROPPINGS = 'ABNORMAL_DROPPINGS',
  RESPIRATORY_SIGN = 'RESPIRATORY_SIGN',
  FLUFFED_FEATHERS = 'FLUFFED_FEATHERS',
  VOCAL = 'VOCAL',
  PLAYED = 'PLAYED',
}

export interface CareTypeMeta {
  labelFa: string;
  isWarning: boolean;
}

export const CARE_TYPE_META: Record<CareType, CareTypeMeta> = {
  [CareType.FED]: { labelFa: 'تغذیه', isWarning: false },
  [CareType.WATER]: { labelFa: 'تعویض آب', isWarning: false },
  [CareType.CAGE_CLEANED]: { labelFa: 'نظافت قفس', isWarning: false },
  [CareType.OUT_OF_CAGE]: { labelFa: 'آزاد در خانه', isWarning: false },
  [CareType.BATH]: { labelFa: 'آبتنی', isWarning: false },
  [CareType.MEDICATION]: { labelFa: 'دارو', isWarning: false },
  [CareType.NORMAL_DROPPINGS]: { labelFa: 'مدفوع طبیعی', isWarning: false },
  [CareType.ATE_WELL]: { labelFa: 'اشتهای خوب', isWarning: false },
  [CareType.ACTIVE]: { labelFa: 'پرانرژی', isWarning: false },
  [CareType.LETHARGIC]: { labelFa: 'بی‌حال', isWarning: true },
  [CareType.ABNORMAL_DROPPINGS]: { labelFa: 'مدفوع غیرعادی', isWarning: true },
  [CareType.RESPIRATORY_SIGN]: { labelFa: 'نفس‌تنگی / تکان دم', isWarning: true },
  [CareType.FLUFFED_FEATHERS]: { labelFa: 'پف مداوم پرها', isWarning: true },
  [CareType.VOCAL]: { labelFa: 'آوازخوانی', isWarning: false },
  [CareType.PLAYED]: { labelFa: 'بازی', isWarning: false },
};

export interface CareLog {
  id: string;
  birdId: string;
  date: string;
  type: CareType;
  note?: string | null;
  photo?: string | null;
  createdAt: number;
}

export enum ReminderKind {
  FEED = 'FEED',
  WATER = 'WATER',
  CAGE = 'CAGE',
  MEDICATION = 'MEDICATION',
  VET = 'VET',
  NAILS = 'NAILS',
  CUSTOM = 'CUSTOM',
}

export interface ReminderKindMeta {
  labelFa: string;
  defaultTitle: string;
  linkedCareType: CareType | null;
}

export const REMINDER_KIND_META: Record<ReminderKind, ReminderKindMeta> = {
  [ReminderKind.FEED]: { labelFa: 'غذا', defaultTitle: 'تغذیه و تعویض دانه', linkedCareType: CareType.FED },
  [ReminderKind.WATER]: { labelFa: 'آب', defaultTitle: 'تعویض آب تازه', linkedCareType: CareType.WATER },
  [ReminderKind.CAGE]: { labelFa: 'نظافت قفس', defaultTitle: 'نظافت کف و میله‌های قفس', linkedCareType: CareType.CAGE_CLEANED },
  [ReminderKind.MEDICATION]: { labelFa: 'دارو', defaultTitle: 'دادن داروی پرنده', linkedCareType: CareType.MEDICATION },
  [ReminderKind.VET]: { labelFa: 'دامپزشک', defaultTitle: 'ویزیت دوره‌ای دامپزشک', linkedCareType: null },
  [ReminderKind.NAILS]: { labelFa: 'کوتاهی ناخن', defaultTitle: 'بررسی و اصلاح ناخن', linkedCareType: null },
  [ReminderKind.CUSTOM]: { labelFa: 'سفارشی', defaultTitle: 'یادآور مراقبت', linkedCareType: null },
};

export enum RepeatType {
  NONE = 'NONE',
  DAILY = 'DAILY',
  WEEKLY = 'WEEKLY',
  MONTHLY = 'MONTHLY',
}

export const REPEAT_TYPE_LABELS: Record<RepeatType, string> = {
  [RepeatType.NONE]: 'بدون تکرار',
  [RepeatType.DAILY]: 'هر روز',
  [RepeatType.WEEKLY]: 'هفتگی',
  [RepeatType.MONTHLY]: 'ماهانه',
};

export interface Reminder {
  id: string;
  birdId?: string | null;
  kind: ReminderKind;
  title: string;
  time: string; // HH:mm
  startDate: string; // ISO
  repeat: RepeatType;
  weekdays: number[]; // 0..6 (0 = Saturday)
  active: boolean;
  createdAt: number;
}

export enum CompletionStatus {
  DONE = 'DONE',
  SNOOZED = 'SNOOZED',
}

export interface ReminderCompletion {
  id: string;
  reminderId: string;
  occurrenceDate: string;
  status: CompletionStatus;
  snoozeUntil?: number | null;
  createdAt: number;
}

export interface VetVisit {
  id: string;
  birdId: string;
  date: string;
  clinic?: string | null;
  vetName?: string | null;
  clinicPhone?: string | null;
  weightAtVisitGrams?: number | null;
  reason: string;
  testsPerformed?: string | null;
  diagnosis?: string | null;
  treatment?: string | null;
  vetOrders?: string | null;
  cost?: number | null;
  notes?: string | null;
  nextVisitDate?: string | null;
  createdAt: number;
}

export enum VetOrderCategory {
  MEDICATION = 'MEDICATION',
  DIET = 'DIET',
  LAB_TEST = 'LAB_TEST',
  ENVIRONMENT = 'ENVIRONMENT',
  GENERAL = 'GENERAL',
}

export const VET_ORDER_CATEGORY_LABELS: Record<VetOrderCategory, string> = {
  [VetOrderCategory.MEDICATION]: 'دارو و مکمل',
  [VetOrderCategory.DIET]: 'تغذیه و رژیم',
  [VetOrderCategory.LAB_TEST]: 'آزمایش و پیگیری',
  [VetOrderCategory.ENVIRONMENT]: 'محیط و قرنطینه',
  [VetOrderCategory.GENERAL]: 'توصیه عمومی',
};

export interface VetOrder {
  id: string;
  birdId: string;
  visitId?: string | null;
  instruction: string;
  category: VetOrderCategory;
  dueDate?: string | null;
  completed: boolean;
  createdAt: number;
}

export enum MedTimeSlot {
  MORNING = 'MORNING',
  NOON = 'NOON',
  EVENING = 'EVENING',
}

export const MED_TIME_SLOT_META: Record<MedTimeSlot, { labelFa: string; defaultTime: string }> = {
  [MedTimeSlot.MORNING]: { labelFa: 'صبح', defaultTime: '08:00' },
  [MedTimeSlot.NOON]: { labelFa: 'ظهر', defaultTime: '13:00' },
  [MedTimeSlot.EVENING]: { labelFa: 'شب', defaultTime: '20:00' },
};

export interface Medication {
  id: string;
  birdId: string;
  name: string;
  dose?: string | null;
  times: MedTimeSlot[];
  startDate: string;
  endDate?: string | null;
  notes?: string | null;
  createdAt: number;
}

export interface TrainingSession {
  id: string;
  birdId: string;
  date: string;
  minutes: number;
  skill: string;
  rating: number; // 1..5
  note?: string | null;
  createdAt: number;
}

export interface VocabularyItem {
  id: string;
  birdId: string;
  word: string;
  learnedDate: string;
  note?: string | null;
  createdAt: number;
}

export enum BreedingEventType {
  EGG_LAID = 'EGG_LAID',
  HATCHED = 'HATCHED',
  INFERTILE = 'INFERTILE',
  STOPPED_LAYING = 'STOPPED_LAYING',
}

export const BREEDING_EVENT_LABELS: Record<BreedingEventType, string> = {
  [BreedingEventType.EGG_LAID]: 'تخم‌گذاری',
  [BreedingEventType.HATCHED]: 'خروج جوجه',
  [BreedingEventType.INFERTILE]: 'تخم بدون نطفه',
  [BreedingEventType.STOPPED_LAYING]: 'پایان دوره تخم‌گذاری',
};

export interface BreedingEvent {
  id: string;
  birdId: string;
  date: string;
  type: BreedingEventType;
  count?: number | null;
  note?: string | null;
  createdAt: number;
}

export enum DarkModePref {
  SYSTEM = 'SYSTEM',
  LIGHT = 'LIGHT',
  DARK = 'DARK',
}

export const DARK_MODE_LABELS: Record<DarkModePref, string> = {
  [DarkModePref.SYSTEM]: 'هماهنگ با سیستم',
  [DarkModePref.LIGHT]: 'روشن',
  [DarkModePref.DARK]: 'تاریک',
};

export interface AppSettings {
  darkMode: DarkModePref;
  notificationsEnabled: boolean;
  onboardingDone: boolean;
  selectedBirdId: string | null;
  demoDataLoaded: boolean;
  isPremium: boolean;
}

export interface DietPercent {
  pellets: number;
  vegetables: number;
  fruit: number;
  seeds: number;
  treats: number;
}

export interface Species {
  id: string;
  nameFa: string;
  nameEn: string;
  sizeCategory: string;
  sizeCm: string;
  weightRange: [number, number];
  lifespanYears: string;
  temperament: string;
  noiseLevel: number;
  talkingAbility: number;
  sleepHours: string;
  minCageSizeCm: string;
  temperatureC: string;
  dietPercent: DietPercent;
  dietNotes: string;
  commonDiseases: string[];
  enrichment: string[];
  careTips: string[];
  freeTier: boolean;
}

export enum FoodCategory {
  FRUIT = 'FRUIT',
  VEGETABLE = 'VEGETABLE',
  GRAIN = 'GRAIN',
  NUT = 'NUT',
  DAIRY = 'DAIRY',
  MEAT = 'MEAT',
  SWEET = 'SWEET',
  DRINK = 'DRINK',
  OTHER = 'OTHER',
}

export const FOOD_CATEGORY_LABELS: Record<FoodCategory, string> = {
  [FoodCategory.FRUIT]: 'میوه',
  [FoodCategory.VEGETABLE]: 'سبزیجات',
  [FoodCategory.GRAIN]: 'غلات و حبوبات',
  [FoodCategory.NUT]: 'آجیل و دانه',
  [FoodCategory.DAIRY]: 'لبنیات',
  [FoodCategory.MEAT]: 'پروتئین حیوانی',
  [FoodCategory.SWEET]: 'شیرینی و تنقلات',
  [FoodCategory.DRINK]: 'نوشیدنی',
  [FoodCategory.OTHER]: 'سایر',
};

export enum FoodStatus {
  SAFE = 'SAFE',
  CAUTION = 'CAUTION',
  TOXIC = 'TOXIC',
}

export const FOOD_STATUS_LABELS: Record<FoodStatus, string> = {
  [FoodStatus.SAFE]: 'مجاز',
  [FoodStatus.CAUTION]: 'با احتیاط',
  [FoodStatus.TOXIC]: 'سمی و ممنوع',
};

export interface Food {
  id: string;
  nameFa: string;
  nameEn: string;
  category: FoodCategory;
  status: FoodStatus;
  reason: string;
  servingTip?: string | null;
  freeTier: boolean;
}

export interface ToxicHazard {
  id: string;
  titleFa: string;
  severity: FoodStatus;
  description: string;
  prevention: string;
}

export interface IllnessSign {
  id: string;
  titleFa: string;
  description: string;
  weight: number;
}

export enum IllnessUrgency {
  NONE = 'NONE',
  LOW = 'LOW',
  MEDIUM = 'MEDIUM',
  URGENT = 'URGENT',
}

export const ILLNESS_URGENCY_META: Record<IllnessUrgency, { labelFa: string; adviceFa: string }> = {
  [IllnessUrgency.NONE]: {
    labelFa: 'علامتی انتخاب نشده',
    adviceFa: 'علائم مشاهده‌شده در طوطی خود را انتخاب کنید تا سطح فوریت بررسی شود.',
  },
  [IllnessUrgency.LOW]: {
    labelFa: 'پایش خانگی (فوریت کم)',
    adviceFa: 'علائم خفیف است؛ پرنده را در جای گرم و آرام زیر نظر بگیرید، آب و غذای تازه بدهید و در صورت تداوم بیش از ۲۴ ساعت به دامپزشک مراجعه کنید.',
  },
  [IllnessUrgency.MEDIUM]: {
    labelFa: 'مشاوره دامپزشکی (فوریت متوسط)',
    adviceFa: 'این نشانه‌ها نیاز به بررسی دقیق دارند. در اولین فرصت با دامپزشک متخصص پرندگان مشورت کنید و وزن پرنده را کنترل نمایید.',
  },
  [IllnessUrgency.URGENT]: {
    labelFa: 'اورژانسی! مراجعه فوری به دامپزشک',
    adviceFa: 'پرندگان بیماری را تا مراحل پیشرفته پنهان می‌کنند. هرچه سریع‌تر پرنده را به کلینیک دامپزشکی پرندگان برسانید و تا رسیدن، محیط را گرم (۲۸ تا ۳۰ درجه) و آرام نگه دارید.',
  },
};

export interface FirstAidCard {
  id: string;
  titleFa: string;
  urgencyNote: string;
  steps: string[];
  doNotDo: string;
}

export interface TrainingTip {
  id: string;
  titleFa: string;
  categoryFa: string;
  summaryFa: string;
  points: string[];
}

export enum WeightRange {
  DAYS_30 = 'DAYS_30',
  DAYS_90 = 'DAYS_90',
  YEAR_1 = 'YEAR_1',
  ALL = 'ALL',
}

export const WEIGHT_RANGE_META: Record<WeightRange, { labelFa: string; days: number | null }> = {
  [WeightRange.DAYS_30]: { labelFa: '۳۰ روز', days: 30 },
  [WeightRange.DAYS_90]: { labelFa: '۹۰ روز', days: 90 },
  [WeightRange.YEAR_1]: { labelFa: '۱ سال', days: 365 },
  [WeightRange.ALL]: { labelFa: 'همه', days: null },
};

export enum WeightAlertLevel {
  NONE = 'NONE',
  WARNING_YELLOW = 'WARNING_YELLOW',
  URGENT_RED = 'URGENT_RED',
}

export interface WeightAlert {
  level: WeightAlertLevel;
  messageFa: string;
  dropPercent: number;
}

export interface WeightStats {
  latestGrams: number | null;
  minGrams: number | null;
  maxGrams: number | null;
  sevenDayChangePercent: number | null;
  alert: WeightAlert | null;
}

export enum OccurrenceState {
  DUE = 'DUE',
  OVERDUE = 'OVERDUE',
  SNOOZED = 'SNOOZED',
  DONE = 'DONE',
}

export const OCCURRENCE_STATE_LABELS: Record<OccurrenceState, string> = {
  [OccurrenceState.DUE]: 'در انتظار',
  [OccurrenceState.OVERDUE]: 'گذشته از زمان',
  [OccurrenceState.SNOOZED]: 'به تعویق افتاده',
  [OccurrenceState.DONE]: 'انجام شده',
};

export interface TodayOccurrence {
  id: string;
  reminderId: string;
  birdId?: string | null;
  kind: ReminderKind;
  title: string;
  subtitle?: string | null;
  time: string;
  occurrenceDate: string;
  state: OccurrenceState;
  isMedication: boolean;
}

export interface PremiumLimits {
  maxBirds: number;
  maxActiveReminders: number;
  freeSpeciesLimit: number;
  freeFoodsLimit: number;
  weightVisibleDays: number | null;
  canExportPdf: boolean;
  canBackup: boolean;
  canBreeding: boolean;
}

export interface DatabaseSnapshot {
  birds: Bird[];
  weights: WeightEntry[];
  careLogs: CareLog[];
  reminders: Reminder[];
  completions: ReminderCompletion[];
  vetVisits: VetVisit[];
  medications: Medication[];
  training: TrainingSession[];
  vocabulary: VocabularyItem[];
  breeding: BreedingEvent[];
  vetOrders: VetOrder[];
}

export interface MagazineArticle {
  id: string;
  titleFa: string;
  categoryFa: string;
  sourceName: string;
  sourceDomain: string;
  sourceUrl?: string | null;
  originalTitle?: string | null;
  readMinutes: number;
  summaryFa: string;
  bodyParagraphs: string[];
  keyTakeawayFa: string;
  publishedDateISO: string;
}

export type MagazineUiState =
  | { status: 'idle' }
  | { status: 'loading' }
  | { status: 'empty'; message: string }
  | { status: 'success'; articles: MagazineArticle[]; dateISO: string; fromCache: boolean; isStale: boolean }
  | { status: 'error'; message: string; cachedArticles: MagazineArticle[]; cachedDateISO?: string };
