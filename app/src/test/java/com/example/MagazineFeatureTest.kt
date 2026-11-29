package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.MAGAZINE_BASE_URL
import com.example.ai.MagazineArticle
import com.example.ai.MagazineHttpResponse
import com.example.ai.MagazineHttpTransport
import com.example.ai.MagazineUiState
import com.example.ai.ParrotMagazineService
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.ui.screens.MAGAZINE_CATEGORY_ALL
import com.example.ui.screens.countMagazineCategoryArticles
import com.example.ui.screens.filterMagazineArticles
import com.example.ui.screens.normalizeMagazineCategory
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MagazineFeatureTest {

    private lateinit var db: ParrotDatabase
    private lateinit var repository: ParrotRepository

    private val sampleValidJson = """
        {
          "ok": true,
          "dateISO": "2026-11-29",
          "generatedAt": "2026-11-29T03:00:00Z",
          "extraUnknownServerField": "ignored",
          "articles": [
            {
              "id": "art-1",
              "titleFa": "اصول تغذیه پلت و سبزیجات در عروس هلندی",
              "categoryFa": "تغذیه علمی",
              "sourceName": "World Parrot Trust",
              "sourceDomain": "parrots.org",
              "sourceUrl": "https://www.parrots.org/care/diet",
              "originalTitle": "Pellet and Fresh Vegetable Diet",
              "readMinutes": 4,
              "summaryFa": "ترکیب متعادل پلت و سبزیجات تازه خطر کبد چرب را کاهش می‌دهد.",
              "bodyParagraphs": ["پاراگراف اول مقاله علمی.", "پاراگراف دوم مقاله علمی."],
              "keyTakeawayFa": "روزانه سبزیجات برگ‌سبز تازه در اختیار پرنده بگذارید.",
              "unknownNested": {"foo": 123}
            }
          ]
        }
    """.trimIndent()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ParrotDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ParrotRepository(db.parrotDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun buildRequestUrlSendsOnlyDateAndNeverContainsTopicSpeciesOrRefresh() {
        val service = ParrotMagazineService(repository = repository)
        val url = service.buildRequestUrl(dateISO = "2026-11-29")
        assertEquals("$MAGAZINE_BASE_URL/daily?date=2026-11-29", url)
        assertFalse("URL must never contain topic parameter", url.contains("topic="))
        assertFalse("URL must never contain species parameter", url.contains("species="))
        assertFalse("URL must never contain refresh parameter", url.contains("refresh"))
    }

    @Test
    fun fetch200SavesToRoomAndIgnoresUnknownFields() = runTest {
        val capturedUrls = mutableListOf<String>()
        val service = ParrotMagazineService(
            repository = repository,
            transport = MagazineHttpTransport { url, _ ->
                capturedUrls.add(url)
                MagazineHttpResponse(
                    statusCode = 200,
                    body = sampleValidJson,
                    headers = mapOf("X-Cache" to "MISS")
                )
            },
            todayIsoProvider = { "2026-11-29" }
        )

        val state = service.fetchDailyMagazine(forceRefresh = true)

        assertEquals(1, capturedUrls.size)
        assertEquals("$MAGAZINE_BASE_URL/daily?date=2026-11-29", capturedUrls.first())
        assertTrue(state is MagazineUiState.Success)
        val success = state as MagazineUiState.Success
        assertEquals("2026-11-29", success.dateISO)
        assertFalse(success.isStale)
        assertFalse(success.fromCache)
        assertEquals(1, success.articles.size)
        assertEquals("World Parrot Trust", success.articles.first().sourceName)

        // کش Room باید ذخیره شده باشد
        val cached = service.getCachedEdition()
        assertNotNull(cached)
        assertEquals("2026-11-29", cached?.first)
        assertEquals(1, cached?.second?.size)
    }

    @Test
    fun staleHeaderMarksEditionAsStaleAndPreservesDate() = runTest {
        val service = ParrotMagazineService(
            repository = repository,
            transport = MagazineHttpTransport { _, _ ->
                MagazineHttpResponse(
                    statusCode = 200,
                    body = sampleValidJson.replace("2026-11-29", "2026-11-28"),
                    headers = mapOf("x-cache" to "STALE")
                )
            },
            todayIsoProvider = { "2026-11-29" }
        )

        val state = service.fetchDailyMagazine(forceRefresh = true)
        assertTrue(state is MagazineUiState.Success)
        val success = state as MagazineUiState.Success
        assertTrue(success.isStale)
        assertEquals("2026-11-28", success.dateISO)
    }

    @Test
    fun status503HonorsRetryAfterAndShowsEmptyOrCachedState() = runTest {
        var currentNow = 1_000_000L
        var calls = 0
        val service = ParrotMagazineService(
            repository = repository,
            transport = MagazineHttpTransport { _, _ ->
                calls++
                MagazineHttpResponse(
                    statusCode = 503,
                    body = """{"ok":false,"error":"مجله امروز در حال آماده‌سازی است."}""",
                    headers = mapOf("Retry-After" to "120")
                )
            },
            nowMs = { currentNow },
            todayIsoProvider = { "2026-11-29" },
            delayFn = { }
        )

        val first = service.fetchDailyMagazine(forceRefresh = true)
        assertEquals(1, calls)
        assertTrue(first is MagazineUiState.Empty)
        assertEquals("مجله در حال آماده‌سازی است", (first as MagazineUiState.Empty).message)

        // قبل از پایان Retry-After نباید درخواست شبکه ارسال شود
        currentNow += 30_000L
        val second = service.fetchDailyMagazine(forceRefresh = true)
        assertEquals(1, calls)
        assertTrue(second is MagazineUiState.Empty)

        // بعد از پایان Retry-After دوباره درخواست ارسال می‌شود
        currentNow += 100_000L
        service.fetchDailyMagazine(forceRefresh = true)
        assertEquals(2, calls)
    }

    @Test
    fun status429ShowsPersianErrorAndBlocksRetryUntilRetryAfter() = runTest {
        var currentNow = 2_000_000L
        var calls = 0
        val service = ParrotMagazineService(
            repository = repository,
            transport = MagazineHttpTransport { _, _ ->
                calls++
                MagazineHttpResponse(
                    statusCode = 429,
                    body = """{"ok":false,"error":"تعداد درخواست شما زیاد بوده است؛ لطفاً یک دقیقه صبر کنید."}""",
                    headers = mapOf("Retry-After" to "60")
                )
            },
            nowMs = { currentNow },
            todayIsoProvider = { "2026-11-29" },
            delayFn = { }
        )

        val first = service.fetchDailyMagazine(forceRefresh = true)
        assertTrue(first is MagazineUiState.Error)
        assertEquals(
            "تعداد درخواست شما زیاد بوده است؛ لطفاً یک دقیقه صبر کنید.",
            (first as MagazineUiState.Error).message
        )
        assertEquals(1, calls)

        // قبل از اتمام 60 ثانیه، فراخوانی شبکه متوقف می‌ماند
        currentNow += 20_000L
        val second = service.fetchDailyMagazine(forceRefresh = true)
        assertEquals(1, calls)
        assertTrue(second is MagazineUiState.Error)

        // پس از 60 ثانیه اجازه تلاش مجدد داده می‌شود
        currentNow += 45_000L
        service.fetchDailyMagazine(forceRefresh = true)
        assertEquals(2, calls)
    }

    @Test
    fun networkTimeoutRetriesOnceAfter2sAndFallsBackToRoomCache() = runTest {
        repository.saveMagazineCache(
            cacheKey = "default",
            dateISO = "2026-11-28",
            jsonPayload = sampleValidJson.replace("2026-11-29", "2026-11-28"),
            updatedAt = 500_000L
        )

        var calls = 0
        val delays = mutableListOf<Long>()
        val service = ParrotMagazineService(
            repository = repository,
            transport = MagazineHttpTransport { _, _ ->
                calls++
                throw IOException("Network unreachable")
            },
            todayIsoProvider = { "2026-11-29" },
            delayFn = { ms -> delays.add(ms) }
        )

        val state = service.fetchDailyMagazine(forceRefresh = true)
        assertEquals("Should attempt once and retry once", 2, calls)
        assertEquals(listOf(2_000L), delays)
        assertTrue(state is MagazineUiState.Success)
        val success = state as MagazineUiState.Success
        assertTrue(success.fromCache)
        assertTrue(success.isStale)
        assertEquals("2026-11-28", success.dateISO)
        assertEquals(1, success.articles.size)
    }

    @Test
    fun timeoutWithNoCacheShowsFriendlyMessageWithoutRawTerms() = runTest {
        var calls = 0
        val delays = mutableListOf<Long>()
        val service = ParrotMagazineService(
            repository = repository,
            transport = MagazineHttpTransport { _, timeoutMs ->
                calls++
                assertEquals(20_000L, timeoutMs)
                delay(timeoutMs + 5_000L)
                MagazineHttpResponse(200, sampleValidJson)
            },
            todayIsoProvider = { "2026-11-29" },
            delayFn = { ms -> delays.add(ms) }
        )

        val state = service.fetchDailyMagazine(forceRefresh = true)
        assertEquals(2, calls)
        assertEquals(listOf(2_000L), delays)
        assertTrue(state is MagazineUiState.Error)
        val msg = (state as MagazineUiState.Error).message.lowercase()
        assertFalse(msg.contains("timeout"))
        assertFalse(msg.contains("exception"))
    }

    @Test
    fun malformedJsonAndZeroArticlesShowEmptyOrFallbackCleanly() = runTest {
        val malformedService = ParrotMagazineService(
            repository = repository,
            transport = MagazineHttpTransport { _, _ ->
                MagazineHttpResponse(200, "{not-valid-json")
            },
            todayIsoProvider = { "2026-11-29" }
        )
        val malformedState = malformedService.fetchDailyMagazine(forceRefresh = true)
        assertTrue(malformedState is MagazineUiState.Empty)
        assertEquals("مجله در حال آماده‌سازی است", (malformedState as MagazineUiState.Empty).message)

        val emptyArticlesService = ParrotMagazineService(
            repository = repository,
            transport = MagazineHttpTransport { _, _ ->
                MagazineHttpResponse(200, """{"ok":true,"dateISO":"2026-11-29","articles":[]}""")
            },
            todayIsoProvider = { "2026-11-29" }
        )
        val emptyState = emptyArticlesService.fetchDailyMagazine(forceRefresh = true)
        assertTrue(emptyState is MagazineUiState.Empty)
        assertEquals("مجله در حال آماده‌سازی است", (emptyState as MagazineUiState.Empty).message)
    }

    @Test
    fun localCategoryFilterHandlesAllZwnjArabicVariantsSpacesAndEmptyCategory() {
        val sampleArticles = listOf(
            articleWithCategory("1", "  تغذيه   علمي "),
            articleWithCategory("2", "غنیسازی محیط"),
            articleWithCategory("3", "غني\u200Cسازي محيط"),
            articleWithCategory("4", "رفتارشناسي و كاهش استرس".replace(" و كاهش استرس", "")),
            articleWithCategory("5", "پزشكي و كشف بيماري")
        )

        // گزینه «همه» تمام مقالات را بدون فیلتر برمی‌گرداند
        val all = filterMagazineArticles(sampleArticles, MAGAZINE_CATEGORY_ALL)
        assertEquals(5, all.size)
        assertEquals(5, countMagazineCategoryArticles(sampleArticles, MAGAZINE_CATEGORY_ALL))

        // یکسان‌سازی ي/ی و فاصله‌های اضافه
        val nutrition = filterMagazineArticles(sampleArticles, "تغذیه علمی")
        assertEquals(listOf("1"), nutrition.map { it.id })

        // یکسان‌سازی نیم‌فاصله (ZWNJ) و ي عربی
        val enrichment = filterMagazineArticles(sampleArticles, "غنی\u200Cسازی محیط")
        assertEquals(listOf("2", "3"), enrichment.map { it.id })
        assertEquals(2, countMagazineCategoryArticles(sampleArticles, "غنی\u200Cسازی محیط"))

        // نرمال‌سازی ك عربی به ک فارسی
        assertEquals(
            "پزشکی و کشف بیماری",
            normalizeMagazineCategory("  پزشكي   و   كشف  بيماري ")
        )
        val behavior = filterMagazineArticles(sampleArticles, "رفتارشناسی")
        assertEquals(listOf("4"), behavior.map { it.id })

        // دسته‌ای که مقاله‌ای ندارد لیست خالی برمی‌گرداند
        val emptyCategory = filterMagazineArticles(sampleArticles, "سلامت و پیشگیری")
        assertTrue(emptyCategory.isEmpty())
        assertEquals(0, countMagazineCategoryArticles(sampleArticles, "سلامت و پیشگیری"))
    }

    private fun articleWithCategory(id: String, categoryFa: String): MagazineArticle {
        return MagazineArticle(
            id = id,
            titleFa = "عنوان $id",
            categoryFa = categoryFa,
            sourceName = "World Parrot Trust",
            sourceDomain = "parrots.org",
            sourceUrl = "https://www.parrots.org/care",
            originalTitle = "Sample $id",
            readMinutes = 4,
            summaryFa = "خلاصه مقاله $id",
            bodyParagraphs = listOf("پاراگراف اول"),
            keyTakeawayFa = "نکته کلیدی",
            publishedDateISO = "2026-11-29"
        )
    }
}
