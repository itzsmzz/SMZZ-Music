package app.vitune.android.ui.components.themed

import java.time.LocalDate

/**
 * The seasonal snowfall window is inclusive: December 24 through December 31,
 * using the device's local calendar date.
 */
fun isChristmasSnowfallPeriod(date: LocalDate = LocalDate.now()): Boolean =
    date.monthValue == 12 && date.dayOfMonth in 24..31
