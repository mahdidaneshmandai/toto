package com.example.domain.service

import android.util.Base64
import android.util.Log
import com.example.data.db.DatabaseSnapshot
import com.example.data.db.ParrotRepository
import com.example.data.model.*
import com.example.security.InputSanitizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

// سرویس خروجی و بازیابی ایمن و اتمی نسخه پشتیبان (ZIP نسخه ۳ با Manifest و SHA-256 و عکس‌های جداگانه + سازگاری با JSON نسخه ۱ و ۲)
object BackupService {
    private const val TAG = "BackupService"
    private const val LEGACY_JSON_VERSION = 2
    private const val ZIP_BACKUP_VERSION = 3
    private const val BACKUP_FORMAT = "parrotyar-backup"
    private const val MAX_JSON_CHARS = 8 * 1024 * 1024
    internal const val MAX_ENTRY_BYTES = 6 * 1024 * 1024
    internal const val MAX_TOTAL_BYTES = 32 * 1024 * 1024
    private const val MAX_ZIP_ENTRIES = 500
    private const val MAX_TABLE_ROWS = 25_000
    private val SAFE_PHOTO_ENTRY_REGEX = Regex("^photos/[A-Za-z0-9_.-]{1,120}\\.(jpg|jpeg|png)$")
    private val TIME_HH_MM_REGEX = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$")
    private val SAFE_INLINE_IMAGE_REGEX = Regex("^data:image/(jpeg|jpg|png|webp);base64,[A-Za-z0-9+/=\\r\\n]+$")

    suspend fun exportJson(repository: ParrotRepository): String {
        val snap = repository.getAllSnapshot()
        return buildBackupJson(snap, version = LEGACY_JSON_VERSION, extractedPhotos = null)
    }

    suspend fun exportZipBytes(repository: ParrotRepository): ByteArray {
        val snap = repository.getAllSnapshot()
        val extractedPhotos = linkedMapOf<String, ByteArray>()
        val dataJson = buildBackupJson(snap, version = ZIP_BACKUP_VERSION, extractedPhotos = extractedPhotos)
        val dataBytes = dataJson.toByteArray(Charsets.UTF_8)
        val sha256Hex = sha256Hex(dataBytes)

        val manifest = JSONObject().apply {
            put("format", BACKUP_FORMAT)
            put("version", ZIP_BACKUP_VERSION)
            put("app", "ParrotYar")
            put("exportedAt", System.currentTimeMillis())
            put("sha256", sha256Hex)
            put("counts", JSONObject().apply {
                put("birds", snap.birds.size)
                put("weights", snap.weights.size)
                put("careLogs", snap.careLogs.size)
                put("reminders", snap.reminders.size)
                put("reminderCompletions", snap.completions.size)
                put("vetVisits", snap.vetVisits.size)
                put("vetOrders", snap.vetOrders.size)
                put("medications", snap.medications.size)
                put("trainingSessions", snap.training.size)
                put("vocabulary", snap.vocabulary.size)
                put("breedingEvents", snap.breeding.size)
                put("photos", extractedPhotos.size)
            })
        }

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("data.json"))
            zos.write(dataBytes)
            zos.closeEntry()

            extractedPhotos.forEach { (entryName, imgBytes) ->
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(imgBytes)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    suspend fun exportZip(repository: ParrotRepository, outputStream: OutputStream) {
        val bytes = exportZipBytes(repository)
        outputStream.write(bytes)
        outputStream.flush()
    }

    suspend fun restoreBackupBytes(
        repository: ParrotRepository,
        bytes: ByteArray
    ): Result<DatabaseSnapshot> = withContext(Dispatchers.IO) {
        try {
            val snapshot = parseBackupBytes(bytes).getOrThrow()
            repository.restoreSnapshot(snapshot)
            Result.success(snapshot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed restoring backup bytes", e)
            Result.failure(e)
        }
    }

    suspend fun restoreBackupStream(
        repository: ParrotRepository,
        inputStream: InputStream
    ): Result<DatabaseSnapshot> = withContext(Dispatchers.IO) {
        try {
            val snapshot = parseBackupStream(inputStream).getOrThrow()
            repository.restoreSnapshot(snapshot)
            Result.success(snapshot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed restoring backup stream", e)
            Result.failure(e)
        }
    }

    fun readBoundedStream(input: InputStream, maxBytes: Int = MAX_TOTAL_BYTES): ByteArray {
        return readBoundedBytes(input, maxBytes)
    }

    fun parseBackupStream(inputStream: InputStream): Result<DatabaseSnapshot> {
        return runCatching {
            val bytes = readBoundedBytes(inputStream, MAX_TOTAL_BYTES)
            parseBackupBytes(bytes).getOrThrow()
        }
    }

    fun parseBackupBytes(bytes: ByteArray): Result<DatabaseSnapshot> {
        return runCatching {
            require(bytes.isNotEmpty()) { "فایل پشتیبان خالی است." }
            require(bytes.size <= MAX_TOTAL_BYTES) { "حجم فایل پشتیبان بیش از حد مجاز است." }
            if (isZipArchive(bytes)) {
                parseZipArchive(bytes).getOrThrow()
            } else {
                val jsonText = String(bytes, Charsets.UTF_8)
                parseAndValidate(jsonText).getOrThrow()
            }
        }
    }

    private fun parseZipArchive(bytes: ByteArray): Result<DatabaseSnapshot> {
        return runCatching {
            var manifestBytes: ByteArray? = null
            var dataJsonBytes: ByteArray? = null
            val photos = mutableMapOf<String, ByteArray>()
            val seenEntries = hashSetOf<String>()
            var entryCount = 0
            var totalBytesRead = 0L

            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    entryCount++
                    require(entryCount <= MAX_ZIP_ENTRIES) { "تعداد فایل‌های داخل بسته پشتیبان غیرمجاز است." }
                    val name = entry.name
                    if (entry.isDirectory) {
                        require(isSafeZipDirectoryName(name)) { "مسیر پوشه نامعتبر در فایل پشتیبان شناسایی شد." }
                        zis.closeEntry()
                        continue
                    }
                    require(isSafeZipEntryName(name)) { "مسیر نامعتبر در فایل پشتیبان شناسایی شد." }
                    require(seenEntries.add(name)) { "فایل تکراری در بسته پشتیبان مجاز نیست." }
                    require(entry.size == -1L || entry.size <= MAX_ENTRY_BYTES) {
                        "حجم یکی از فایل‌های بسته پشتیبان بیش از حد مجاز است."
                    }

                    val entryBytes = readBoundedBytes(zis, MAX_ENTRY_BYTES)
                    totalBytesRead += entryBytes.size
                    require(totalBytesRead <= MAX_TOTAL_BYTES) { "حجم کل محتوای بسته پشتیبان بیش از حد مجاز است." }

                    when {
                        name == "manifest.json" -> manifestBytes = entryBytes
                        name == "data.json" -> dataJsonBytes = entryBytes
                        SAFE_PHOTO_ENTRY_REGEX.matches(name) -> photos[name] = entryBytes
                        else -> throw IllegalArgumentException("فایل غیرمجاز در بسته پشتیبان وجود دارد.")
                    }
                    zis.closeEntry()
                }
            }

            require(entryCount > 0) { "بسته پشتیبان خالی است." }
            val mBytes = manifestBytes ?: throw IllegalArgumentException("فایل manifest.json در پشتیبان یافت نشد.")
            val dBytes = dataJsonBytes ?: throw IllegalArgumentException("فایل data.json در پشتیبان یافت نشد.")

            val manifest = JSONObject(String(mBytes, Charsets.UTF_8))
            require(manifest.optString("format") == BACKUP_FORMAT) { "فرمت فایل پشتیبان معتبر نیست." }
            val mVersion = manifest.optInt("version", -1)
            require(mVersion == ZIP_BACKUP_VERSION) { "نسخه فایل پشتیبان ZIP پشتیبانی نمی‌شود." }

            val expectedHash = manifest.optString("sha256", "").trim().lowercase()
            val actualHash = sha256Hex(dBytes)
            require(expectedHash.isNotEmpty() && expectedHash == actualHash) {
                "بررسی سلامت فایل (SHA-256) ناموفق بود؛ فایل پشتیبان دستکاری یا خراب شده است."
            }

            parseAndValidate(String(dBytes, Charsets.UTF_8), photos).getOrThrow()
        }
    }

    private fun buildBackupJson(
        snap: DatabaseSnapshot,
        version: Int,
        extractedPhotos: MutableMap<String, ByteArray>?
    ): String {
        val root = JSONObject()
        root.put("version", version)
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
                    writePhotoField(this, b.photo, "photos/bird_${safeIdForPath(b.id)}.jpg", extractedPhotos)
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
                    writePhotoField(this, c.photo, "photos/care_${safeIdForPath(c.id)}.jpg", extractedPhotos)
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

    // اعتبارسنجی فایل پشتیبان (نسخه ۱، ۲ و ۳) و پاک‌سازی ورودی‌ها و ارجاع‌های کلید خارجی پیش از بازیابی
    fun parseAndValidate(
        jsonText: String,
        extractedPhotos: Map<String, ByteArray> = emptyMap()
    ): Result<DatabaseSnapshot> {
        return runCatching {
            require(jsonText.length <= MAX_JSON_CHARS) { "حجم فایل پشتیبان بیش از حد مجاز است." }
            val root = JSONObject(jsonText)
            val version = root.optInt("version", -1)
            require(version in 1..ZIP_BACKUP_VERSION) { "نسخه فایل پشتیبان معتبر نیست." }
            val tables = root.optJSONObject("tables")
                ?: throw IllegalArgumentException("ساختار فایل پشتیبان نادرست است.")

            val birdsArr = tables.optJSONArray("birds")
                ?: throw IllegalArgumentException("جدول پرنده‌ها در فایل یافت نشد.")
            require(birdsArr.length() <= MAX_TABLE_ROWS) { "تعداد ردیف‌های جدول پرنده بیش از حد مجاز است." }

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
                    photo = resolvePhotoField(o, extractedPhotos),
                    cageNote = o.optStringOrNull("cageNote")?.let { InputSanitizer.sanitizeMultiline(it, 300) },
                    notes = o.optStringOrNull("notes")?.let { InputSanitizer.sanitizeMultiline(it, 1000) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
            val validBirdIds = birds.map { it.id }.toSet()

            val weights = tables.optJSONArray("weights").toList { o ->
                val grams = o.getDouble("grams")
                val date = o.getString("date")
                val birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80)
                require(birdId in validBirdIds) { "رکورد وزن به پرنده نامعتبر ارجاع دارد." }
                require(grams in 1.0..3000.0) { "مقدار وزن نامعتبر در فایل پشتیبان." }
                require(InputSanitizer.isValidIsoDate(date)) { "تاریخ نامعتبر در رکورد وزن." }
                WeightEntry(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = birdId,
                    grams = grams,
                    date = date,
                    note = o.optStringOrNull("note")?.let { InputSanitizer.sanitizeSingleLine(it, 240) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val careLogs = tables.optJSONArray("careLogs").toList { o ->
                val date = o.getString("date")
                val birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80)
                require(birdId in validBirdIds) { "رکورد مراقبت به پرنده نامعتبر ارجاع دارد." }
                require(InputSanitizer.isValidIsoDate(date)) { "تاریخ نامعتبر در ثبت روزانه." }
                CareLog(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = birdId,
                    date = date,
                    type = runCatching { CareType.valueOf(o.getString("type")) }.getOrDefault(CareType.FED),
                    note = o.optStringOrNull("note")?.let { InputSanitizer.sanitizeMultiline(it, 500) },
                    photo = resolvePhotoField(o, extractedPhotos),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val reminders = tables.optJSONArray("reminders").toList { o ->
                val wd = o.optJSONArray("weekdays")
                val weekdays = if (wd != null) (0 until wd.length()).map { wd.getInt(it) }.filter { it in 0..6 } else emptyList()
                val startDate = o.getString("startDate")
                val birdId = o.optStringOrNull("birdId")?.let { InputSanitizer.sanitizeSingleLine(it, 80) }
                if (birdId != null) {
                    require(birdId in validBirdIds) { "یادآور به پرنده نامعتبر ارجاع دارد." }
                }
                require(InputSanitizer.isValidIsoDate(startDate)) { "تاریخ نامعتبر در یادآور." }
                val normalizedTime = normalizeTimeHHmm(o.getString("time"))
                    ?: throw IllegalArgumentException("ساعت نامعتبر در یادآور.")
                Reminder(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = birdId,
                    kind = runCatching { ReminderKind.valueOf(o.getString("kind")) }.getOrDefault(ReminderKind.CUSTOM),
                    title = InputSanitizer.sanitizeSingleLine(o.getString("title"), 120),
                    time = normalizedTime,
                    startDate = startDate,
                    repeat = runCatching { RepeatType.valueOf(o.getString("repeat")) }.getOrDefault(RepeatType.DAILY),
                    weekdays = weekdays,
                    active = o.optBoolean("active", true),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
            val validReminderIds = reminders.map { it.id }.toSet()

            val completions = tables.optJSONArray("reminderCompletions").toListNotNull { o ->
                val reminderId = InputSanitizer.sanitizeSingleLine(o.getString("reminderId"), 80)
                if (reminderId !in validReminderIds) return@toListNotNull null
                val occurrenceDate = o.getString("occurrenceDate")
                require(InputSanitizer.isValidIsoDate(occurrenceDate)) { "تاریخ نامعتبر در سابقه یادآور." }
                ReminderCompletion(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 120),
                    reminderId = reminderId,
                    occurrenceDate = occurrenceDate,
                    status = runCatching { CompletionStatus.valueOf(o.getString("status")) }.getOrDefault(CompletionStatus.DONE),
                    snoozeUntil = if (o.has("snoozeUntil") && !o.isNull("snoozeUntil")) o.getLong("snoozeUntil") else null,
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val vetVisits = tables.optJSONArray("vetVisits").toList { o ->
                val visitDate = o.getString("date")
                val birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80)
                require(birdId in validBirdIds) { "سابقه ویزیت به پرنده نامعتبر ارجاع دارد." }
                require(InputSanitizer.isValidIsoDate(visitDate)) { "تاریخ نامعتبر در سابقه ویزیت." }
                val wt = if (o.has("weightAtVisitGrams") && !o.isNull("weightAtVisitGrams")) {
                    o.getDouble("weightAtVisitGrams").takeIf { it in 1.0..3000.0 }
                } else null
                VetVisit(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = birdId,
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
            val validVisitIds = vetVisits.map { it.id }.toSet()

            val vetOrders = tables.optJSONArray("vetOrders").toList { o ->
                val birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80)
                require(birdId in validBirdIds) { "دستور دامپزشک به پرنده نامعتبر ارجاع دارد." }
                val rawVisitId = o.optStringOrNull("visitId")?.let { InputSanitizer.sanitizeSingleLine(it, 80) }
                VetOrder(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = birdId,
                    visitId = rawVisitId?.takeIf { it in validVisitIds },
                    instruction = InputSanitizer.sanitizeMultiline(o.getString("instruction"), 400),
                    category = runCatching { VetOrderCategory.valueOf(o.optString("category")) }.getOrDefault(VetOrderCategory.GENERAL),
                    dueDate = o.optStringOrNull("dueDate")?.takeIf { InputSanitizer.isValidIsoDate(it) },
                    completed = o.optBoolean("completed", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val medications = tables.optJSONArray("medications").toList { o ->
                val birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80)
                require(birdId in validBirdIds) { "دارو به پرنده نامعتبر ارجاع دارد." }
                val startDate = o.getString("startDate")
                require(InputSanitizer.isValidIsoDate(startDate)) { "تاریخ شروع نامعتبر در دارو." }
                val tArr = o.optJSONArray("times")
                val slots = if (tArr != null) {
                    (0 until tArr.length()).mapNotNull { runCatching { MedTimeSlot.valueOf(tArr.getString(it)) }.getOrNull() }
                } else emptyList()
                Medication(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = birdId,
                    name = InputSanitizer.sanitizeSingleLine(o.getString("name"), 120),
                    dose = o.optStringOrNull("dose")?.let { InputSanitizer.sanitizeSingleLine(it, 120) },
                    times = slots,
                    startDate = startDate,
                    endDate = o.optStringOrNull("endDate")?.takeIf { InputSanitizer.isValidIsoDate(it) },
                    notes = o.optStringOrNull("notes")?.let { InputSanitizer.sanitizeMultiline(it, 500) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val training = tables.optJSONArray("trainingSessions").toList { o ->
                val birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80)
                require(birdId in validBirdIds) { "جلسه آموزش به پرنده نامعتبر ارجاع دارد." }
                val date = o.getString("date")
                require(InputSanitizer.isValidIsoDate(date)) { "تاریخ نامعتبر در جلسه آموزش." }
                TrainingSession(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = birdId,
                    date = date,
                    minutes = o.getInt("minutes").coerceIn(1, 600),
                    skill = InputSanitizer.sanitizeSingleLine(o.getString("skill"), 120),
                    rating = o.getInt("rating").coerceIn(1, 5),
                    note = o.optStringOrNull("note")?.let { InputSanitizer.sanitizeMultiline(it, 400) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val vocabulary = tables.optJSONArray("vocabulary").toList { o ->
                val birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80)
                require(birdId in validBirdIds) { "واژه به پرنده نامعتبر ارجاع دارد." }
                val learnedDate = o.getString("learnedDate")
                require(InputSanitizer.isValidIsoDate(learnedDate)) { "تاریخ نامعتبر در واژگان." }
                VocabularyItem(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = birdId,
                    word = InputSanitizer.sanitizeSingleLine(o.getString("word"), 80),
                    learnedDate = learnedDate,
                    note = o.optStringOrNull("note")?.let { InputSanitizer.sanitizeSingleLine(it, 240) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val breeding = tables.optJSONArray("breedingEvents").toList { o ->
                val birdId = InputSanitizer.sanitizeSingleLine(o.getString("birdId"), 80)
                require(birdId in validBirdIds) { "رویداد تولیدمثل به پرنده نامعتبر ارجاع دارد." }
                val date = o.getString("date")
                require(InputSanitizer.isValidIsoDate(date)) { "تاریخ نامعتبر در رویداد تولیدمثل." }
                BreedingEvent(
                    id = InputSanitizer.sanitizeSingleLine(o.getString("id"), 80),
                    birdId = birdId,
                    date = date,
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

    private fun writePhotoField(
        target: JSONObject,
        photoValue: String?,
        photoPath: String,
        extractedPhotos: MutableMap<String, ByteArray>?
    ) {
        if (photoValue.isNullOrBlank()) return
        if (extractedPhotos != null && photoValue.contains("base64,")) {
            val rawBytes = runCatching {
                val b64 = photoValue.substringAfter("base64,")
                Base64.decode(b64, Base64.DEFAULT)
            }.getOrNull()
            if (rawBytes != null && rawBytes.isNotEmpty() && rawBytes.size <= MAX_ENTRY_BYTES) {
                extractedPhotos[photoPath] = rawBytes
                target.put("photoRef", photoPath)
                return
            }
        }
        target.putOpt("photo", photoValue)
    }

    private fun resolvePhotoField(
        obj: JSONObject,
        extractedPhotos: Map<String, ByteArray>
    ): String? {
        val ref = obj.optStringOrNull("photoRef")
        if (ref != null) {
            require(isSafeZipEntryName(ref) && SAFE_PHOTO_ENTRY_REGEX.matches(ref)) {
                "ارجاع تصویر نامعتبر در فایل پشتیبان."
            }
            val bytes = extractedPhotos[ref]
            require(bytes != null && bytes.isNotEmpty() && bytes.size <= MAX_ENTRY_BYTES) {
                "فایل تصویر ارجاع‌شده در بسته پشتیبان یافت نشد."
            }
            val ext = if (ref.endsWith(".png", ignoreCase = true)) "png" else "jpeg"
            return "data:image/$ext;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
        val inline = obj.optStringOrNull("photo")?.trim() ?: return null
        if (inline.length > MAX_ENTRY_BYTES * 2 || !SAFE_INLINE_IMAGE_REGEX.matches(inline)) {
            return null
        }
        return inline
    }

    private fun normalizeTimeHHmm(raw: String): String? {
        val en = com.example.util.PersianDigits.toEn(raw).trim()
        val match = TIME_HH_MM_REGEX.matchEntire(en) ?: return null
        val hh = match.groupValues[1].toIntOrNull() ?: return null
        val mm = match.groupValues[2].toIntOrNull() ?: return null
        return String.format(java.util.Locale.US, "%02d:%02d", hh, mm)
    }

    private fun isZipArchive(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
    }

    internal fun isSafeZipDirectoryName(name: String): Boolean {
        if (hasUnsafePathSyntax(name)) return false
        return name == "photos/"
    }

    internal fun isSafeZipEntryName(name: String): Boolean {
        if (hasUnsafePathSyntax(name)) return false
        if (name.split('/').any { it.isEmpty() || it == "." || it == ".." }) return false
        val base = File("/parrotyar_safe_root")
        val resolved = File(base, name)
        val canonicalOk = runCatching {
            resolved.canonicalPath.startsWith(base.canonicalPath + File.separator)
        }.getOrDefault(false)
        if (!canonicalOk) return false

        return name == "manifest.json" || name == "data.json" || SAFE_PHOTO_ENTRY_REGEX.matches(name)
    }

    private fun hasUnsafePathSyntax(name: String): Boolean {
        return name.isBlank() ||
            name.contains("..") ||
            name.startsWith("/") ||
            name.startsWith("./") ||
            name.contains("\\") ||
            name.contains(':') ||
            name.contains("->") ||
            name.contains('\u0000') ||
            name.any { it.code < 0x20 || it.code == 0x7F }
    }

    private fun safeIdForPath(rawId: String): String {
        val clean = rawId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return clean.take(64).ifBlank { "item" }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val buffer = ByteArray(8192)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            if (read == 0) continue
            total += read
            require(total <= maxBytes) { "حجم فایل پشتیبان بیش از حد مجاز است." }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val s = optString(key, "")
        return s.ifBlank { null }
    }

    private inline fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        require(length() <= MAX_TABLE_ROWS) { "تعداد ردیف‌های جدول پشتیبان بیش از حد مجاز است." }
        return (0 until length()).map { mapper(getJSONObject(it)) }
    }

    private inline fun <T> JSONArray?.toListNotNull(mapper: (JSONObject) -> T?): List<T> {
        if (this == null) return emptyList()
        require(length() <= MAX_TABLE_ROWS) { "تعداد ردیف‌های جدول پشتیبان بیش از حد مجاز است." }
        return (0 until length()).mapNotNull { mapper(getJSONObject(it)) }
    }
}
