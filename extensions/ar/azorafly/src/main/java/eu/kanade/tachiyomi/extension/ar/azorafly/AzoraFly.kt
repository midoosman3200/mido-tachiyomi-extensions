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
import org.json.JSONObject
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
        GET(searchUrl(page, query, filters), headers)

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

    private fun searchUrl(page: Int, query: String, filters: FilterList): String {
        val url = "$baseUrl/series".toHttpUrl().newBuilder()
            .addQueryParameter("page", page.toString())
        if (query.isNotBlank()) url.addQueryParameter("searchTerm", query)
        val genre = filters.filterIsInstance<GenreFilter>().firstOrNull()
        genre?.selectedGenreId()?.let { url.addQueryParameter("genres", "+$it") }
        return url.build().toString()
    }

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
     * The series page server-renders only the newest 25 chapters, and
     * ?page= does not paginate them. The site's public API does:
     * /api/query?searchTerm=<title> resolves the post id for the slug, then
     * /api/chapters?postId=<id>&take=100&skip=<n> pages through all
     * chapters. Locked/paid chapters keep their lock marker; nothing is
     * bypassed. Any API failure falls back to the HTML chapter list.
     */
    @Suppress("OVERRIDE_DEPRECATION")
    override fun fetchChapterList(manga: SManga): Observable<List<SChapter>> =
        Observable.fromCallable {
            try {
                fetchChaptersFromApi(manga).takeIf { it.isNotEmpty() }
                    ?: client.newCall(chapterListRequest(manga)).execute()
                        .use { chapterListParse(it) }
            } catch (e: Exception) {
                client.newCall(chapterListRequest(manga)).execute()
                    .use { chapterListParse(it) }
            }
        }

    private fun fetchChaptersFromApi(manga: SManga): List<SChapter> {
        val slug = manga.url.trim('/').substringAfterLast('/')
        val queryUrl = "$API_BASE/api/query".toHttpUrl().newBuilder()
            .addQueryParameter("searchTerm", manga.title)
            .addQueryParameter("page", "1")
            .addQueryParameter("perPage", "20")
            .build().toString()
        val queryJson = JSONObject(getString(queryUrl))
        val posts = queryJson.optJSONArray("posts") ?: return emptyList()
        var postId: Long? = null
        for (i in 0 until posts.length()) {
            val post = posts.optJSONObject(i) ?: continue
            if (post.optString("slug") == slug) {
                postId = post.optLong("id")
                break
            }
        }
        val id = postId ?: return emptyList()

        val chapters = LinkedHashMap<String, SChapter>()
        var skip = 0
        while (skip <= MAX_CHAPTER_SKIP) {
            val url = "$API_BASE/api/chapters".toHttpUrl().newBuilder()
                .addQueryParameter("postId", id.toString())
                .addQueryParameter("take", CHAPTER_PAGE_SIZE.toString())
                .addQueryParameter("skip", skip.toString())
                .build().toString()
            val array = JSONObject(getString(url))
                .optJSONObject("post")?.optJSONArray("chapters") ?: break
            if (array.length() == 0) break
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val chapterSlug = item.optString("slug")
                if (chapterSlug.isBlank()) continue
                val number = item.optDouble("number", -1.0).toFloat()
                val locked = item.optBoolean("isLocked") ||
                    item.optBoolean("isPermanentlyLocked") ||
                    (item.optInt("price", 0) > 0 && !item.optBoolean("isAccessible"))
                val numberText = if (number % 1f == 0f) number.toInt().toString() else number.toString()
                val title = item.optString("title").trim()
                val name = when {
                    title.isNotEmpty() && title != "null" -> title
                    else -> "الفصل $numberText"
                }
                val path = "/series/$slug/$chapterSlug"
                chapters[path] = SChapter.create().also {
                    it.url = path
                    it.name = if (locked) "🔒 $name" else name
                    it.chapter_number = number
                    it.date_upload = parseIsoDate(item.optString("createdAt"))
                }
            }
            if (array.length() < CHAPTER_PAGE_SIZE) break
            skip += CHAPTER_PAGE_SIZE
        }
        return chapters.values.sortedByDescending { it.chapter_number }
    }

    private fun getString(url: String): String =
        client.newCall(GET(url, headers)).execute().use { response ->
            if (!response.isSuccessful) throw Exception("HTTP ${response.code} من AzoraFly API")
            response.body?.string().orEmpty()
        }

    private fun parseIsoDate(value: String): Long = try {
        java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.parse(value)?.time ?: 0L
    } catch (e: Exception) {
        0L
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
        private const val API_BASE = "https://api.azorafly.com"
        private const val CHAPTER_PAGE_SIZE = 100
        private const val MAX_CHAPTER_SKIP = 5000
    }
}
