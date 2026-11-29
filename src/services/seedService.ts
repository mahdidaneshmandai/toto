import {
  Bird,
  CareLog,
  CareType,
  DatabaseSnapshot,
  Gender,
  MedTimeSlot,
  Medication,
  Reminder,
  ReminderKind,
  RepeatType,
  TrainingSession,
  VetOrder,
  VetOrderCategory,
  VetVisit,
  VocabularyItem,
  WeightEntry,
} from '../types/models';
import { JalaliUtils } from '../utils/jalali';

export function createDemoSnapshot(): { snapshot: DatabaseSnapshot; selectedBirdId: string } {
  const today = JalaliUtils.todayISO();
  const now = Date.now();
  const kiwiId = 'demo_bird_kiwi';
  const sabziId = 'demo_bird_sabzi';

  const birds: Bird[] = [
    {
      id: kiwiId,
      name: 'کیوی',
      speciesId: 'cockatiel',
      gender: Gender.MALE,
      birthday: JalaliUtils.addDaysISO(today, -640),
      adoptionDate: JalaliUtils.addDaysISO(today, -540),
      photo: null,
      cageNote: 'قفس بزرگ سفید کنار پنجره شرقی (بدون کوران)',
      notes: 'عاشق سوت زدن و کلم بروکلی است؛ صبح‌ها پیش از صبحانه وزن می‌شود.',
      createdAt: now - 5000,
    },
    {
      id: sabziId,
      name: 'سبزی',
      speciesId: 'budgie',
      gender: Gender.FEMALE,
      birthday: JalaliUtils.addDaysISO(today, -365),
      adoptionDate: JalaliUtils.addDaysISO(today, -300),
      photo: null,
      cageNote: 'قفس سبز با تاب چوبی',
      notes: 'بسیار بازیگوش و کنجکاو؛ ارزن خوشه‌ای را دوست دارد.',
      createdAt: now - 3000,
    },
  ];

  const weights: WeightEntry[] = [];
  const kiwiBase = 96.0;
  const sabziBase = 37.5;
  for (let daysAgo = 40; daysAgo >= 0; daysAgo -= 2) {
    const d = JalaliUtils.addDaysISO(today, -daysAgo);
    let deltaK: number;
    if (daysAgo > 20) {
      deltaK = 0.5 * ((daysAgo % 5) - 2);
    } else if (daysAgo >= 6 && daysAgo <= 18) {
      deltaK = -0.3 * ((18 - daysAgo) / 4);
    } else {
      deltaK = -0.8;
    }
    weights.push({
      id: `demo_w_kiwi_${daysAgo}`,
      birdId: kiwiId,
      grams: Math.trunc((kiwiBase + deltaK) * 10) / 10,
      date: d,
      note: daysAgo === 0 ? 'وزن‌کشی صبحگاهی' : null,
      createdAt: now - daysAgo * 86_400_000,
    });
    if (daysAgo % 4 === 0) {
      weights.push({
        id: `demo_w_sabzi_${daysAgo}`,
        birdId: sabziId,
        grams: sabziBase + ((daysAgo % 3) - 1) * 0.5,
        date: d,
        note: null,
        createdAt: now - daysAgo * 86_400_000 + 100,
      });
    }
  }

  const careLogs: CareLog[] = [];
  for (let daysAgo = 14; daysAgo >= 0; daysAgo--) {
    const d = JalaliUtils.addDaysISO(today, -daysAgo);
    careLogs.push({
      id: `demo_c_fed_k_${daysAgo}`,
      birdId: kiwiId,
      date: d,
      type: CareType.FED,
      note: null,
      photo: null,
      createdAt: now,
    });
    careLogs.push({
      id: `demo_c_wat_k_${daysAgo}`,
      birdId: kiwiId,
      date: d,
      type: CareType.WATER,
      note: null,
      photo: null,
      createdAt: now,
    });
    if (daysAgo % 2 === 0) {
      careLogs.push({
        id: `demo_c_out_k_${daysAgo}`,
        birdId: kiwiId,
        date: d,
        type: CareType.OUT_OF_CAGE,
        note: '۴۵ دقیقه پرواز در سالن',
        photo: null,
        createdAt: now,
      });
      careLogs.push({
        id: `demo_c_act_k_${daysAgo}`,
        birdId: kiwiId,
        date: d,
        type: CareType.ACTIVE,
        note: null,
        photo: null,
        createdAt: now,
      });
    }
    if (daysAgo % 4 === 0) {
      careLogs.push({
        id: `demo_c_cln_k_${daysAgo}`,
        birdId: kiwiId,
        date: d,
        type: CareType.CAGE_CLEANED,
        note: null,
        photo: null,
        createdAt: now,
      });
    }
    careLogs.push({
      id: `demo_c_fed_s_${daysAgo}`,
      birdId: sabziId,
      date: d,
      type: CareType.FED,
      note: null,
      photo: null,
      createdAt: now,
    });
    careLogs.push({
      id: `demo_c_wat_s_${daysAgo}`,
      birdId: sabziId,
      date: d,
      type: CareType.WATER,
      note: null,
      photo: null,
      createdAt: now,
    });
  }

  const reminders: Reminder[] = [
    {
      id: 'demo_rem_feed',
      birdId: null,
      kind: ReminderKind.FEED,
      title: 'تغذیه و سبزیجات تازه صبح',
      time: '08:30',
      startDate: JalaliUtils.addDaysISO(today, -7),
      repeat: RepeatType.DAILY,
      weekdays: [],
      active: true,
      createdAt: now,
    },
    {
      id: 'demo_rem_water',
      birdId: null,
      kind: ReminderKind.WATER,
      title: 'تعویض آب آشامیدنی',
      time: '18:00',
      startDate: JalaliUtils.addDaysISO(today, -7),
      repeat: RepeatType.DAILY,
      weekdays: [],
      active: true,
      createdAt: now,
    },
    {
      id: 'demo_rem_cage',
      birdId: kiwiId,
      kind: ReminderKind.CAGE,
      title: 'شست‌وشوی سینی قفس کیوی',
      time: '11:00',
      startDate: JalaliUtils.addDaysISO(today, -7),
      repeat: RepeatType.WEEKLY,
      weekdays: [0, 3],
      active: true,
      createdAt: now,
    },
    {
      id: 'demo_rem_nails',
      birdId: sabziId,
      kind: ReminderKind.NAILS,
      title: 'بررسی طول ناخن و منقار سبزی',
      time: '16:00',
      startDate: today,
      repeat: RepeatType.MONTHLY,
      weekdays: [],
      active: true,
      createdAt: now,
    },
  ];

  const vetVisits: VetVisit[] = [
    {
      id: 'demo_vet_1',
      birdId: kiwiId,
      date: JalaliUtils.addDaysISO(today, -45),
      clinic: 'کلینیک تخصصی پرندگان مهر',
      vetName: 'دکتر سارا امیری (متخصص پرندگان)',
      clinicPhone: '02188776655',
      weightAtVisitGrams: 95.4,
      reason: 'چکاپ دوره‌ای سالانه',
      testsPerformed: 'آزمایش مدفوع (Gram stain)، معاینه حفره دهان و کیفیت پرها',
      diagnosis: 'سلامت عمومی مطلوب، پرها شفاف و وزن نرمال',
      treatment: 'توصیه به افزایش سبزیجات برگ‌دار و پلت استاندارد',
      vetOrders: 'توزین صبحگاهی دو بار در هفته و کاهش تدریجی دانه چرب آفتابگردان',
      cost: 650000,
      notes: 'بررسی مدفوع و وزن بدون مشکل',
      nextVisitDate: JalaliUtils.addDaysISO(today, 320),
      createdAt: now,
    },
  ];

  const vetOrders: VetOrder[] = [
    {
      id: 'demo_vo_1',
      birdId: kiwiId,
      visitId: 'demo_vet_1',
      instruction: 'توزین صبحگاهی قبل از صبحانه و ثبت دقیق گرم در برنامه',
      category: VetOrderCategory.GENERAL,
      dueDate: JalaliUtils.addDaysISO(today, 3),
      completed: false,
      createdAt: now - 200,
    },
    {
      id: 'demo_vo_2',
      birdId: kiwiId,
      visitId: 'demo_vet_1',
      instruction: 'افزودن روزانه کلم بروکلی، جعفری و فلفل دلمه‌ای تازه به جیره صبح',
      category: VetOrderCategory.DIET,
      dueDate: null,
      completed: false,
      createdAt: now - 100,
    },
    {
      id: 'demo_vo_3',
      birdId: kiwiId,
      visitId: 'demo_vet_1',
      instruction: 'پرهیز کامل از بخار ظروف نچسب، عود و اسپری‌های معطر در خانه',
      category: VetOrderCategory.ENVIRONMENT,
      dueDate: null,
      completed: true,
      createdAt: now - 50,
    },
  ];

  const medications: Medication[] = [
    {
      id: 'demo_med_1',
      birdId: kiwiId,
      name: 'مکمل کلسیم و ویتامین D3',
      dose: '۲ قطره در ۳۰ سی‌سی آب',
      times: [MedTimeSlot.MORNING],
      startDate: JalaliUtils.addDaysISO(today, -3),
      endDate: JalaliUtils.addDaysISO(today, 10),
      notes: 'دو بار در هفته با آب تازه؛ بطری آب هر روز شسته شود',
      createdAt: now,
    },
  ];

  const vocabulary: VocabularyItem[] = [
    {
      id: 'demo_voc_1',
      birdId: kiwiId,
      word: 'سلام کیوی',
      learnedDate: JalaliUtils.addDaysISO(today, -120),
      note: 'صبح‌ها هنگام بیدار شدن',
      createdAt: now,
    },
    {
      id: 'demo_voc_2',
      birdId: kiwiId,
      word: 'بوس بده',
      learnedDate: JalaliUtils.addDaysISO(today, -95),
      note: 'وقتی سرش را خم می‌کند',
      createdAt: now,
    },
    {
      id: 'demo_voc_3',
      birdId: kiwiId,
      word: 'کوچولو',
      learnedDate: JalaliUtils.addDaysISO(today, -70),
      note: null,
      createdAt: now,
    },
    {
      id: 'demo_voc_4',
      birdId: kiwiId,
      word: 'بیا بالا',
      learnedDate: JalaliUtils.addDaysISO(today, -40),
      note: 'هم‌زمان با Step Up',
      createdAt: now,
    },
    {
      id: 'demo_voc_5',
      birdId: kiwiId,
      word: 'خوشگل',
      learnedDate: JalaliUtils.addDaysISO(today, -15),
      note: 'جلوی آینه تمرین شد',
      createdAt: now,
    },
  ];

  const training: TrainingSession[] = [
    {
      id: 'demo_tr_1',
      birdId: kiwiId,
      date: JalaliUtils.addDaysISO(today, -5),
      minutes: 10,
      skill: 'آمدن روی ترازو',
      rating: 5,
      note: 'خیلی سریع یاد گرفت',
      createdAt: now,
    },
    {
      id: 'demo_tr_2',
      birdId: kiwiId,
      date: JalaliUtils.addDaysISO(today, -2),
      minutes: 12,
      skill: 'هدف‌گیری با چوبک',
      rating: 4,
      note: 'تمرکز عالی داشت',
      createdAt: now,
    },
    {
      id: 'demo_tr_3',
      birdId: sabziId,
      date: JalaliUtils.addDaysISO(today, -1),
      minutes: 8,
      skill: 'Step Up روی انگشت',
      rating: 4,
      note: 'با ارزن خوشه‌ای همکاری کرد',
      createdAt: now,
    },
  ];

  return {
    snapshot: {
      birds,
      weights,
      careLogs,
      reminders,
      completions: [],
      vetVisits,
      medications,
      training,
      vocabulary,
      breeding: [],
      vetOrders,
    },
    selectedBirdId: kiwiId,
  };
}
