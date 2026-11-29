package com.example.ai

import android.content.Context
import android.util.Log
import com.example.security.InputSanitizer
import com.example.util.JalaliUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val TAG = "ParrotMagazineAI"
private const val PREFS_NAME = "parrotyar_magazine_cache"
private const val KEY_CACHED_DATE = "cached_date_iso"
private const val KEY_CACHED_JSON = "cached_articles_json"

// مدل مقاله مجله روزانه طوطی‌سانان (ترجمه‌شده از منابع معتبر جهانی)
data class MagazineArticle(
    val id: String,
    val titleFa: String,
    val categoryFa: String,
    val sourceName: String,
    val sourceDomain: String,
    val sourceUrl: String? = null,
    val originalTitle: String? = null,
    val readMinutes: Int,
    val summaryFa: String,
    val bodyParagraphs: List<String>,
    val keyTakeawayFa: String,
    val publishedDateISO: String
)

// وضعیت بارگذاری مجله در رابط کاربری
sealed interface MagazineUiState {
    data object Idle : MagazineUiState
    data object Loading : MagazineUiState
    data class Success(
        val articles: List<MagazineArticle>,
        val dateISO: String,
        val fromCache: Boolean,
        val fromOnlineFeed: Boolean = false,
        val isStale: Boolean = false
    ) : MagazineUiState
    data class Error(
        val message: String,
        val cachedArticles: List<MagazineArticle> = emptyList(),
        val cachedDateISO: String? = null
    ) : MagazineUiState
}

// سرویس مجله روزانه طوطی‌سانان: دریافت از سرویس آنلاین مجله با جایگزین هوشمند داخلی و کش آفلاین
class ParrotMagazineService(private val context: Context) {

    private val articleItemSchema = Schema.obj(
        properties = mapOf(
            "titleFa" to Schema.string(description = "عنوان جذاب و علمی مقاله به فارسی روان"),
            "categoryFa" to Schema.string(description = "دسته‌بندی به فارسی: تغذیه علمی، رفتارشناسی، سلامت و پیشگیری، یا غنی‌سازی محیط"),
            "sourceName" to Schema.string(description = "نام سایت مرجع بین‌المللی معتبر مانند World Parrot Trust یا LafeberVet یا Association of Avian Veterinarians یا Cornell Lab of Ornithology"),
            "sourceDomain" to Schema.string(description = "دامنه وب‌سایت مرجع مانند parrots.org یا lafeber.com یا aav.org یا birds.cornell.edu"),
            "readMinutes" to Schema.integer(description = "زمان تقریبی مطالعه به دقیقه بین ۳ تا ۶"),
            "summaryFa" to Schema.string(description = "خلاصه دو جمله‌ای مقاله به فارسی"),
            "bodyParagraphs" to Schema.array(
                items = Schema.string(),
                description = "۳ تا ۴ پاراگراف کامل، دقیق و علمی ترجمه‌شده به فارسی روان"
            ),
            "keyTakeawayFa" to Schema.string(description = "یک نکته کلیدی و کاربردی برای نگهداری بهتر طوطی")
        )
    )

    private val magazineSchema = Schema.obj(
        properties = mapOf(
            "articles" to Schema.array(
                items = articleItemSchema,
                description = "فهرست ۴ مقاله متنوع برای شماره امروز مجله روزانه طوطی‌سانان"
            )
        )
    )

    // مقداردهی تنبل (Lazy) سرویس ترجمه علمی داخلی برای پشتیبانی از تولید شماره روزانه
    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = magazineSchema
            }
        )
    }

    private fun cacheKeyFor(topicHintFa: String?): String {
        val suffix = topicHintFa?.trim()?.takeIf { it.isNotEmpty() }?.hashCode()?.toString() ?: "default"
        return "${KEY_CACHED_JSON}_$suffix"
    }

    private fun dateKeyFor(topicHintFa: String?): String {
        val suffix = topicHintFa?.trim()?.takeIf { it.isNotEmpty() }?.hashCode()?.toString() ?: "default"
        return "${KEY_CACHED_DATE}_$suffix"
    }

    // خواندن شماره کش‌شده در حافظه گوشی
    fun getCachedEdition(topicHintFa: String? = null): Pair<String, List<MagazineArticle>>? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cachedDate = prefs.getString(dateKeyFor(topicHintFa), null)
            ?: prefs.getString(KEY_CACHED_DATE, null)
            ?: return null
        val cachedJson = prefs.getString(cacheKeyFor(topicHintFa), null)
            ?: prefs.getString(KEY_CACHED_JSON, null)
            ?: return null
        val parsed = runCatching { parseArticlesJson(cachedJson, cachedDate) }.getOrNull() ?: return null
        if (parsed.isEmpty()) return null
        return cachedDate to parsed
    }

    // دریافت شماره روزانه مجله از سرویس آنلاین و ترجمه علمی پشتیبان در صورت نیاز
    suspend fun fetchDailyMagazine(
        feedBaseUrl: String,
        speciesFocusFa: String?,
        topicHintFa: String? = null,
        forceRefresh: Boolean = false
    ): MagazineUiState {
        val todayISO = JalaliUtils.todayISO()
        val cached = getCachedEdition(topicHintFa)
        if (!forceRefresh && cached != null && cached.first == todayISO) {
            return MagazineUiState.Success(
                articles = cached.second,
                dateISO = todayISO,
                fromCache = true,
                fromOnlineFeed = feedBaseUrl.isNotBlank(),
                isStale = false
            )
        }

        val cleanedFeedUrl = normalizeHttpsFeedUrl(feedBaseUrl)
        if (cleanedFeedUrl != null) {
            val remoteState = fetchFromOnlineEditorialFeed(
                baseUrl = cleanedFeedUrl,
                todayISO = todayISO,
                speciesFocusFa = speciesFocusFa,
                topicHintFa = topicHintFa,
                forceRefresh = forceRefresh,
                fallbackCached = cached?.second ?: emptyList(),
                fallbackCachedDate = cached?.first
            )
            if (remoteState is MagazineUiState.Success) {
                return remoteState
            }
            // در صورت در حال آماده‌سازی بودن سرویس آنلاین، تولید شماره روزانه با سرویس داخلی
            val aiFallback = fetchFromFirebaseAi(
                todayISO = todayISO,
                speciesFocusFa = speciesFocusFa,
                topicHintFa = topicHintFa,
                fallbackCached = cached?.second ?: emptyList(),
                fallbackCachedDate = cached?.first
            )
            return if (aiFallback is MagazineUiState.Success) aiFallback else remoteState
        }

        return fetchFromFirebaseAi(
            todayISO = todayISO,
            speciesFocusFa = speciesFocusFa,
            topicHintFa = topicHintFa,
            fallbackCached = cached?.second ?: emptyList(),
            fallbackCachedDate = cached?.first
        )
    }

    private fun normalizeHttpsFeedUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) return null
        val candidate = if (trimmed.startsWith("https://")) trimmed else "https://$trimmed"
        return candidate.takeIf { InputSanitizer.isSafeHttpsUrl(it) }
    }

    private suspend fun fetchFromOnlineEditorialFeed(
        baseUrl: String,
        todayISO: String,
        speciesFocusFa: String?,
        topicHintFa: String?,
        forceRefresh: Boolean,
        fallbackCached: List<MagazineArticle>,
        fallbackCachedDate: String? = null
    ): MagazineUiState {
        return try {
            val (jsonText, isStale) = withTimeout(50_000L) {
                withContext(Dispatchers.IO) {
                    val endpoint = if (baseUrl.endsWith("/daily")) baseUrl else "$baseUrl/daily"
                    val queryParams = buildList {
                        add("date=${URLEncoder.encode(todayISO, "UTF-8")}")
                        if (!topicHintFa.isNullOrBlank()) {
                            add("topic=${URLEncoder.encode(topicHintFa, "UTF-8")}")
                        }
                        if (!speciesFocusFa.isNullOrBlank()) {
                            add("species=${URLEncoder.encode(speciesFocusFa, "UTF-8")}")
                        }
                        if (forceRefresh) {
                            add("refresh=1")
                        }
                    }.joinToString("&")
                    val fullUrl = if (endpoint.contains("?")) "$endpoint&$queryParams" else "$endpoint?$queryParams"

                    val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 15_000
                        readTimeout = 40_000
                        setRequestProperty("Accept", "application/json")
                        setRequestProperty("Accept-Charset", "UTF-8")
                        setRequestProperty("User-Agent", "ParrotYar-Android/1.0")
                    }
                    try {
                        val code = conn.responseCode
                        val xCache = conn.getHeaderField("X-Cache")?.trim()
                        val staleFlag = xCache.equals("STALE", ignoreCase = true)
                        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                        val body = stream?.let {
                            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader -> reader.readText() }
                        }.orEmpty()

                        if (code !in 200..299) {
                            val errMsg = runCatching {
                                JSONObject(body).optString("error").takeIf { it.isNotBlank() }
                            }.getOrNull()
                            throw IllegalStateException(
                                errMsg ?: "دریافت شماره جدید مجله با خطای کد $code روبه‌رو شد."
                            )
                        }
                        body to staleFlag
                    } finally {
                        conn.disconnect()
                    }
                }
            }

            val root = runCatching { JSONObject(jsonText) }.getOrNull()
            val editionDate = root?.optString("dateISO")?.takeIf { it.isNotBlank() } ?: todayISO
            val articles = parseArticlesJson(jsonText, editionDate)
            if (articles.isEmpty()) {
                return MagazineUiState.Error(
                    "محتوای شماره امروز مجله هنوز آماده نشده است. لطفاً چند دقیقه دیگر دوباره تلاش کنید.",
                    fallbackCached,
                    fallbackCachedDate
                )
            }

            saveToCache(editionDate, topicHintFa, jsonText)

            MagazineUiState.Success(
                articles = articles,
                dateISO = editionDate,
                fromCache = false,
                fromOnlineFeed = true,
                isStale = isStale
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Online magazine feed timed out", e)
            MagazineUiState.Error(
                "زمان دریافت مجله به پایان رسید. اتصال اینترنت خود را بررسی و دوباره تلاش کنید.",
                fallbackCached,
                fallbackCachedDate
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch daily magazine feed", e)
            MagazineUiState.Error(
                e.localizedMessage ?: "خطا در برقراری ارتباط با سرویس مجله روزانه.",
                fallbackCached,
                fallbackCachedDate
            )
        }
    }

    private suspend fun fetchFromFirebaseAi(
        todayISO: String,
        speciesFocusFa: String?,
        topicHintFa: String?,
        fallbackCached: List<MagazineArticle>,
        fallbackCachedDate: String? = null
    ): MagazineUiState {
        val todayJalali = JalaliUtils.formatJalali(todayISO, "long")
        val speciesContext = if (!speciesFocusFa.isNullOrBlank()) {
            "حداقل یک مقاله به گونه‌ای مرتبط با «$speciesFocusFa» بپردازد."
        } else ""
        val topicContext = if (!topicHintFa.isNullOrBlank()) {
            "تمرکز اصلی شماره جدید روی موضوع «$topicHintFa» باشد."
        } else {
            "۴ موضوع متنوع شامل تغذیه علمی، رفتارشناسی، سلامت و غنی‌سازی محیط انتخاب کن."
        }

        val prompt = """
            تو سردبیر و مترجم علمی «مجله روزانه طوطی‌یار» هستی.
            تاریخ امروز: $todayJalali ($todayISO).
            بر اساس دانش معتبر و مقالات علمی سایت‌های مرجع جهانی طوطی‌شناسی و دامپزشکی پرندگان
            (از جمله World Parrot Trust - parrots.org، LafeberVet - lafeber.com،
            Association of Avian Veterinarians - aav.org، Cornell Lab of Ornithology - birds.cornell.edu،
            و Avian Welfare Coalition - avianwelfare.org)،
            ۴ مقاله ارزشمند، مستند و کاربردی برای صاحبان طوطی به فارسی بسیار روان، دقیق و علمی ترجمه و تدوین کن.
            $speciesContext
            $topicContext
            قواعد مهم:
            - تمام متن‌ها، عنوان‌ها و نکات کاملاً به فارسی معیار و طبیعی باشد.
            - در مسائل پزشکی بر مشاوره با دامپزشک پرندگان تأکید کن و از توصیه‌های غیرعلمی پرهیز کن.
            - نام منبع معتبر جهانی و دامنه واقعی همان مرجع را دقیق ذکر کن.
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val jsonText = response.text
                ?: return MagazineUiState.Error(
                    "پاسخی از سرویس ترجمه دریافت نشد. لطفاً دوباره تلاش کنید.",
                    fallbackCached,
                    fallbackCachedDate
                )
            val articles = parseArticlesJson(jsonText, todayISO)
            if (articles.isEmpty()) {
                return MagazineUiState.Error(
                    "محتوای مجله قابل پردازش نبود.",
                    fallbackCached,
                    fallbackCachedDate
                )
            }

            saveToCache(todayISO, topicHintFa, jsonText)

            MagazineUiState.Success(
                articles = articles,
                dateISO = todayISO,
                fromCache = false,
                fromOnlineFeed = false
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Magazine generation timed out", e)
            MagazineUiState.Error(
                "زمان دریافت و ترجمه مجله به پایان رسید. اتصال اینترنت خود را بررسی کنید.",
                fallbackCached,
                fallbackCachedDate
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch daily parrot magazine", e)
            MagazineUiState.Error(
                "خطا در دریافت مجله: ${e.localizedMessage ?: "اتصال برقرار نشد."}",
                fallbackCached,
                fallbackCachedDate
            )
        }
    }

    private fun saveToCache(todayISO: String, topicHintFa: String?, jsonText: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(dateKeyFor(topicHintFa), todayISO)
            .putString(cacheKeyFor(topicHintFa), jsonText)
            .apply()
    }

    companion object {
        fun parseArticlesJson(jsonString: String, dateISO: String): List<MagazineArticle> {
            val root = JSONObject(jsonString)
            val arr = root.optJSONArray("articles") ?: JSONArray()
            return (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val bodyArr = o.optJSONArray("bodyParagraphs")
                val paragraphs = if (bodyArr != null) {
                    (0 until bodyArr.length()).mapNotNull { pIdx ->
                        bodyArr.optString(pIdx).takeIf { it.isNotBlank() }
                    }
                } else emptyList()
                val title = o.optString("titleFa")
                if (title.isBlank()) return@mapNotNull null
                val rawSourceUrl = o.optString("sourceUrl").takeIf { InputSanitizer.isSafeHttpsUrl(it) }
                MagazineArticle(
                    id = o.optString("id").takeIf { it.isNotBlank() } ?: "mag_${dateISO}_$idx",
                    titleFa = title,
                    categoryFa = o.optString("categoryFa", "دانش طوطی‌شناسی"),
                    sourceName = o.optString("sourceName", "World Parrot Trust"),
                    sourceDomain = o.optString("sourceDomain", "parrots.org"),
                    sourceUrl = rawSourceUrl,
                    originalTitle = o.optString("originalTitle").takeIf { it.isNotBlank() },
                    readMinutes = o.optInt("readMinutes", 4).coerceIn(2, 12),
                    summaryFa = o.optString("summaryFa"),
                    bodyParagraphs = paragraphs,
                    keyTakeawayFa = o.optString("keyTakeawayFa"),
                    publishedDateISO = o.optString("publishedDateISO").takeIf { it.isNotBlank() } ?: dateISO
                )
            }
        }

        fun serializeArticlesJson(articles: List<MagazineArticle>): String {
            val arr = JSONArray()
            articles.forEach { a ->
                arr.put(
                    JSONObject().apply {
                        put("id", a.id)
                        put("titleFa", a.titleFa)
                        put("categoryFa", a.categoryFa)
                        put("sourceName", a.sourceName)
                        put("sourceDomain", a.sourceDomain)
                        if (!a.sourceUrl.isNullOrBlank()) put("sourceUrl", a.sourceUrl)
                        if (!a.originalTitle.isNullOrBlank()) put("originalTitle", a.originalTitle)
                        put("readMinutes", a.readMinutes)
                        put("summaryFa", a.summaryFa)
                        put("bodyParagraphs", JSONArray(a.bodyParagraphs))
                        put("keyTakeawayFa", a.keyTakeawayFa)
                        put("publishedDateISO", a.publishedDateISO)
                    }
                )
            }
            return JSONObject().put("articles", arr).toString()
        }
    }
}
