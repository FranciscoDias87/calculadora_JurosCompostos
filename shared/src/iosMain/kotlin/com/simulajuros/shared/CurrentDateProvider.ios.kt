package com.simulajuros.shared

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate

internal actual fun currentYearMonth(): Pair<Int, Int> {
    val calendar = NSCalendar.currentCalendar
    val now = NSDate()
    val year = calendar.component(NSCalendarUnitYear, fromDate = now).toInt()
    val month = calendar.component(NSCalendarUnitMonth, fromDate = now).toInt().coerceIn(1, 12)
    return year to month
}
