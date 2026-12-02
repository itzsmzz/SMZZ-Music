package app.vitune.android.utils

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.parcelize.Parcelize

@Stable
class SynchronizedLyrics(
    val sentences: ImmutableMap<Long, String>,
    private val positionProvider: () -> Long
) {
    var index by mutableIntStateOf(currentIndex)
        private set

    private val currentIndex: Int
        get() {
            var index = -1
            for ((key) in sentences) {
                if (key >= positionProvider()) break
                index++
            }
            return if (index == -1) 0 else index
        }

    fun update(): Boolean {
        val newIndex = currentIndex
        return if (newIndex != index) {
            index = newIndex
            true
        } else false
    }
}

@Parcelize
@Immutable
data class SynchronizedLyricsState(
    val sentences: Map<Long, String>?,
    val offset: Long
) : Parcelable

@Stable
class SynchronizedWordLyrics(
    private val lines: List<app.vitune.providers.lrclib.LrcParser.TimedLine>,
    private val positionProvider: () -> Long
) {
    var lineIndex by mutableIntStateOf(-1)
        private set

    var wordIndex by mutableIntStateOf(-1)
        private set

    fun update(): Boolean {
        val position = positionProvider()

        val newLineIndex = lines.indexOfLast {
            it.timestamp <= position
        }

        val newWordIndex = if (newLineIndex >= 0) {
            lines[newLineIndex].words.indexOfLast { word ->
                position >= word.startTime &&
                    position < word.endTime
            }
        } else {
            -1
        }

        if (
            newLineIndex == lineIndex &&
            newWordIndex == wordIndex
        ) {
            return false
        }

        lineIndex = newLineIndex
        wordIndex = newWordIndex

        return true
    }
}
