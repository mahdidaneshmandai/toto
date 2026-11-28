package com.example.domain.service

import com.example.data.db.DatabaseSnapshot
import com.example.data.db.ParrotRepository
import com.example.data.model.*
import com.example.security.InputSanitizer
import org.json.JSONArray
import org.json.JSONObject

// سرویس خروجی و بازیابی کامل نسخه پشتیبان به فرمت JSON استاندارد بدون نیاز به فضای ابری
object BackupService {
    private const val BACKUP_VERSION = 2
    private const val MAX_JSON_CHARS = 4 * 1024 * 1024

    suspend fun exportJson(repository: ParrotRepository): String {
        val snap = repository.getAllSnapshot()
        val root = JSONObject()
        root.put("version", BACKUP_VERSION)
        root.put("app", "ParrotYar")
        root.put("exportedAt", System.currentTimeMillis())

        val tables = JSONObject()
        tables.put("birds", JSONArray().apply {
            snap.birds.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("speciesId", b.speciesId)
                    put("gender", b.gender.name)
                    putOpt("birthday", b.birthday)
                    putOpt("adoptionDate", b.adoptionDate)
                    putOpt("photo", b.photo)
                    putOpt("cageNote", b.cageNote)
                    putOpt("notes", b.notes)
                    put("createdAt", b.createdAt)
                })
            }
        })
        tables.put("weights", JSONArray().apply {
            snap.weights.forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("birdId", w.birdId)
                    put("grams", w.grams)
                    put("date", w.date)
                    putOpt("note", w.note)
                    put("createdAt", w.createdAt)
                })
            }
        })
        tables.put("careLogs", JSONArray().apply {
            snap.careLogs.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("birdId", c.birdId)
                    put("date", c.date)
                    put("type", c.type.name)
                    putOpt("note", c.note)
                    putOpt("photo", c.photo)
                    put("createdAt", c.createdAt)
                })
            }
        })
        tables.put("reminders", JSONArray().apply {
            snap.reminders.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    putOpt("birdId", r.birdId)
                    put("kind", r.kind.name)
                    put("title", r.title)
                    put("time", r.time)
                    put("startDate", r.startDate)
                    put("repeat", r.repeat.name)
                    put("weekdays", JSONArray(r.weekdays))
                    put("active", r.active)
                    put("createdAt", r.createdAt)
                })
            }
        })
        tables.put("reminderCompletions", JSONArray().apply {
            snap.completions.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("reminderId", c.reminderId)
                    put("occurrenceDate", c.occurrenceDate)
                    put("status", c.status.name)
                    if (c.snoozeUntil != null) put("snoozeUntil", c.snoozeUntil)
                    put("createdAt", c.createdAt)
                })
            }
        })
        tables.put("vetVisits", JSONArray().apply {
            snap.vetVisits.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("birdId", v.birdId)
                    put("date", v.date)
                    putOpt("clinic", v.clinic)
                    putOpt("vetName", v.vetName)
                    putOpt("clinicPhone", v.clinicPhone)
                    if (v.weightAtVisitGrams != null) put("weightAtVisitGrams", v.weightAtVisitGrams)
                    put("reason", v.reason)
                    putOpt("testsPerformed", v.testsPerformed)
                    putOpt("diagnosis", v.diagnosis)
                    putOpt("treatment", v.treatment)
                    putOpt("vetOrders", v.vetOrders)
                    if (v.cost != null) put("cost", v.cost)
                    putOpt("notes", v.notes)
                    putOpt("nextVisitDate", v.nextVisitDate)
                    put("createdAt", v.createdAt)
                })
            }
        })
        tables.put("vetOrders", JSONArray().apply {
            snap.vetOrders.forEach { vo ->
                put(JSONObject().apply {
                    put("id", vo.id)
                    put("birdId", vo.birdId)
                    putOpt("visitId", vo.visitId)
                    put("instruction", vo.instruction)
                    put("category", vo.category.name)
                    putOpt("dueDate", vo.dueDate)
                    put("completed", vo.completed)
                    put("createdAt", vo.createdAt)
                })
            }
        })
        tables.put("medications", JSONArray().apply {
            snap.medications.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("birdId", m.birdId)
                    put("name", m.name)
                    putOpt("dose", m.dose)
                    put("times", JSONArray(m.times.map { it.name }))
                    put("startDate", m.startDate)
                    putOpt("endDate", m.endDate)
                    putOpt("notes", m.notes)
                    put("createdAt", m.createdAt)
                })
            }
        })
        tables.put("trainingSessions", JSONArray().apply {
            snap.training.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("birdId", t.birdId)
                    put("date", t.date)
                    put("minutes", t.minutes)
                    put("skill", t.skill)
                    put("rating", t.rating)
                    putOpt("note", t.note)
                    put("createdAt", t.createdAt)
                })
            }
        })
        tables.put("vocabulary", JSONArray().apply {
            snap.vocabulary.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("birdId", v.birdId)
                    put("word", v.word)
                    put("learnedDate", v.learnedDate)
                    putOpt("note", v.note)
                    put("createdAt", v.createdAt)
                })
            }
        })
        tables.put("breedingEvents", JSONArray().apply {
            snap.breeding.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("birdId", b.birdId)
                    put("date", b.date)
                    put("type", b.type.name)
                    if (b.count != null) put("count", b.count)
                    putOpt("note", b.note)
                    put("createdAt", b.createdAt)
                })
            }
        })

        root.put("tables", tables)
        return root.toString(2)
    }

    // اعتبارسنجی فایل پشتیبان (نسخه ۱ و ۲) و پاک‌سازی ورودی‌ها پیش از بازیابی
    fun parseAndValidate(jsonText: String): Result<DatabaseSnapshot> {
        return runCatching {
            require(jsonText.length <= MAX_JSON_CHARS) { "حجم فایل پشتیبان بیش از حد مجاز است." }
            val root = JSONObject(jsonText)
            val version = root.optInt("version", -1)
            require(version in 1..BACKUP_VERSION) { "نسخه فایل پشتیبان معتبر نیست." }
            val tables = root.optJSONObject("tables")
                ?: throw IllegalArgumentException("ساختار فایل پشتیبان نادرست است.")

            val birdsArr = tables.optJSONArray("birds")
                ?: throw IllegalArgumentException("جدول پرنده‌ها در فایل یافت نشد.")

            val birds = (0 until birdsArr.length()).map { i ->
                val o = birdsArr.getJSONObject(i)
                val name = InputSanitizer.sanitizeSingleLine(o.getString("name"), 80)
                require(name.isNotEmpty()) { "نام پرنده نمی‌تواند خالی باشد." }
                Bird(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    name = name,
                    speciesId = InputSanitizer.sanitizeSingleLine(o.getString("speciesId"), 60),
                    gender = runCatching { Gender.valueOf(o.optString("gender")) }.getOrDefault(Gender.UNKNOWN),
                    birthday = o.optStringOrNull("birthday")?.takeIf { InputSanitizer.isValidIsoDate(it) },
                    adoptionDate = o.optStringOrNull("adoptionDate")?.takeIf { InputSanitizer.isValidIsoDate(it) },
                    photo = o.optStringOrNull("photo"),
                    cageNote = o.optStringOrNull("cageNote")?.let { InputSanitizer.sanitizeMultiline(it, 300) },
                    notes = o.optStringOrNull("notes")?.let { InputSanitizer.sanitizeMultiline(it, 1000) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val weights = tables.optJSONArray("weights").toList { o ->
                val grams = o.getDouble("grams")
                val date = o.getString("date")
                require(grams in 1.0..3000.0) { "مقدار وزن نامعتبر در فایل پشتیبان." }
                require(InputSanitizer.isValidIsoDate(date)) { "تاریخ نامعتبر در رکورد وزن." }
                WeightEntry(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80),
                    grams = grams,
                    date = date,
                    note = o.optStringOrNull("note")?.let { InputSanitizer.sanitizeSingleLine(it, 240) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val careLogs = tables.optJSONArray("careLogs").toList { o ->
                val date = o.getString("date")
                require(InputSanitizer.isValidIsoDate(date)) { "تاریخ نامعتبر در ثبت روزانه." }
                CareLog(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80),
                    date = date,
                    type = runCatching { CareType.valueOf(o.getString("type")) }.getOrDefault(CareType.FED),
                    note = o.optStringOrNull("note")?.let { InputSanitizer.sanitizeMultiline(it, 500) },
                    photo = o.optStringOrNull("photo"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val reminders = tables.optJSONArray("reminders").toList { o ->
                val wd = o.optJSONArray("weekdays")
                val weekdays = if (wd != null) (0 until wd.length()).map { wd.getInt(it) }.filter { it in 0..6 } else emptyList()
                val startDate = o.getString("startDate")
                require(InputSanitizer.isValidIsoDate(startDate)) { "تاریخ نامعتبر در یادآور." }
                Reminder(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = o.optStringOrNull("birdId")?.let { InputSanitizer.sanitizeSingleLine(it, 80) },
                    kind = runCatching { ReminderKind.valueOf(o.getString("kind")) }.getOrDefault(ReminderKind.CUSTOM),
                    title = InputSanitizer.sanitizeSingleLine(o.getString("title"), 120),
                    time = InputSanitizer.sanitizeSingleLine(o.getString("time"), 10),
                    startDate = startDate,
                    repeat = runCatching { RepeatType.valueOf(o.getString("repeat")) }.getOrDefault(RepeatType.DAILY),
                    weekdays = weekdays,
                    active = o.optBoolean("active", true),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val completions = tables.optJSONArray("reminderCompletions").toList { o ->
                ReminderCompletion(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 120),
                    reminderId = InputSanitizer.sanitizeSingleLine(o.getString("reminderId"), 80),
                    occurrenceDate = o.getString("occurrenceDate"),
                    status = runCatching { CompletionStatus.valueOf(o.getString("status")) }.getOrDefault(CompletionStatus.DONE),
                    snoozeUntil = if (o.has("snoozeUntil") && !o.isNull("snoozeUntil")) o.getLong("snoozeUntil") else null,
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val vetVisits = tables.optJSONArray("vetVisits").toList { o ->
                val visitDate = o.getString("date")
                require(InputSanitizer.isValidIsoDate(visitDate)) { "تاریخ نامعتبر در سابقه ویزیت." }
                val wt = if (o.has("weightAtVisitGrams") && !o.isNull("weightAtVisitGrams")) {
                    o.getDouble("weightAtVisitGrams").takeIf { it in 1.0..3000.0 }
                } else null
                VetVisit(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80),
                    date = visitDate,
                    clinic = o.optStringOrNull("clinic")?.let { InputSanitizer.sanitizeSingleLine(it, 120) },
                    vetName = o.optStringOrNull("vetName")?.let { InputSanitizer.sanitizeSingleLine(it, 120) },
                    clinicPhone = o.optStringOrNull("clinicPhone")?.let { InputSanitizer.sanitizeSingleLine(it, 32) },
                    weightAtVisitGrams = wt,
                    reason = InputSanitizer.sanitizeSingleLine(o.getString("reason"), 160),
                    testsPerformed = o.optStringOrNull("testsPerformed")?.let { InputSanitizer.sanitizeMultiline(it, 500) },
                    diagnosis = o.optStringOrNull("diagnosis")?.let { InputSanitizer.sanitizeMultiline(it, 500) },
                    treatment = o.optStringOrNull("treatment")?.let { InputSanitizer.sanitizeMultiline(it, 500) },
                    vetOrders = o.optStringOrNull("vetOrders")?.let { InputSanitizer.sanitizeMultiline(it, 800) },
                    cost = if (o.has("cost") && !o.isNull("cost")) o.getLong("cost").coerceAtLeast(0L) else null,
                    notes = o.optStringOrNull("notes")?.let { InputSanitizer.sanitizeMultiline(it, 600) },
                    nextVisitDate = o.optStringOrNull("nextVisitDate")?.takeIf { InputSanitizer.isValidIsoDate(it) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val vetOrders = tables.optJSONArray("vetOrders").toList { o ->
                VetOrder(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80),
                    visitId = o.optStringOrNull("visitId")?.let { InputSanitizer.sanitizeSingleLine(it, 80) },
                    instruction = InputSanitizer.sanitizeMultiline(o.getString("instruction"), 400),
                    category = runCatching { VetOrderCategory.valueOf(o.optString("category")) }.getOrDefault(VetOrderCategory.GENERAL),
                    dueDate = o.optStringOrNull("dueDate")?.takeIf { InputSanitizer.isValidIsoDate(it) },
                    completed = o.optBoolean("completed", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val medications = tables.optJSONArray("medications").toList { o ->
                val tArr = o.optJSONArray("times")
                val slots = if (tArr != null) {
                    (0 until tArr.length()).mapNotNull { runCatching { MedTimeSlot.valueOf(tArr.getString(it)) }.getOrNull() }
                } else emptyList()
                Medication(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80),
                    name = InputSanitizer.sanitizeSingleLine(o.getString("name"), 120),
                    dose = o.optStringOrNull("dose")?.let { InputSanitizer.sanitizeSingleLine(it, 120) },
                    times = slots,
                    startDate = o.getString("startDate"),
                    endDate = o.optStringOrNull("endDate")?.takeIf { InputSanitizer.isValidIsoDate(it) },
                    notes = o.optStringOrNull("notes")?.let { InputSanitizer.sanitizeMultiline(it, 500) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val training = tables.optJSONArray("trainingSessions").toList { o ->
                TrainingSession(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80),
                    date = o.getString("date"),
                    minutes = o.getInt("minutes").coerceIn(1, 600),
                    skill = InputSanitizer.sanitizeSingleLine(o.getString("skill"), 120),
                    rating = o.getInt("rating").coerceIn(1, 5),
                    note = o.optStringOrNull("note")?.let { InputSanitizer.sanitizeMultiline(it, 400) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val vocabulary = tables.optJSONArray("vocabulary").toList { o ->
                VocabularyItem(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80),
                    word = InputSanitizer.sanitizeSingleLine(o.getString("word"), 80),
                    learnedDate = o.getString("learnedDate"),
                    note = o.optStringOrNull("note")?.let { InputSanitizer.sanitizeSingleLine(it, 240) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val breeding = tables.optJSONArray("breedingEvents").toList { o ->
                BreedingEvent(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80),
                    date = o.getString("date"),
                    type = runCatching { BreedingEventType.valueOf(o.getString("type")) }.getOrDefault(BreedingEventType.EGG_LAID),
                    count = if (o.has("count") && !o.isNull("count")) o.getInt("count").coerceIn(0, 50) else null,
                    note = o.optStringOrNull("note")?.let { InputSanitizer.sanitizeMultiline(it, 400) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            DatabaseSnapshot(
                birds = birds,
                weights = weights,
                careLogs = careLogs,
                reminders = reminders,
                completions = completions,
                vetVisits = vetVisits,
                medications = medications,
                training = training,
                vocabulary = vocabulary,
                breeding = breeding,
                vetOrders = vetOrders
            )
        }
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val s = optString(key, "")
        return s.ifBlank { null }
    }

    private inline fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return (0 until length()).map { mapper(getJSONObject(it)) }
    }
}
