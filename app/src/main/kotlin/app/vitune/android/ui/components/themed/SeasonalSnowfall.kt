package app.vitune.android.ui.components.themed

import java.util.Calendar

/**
 * The seasonal snowfall window is inclusive: December 24 through December 31,
 * using the device's local calendar and timezone.
 */
fun isChristmasSnowfallPeriod(calendar: Calendar = Calendar.getInstance()): Boolean =
    calendar.get(Calendar.MONTH) == Calendar.DECEMBER &&
        calendar.get(Calendar.DAY_OF_MONTH) in 24..31
