package com.example.data.model

// جنسیت پرنده
enum class Gender(val labelFa: String) {
    MALE("نر"),
    FEMALE("ماده"),
    UNKNOWN("نامشخص")
}

// پروفایل پرنده
data class Bird(
    val id: String,
    val name: String,
    val speciesId: String,
    val gender: Gender = Gender.UNKNOWN,
    val birthday: String? = null,      // تاریخ ISO yyyy-MM-dd
    val adoptionDate: String? = null,  // تاریخ ISO yyyy-MM-dd
    val photo: String? = null,         // تصویر فشرده Base64
    val cageNote: String? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// ثبت وزن پرنده
data class WeightEntry(
    val id: String,
    val birdId: String,
    val grams: Double,
    val date: String,                  // تاریخ ISO yyyy-MM-dd
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// ۱۲ نوع ثبت مراقبت روزانه
enum class CareType(val labelFa: String, val isWarning: Boolean = false) {
    FED("تغذیه", false),
    WATER("تعویض آب", false),
    CAGE_CLEANED("نظافت قفس", false),
    OUT_OF_CAGE("آزاد در خانه", false),
    BATH("آبتنی", false),
    MEDICATION("دارو", false),
    NORMAL_DROPPINGS("مدفوع طبیعی", false),
    ATE_WELL("اشتهای خوب", false),
    ACTIVE("پرانرژی", false),
    LETHARGIC("بی‌حال", true),
    ABNORMAL_DROPPINGS("مدفوع غیرعادی", true),
    RESPIRATORY_SIGN("نفس‌تنگی / تکان دم", true),
    FLUFFED_FEATHERS("پف مداوم پرها", true),
    VOCAL("آوازخوانی", false),
    PLAYED("بازی", false)
}

// لاگ روزانه پرنده
data class CareLog(
    val id: String,
    val birdId: String,
    val date: String,
    val type: CareType,
    val note: String? = null,
    val photo: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// نوع یادآور
enum class ReminderKind(val labelFa: String, val defaultTitle: String, val linkedCareType: CareType?) {
    FEED("غذا", "تغذیه و تعویض دانه", CareType.FED),
    WATER("آب", "تعویض آب تازه", CareType.WATER),
    CAGE("نظافت قفس", "نظافت کف و میله‌های قفس", CareType.CAGE_CLEANED),
    MEDICATION("دارو", "دادن داروی پرنده", CareType.MEDICATION),
    VET("دامپزشک", "ویزیت دوره‌ای دامپزشک", null),
    NAILS("کوتاهی ناخن", "بررسی و اصلاح ناخن", null),
    CUSTOM("سفارشی", "یادآور مراقبت", null)
}

// الگوی تکرار یادآور
enum class RepeatType(val labelFa: String) {
    NONE("بدون تکرار"),
    DAILY("هر روز"),
    WEEKLY("هفتگی"),
    MONTHLY("ماهانه")
}

// یادآور
data class Reminder(
    val id: String,
    val birdId: String? = null,        // خالی = برای همه پرنده‌ها
    val kind: ReminderKind,
    val title: String,
    val time: String,                  // فرمت HH:mm
    val startDate: String,             // تاریخ ISO
    val repeat: RepeatType = RepeatType.DAILY,
    val weekdays: List<Int> = emptyList(), // ۰ تا ۶ (۰ = شنبه)
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

// وضعیت انجام یا تعویق یادآور
enum class CompletionStatus { DONE, SNOOZED }

data class ReminderCompletion(
    val id: String,
    val reminderId: String,
    val occurrenceDate: String,
    val status: CompletionStatus,
    val snoozeUntil: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// ویزیت دامپزشک (با جزئیات کامل بالینی و دستورات پزشک)
data class VetVisit(
    val id: String,
    val birdId: String,
    val date: String,
    val clinic: String? = null,
    val vetName: String? = null,
    val clinicPhone: String? = null,
    val weightAtVisitGrams: Double? = null,
    val reason: String,
    val testsPerformed: String? = null,
    val diagnosis: String? = null,
    val treatment: String? = null,
    val vetOrders: String? = null,
    val cost: Long? = null,
    val notes: String? = null,
    val nextVisitDate: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// دسته‌بندی توصیه‌ها و دستورات دامپزشک
enum class VetOrderCategory(val labelFa: String) {
    MEDICATION("دارو و مکمل"),
    DIET("تغذیه و رژیم"),
    LAB_TEST("آزمایش و پیگیری"),
    ENVIRONMENT("محیط و قرنطینه"),
    GENERAL("توصیه عمومی")
}

// دستور یا توصیه قابل پیگیری دامپزشک پرندگان
data class VetOrder(
    val id: String,
    val birdId: String,
    val visitId: String? = null,
    val instruction: String,
    val category: VetOrderCategory = VetOrderCategory.GENERAL,
    val dueDate: String? = null,
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// نوبت مصرف دارو
enum class MedTimeSlot(val labelFa: String, val defaultTime: String) {
    MORNING("صبح", "08:00"),
    NOON("ظهر", "13:00"),
    EVENING("شب", "20:00")
}

// برنامه دارویی پرنده
data class Medication(
    val id: String,
    val birdId: String,
    val name: String,
    val dose: String? = null,
    val times: List<MedTimeSlot>,
    val startDate: String,
    val endDate: String? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// جلسه آموزش و تمرین
data class TrainingSession(
    val id: String,
    val birdId: String,
    val date: String,
    val minutes: Int,
    val skill: String,
    val rating: Int,                   // ۱ تا ۵
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// کلمه یادگرفته‌شده
data class VocabularyItem(
    val id: String,
    val birdId: String,
    val word: String,
    val learnedDate: String,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// نوع رویداد تولیدمثل
enum class BreedingEventType(val labelFa: String) {
    EGG_LAID("تخم‌گذاری"),
    HATCHED("خروج جوجه"),
    INFERTILE("تخم بدون نطفه"),
    STOPPED_LAYING("پایان دوره تخم‌گذاری")
}

// ثبت رویداد تولیدمثل
data class BreedingEvent(
    val id: String,
    val birdId: String,
    val date: String,
    val type: BreedingEventType,
    val count: Int? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// تنظیمات حالت تاریک
enum class DarkModePref(val labelFa: String) {
    SYSTEM("هماهنگ با سیستم"),
    LIGHT("روشن"),
    DARK("تاریک")
}

// نشانی پیش‌فرض سرویس مجله روزانه طوطی‌سانان
const val DEFAULT_MAGAZINE_WORKER_URL = "https://elara.addresskekey.workers.dev"

// تنظیمات کلی برنامه
data class AppSettings(
    val darkMode: DarkModePref = DarkModePref.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val onboardingDone: Boolean = false,
    val selectedBirdId: String? = null,
    val demoDataLoaded: Boolean = false,
    val isPremium: Boolean = false,
    val magazineWorkerUrl: String = DEFAULT_MAGAZINE_WORKER_URL
)

// سهم رژیم غذایی گونه (درصد)
data class DietPercent(
    val pellets: Int,
    val vegetables: Int,
    val fruit: Int,
    val seeds: Int,
    val treats: Int
)

// راهنمای گونه طوطی
data class Species(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val sizeCategory: String,          // کوچک | متوسط | بزرگ
    val sizeCm: String,
    val weightRange: Pair<Int, Int>,   // بازه وزن سالم (گرم)
    val lifespanYears: String,
    val temperament: String,
    val noiseLevel: Int,               // ۱ تا ۵
    val talkingAbility: Int,           // ۱ تا ۵
    val sleepHours: String,
    val minCageSizeCm: String,
    val temperatureC: String,
    val dietPercent: DietPercent,
    val dietNotes: String,
    val commonDiseases: List<String>,
    val enrichment: List<String>,
    val careTips: List<String>,
    val freeTier: Boolean
)

// دسته‌بندی خوراکی‌ها
enum class FoodCategory(val labelFa: String) {
    FRUIT("میوه"),
    VEGETABLE("سبزیجات"),
    GRAIN("غلات و حبوبات"),
    NUT("آجیل و دانه"),
    DAIRY("لبنیات"),
    MEAT("پروتئین حیوانی"),
    SWEET("شیرینی و تنقلات"),
    DRINK("نوشیدنی"),
    OTHER("سایر")
}

// وضعیت ایمنی خوراکی
enum class FoodStatus(val labelFa: String) {
    SAFE("مجاز"),
    CAUTION("با احتیاط"),
    TOXIC("سمی و ممنوع")
}

// آیتم خوراکی
data class Food(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val category: FoodCategory,
    val status: FoodStatus,
    val reason: String,
    val servingTip: String? = null,
    val freeTier: Boolean
)

// خطرات خانگی
data class ToxicHazard(
    val id: String,
    val titleFa: String,
    val severity: FoodStatus,
    val description: String,
    val prevention: String
)

// علائم بیماری و امتیاز فوریت
data class IllnessSign(
    val id: String,
    val titleFa: String,
    val description: String,
    val weight: Int
)

enum class IllnessUrgency(val labelFa: String, val adviceFa: String) {
    NONE("علامتی انتخاب نشده", "علائم مشاهده‌شده در طوطی خود را انتخاب کنید تا سطح فوریت بررسی شود."),
    LOW("پایش خانگی (فوریت کم)", "علائم خفیف است؛ پرنده را در جای گرم و آرام زیر نظر بگیرید، آب و غذای تازه بدهید و در صورت تداوم بیش از ۲۴ ساعت به دامپزشک مراجعه کنید."),
    MEDIUM("مشاوره دامپزشکی (فوریت متوسط)", "این نشانه‌ها نیاز به بررسی دقیق دارند. در اولین فرصت با دامپزشک متخصص پرندگان مشورت کنید و وزن پرنده را کنترل نمایید."),
    URGENT("اورژانسی! مراجعه فوری به دامپزشک", "پرندگان بیماری را تا مراحل پیشرفته پنهان می‌کنند. هرچه سریع‌تر پرنده را به کلینیک دامپزشکی پرندگان برسانید و تا رسیدن، محیط را گرم (۲۸ تا ۳۰ درجه) و آرام نگه دارید.")
}

// کارت کمک‌های اولیه
data class FirstAidCard(
    val id: String,
    val titleFa: String,
    val urgencyNote: String,
    val steps: List<String>,
    val doNotDo: String
)

// مقاله کوتاه آموزشی
data class TrainingTip(
    val id: String,
    val titleFa: String,
    val categoryFa: String,
    val summaryFa: String,
    val points: List<String>
)
