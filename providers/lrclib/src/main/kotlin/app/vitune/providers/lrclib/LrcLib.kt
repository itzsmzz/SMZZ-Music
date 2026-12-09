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
    ) = lyrics(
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
        val endTime: Long
    )

    data class TimedLine(
        val timestamp: Long,
        val words: List<TimedWord>
    )

    private data class ParsedWord(
        val text: String,
        val startTime: Long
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
     * Parses enhanced LRC word timestamps.
     * Ordinary LRC lines are ignored.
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

            if (matches.isEmpty()) return@mapNotNull null

            val words = matches.mapIndexedNotNull { index, timestamp ->
                val start = timestamp.range.last + 1
                val end = matches.getOrNull(index + 1)?.range?.first
                    ?: content.length

                val wordText = content.substring(start, end).trim()

                if (wordText.isBlank()) {
                    return@mapIndexedNotNull null
                }

                ParsedWord(
                    text = wordText,
                    startTime = timestampToMillis(
                        minutes = timestamp.groupValues[1],
                        seconds = timestamp.groupValues[2],
                        millis = timestamp.groupValues[3]
                    )
                )
            }.sortedBy { it.startTime }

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
                        )
                    )
                }
            )
        }
    }

    /**
     * Returns real Enhanced LRC word timings when present, and estimates word
     * timings for ordinary LRC lines when they are not. Estimated timings are
     * distributed across the interval before the next lyric line (or track end).
     */
    fun parseWordTimingsWithFallback(
        raw: String,
        duration: Long? = null
    ): List<TimedLine> {
        val enhancedByTimestamp = parseWordTimings(raw, duration)
            .associateBy { it.timestamp }

        val lyricLines = parse(raw)
            .orEmpty()
            .filterIsInstance<Line.Lyric>()
            .sortedBy { it.timestamp }

        if (lyricLines.isEmpty()) return emptyList()

        return lyricLines.mapNotNull { line ->
            enhancedByTimestamp[line.timestamp]?.let { return@mapNotNull it }

            val plainText = wordTimestampRegex.replace(line.line, "").trim()
            val words = plainText.split(Regex("\\s+"))
                .filter { it.isNotBlank() }

            if (words.isEmpty()) return@mapNotNull null

            val nextLineTimestamp = lyricLines.firstOrNull {
                it.timestamp > line.timestamp
            }?.timestamp

            val naturalEnd = nextLineTimestamp
                ?: duration?.takeIf { it > line.timestamp }
                ?: (line.timestamp + 3_000L)

            val minimumSpan = words.size * 90L
            val lineEnd = maxOf(naturalEnd, line.timestamp + minimumSpan)
            val span = lineEnd - line.timestamp
            val totalWeight = words.sumOf { it.length.coerceAtLeast(1) }.toLong()
            var elapsedWeight = 0L

            val timedWords = words.map { word ->
                val startTime = line.timestamp +
                    (span * elapsedWeight / totalWeight)
                elapsedWeight += word.length.coerceAtLeast(1)
                val endTime = line.timestamp +
                    (span * elapsedWeight / totalWeight)

                TimedWord(
                    text = word,
                    startTime = startTime,
                    endTime = maxOf(endTime, startTime + 1L)
                )
            }

            TimedLine(
                timestamp = line.timestamp,
                words = timedWords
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
