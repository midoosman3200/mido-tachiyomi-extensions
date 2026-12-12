package eu.kanade.tachiyomi.extension.ar.azorafly

import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URI
import java.util.Calendar

/**
 * Pure HTML parsing for azorafly.com, kept separate from the Tachiyomi
 * source class so it can be unit-tested on the JVM.
 *
 * The site is server-rendered, so parsing relies on the public URL shapes
 * instead of fragile CSS class names:
 *   series:  /series/<slug>
 *   chapter: /series/<slug>/chapter-<number>
 *   archive: /series?page=<n>  (optionally &genres=+<id>)
 */
object AzoraFlyParser {

    data class Card(val title: String, val url: String, val thumbnailUrl: String?)

    data class Details(
        val title: String,
        val thumbnailUrl: String?,
        val description: String?,
        val genre: String?,
        val completed: Boolean,
        val ongoing: Boolean,
        val author: String?,
        val artist: String?,
    )

    data class Chapter(
        val url: String,
        val name: String,
        val number: Float,
        val dateUpload: Long,
    )

    // ------------------------------------------------------------------ cards

    fun parseCards(document: Document): List<Card> =
        cardsFromAnchors(document.select("a[href]"))

    /** Series links that appear after the "الأكثر شعبية" (most popular) heading. */
    fun parsePopular(document: Document): List<Card> {
        val all = document.allElements
        val headingIndex = all.indexOfFirst { element ->
            element.ownText().contains("الأكثر شعبية") && element.ownText().length < 40
        }
        if (headingIndex < 0) return emptyList()
        val anchors = all.drop(headingIndex + 1).filter { it.tagName() == "a" }
        return cardsFromAnchors(anchors).take(12)
    }

    private fun cardsFromAnchors(anchors: List<Element>): List<Card> {
        val cards = LinkedHashMap<String, Card>()
        for (anchor in anchors) {
            val path = pathOf(anchor.absUrl("href")) ?: continue
            if (!SERIES_PATH.matches(path)) continue

            val anchorText = anchor.text().replace(Regex("\\s+"), " ").trim()
            // The archive mixes novels with manhwa; novel cards are labelled رواية.
            if (anchorText.contains("رواية") && !anchorText.contains("مانهوا")) continue

            val img = anchor.selectFirst("img") ?: nearbyImage(anchor)
            val title = listOf(
                img?.attr("alt").orEmpty(),
                anchor.attr("title"),
                anchorText,
            ).map { cleanTitle(it) }.firstOrNull { it.isNotEmpty() }.orEmpty()
            if (title.isEmpty()) continue

            val thumbnail = img?.let { imageSource(it) }
            val existing = cards[path]
            cards[path] = when {
                existing == null -> Card(title, path, thumbnail)
                else -> existing.copy(
                    title = if (title.length > existing.title.length) title else existing.title,
                    thumbnailUrl = existing.thumbnailUrl ?: thumbnail,
                )
            }
        }
        return cards.values.toList()
    }

    fun hasNextPage(document: Document, page: Int): Boolean {
        val nextPageLink = document.select("a[href]").any { anchor ->
            val href = anchor.attr("href")
            Regex("[?&]page=${page + 1}(&|$)").containsMatchIn(href) ||
                anchor.attr("rel") == "next"
        }
        if (nextPageLink) return true
        val total = Regex("تم العثور على\\s*([\\d,]+)").find(document.body().text())
            ?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull()
        return total != null && page * ARCHIVE_PAGE_SIZE < total
    }

    // ---------------------------------------------------------------- details

    fun parseDetails(document: Document): Details {
        val bodyText = document.body().text()
        return Details(
            title = cleanTitle(
                document.selectFirst("h1")?.text()
                    ?: document.selectFirst("meta[property=og:title]")?.attr("content")
                    ?: "",
            ),
            // og:image is a wide banner on this site; returning null keeps
            // the portrait cover already shown while browsing.
            thumbnailUrl = null,
            description = extractDescription(document),
            genre = document.select("a[href*=genres=]")
                .map { it.text().trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(", ")
                .takeIf { it.isNotEmpty() },
            completed = bodyText.contains("مكتمل"),
            ongoing = bodyText.contains("مستمر") || bodyText.contains("ONGOING", ignoreCase = true),
            author = extractLabelledValue(bodyText, listOf("المؤلف", "الكاتب")),
            artist = extractLabelledValue(bodyText, listOf("الرسام", "الفنان")),
        )
    }

    private fun extractDescription(document: Document): String? {
        // Prefer the visible summary section over the meta description.
        val heading = document.allElements.firstOrNull {
            it.tagName() in HEADING_TAGS && it.ownText().contains("الملخص")
        }
        if (heading != null) {
            var sibling = heading.nextElementSibling()
            while (sibling != null) {
                val text = sibling.text().trim()
                if (text.length > 20) return text
                sibling = sibling.nextElementSibling()
            }
            heading.parent()?.text()?.let { parentText ->
                val cleaned = parentText.substringAfter("الملخص").trim()
                if (cleaned.length > 20) return cleaned
            }
        }
        return document.selectFirst("meta[name=description]")?.attr("content")
            ?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun extractLabelledValue(text: String, labels: List<String>): String? {
        for (label in labels) {
            val match = Regex("$label\\s*[:：]\\s*([^|\\n]{2,60})").find(text)
            if (match != null) return match.groupValues[1].trim()
        }
        return null
    }

    // --------------------------------------------------------------- chapters

    fun parseChapters(document: Document): List<Chapter> {
        val chapters = LinkedHashMap<String, Chapter>()
        for (anchor in document.select("a[href]")) {
            val path = pathOf(anchor.absUrl("href")) ?: continue
            val match = CHAPTER_PATH.matchEntire(path) ?: continue
            if (path in chapters) continue

            val number = match.groupValues[2].toFloatOrNull() ?: continue
            val containerText = nearbyText(anchor)
            chapters[path] = Chapter(
                url = path,
                name = chapterName(anchor.text(), number, containerText),
                number = number,
                dateUpload = parseRelativeDate(containerText),
            )
        }
        return chapters.values.sortedByDescending { it.number }
    }

    private fun chapterName(anchorText: String, number: Float, containerText: String): String {
        val numberText = if (number % 1f == 0f) number.toInt().toString() else number.toString()
        var name = anchorText.replace(Regex("\\s+"), " ").trim()
        // Strip trailing relative-date / price / comment-count noise.
        name = name.replace(RELATIVE_DATE_REGEX, "").trim()
        name = name.replace(Regex("\\s+\\d+$"), "").trim()
        if (name.isEmpty() || !name.contains(numberText)) {
            name = "الفصل $numberText"
        }
        val locked = containerText.contains("مدفوع") || containerText.contains("مقفل") ||
            containerText.contains("🔒")
        return if (locked && !name.startsWith("🔒")) "🔒 $name" else name
    }

    /** Arabic relative dates used by the site: جديد، قبل 4 أيام، 1 شهر، 2 سنوات... */
    fun parseRelativeDate(text: String, now: Long = System.currentTimeMillis()): Long {
        val normalized = text.map { char ->
            if (char in '٠'..'٩') ('0' + (char - '٠')) else char
        }.joinToString("")
        val calendar = Calendar.getInstance().apply { timeInMillis = now }
        fun subtract(field: Int, amount: Int): Long {
            calendar.add(field, -amount)
            return calendar.timeInMillis
        }
        return when {
            normalized.contains("جديد") || normalized.contains("اليوم") -> now
            normalized.contains("أمس") || normalized.contains("امس") -> subtract(Calendar.DAY_OF_YEAR, 1)
            normalized.contains("الشهر الماضي") -> subtract(Calendar.MONTH, 1)
            normalized.contains("الأسبوع الماضي") || normalized.contains("الاسبوع الماضي") ->
                subtract(Calendar.WEEK_OF_YEAR, 1)
            else -> {
                val match = Regex("(\\d+)\\s*(يومًا|يوم|أيام|ايام|أسبوع|اسبوع|أسابيع|اسابيع|شهر|أشهر|اشهر|سنة|سنوات|عام|أعوام)")
                    .find(normalized) ?: return 0L
                val amount = match.groupValues[1].toIntOrNull() ?: return 0L
                when (match.groupValues[2]) {
                    "يومًا", "يوم", "أيام", "ايام" -> subtract(Calendar.DAY_OF_YEAR, amount)
                    "أسبوع", "اسبوع", "أسابيع", "اسابيع" -> subtract(Calendar.WEEK_OF_YEAR, amount)
                    "شهر", "أشهر", "اشهر" -> subtract(Calendar.MONTH, amount)
                    else -> subtract(Calendar.YEAR, amount)
                }
            }
        }
    }

    // ------------------------------------------------------------------ pages

    /** Public page image URLs in reading order; empty for paid chapters. */
    fun parsePageImageUrls(document: Document): List<String> {
        val imageUrls = LinkedHashSet<String>()
        for (img in document.select("img")) {
            val src = imageSource(img) ?: continue
            val alt = img.attr("alt")
            val looksLikePage = src.contains("/upload/series/") &&
                (src.contains("page-") || alt.contains("page", ignoreCase = true))
            if (looksLikePage) imageUrls.add(src)
        }
        return imageUrls.toList()
    }

    fun isPaidChapter(document: Document): Boolean {
        val bodyText = document.body().text()
        return bodyText.contains("مدفوع") || bodyText.contains("مقفل")
    }

    // ---------------------------------------------------------------- helpers

    fun cleanTitle(raw: String): String {
        var title = raw.replace(Regex("\\s+"), " ").trim()
        // Card labels append the type and sometimes rating/status to the title.
        title = title.replace(Regex("(مانهوا|مانجا|مانها|رواية)\\s*$"), "").trim()
        title = title.replace(Regex("\\s+\\d+(\\.\\d+)?\\s+(مستمر|مكتمل).*$"), "").trim()
        title = title.replace(Regex("\\s+(مستمر|مكتمل)\\s*$"), "").trim()
        if (title in TYPE_WORDS) return ""
        return title
    }

    private fun pathOf(absoluteUrl: String): String? = try {
        URI(absoluteUrl).path?.takeIf { it.isNotEmpty() }
    } catch (e: Exception) {
        null
    }

    /** Text of the anchor plus a small ancestor, for dates/lock markers. */
    private fun nearbyText(anchor: Element): String {
        var element: Element? = anchor
        var best = anchor.text()
        repeat(3) {
            element = element?.parent()
            // Only climb into ancestors that belong to this single chapter,
            // otherwise dates/lock markers of sibling chapters leak in.
            val chapterAnchors = element?.select("a[href*=/chapter-]")?.size ?: 0
            if (chapterAnchors > 1) return best
            val text = element?.text()?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            if (text.length in best.length..220) best = text
        }
        return best
    }

    private fun nearbyImage(anchor: Element): Element? {
        var element: Element? = anchor.parent()
        repeat(3) {
            element?.selectFirst("img")?.let { return it }
            element = element?.parent()
        }
        return null
    }

    private fun imageSource(img: Element): String? {
        val candidates = listOf(
            img.absUrl("data-src"),
            img.absUrl("data-lazy-src"),
            img.absUrl("src"),
            img.attr("srcset").substringBefore(" ").trim(),
            img.attr("data-srcset").substringBefore(" ").trim(),
        )
        return candidates.firstOrNull { it.startsWith("http") }
    }

    private val SERIES_PATH = Regex("^/series/([^/]+)/?$")
    private val CHAPTER_PATH = Regex("^/series/([^/]+)/chapter-([0-9]+(?:\\.[0-9]+)?)/?$")
    private val HEADING_TAGS = setOf("h1", "h2", "h3", "h4")
    private val TYPE_WORDS = setOf("مانهوا", "مانجا", "مانها", "رواية")
    private val RELATIVE_DATE_REGEX = Regex(
        "\\s*(جديد|اليوم|أمس|الشهر الماضي|الأسبوع الماضي|قبل\\s+\\d+\\s*\\S+|\\d+\\s*(يومًا|يوم|أيام|أسبوع|أسابيع|شهر|أشهر|سنة|سنوات))\\s*$",
    )
    private const val ARCHIVE_PAGE_SIZE = 18
}
