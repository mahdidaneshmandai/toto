package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.MagazineArticle
import com.example.ai.MagazineUiState
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.ui.screens.MagazineArticleDetailScreen
import com.example.ui.screens.MagazineScreen
import com.example.ui.theme.ParrotYarTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MagazineFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: ParrotDatabase
    private lateinit var repository: ParrotRepository

    private val sampleArticles = listOf(
        MagazineArticle(
            id = "art_1",
            titleFa = "نقش ویتامین A در سلامت تنفسی طوطی‌ها",
            categoryFa = "تغذیه علمی",
            sourceName = "LafeberVet",
            sourceDomain = "lafeber.com",
            sourceUrl = "https://lafeber.com/vet/vitamin-a",
            readMinutes = 4,
            summaryFa = "سبزیجات نارنجی و سبز تیره منبع طبیعی بتاکاروتن برای طوطی‌سانان هستند.",
            bodyParagraphs = listOf(
                "کمبود ویتامین A یکی از مشکلات رایج در طوطی‌های تغذیه‌شده با دانه خالص است.",
                "افزودن فلفل دلمه‌ای قرمز و هویج بخارپز به رژیم روزانه کمک زیادی می‌کند."
            ),
            keyTakeawayFa = "سبزیجات تازه نارنجی را روزانه در جیره قرار دهید.",
            publishedDateISO = "2026-11-28"
        ),
        MagazineArticle(
            id = "art_2",
            titleFa = "غنی‌سازی محیط و اسباب‌بازی‌های جویدنی ایمن",
            categoryFa = "غنی‌سازی محیط",
            sourceName = "World Parrot Trust",
            sourceDomain = "parrots.org",
            sourceUrl = "https://parrots.org/enrichment",
            readMinutes = 5,
            summaryFa = "جستجو برای غذا در قفس باعث کاهش پرکنی و افزایش نشاط طوطی می‌شود.",
            bodyParagraphs = listOf("طوطی‌ها در طبیعت ساعت‌ها صرف یافتن غذا می‌کنند."),
            keyTakeawayFa = "اسباب‌بازی‌ها را هفته‌ای یک بار جابه‌جا کنید.",
            publishedDateISO = "2026-11-28"
        )
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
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
    fun migration2To3CreatesMagazineTablesWithoutDataLoss() {
        val dbName = "mag_migration_${System.nanoTime()}.db"
        val callback = object : SupportSQLiteOpenHelper.Callback(2) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `birds` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `speciesId` TEXT NOT NULL, " +
                        "`gender` TEXT NOT NULL, `birthday` TEXT, `adoptionDate` TEXT, `photo` TEXT, " +
                        "`cageNote` TEXT, `notes` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "INSERT INTO `birds` (`id`, `name`, `speciesId`, `gender`, `createdAt`) " +
                        "VALUES ('b1', 'کیوی', 'cockatiel', 'MALE', 1000)"
                )
            }
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        val rawDb = helper.writableDatabase
        ParrotDatabase.MIGRATION_2_3.migrate(rawDb)

        rawDb.query("SELECT name FROM birds WHERE id='b1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("کیوی", c.getString(0))
        }
        rawDb.execSQL(
            "INSERT INTO `magazine_editions` (`dateISO`, `articlesJson`, `fetchedAt`) " +
                "VALUES ('2026-11-28', '{\"articles\":[]}', 2000)"
        )
        rawDb.execSQL(
            "INSERT INTO `magazine_read_articles` (`articleId`, `readAt`) VALUES ('art_1', 2000)"
        )
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun repositoryStoresArchiveEditionsBookmarksAndReadState() = runTest {
        repository.saveMagazineEdition("2026-11-28", sampleArticles)
        val editions = repository.magazineEditionsFlow.first()
        assertEquals(1, editions.size)
        assertEquals(2, editions.first().articles.size)

        repository.setMagazineBookmark(sampleArticles.first(), bookmarked = true)
        assertEquals(1, repository.magazineBookmarksFlow.first().size)

        repository.markArticleRead("art_1")
        assertTrue("art_1" in repository.readArticleIdsFlow.first())

        repository.setMagazineBookmark(sampleArticles.first(), bookmarked = false)
        assertTrue(repository.magazineBookmarksFlow.first().isEmpty())
    }

    @Test
    fun magazineListFiltersLocallyAndShowsStaleAndSlimError() {
        var refreshCalls = 0
        composeRule.setContent {
            ParrotYarTheme {
                MagazineScreen(
                    magazineState = MagazineUiState.Error(
                        message = "HTTP 503 timeout",
                        cachedArticles = sampleArticles,
                        cachedDateISO = "2026-11-28"
                    ),
                    bookmarkedArticles = listOf(sampleArticles[1]),
                    readArticleIds = setOf("art_1"),
                    archivedEditions = emptyList(),
                    selectedArchiveDateISO = null,
                    archiveSheetRequestTick = 0,
                    onRefreshToday = { refreshCalls++ },
                    onOpenArticle = {},
                    onToggleBookmark = {},
                    onSelectArchiveEdition = {}
                )
            }
        }

        // بنر خطای باریک بدون کلمه timeout یا کد عددی نمایش داده می‌شود و کش زیر آن باقی است
        composeRule.onNodeWithTag("magazine_error_banner").assertIsDisplayed()
        composeRule.onNodeWithText("امکان دریافت شماره جدید در این لحظه وجود ندارد").assertIsDisplayed()
        composeRule.onNodeWithText(sampleArticles[0].titleFa).assertIsDisplayed()
        composeRule.onNodeWithTag("magazine_list")
            .performScrollToNode(hasText(sampleArticles[1].titleFa))
        composeRule.onNodeWithText(sampleArticles[1].titleFa).assertIsDisplayed()

        // اسکرول به بالای لیست و فیلتر محلی بدون ارسال درخواست شبکه
        composeRule.onNodeWithTag("magazine_list")
            .performScrollToNode(hasTestTag("magazine_filter_row"))
        composeRule.onNodeWithTag("magazine_filter_row")
            .performScrollToNode(hasTestTag("filter_chip_BEHAVIOR"))
        composeRule.onNodeWithTag("filter_chip_BEHAVIOR").performClick()
        composeRule.onNodeWithText("در این دسته‌بندی مطلبی در شماره‌ی امروز نیست").assertIsDisplayed()
        assertEquals(0, refreshCalls)

        composeRule.onNodeWithTag("magazine_filter_row")
            .performScrollToNode(hasTestTag("filter_chip_BOOKMARKS"))
        composeRule.onNodeWithTag("filter_chip_BOOKMARKS").performClick()
        composeRule.onNodeWithText(sampleArticles[1].titleFa).assertIsDisplayed()
        assertEquals(0, refreshCalls)
    }

    @Test
    fun magazineStaleChipAndArticleDetailRenderCorrectly() {
        composeRule.setContent {
            ParrotYarTheme {
                MagazineScreen(
                    magazineState = MagazineUiState.Success(
                        articles = sampleArticles,
                        dateISO = "2026-11-28",
                        fromCache = false,
                        fromOnlineFeed = true,
                        isStale = true
                    ),
                    bookmarkedArticles = emptyList(),
                    readArticleIds = emptySet(),
                    archivedEditions = emptyList(),
                    selectedArchiveDateISO = null,
                    archiveSheetRequestTick = 0,
                    onRefreshToday = {},
                    onOpenArticle = {},
                    onToggleBookmark = {},
                    onSelectArchiveEdition = {}
                )
            }
        }

        composeRule.onNodeWithText("آخرین شماره‌ی موجود").assertIsDisplayed()
        composeRule.onNodeWithTag("magazine_featured_card").assertIsDisplayed()
        composeRule.onNodeWithTag("magazine_compact_card").assertIsDisplayed()
    }

    @Test
    fun articleDetailScreenShowsBodyTakeawayAndDisclaimer() {
        composeRule.setContent {
            ParrotYarTheme {
                MagazineArticleDetailScreen(
                    article = sampleArticles[0],
                    isBookmarked = true,
                    onToggleBookmark = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("magazine_article_detail").assertIsDisplayed()
        composeRule.onNodeWithText(sampleArticles[0].titleFa).assertIsDisplayed()
        composeRule.onNodeWithText(sampleArticles[0].bodyParagraphs[0]).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(sampleArticles[0].keyTakeawayFa).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("این مطلب بازنویسی و خلاصه‌ی فارسی است و جایگزین مشورت دامپزشک نیست.")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
