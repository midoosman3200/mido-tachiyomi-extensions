package eu.kanade.tachiyomi.extension.ar.azorafly

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.Response
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import rx.Observable

/**
 * AzoraFly (https://azorafly.com) source for the original Tachiyomi 0.15.x
 * extension API (extensions-lib 1.4), written from scratch for this repository.
 * HTML parsing lives in [AzoraFlyParser]. Only publicly available pages are
 * used; paid/locked chapters are marked with a lock and never bypassed.
 */
class AzoraFly : HttpSource() {

    override val name = "AzoraFly"
    override val baseUrl = "https://azorafly.com"
    override val lang = "ar"
    override val supportsLatest = true

    // Stable source id; keep in sync with extension.json (used by the index).
    override val id: Long = 3640178312467147131L

    override fun headersBuilder(): Headers.Builder = super.headersBuilder()
        .add("Referer", "$baseUrl/")
        .add("Accept-Language", "ar,en;q=0.8")

    override fun getMangaUrl(manga: SManga): String = baseUrl + manga.url

    override fun getChapterUrl(chapter: SChapter): String = baseUrl + chapter.url

    // ---------------------------------------------------------------- popular

    override fun popularMangaRequest(page: Int): Request = GET(baseUrl, headers)

    override fun popularMangaParse(response: Response): MangasPage {
        val document = response.asDocument()
        val popular = AzoraFlyParser.parsePopular(document)
        val cards = if (popular.size >= 3) popular else AzoraFlyParser.parseCards(document).take(10)
        return MangasPage(cards.map { it.toSManga() }, false)
    }

    // ----------------------------------------------------------------- latest

    override fun latestUpdatesRequest(page: Int): Request =
        GET("$baseUrl/series?page=$page", headers)

    override fun latestUpdatesParse(response: Response): MangasPage =
        archiveParse(response)

    // ----------------------------------------------------------------- search

    override fun searchMangaRequest(page: Int, query: String, filters: FilterList): Request =
        GET(searchUrl(page, query, filters, "search"), headers)

    override fun searchMangaParse(response: Response): MangasPage =
        archiveParse(response)

    private fun archiveParse(response: Response): MangasPage {
        val document = response.asDocument()
        val page = response.request.url.queryParameter("page")?.toIntOrNull() ?: 1
        val cards = AzoraFlyParser.parseCards(document)
        return MangasPage(
            cards.map { it.toSManga() },
            AzoraFlyParser.hasNextPage(document, page),
        )
    }

    /**
     * The archive search parameter is not documented by the site, so try the
     * common parameter names and accept the first response whose titles
     * actually match the query (an ignored parameter returns the unfiltered
     * archive, which this check rejects).
     */
    override fun fetchSearchManga(page: Int, query: String, filters: FilterList): Observable<MangasPage> {
        if (query.isBlank()) return super.fetchSearchManga(page, query, filters)
        return Observable.fromCallable {
            for (parameter in SEARCH_PARAMETERS) {
                val result = client.newCall(GET(searchUrl(page, query, filters, parameter), headers))
                    .execute().use { searchMangaParse(it) }
                if (result.mangas.any { titleMatches(it.title, query) }) {
                    return@fromCallable result
                }
            }
            MangasPage(emptyList(), false)
        }
    }

    private fun searchUrl(page: Int, query: String, filters: FilterList, parameter: String): String {
        val url = "$baseUrl/series".toHttpUrl().newBuilder()
            .addQueryParameter("page", page.toString())
        if (query.isNotBlank()) url.addQueryParameter(parameter, query)
        val genre = filters.filterIsInstance<GenreFilter>().firstOrNull()
        genre?.selectedGenreId()?.let { url.addQueryParameter("genres", "+$it") }
        return url.build().toString()
    }

    private fun titleMatches(title: String, query: String): Boolean {
        val normalizedTitle = normalize(title)
        return normalize(query).split(" ")
            .filter { it.length >= 2 }
            .any { normalizedTitle.contains(it) }
    }

    private fun normalize(text: String): String = text.lowercase()
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    override fun getFilterList(): FilterList = FilterList(
        Filter.Header("التصنيف (من أرشيف الموقع)"),
        GenreFilter(),
    )

    private class GenreFilter : Filter.Select<String>(
        "التصنيف",
        arrayOf("الكل", "رومانسي"),
        0,
    ) {
        fun selectedGenreId(): Int? = when (state) {
            1 -> 8 // /series?genres=+8 on the site
            else -> null
        }
    }

    // ---------------------------------------------------------------- details

    override fun mangaDetailsRequest(manga: SManga): Request = GET(baseUrl + manga.url, headers)

    override fun mangaDetailsParse(response: Response): SManga {
        val details = AzoraFlyParser.parseDetails(response.asDocument())
        return SManga.create().apply {
            url = response.request.url.encodedPath
            title = details.title
            thumbnail_url = details.thumbnailUrl
            description = details.description
            genre = details.genre
            author = details.author
            artist = details.artist
            status = when {
                details.completed -> SManga.COMPLETED
                details.ongoing -> SManga.ONGOING
                else -> SManga.UNKNOWN
            }
            initialized = true
        }
    }

    // --------------------------------------------------------------- chapters

    override fun chapterListRequest(manga: SManga): Request = GET(baseUrl + manga.url, headers)

    override fun chapterListParse(response: Response): List<SChapter> =
        AzoraFlyParser.parseChapters(response.asDocument()).map { it.toSChapter() }

    /**
     * The series page server-renders only the newest chapters (about 25).
     * If a full first batch was returned, probe ?page=2,3,... and merge any
     * additional chapters; probing stops as soon as a page adds nothing new,
     * so an ignored parameter costs a single extra request.
     */
    @Suppress("OVERRIDE_DEPRECATION")
    override fun fetchChapterList(manga: SManga): Observable<List<SChapter>> =
        Observable.fromCallable {
            val first = client.newCall(chapterListRequest(manga)).execute()
                .use { chapterListParse(it) }
            if (first.size < CHAPTER_BATCH_SIZE) return@fromCallable first

            val chapters = LinkedHashMap<String, SChapter>()
            first.forEach { chapters[it.url] = it }
            var page = 2
            while (page <= MAX_CHAPTER_PAGES) {
                val extra = try {
                    client.newCall(GET("$baseUrl${manga.url}?page=$page", headers))
                        .execute().use { chapterListParse(it) }
                } catch (e: Exception) {
                    break
                }
                val newOnes = extra.filter { it.url !in chapters }
                if (newOnes.isEmpty()) break
                newOnes.forEach { chapters[it.url] = it }
                if (newOnes.size < CHAPTER_BATCH_SIZE) break
                page++
            }
            chapters.values.sortedByDescending { it.chapter_number }
        }

    // ------------------------------------------------------------------ pages

    override fun pageListRequest(chapter: SChapter): Request = GET(baseUrl + chapter.url, headers)

    override fun pageListParse(response: Response): List<Page> {
        val document = response.asDocument()
        val imageUrls = AzoraFlyParser.parsePageImageUrls(document)
        if (imageUrls.isEmpty()) {
            if (AzoraFlyParser.isPaidChapter(document)) {
                throw Exception("هذا الفصل مدفوع على موقع AzoraFly ولا تتوفر صفحاته علنًا")
            }
            throw Exception("لم يتم العثور على صفحات لهذا الفصل على موقع AzoraFly")
        }
        val chapterPath = response.request.url.encodedPath
        return imageUrls.mapIndexed { index, imageUrl -> Page(index, chapterPath, imageUrl) }
    }

    override fun imageUrlRequest(page: Page): Request = GET(baseUrl + page.url, headers)

    override fun imageUrlParse(response: Response): String =
        AzoraFlyParser.parsePageImageUrls(response.asDocument()).firstOrNull()
            ?: throw Exception("لم يتم العثور على رابط الصورة")

    // ---------------------------------------------------------------- helpers

    private fun Response.asDocument(): Document {
        val html = body?.string().orEmpty()
        if (!isSuccessful) throw Exception("HTTP $code من موقع AzoraFly")
        return Jsoup.parse(html, baseUrl)
    }

    private fun AzoraFlyParser.Card.toSManga(): SManga = SManga.create().also {
        it.url = url
        it.title = title
        it.thumbnail_url = thumbnailUrl
    }

    private fun AzoraFlyParser.Chapter.toSChapter(): SChapter = SChapter.create().also {
        it.url = url
        it.name = name
        it.chapter_number = number
        it.date_upload = dateUpload
    }

    companion object {
        private val SEARCH_PARAMETERS = listOf("search", "q", "searchTerm", "query", "title")
        private const val CHAPTER_BATCH_SIZE = 25
        private const val MAX_CHAPTER_PAGES = 12
    }
}
