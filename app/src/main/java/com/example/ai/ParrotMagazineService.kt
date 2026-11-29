package com.example.ai

import com.example.data.db.ParrotRepository
import com.example.security.InputSanitizer
import com.example.util.JalaliUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

const val MAGAZINE_BASE_URL = "https://elara.addresskekey.workers.dev"
private const val REQUEST_TIMEOUT_MS = 20_000L
private const val RETRY_DELAY_MS = 2_000L
private const val DEFAULT_RETRY_AFTER_SEC = 30L

// مدل مقاله مجله علمی آنلاین طوطی‌سانان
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
    data class Empty(val message: String = "مجله در حال آماده‌سازی است") : MagazineUiState
    data class Success(
        val articles: List<MagazineArticle>,
        val dateISO: String,
        val fromCache: Boolean,
        val isStale: Boolean = false
    ) : MagazineUiState

    data class Error(
        val message: String,
        val cachedArticles: List<MagazineArticle> = emptyList(),
        val cachedDateISO: String? = null
    ) : MagazineUiState
}

// نتیجه خام انتقال شبکه برای جداسازی شبکه و تست‌پذیری کامل
data class MagazineHttpResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap()
) {
    fun header(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
}

fun interface MagazineHttpTransport {
    suspend fun get(url: String, timeoutMs: Long): MagazineHttpResponse
}

class HttpUrlConnectionMagazineTransport : MagazineHttpTransport {
    override suspend fun get(url: String, timeoutMs: Long): MagazineHttpResponse = withContext(Dispatchers.IO) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = minOf(10_000, timeoutMs.toInt())
            readTimeout = timeoutMs.toInt()
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Charset", "UTF-8")
            setRequestProperty("User-Agent", "ParrotYar-Android/1.0")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader -> reader.readText() }
            }.orEmpty()
            val headerMap = buildMap<String, String> {
                conn.headerFields.forEach { (k, v) ->
                    if (!k.isNullOrBlank() && !v.isNullOrEmpty()) {
                        put(k, v.first())
                    }
                }
            }
            MagazineHttpResponse(statusCode = code, body = body, headers = headerMap)
        } finally {
            conn.disconnect()
        }
    }
}

private data class CooldownEntry(
    val untilMs: Long,
    val statusCode: Int,
    val messageFa: String
)

// کلاینت آنلاین مجله علمی طوطی‌سانان با کش آفلاین Room و رعایت Retry-After
class ParrotMagazineService(
    private val repository: ParrotRepository,
    private val transport: MagazineHttpTransport = HttpUrlConnectionMagazineTransport(),
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val todayIsoProvider: () -> String = { JalaliUtils.todayISO() },
    private val delayFn: suspend (Long) -> Unit = { ms -> delay(ms) }
) {
    private val cooldowns = ConcurrentHashMap<String, CooldownEntry>()

    private fun cacheKeyFor(topicHintFa: String?): String {
        val trimmed = topicHintFa?.trim()?.takeIf { it.isNotEmpty() } ?: return "default"
        return "topic_${trimmed.hashCode()}"
    }

    internal fun buildRequestUrl(
        dateISO: String,
        topicHintFa: String?,
        speciesFocusFa: String?
    ): String {
        val queryParams = buildList {
            add("date=${URLEncoder.encode(dateISO, "UTF-8")}")
            if (!topicHintFa.isNullOrBlank()) {
                add("topic=${URLEncoder.encode(topicHintFa.trim(), "UTF-8")}")
            }
            if (!speciesFocusFa.isNullOrBlank()) {
                add("species=${URLEncoder.encode(speciesFocusFa.trim(), "UTF-8")}")
            }
        }.joinToString("&")
        return "$MAGAZINE_BASE_URL/daily?$queryParams"
    }

    suspend fun getCachedEdition(topicHintFa: String? = null): Pair<String, List<MagazineArticle>>? {
        val exact = repository.getMagazineCache(cacheKeyFor(topicHintFa))
        val entry = exact ?: repository.getLatestMagazineCache() ?: return null
        val parsed = runCatching { parseArticlesJson(entry.jsonPayload, entry.dateISO) }.getOrNull() ?: return null
        if (parsed.isEmpty()) return null
        return entry.dateISO to parsed
    }

    suspend fun fetchDailyMagazine(
        speciesFocusFa: String?,
        topicHintFa: String? = null,
        forceRefresh: Boolean = false
    ): MagazineUiState {
        val todayISO = todayIsoProvider()
        val key = cacheKeyFor(topicHintFa)
        val cached = getCachedEdition(topicHintFa)

        if (!forceRefresh && cached != null && cached.first == todayISO) {
            return MagazineUiState.Success(
                articles = cached.second,
                dateISO = cached.first,
                fromCache = true,
                isStale = false
            )
        }

        // رعایت زمان انتظار اعلام‌شده از سمت سرور در کدهای ۵۰۳ و ۴۲۹
        val cooldown = cooldowns[key]
        if (cooldown != null && nowMs() < cooldown.untilMs) {
            return if (cooldown.statusCode == 503 && cached == null) {
                MagazineUiState.Empty("مجله در حال آماده‌سازی است")
            } else {
                MagazineUiState.Error(
                    message = cooldown.messageFa,
                    cachedArticles = cached?.second ?: emptyList(),
                    cachedDateISO = cached?.first
                )
            }
        }

        val requestUrl = buildRequestUrl(todayISO, topicHintFa, speciesFocusFa)
        val response = executeWithSingleRetry(requestUrl)

        if (response == null) {
            return if (cached != null) {
                MagazineUiState.Success(
                    articles = cached.second,
                    dateISO = cached.first,
                    fromCache = true,
                    isStale = true
                )
            } else {
                MagazineUiState.Error("اتصال اینترنت برقرار نشد. لطفاً پس از اتصال دوباره تلاش کنید.")
            }
        }

        return handleResponse(
            response = response,
            todayISO = todayISO,
            cacheKey = key,
            cached = cached
        )
    }

    private suspend fun executeWithSingleRetry(url: String): MagazineHttpResponse? {
        var attempt = 0
        while (attempt < 2) {
            val shouldRetry: Boolean = try {
                val res = withTimeout(REQUEST_TIMEOUT_MS) {
                    transport.get(url, REQUEST_TIMEOUT_MS)
                }
                // خطای ۵۰۳ و ۴۲۹ و ۴xx نباید فوراً در حلقه تکرار شوند
                if (res.statusCode in 500..599 && res.statusCode != 503) {
                    attempt == 0
                } else {
                    return res
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    attempt == 0
                } else {
                    throw e
                }
            } catch (_: IOException) {
                attempt == 0
            } catch (_: Exception) {
                attempt == 0
            }

            if (shouldRetry) {
                attempt++
                delayFn(RETRY_DELAY_MS)
            } else {
                return null
            }
        }
        return null
    }

    private suspend fun handleResponse(
        response: MagazineHttpResponse,
        todayISO: String,
        cacheKey: String,
        cached: Pair<String, List<MagazineArticle>>?
    ): MagazineUiState {
        val code = response.statusCode

        if (code == 503) {
            val waitSec = parseRetryAfterSeconds(response.header("Retry-After"))
            val msg = parseServerError(response.body) ?: "شماره امروز مجله در حال آماده‌سازی است."
            cooldowns[cacheKey] = CooldownEntry(nowMs() + waitSec * 1000L, 503, msg)
            return if (cached != null) {
                MagazineUiState.Error(msg, cached.second, cached.first)
            } else {
                MagazineUiState.Empty("مجله در حال آماده‌سازی است")
            }
        }

        if (code == 429) {
            val waitSec = parseRetryAfterSeconds(response.header("Retry-After"))
            val msg = parseServerError(response.body)
                ?: "تعداد درخواست‌ها بیش از حد مجاز است. لطفاً دقایقی دیگر دوباره تلاش کنید."
            cooldowns[cacheKey] = CooldownEntry(nowMs() + waitSec * 1000L, 429, msg)
            return MagazineUiState.Error(msg, cached?.second ?: emptyList(), cached?.first)
        }

        if (code in 500..599) {
            return if (cached != null) {
                MagazineUiState.Success(
                    articles = cached.second,
                    dateISO = cached.first,
                    fromCache = true,
                    isStale = true
                )
            } else {
                MagazineUiState.Empty("مجله در حال آماده‌سازی است")
            }
        }

        if (code !in 200..299) {
            val msg = parseServerError(response.body)
                ?: "امکان دریافت شماره امروز مجله وجود نداشت."
            return if (cached != null) {
                MagazineUiState.Error(msg, cached.second, cached.first)
            } else {
                MagazineUiState.Empty("مجله در حال آماده‌سازی است")
            }
        }

        // بررسی بدنه JSON پاسخ موفق
        val root = runCatching { JSONObject(response.body) }.getOrNull()
        if (root == null) {
            return if (cached != null) {
                MagazineUiState.Success(
                    articles = cached.second,
                    dateISO = cached.first,
                    fromCache = true,
                    isStale = true
                )
            } else {
                MagazineUiState.Empty("مجله در حال آماده‌سازی است")
            }
        }

        if (root.has("ok") && !root.optBoolean("ok", true)) {
            val msg = root.optString("error").takeIf { it.isNotBlank() }
                ?: "مجله در حال آماده‌سازی است"
            return if (cached != null) {
                MagazineUiState.Error(msg, cached.second, cached.first)
            } else {
                MagazineUiState.Empty(msg)
            }
        }

        val editionDate = root.optString("dateISO").takeIf { it.isNotBlank() } ?: todayISO
        val articles = parseArticlesJson(response.body, editionDate)
        if (articles.isEmpty()) {
            return if (cached != null) {
                MagazineUiState.Success(
                    articles = cached.second,
                    dateISO = cached.first,
                    fromCache = true,
                    isStale = true
                )
            } else {
                MagazineUiState.Empty("مجله در حال آماده‌سازی است")
            }
        }

        val xCache = response.header("X-Cache")?.trim()?.uppercase().orEmpty()
        val isStale = xCache == "STALE"

        repository.saveMagazineCache(
            cacheKey = cacheKey,
            dateISO = editionDate,
            jsonPayload = response.body,
            updatedAt = nowMs()
        )
        cooldowns.remove(cacheKey)

        return MagazineUiState.Success(
            articles = articles,
            dateISO = editionDate,
            fromCache = false,
            isStale = isStale
        )
    }

    private fun parseServerError(body: String): String? {
        if (body.isBlank()) return null
        return runCatching {
            val obj = JSONObject(body)
            obj.optString("error").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun parseRetryAfterSeconds(rawHeader: String?): Long {
        val parsed = rawHeader?.trim()?.toLongOrNull() ?: return DEFAULT_RETRY_AFTER_SEC
        return parsed.coerceIn(1L, 3600L)
    }

    private fun parseArticlesJson(jsonString: String, dateISO: String): List<MagazineArticle> {
        val root = JSONObject(jsonString)
        val arr = root.optJSONArray("articles") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val title = o.optString("titleFa").trim()
            if (title.isBlank()) return@mapNotNull null
            val bodyArr = o.optJSONArray("bodyParagraphs")
            val paragraphs = if (bodyArr != null) {
                (0 until bodyArr.length()).mapNotNull { pIdx ->
                    bodyArr.optString(pIdx).trim().takeIf { it.isNotBlank() }
                }
            } else {
                emptyList()
            }
            val safeSourceUrl = o.optString("sourceUrl")
                .trim()
                .takeIf { InputSanitizer.isSafeHttpsUrl(it) }
            MagazineArticle(
                id = o.optString("id").trim().takeIf { it.isNotBlank() } ?: "mag_${dateISO}_$idx",
                titleFa = title,
                categoryFa = o.optString("categoryFa").trim().ifBlank { "دانش طوطی‌شناسی" },
                sourceName = o.optString("sourceName").trim().ifBlank { "منبع علمی معتبر" },
                sourceDomain = o.optString("sourceDomain").trim(),
                sourceUrl = safeSourceUrl,
                originalTitle = o.optString("originalTitle").trim().takeIf { it.isNotBlank() },
                readMinutes = o.optInt("readMinutes", 4).coerceIn(1, 30),
                summaryFa = o.optString("summaryFa").trim(),
                bodyParagraphs = paragraphs,
                keyTakeawayFa = o.optString("keyTakeawayFa").trim(),
                publishedDateISO = dateISO
            )
        }
    }
}
