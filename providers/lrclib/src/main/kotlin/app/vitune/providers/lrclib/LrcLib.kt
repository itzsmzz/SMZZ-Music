package app.vitune.providers.lrclib

import app.vitune.providers.lrclib.models.Track
import app.vitune.providers.lrclib.models.bestMatchingFor
import app.vitune.providers.utils.runCatchingCancellable
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val AGENT =
    "ViTune (https://github.com/25huizengek1/ViTune)"

object LrcLib {

    private val client by lazy {
        HttpClient(CIO) {
            install(ContentNegotiation) {
                json(
                    Json {
                        isLenient = true
                        ignoreUnknownKeys = true
                    }
                )
            }

            defaultRequest {
                url("https://lrclib.net")
                header("Lrclib-Client", AGENT)
            }

            install(UserAgent) {
                agent = AGENT
            }

            expectSuccess = true
        }
    }

    private val richLyricsClient by lazy {
        HttpClient(CIO) {
            expectSuccess = true
        }
    }

    private suspend fun queryEnhancedLyrics(
        artist: String,
        title: String,
        duration: Duration,
        album: String? = null
    ): String? {
        val response = richLyricsClient.get("https://api.liriqo-alfarrizi.my.id/v1/lyrics") {
            parameter("title", title)
            parameter("artist", artist)
            parameter("duration", duration.inWholeSeconds)
            parameter("full", "1")
            if (album != null) parameter("album", album)
            header("User-Agent", "SMZZ Music/1.2.7 (Android)")
            header("X-Client-ID", "smzz-music-android-official-sm")
        }.body<String>()

        return Json.parseToJsonElement(response).jsonObject.toEnhancedLrc()
    }

    private fun JsonObject.toEnhancedLrc(): String? {
        val tracks = (this["tracks"] as? JsonArray)
            ?.mapNotNull { it as? JsonObject }
            .orEmpty()
        val primaryProvider = (this["primary"] as? JsonObject)
            ?.get("provider")
            ?.jsonPrimitive
            ?.contentOrNull

        fun hasNativeWordTimings(track: JsonObject): Boolean {
            val syncLevel = track["syncLevel"]?.jsonPrimitive?.contentOrNull
            if (syncLevel != "word" && syncLevel != "syllable") return false

            val topLevelWords = track["words"] as? JsonObject
            val timed = track["timed"] as? JsonArray ?: return false
            return timed.any { element ->
                val line = element as? JsonObject ?: return@any false
                val id = line["id"]?.jsonPrimitive?.contentOrNull
                val embeddedWords = line["words"] as? JsonArray
                val referencedWords = id?.let { topLevelWords?.get(it) as? JsonArray }
                (embeddedWords ?: referencedWords)?.isNotEmpty() == true
            }
        }

        val selected = tracks
            .sortedBy { track ->
                if (track["provider"]?.jsonPrimitive?.contentOrNull == primaryProvider) 0 else 1
            }
            .firstOrNull(::hasNativeWordTimings)
            ?: return null

        val topLevelWords = selected["words"] as? JsonObject
        val timedLines = selected["timed"] as? JsonArray ?: return null

        val enhancedLines = timedLines.mapNotNull { element ->
            val line = element as? JsonObject ?: return@mapNotNull null
            val id = line["id"]?.jsonPrimitive?.contentOrNull
            val words = (line["words"] as? JsonArray)
                ?: id?.let { topLevelWords?.get(it) as? JsonArray }
                ?: return@mapNotNull null

            val timedWords = words.mapNotNull { wordElement ->
                val word = wordElement as? JsonObject ?: return@mapNotNull null
                val value = word["text"]?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
                val start = word["start"]?.jsonPrimitive?.let {
                    it.longOrNull ?: it.doubleOrNull?.toLong()
                } ?: return@mapNotNull null

                if (value.isEmpty()) null else start to value
            }.sortedBy { it.first }

            if (timedWords.isEmpty()) return@mapNotNull null

            val lineStart = line["start"]?.jsonPrimitive?.let {
                it.longOrNull ?: it.doubleOrNull?.toLong()
            } ?: timedWords.first().first

            lineStart to timedWords
        }.sortedBy { it.first }

        if (enhancedLines.isEmpty()) return null

        val provider = selected["upstreamProvider"]?.jsonPrimitive?.contentOrNull
            ?: selected["provider"]?.jsonPrimitive?.contentOrNull
            ?: "LiriQo"

        fun timestamp(value: Long): String {
            val safe = value.coerceAtLeast(0L)
            val minutes = safe / 60_000L
            val seconds = (safe % 60_000L) / 1_000L
            val millis = safe % 1_000L
            return "$minutes:${seconds.toString().padStart(2, '0')}.${millis.toString().padStart(3, '0')}"
        }

        return buildString {
            append("[re:LiriQo - ")
            append(provider)
            appendLine("]")
            appendLine("[by:SMZZ Music]")
            enhancedLines.forEach { (lineStart, words) ->
                append('[')
                append(timestamp(lineStart))
                append(']')
                words.forEach { (wordStart, wordText) ->
                    append('<')
                    append(timestamp(wordStart))
                    append('>')
                    append(wordText)
                }
                appendLine()
            }
        }
    }

    private suspend fun queryLyrics(
        artist: String,
        title: String,
        album: String? = null
    ) = client.get("/api/search") {
        parameter("track_name", title)
        parameter("artist_name", artist)
        if (album != null) parameter("album_name", album)
    }.body<List<Track>>()

    private suspend fun queryLyrics(query: String) =
        client.get("/api/search") {
            parameter("q", query)
        }.body<List<Track>>()

    suspend fun lyrics(
        artist: String,
        title: String,
        album: String? = null,
        synced: Boolean = true
    ) = runCatchingCancellable {
        queryLyrics(
            artist = artist,
            title = title,
            album = album
        ).let { list ->
            list.filter {
                if (synced) it.syncedLyrics != null
                else it.plainLyrics != null
            }
        }
    }

    suspend fun lyrics(
        query: String,
        synced: Boolean = true
    ) = runCatchingCancellable {
        queryLyrics(query = query).let { list ->
            list.filter {
                if (synced) it.syncedLyrics != null
                else it.plainLyrics != null
            }
        }
    }

    suspend fun bestLyrics(
        artist: String,
        title: String,
        duration: Duration,
        album: String? = null,
        synced: Boolean = true
    ): Result<Lyrics?>? {
        if (synced) {
            val enhanced = try {
                queryEnhancedLyrics(
                    artist = artist,
                    title = title,
                    duration = duration,
                    album = album
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                null
            }

            if (!enhanced.isNullOrBlank()) {
                return Result.success(
                    Lyrics(
                        text = enhanced,
                        synced = true
                    )
                )
            }
        }

        return lyrics(
            artist = artist,
            title = title,
            album = album,
            synced = synced
        )?.mapCatching { tracks ->
            tracks.bestMatchingFor(title, duration)
                ?.let {
                    if (synced) it.syncedLyrics
                    else it.plainLyrics
                }
                ?.let {
                    Lyrics(
                        text = it,
                        synced = synced
                    )
                }
        }
    }

    data class Lyrics(
        val text: String,
        val synced: Boolean
    )
}

object LrcParser {

    private val lyricRegex =
        "^\\[(\\d{2,}):(\\d{2})[.](\\d{2,3})](.*)$".toRegex()

    private val metadataRegex =
        "^\\[(.+?):(.*?)]$".toRegex()

    // Enhanced LRC word timestamp.
    // Example: <00:12.450>Hello
    private val wordTimestampRegex =
        "<(\\d{2,}):(\\d{2})[.](\\d{2,3})>".toRegex()

    sealed interface Line {
        val raw: String?

        data object Invalid : Line {
            override val raw: String? = null
        }

        data class Metadata(
            val key: String,
            val value: String,
            override val raw: String
        ) : Line

        data class Lyric(
            val timestamp: Long,
            val line: String,
            override val raw: String
        ) : Line
    }

    data class TimedWord(
        val text: String,
        val startTime: Long,
        val endTime: Long,
        val separatorAfter: String = " "
    )

    data class TimedLine(
        val timestamp: Long,
        val words: List<TimedWord>
    )

    private data class ParsedWord(
        val text: String,
        val startTime: Long,
        val separatorAfter: String
    )

    private data class ParsedTimedLine(
        val timestamp: Long,
        val words: List<ParsedWord>
    )

    private fun timestampToMillis(
        minutes: String,
        seconds: String,
        millis: String
    ): Long {
        return minutes.toLong() * 60_000L +
            seconds.toLong() * 1_000L +
            millis.padEnd(3, '0').toLong()
    }

    /**
     * Parses enhanced LRC timestamped segments.
     *
     * A segment can be a complete word or a syllable fragment, depending
     * on how frequently the source places inline timestamps. Whitespace
     * after each segment is retained so syllables are not separated by
     * artificial spaces when rendered.
     *
     * Ordinary line-only LRC entries are ignored.
     */
    fun parseWordTimings(
        raw: String,
        duration: Long? = null
    ): List<TimedLine> {
        val lineTimestamps = raw.lines().mapNotNull { rawLine ->
            val line = rawLine.substringBefore('#').trim()
            val match = lyricRegex.find(line)
                ?: return@mapNotNull null

            timestampToMillis(
                minutes = match.groupValues[1],
                seconds = match.groupValues[2],
                millis = match.groupValues[3]
            )
        }.sorted()

        val parsedLines = raw.lines().mapNotNull { rawLine ->
            val line = rawLine.substringBefore('#').trim()
            val match = lyricRegex.find(line)
                ?: return@mapNotNull null

            val lineTimestamp = timestampToMillis(
                minutes = match.groupValues[1],
                seconds = match.groupValues[2],
                millis = match.groupValues[3]
            )

            val content = match.groupValues[4]
            val matches = wordTimestampRegex.findAll(content).toList()

            val words = if (matches.isEmpty()) {
                // Standard LRC only timestamps the complete line. Create
                // approximate word timings across this line's available
                // duration so the word-by-word UI still works.
                val segments = Regex("\\S+\\s*").findAll(content).toList()
                if (segments.isEmpty()) return@mapNotNull null

                val nextLineTimestamp = lineTimestamps.firstOrNull {
                    it > lineTimestamp
                }
                val lineEnd = nextLineTimestamp
                    ?: duration?.takeIf { it > lineTimestamp }
                    ?: (lineTimestamp + 4_000L)
                val lineDuration = (lineEnd - lineTimestamp).coerceAtLeast(segments.size.toLong())
                val totalWeight = segments.sumOf {
                    it.value.trimEnd().length.coerceAtLeast(1)
                }.toLong()
                var elapsedWeight = 0L

                segments.map { segment ->
                    val segmentText = segment.value.trim()
                    val separatorAfter = segment.value.takeLastWhile { it.isWhitespace() }
                    val startTime = lineTimestamp +
                        (lineDuration * elapsedWeight / totalWeight)
                    elapsedWeight += segmentText.length.coerceAtLeast(1)

                    ParsedWord(
                        text = segmentText,
                        startTime = startTime,
                        separatorAfter = separatorAfter
                    )
                }
            } else {
                matches.mapIndexedNotNull { index, timestamp ->
                    val start = timestamp.range.last + 1
                    val end = matches.getOrNull(index + 1)?.range?.first
                        ?: content.length

                    val rawSegment = content.substring(start, end)
                    val segmentText = rawSegment.trim()
                    val separatorAfter = rawSegment.takeLastWhile { it.isWhitespace() }

                    if (segmentText.isBlank()) {
                        return@mapIndexedNotNull null
                    }

                    ParsedWord(
                        text = segmentText,
                        startTime = timestampToMillis(
                            minutes = timestamp.groupValues[1],
                            seconds = timestamp.groupValues[2],
                            millis = timestamp.groupValues[3]
                        ),
                        separatorAfter = separatorAfter
                    )
                }.sortedBy { it.startTime }
            }

            if (words.isEmpty()) return@mapNotNull null

            ParsedTimedLine(
                timestamp = lineTimestamp,
                words = words
            )
        }.sortedBy { it.timestamp }

        return parsedLines.map { line ->
            val nextLineTimestamp = lineTimestamps.firstOrNull {
                it > line.timestamp
            }

            TimedLine(
                timestamp = line.timestamp,
                words = line.words.map { word ->
                    val nextWordTimestamp = line.words
                        .asSequence()
                        .map { it.startTime }
                        .firstOrNull { it > word.startTime }

                    val endTime = nextWordTimestamp
                        ?: nextLineTimestamp?.takeIf { it > word.startTime }
                        ?: duration?.takeIf { it > word.startTime }
                        ?: (word.startTime + 1L)

                    TimedWord(
                        text = word.text,
                        startTime = word.startTime,
                        endTime = maxOf(
                            endTime,
                            word.startTime + 1L
                        ),
                        separatorAfter = word.separatorAfter
                    )
                }
            )
        }
    }

    private fun <T> Result<T>.handleError(logging: Boolean) =
        onFailure {
            when {
                it is CancellationException -> throw it
                logging -> it.printStackTrace()
            }
        }

    fun parse(
        raw: String,
        logging: Boolean = false
    ) = raw.lines().mapNotNull { line ->
        line.substringBefore('#')
            .trim()
            .takeIf { it.isNotBlank() }
    }.map { line ->

        runCatching {
            val results = lyricRegex.find(line)?.groups
                ?: error("Invalid lyric")

            val (minutes, seconds, millis, lyric) =
                results.drop(1).take(4).mapNotNull { it?.value }

            val duration =
                minutes.toInt().minutes +
                    seconds.toInt().seconds +
                    millis.padEnd(
                        length = 3,
                        padChar = '0'
                    ).toInt().milliseconds

            Line.Lyric(
                timestamp = duration.inWholeMilliseconds,
                line = lyric.trim(),
                raw = line
            )
        }.handleError(logging).recoverCatching {

            val results = metadataRegex.find(line)?.groups
                ?: error("Invalid metadata")

            val (key, value) =
                results.drop(1).take(2).mapNotNull { it?.value }

            Line.Metadata(
                key = key.trim(),
                value = value.trim(),
                raw = line
            )
        }.handleError(logging).getOrDefault(Line.Invalid)

    }.takeIf { lrc ->
        lrc.isNotEmpty() && !lrc.all { it == Line.Invalid }
    }

    @Suppress("unused")
    data class LrcFile(
        val metadata: Map<String, String>,
        val lines: Map<Long, String>,
        val errors: Int
    ) {
        val title get() = metadata["ti"]
        val artist get() = metadata["ar"]
        val album get() = metadata["al"]
        val author get() = metadata["au"]

        val duration
            get() = metadata["length"]?.runCatching {
                val (minutes, seconds) = split(":", limit = 2)
                minutes.toInt().minutes + seconds.toInt().seconds
            }?.getOrNull()

        val fileAuthor get() = metadata["by"]

        val offset
            get() = metadata["offset"]
                ?.removePrefix("+")
                ?.toIntOrNull()
                ?.milliseconds

        val tool get() = metadata["re"] ?: metadata["tool"]
        val version get() = metadata["ve"]
    }
}

fun List<LrcParser.Line>.toLrcFile(): LrcParser.LrcFile {

    val metadata = mutableMapOf<String, String>()
    val lines = mutableMapOf(0L to "")
    var errors = 0

    forEach {
        when (it) {
            LrcParser.Line.Invalid -> errors++

            is LrcParser.Line.Lyric ->
                lines += it.timestamp to it.line

            is LrcParser.Line.Metadata ->
                metadata += it.key to it.value
        }
    }

    return LrcParser.LrcFile(
        metadata = metadata,
        lines = lines,
        errors = errors
    )
}
