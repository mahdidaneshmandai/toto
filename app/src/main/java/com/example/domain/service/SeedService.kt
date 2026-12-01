package com.example.domain.service

import com.example.data.db.ParrotRepository
import com.example.data.model.*
import com.example.util.JalaliUtils

// تولید داده‌های نمونه واقعی با پیشوند demo_ برای آزمایش فوری تمام بخش‌های برنامه
object SeedService {

    suspend fun loadDemoData(repository: ParrotRepository): String {
        val today = JalaliUtils.todayISO()
        val now = System.currentTimeMillis()

        val kiwiId = "demo_bird_kiwi"
        val sabziId = "demo_bird_sabzi"

        val birds = listOf(
            Bird(
                id = kiwiId,
                name = "کیوی",
                speciesId = "cockatiel",
                gender = Gender.MALE,
                birthday = JalaliUtils.addDaysISO(today, -640),
                adoptionDate = JalaliUtils.addDaysISO(today, -540),
                cageNote = "قفس بزرگ سفید کنار پنجره شرقی (بدون کوران)",
                notes = "عاشق سوت زدن و کلم بروکلی است؛ صبح‌ها پیش از صبحانه وزن می‌شود.",
                createdAt = now - 5000
            ),
            Bird(
                id = sabziId,
                name = "سبزی",
                speciesId = "budgie",
                gender = Gender.FEMALE,
                birthday = JalaliUtils.addDaysISO(today, -365),
                adoptionDate = JalaliUtils.addDaysISO(today, -300),
                cageNote = "قفس سبز با تاب چوبی",
                notes = "بسیار بازیگوش و کنجکاو؛ ارزن خوشه‌ای را دوست دارد.",
                createdAt = now - 3000
            )
        )

        // ۴۰ روز وزن با نوسان طبیعی برای کیوی و سبزی
        val weights = mutableListOf<WeightEntry>()
        val kiwiBase = 96.0
        val sabziBase = 37.5
        for (daysAgo in 40 downTo 0 step 2) {
            val d = JalaliUtils.addDaysISO(today, -daysAgo)
            val deltaK = when {
                daysAgo > 20 -> 0.5 * ((daysAgo % 5) - 2)
                daysAgo in 6..18 -> -0.3 * ((18 - daysAgo) / 4.0)
                else -> -0.8
            }
            weights.add(
                WeightEntry(
                    id = "demo_w_kiwi_$daysAgo",
                    birdId = kiwiId,
                    grams = ((kiwiBase + deltaK) * 10).toInt() / 10.0,
                    date = d,
                    note = if (daysAgo == 0) "وزن‌کشی صبحگاهی" else null,
                    createdAt = now - daysAgo * 86_400_000L
                )
            )
            if (daysAgo % 4 == 0) {
                weights.add(
                    WeightEntry(
                        id = "demo_w_sabzi_$daysAgo",
                        birdId = sabziId,
                        grams = sabziBase + ((daysAgo % 3) - 1) * 0.5,
                        date = d,
                        createdAt = now - daysAgo * 86_400_000L + 100
                    )
                )
            }
        }

        // حدود ۱۴ روز لاگ مراقبت روزانه
        val careLogs = mutableListOf<CareLog>()
        for (daysAgo in 14 downTo 0) {
            val d = JalaliUtils.addDaysISO(today, -daysAgo)
            careLogs.add(CareLog("demo_c_fed_k_$daysAgo", kiwiId, d, CareType.FED, null, null, now))
            careLogs.add(CareLog("demo_c_wat_k_$daysAgo", kiwiId, d, CareType.WATER, null, null, now))
            if (daysAgo % 2 == 0) {
                careLogs.add(CareLog("demo_c_out_k_$daysAgo", kiwiId, d, CareType.OUT_OF_CAGE, "۴۵ دقیقه پرواز در سالن", null, now))
                careLogs.add(CareLog("demo_c_act_k_$daysAgo", kiwiId, d, CareType.ACTIVE, null, null, now))
            }
            if (daysAgo % 4 == 0) {
                careLogs.add(CareLog("demo_c_cln_k_$daysAgo", kiwiId, d, CareType.CAGE_CLEANED, null, null, now))
            }
            careLogs.add(CareLog("demo_c_fed_s_$daysAgo", sabziId, d, CareType.FED, null, null, now))
            careLogs.add(CareLog("demo_c_wat_s_$daysAgo", sabziId, d, CareType.WATER, null, null, now))
        }

        val reminders = listOf(
            Reminder(
                id = "demo_rem_feed",
                birdId = null,
                kind = ReminderKind.FEED,
                title = "تغذیه و سبزیجات تازه صبح",
                time = "08:30",
                startDate = JalaliUtils.addDaysISO(today, -7),
                repeat = RepeatType.DAILY,
                active = true,
                createdAt = now
            ),
            Reminder(
                id = "demo_rem_water",
                birdId = null,
                kind = ReminderKind.WATER,
                title = "تعویض آب آشامیدنی",
                time = "18:00",
                startDate = JalaliUtils.addDaysISO(today, -7),
                repeat = RepeatType.DAILY,
                active = true,
                createdAt = now
            ),
            Reminder(
                id = "demo_rem_cage",
                birdId = kiwiId,
                kind = ReminderKind.CAGE,
                title = "شست‌وشوی سینی قفس کیوی",
                time = "11:00",
                startDate = JalaliUtils.addDaysISO(today, -7),
                repeat = RepeatType.WEEKLY,
                weekdays = listOf(0, 3), // شنبه و سه‌شنبه
                active = true,
                createdAt = now
            ),
            Reminder(
                id = "demo_rem_nails",
                birdId = sabziId,
                kind = ReminderKind.NAILS,
                title = "بررسی طول ناخن و منقار سبزی",
                time = "16:00",
                startDate = today,
                repeat = RepeatType.MONTHLY,
                active = true,
                createdAt = now
            )
        )

        val vetVisits = listOf(
            VetVisit(
                id = "demo_vet_1",
                birdId = kiwiId,
                date = JalaliUtils.addDaysISO(today, -45),
                clinic = "کلینیک تخصصی پرندگان مهر",
                vetName = "دکتر سارا امیری (متخصص پرندگان)",
                clinicPhone = "02188776655",
                weightAtVisitGrams = 95.4,
                reason = "چکاپ دوره‌ای سالانه",
                testsPerformed = "آزمایش مدفوع (Gram stain)، معاینه حفره دهان و کیفیت پرها",
                diagnosis = "سلامت عمومی مطلوب، پرها شفاف و وزن نرمال",
                treatment = "توصیه به افزایش سبزیجات برگ‌دار و پلت استاندارد",
                vetOrders = "توزین صبحگاهی دو بار در هفته و کاهش تدریجی دانه چرب آفتابگردان",
                cost = 650000L,
                notes = "بررسی مدفوع و وزن بدون مشکل",
                nextVisitDate = JalaliUtils.addDaysISO(today, 320),
                createdAt = now
            )
        )

        val vetOrders = listOf(
            VetOrder(
                id = "demo_vo_1",
                birdId = kiwiId,
                visitId = "demo_vet_1",
                instruction = "توزین صبحگاهی قبل از صبحانه و ثبت دقیق گرم در برنامه",
                category = VetOrderCategory.GENERAL,
                dueDate = JalaliUtils.addDaysISO(today, 3),
                completed = false,
                createdAt = now - 200
            ),
            VetOrder(
                id = "demo_vo_2",
                birdId = kiwiId,
                visitId = "demo_vet_1",
                instruction = "افزودن روزانه کلم بروکلی، جعفری و فلفل دلمه‌ای تازه به جیره صبح",
                category = VetOrderCategory.DIET,
                dueDate = null,
                completed = false,
                createdAt = now - 100
            ),
            VetOrder(
                id = "demo_vo_3",
                birdId = kiwiId,
                visitId = "demo_vet_1",
                instruction = "پرهیز کامل از بخار ظروف نچسب، عود و اسپری‌های معطر در خانه",
                category = VetOrderCategory.ENVIRONMENT,
                dueDate = null,
                completed = true,
                createdAt = now - 50
            )
        )

        val medications = listOf(
            Medication(
                id = "demo_med_1",
                birdId = kiwiId,
                name = "مکمل کلسیم و ویتامین D3",
                dose = "مقدار را فقط دامپزشک تعیین می‌کند",
                times = listOf(MedTimeSlot.MORNING),
                startDate = JalaliUtils.addDaysISO(today, -3),
                endDate = JalaliUtils.addDaysISO(today, 10),
                notes = "دو بار در هفته با آب تازه؛ بطری آب هر روز شسته شود",
                createdAt = now
            )
        )

        val vocabulary = listOf(
            VocabularyItem("demo_voc_1", kiwiId, "سلام کیوی", JalaliUtils.addDaysISO(today, -120), "صبح‌ها هنگام بیدار شدن", now),
            VocabularyItem("demo_voc_2", kiwiId, "بوس بده", JalaliUtils.addDaysISO(today, -95), "وقتی سرش را خم می‌کند", now),
            VocabularyItem("demo_voc_3", kiwiId, "کوچولو", JalaliUtils.addDaysISO(today, -70), null, now),
            VocabularyItem("demo_voc_4", kiwiId, "بیا بالا", JalaliUtils.addDaysISO(today, -40), "هم‌زمان با Step Up", now),
            VocabularyItem("demo_voc_5", kiwiId, "خوشگل", JalaliUtils.addDaysISO(today, -15), "جلوی آینه تمرین شد", now)
        )

        val training = listOf(
            TrainingSession("demo_tr_1", kiwiId, JalaliUtils.addDaysISO(today, -5), 10, "آمدن روی ترازو", 5, "خیلی سریع یاد گرفت", now),
            TrainingSession("demo_tr_2", kiwiId, JalaliUtils.addDaysISO(today, -2), 12, "هدف‌گیری با چوبک", 4, "تمرکز عالی داشت", now),
            TrainingSession("demo_tr_3", sabziId, JalaliUtils.addDaysISO(today, -1), 8, "Step Up روی انگشت", 4, "با ارزن خوشه‌ای همکاری کرد", now)
        )

        repository.insertSeedBundle(
            birds = birds,
            weights = weights,
            careLogs = careLogs,
            reminders = reminders,
            vetVisits = vetVisits,
            medications = medications,
            vocabulary = vocabulary,
            training = training,
            vetOrders = vetOrders
        )
        return kiwiId
    }
}
