package eu.kanade.tachiyomi.extension.ar.azorafly

import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Parser tests against synthetic HTML that mirrors the public structure
 * observed on azorafly.com (archive cards, series page, chapter reader).
 * No site content is stored in this repository.
 */
class AzoraFlyParserTest {

    private fun doc(html: String) = Jsoup.parse(html, "https://azorafly.com")

    @Test
    fun archiveCardsSkipNovelsAndDeduplicate() {
        val document = doc(
            """
            <html><body>
            <p>نشط: تم العثور على 2,534 سلسلة</p>
            <div><a href="/series/omniscient-readers-viewpoint-11">
              <img src="https://storage.azorafly.com/upload/series/orv/cover.jpg" alt="Omniscient Reader's Viewpointمانهوا">
            </a><a href="/series/omniscient-readers-viewpoint-11">Omniscient Reader's Viewpoint</a>
            <span>9.71</span><span>مستمر</span>
            <a href="/series/omniscient-readers-viewpoint-11/chapter-318">الفصل 318 جديد</a></div>
            <div><a href="/series/some-novel">Some Novelرواية</a></div>
            <a href="/series?page=2">التالي</a>
            </body></html>
            """.trimIndent(),
        )
        val cards = AzoraFlyParser.parseCards(document)
        assertEquals(1, cards.size)
        assertEquals("Omniscient Reader's Viewpoint", cards[0].title)
        assertEquals("/series/omniscient-readers-viewpoint-11", cards[0].url)
        assertTrue(cards[0].thumbnailUrl!!.contains("cover.jpg"))
        assertTrue(AzoraFlyParser.hasNextPage(document, 1))
    }

    @Test
    fun popularSectionAfterHeading() {
        val document = doc(
            """
            <html><body>
            <h2>أحدث الإصدارات</h2>
            <a href="/series/latest-one">Latest One</a>
            <h2>الأكثر شعبية</h2>
            <ol>
              <li><a href="/series/pop-one">Pop One</a></li>
              <li><a href="/series/pop-two">Pop Two</a></li>
            </ol>
            </body></html>
            """.trimIndent(),
        )
        val popular = AzoraFlyParser.parsePopular(document)
        assertEquals(listOf("Pop One", "Pop Two"), popular.map { it.title })
    }

    @Test
    fun detailsAndChapters() {
        val document = doc(
            """
            <html><head>
            <meta property="og:image" content="https://storage.azorafly.com/upload/series/x/cover.jpg">
            <meta name="description" content="meta fallback">
            </head><body>
            <h1>Example Title</h1>
            <span>مستمر</span>
            <a href="/series?genres=%2B8">رومانسي</a>
            <a href="/series?genres=%2B11">دراما</a>
            <h3>الملخص</h3>
            <p>هذا ملخص طويل بما يكفي ليتم اختياره بدل وصف الميتا الافتراضي للموقع.</p>
            <div><a href="/series/example/chapter-49">الفصل 49 جديد</a><span>50</span></div>
            <div><a href="/series/example/chapter-48">الفصل 48 قبل 4 أيام</a><span>50</span></div>
            <div><a href="/series/example/chapter-44">الفصل 44 1 شهر</a><span>مجاني الآن</span></div>
            <div><a href="/series/example/chapter-0">الفصل 0</a></div>
            </body></html>
            """.trimIndent(),
        )
        val details = AzoraFlyParser.parseDetails(document)
        assertEquals("Example Title", details.title)
        assertEquals("رومانسي, دراما", details.genre)
        assertTrue(details.ongoing)
        assertFalse(details.completed)
        assertTrue(details.description!!.contains("ملخص طويل"))

        val chapters = AzoraFlyParser.parseChapters(document)
        assertEquals(listOf(49f, 48f, 44f, 0f), chapters.map { it.number })
        assertEquals("الفصل 49", chapters[0].name)
        assertTrue(chapters[0].dateUpload > chapters[1].dateUpload)
        assertTrue(chapters[1].dateUpload > chapters[2].dateUpload)
    }

    @Test
    fun paidChapterIsMarkedAndHasNoPages() {
        val series = doc(
            """
            <html><body>
            <div><a href="/series/example/chapter-50">الفصل 50</a><span>كوميك مدفوع</span></div>
            </body></html>
            """.trimIndent(),
        )
        val chapters = AzoraFlyParser.parseChapters(series)
        assertTrue(chapters[0].name.startsWith("🔒"))

        val reader = doc(
            """
            <html><body><h1>Example الفصل 50</h1><p>كوميك مدفوع</p></body></html>
            """.trimIndent(),
        )
        assertTrue(AzoraFlyParser.parsePageImageUrls(reader).isEmpty())
        assertTrue(AzoraFlyParser.isPaidChapter(reader))
    }

    @Test
    fun readerPagesInOrder() {
        val document = doc(
            """
            <html><body>
            <img src="https://storage.azorafly.com/upload/series/example/cover.jpg" alt="cover">
            <img src="https://storage.azorafly.com/upload/series/example/uuid/page-0001_a.jpg" alt="Example الفصل 1 page 1">
            <img data-src="https://storage.azorafly.com/upload/series/example/uuid/page-0002_b.jpg" alt="Example الفصل 1 page 2">
            <img src="https://storage.azorafly.com/upload/series/example/uuid/page-0001_a.jpg" alt="dup">
            </body></html>
            """.trimIndent(),
        )
        val pages = AzoraFlyParser.parsePageImageUrls(document)
        assertEquals(2, pages.size)
        assertTrue(pages[0].contains("page-0001"))
        assertTrue(pages[1].contains("page-0002"))
    }

    @Test
    fun relativeDates() {
        val now = 1_800_000_000_000L
        val day = 24L * 60 * 60 * 1000
        assertEquals(now, AzoraFlyParser.parseRelativeDate("جديد", now))
        assertEquals(now - 4 * day, AzoraFlyParser.parseRelativeDate("قبل 4 أيام", now))
        assertTrue(AzoraFlyParser.parseRelativeDate("2 سنوات", now) < now - 700 * day)
        assertEquals(0L, AzoraFlyParser.parseRelativeDate("بدون تاريخ", now))
    }
}
