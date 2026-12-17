package com.vi.animalmedcard.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Dates {
    private val dateTimeFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("ru", "RU"))
    private val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale("ru", "RU"))

    fun dateTime(millis: Long?): String =
        if (millis == null || millis <= 0) "не указано" else dateTimeFormat.format(Date(millis))

    fun date(millis: Long?): String =
        if (millis == null || millis <= 0) "не указано" else dateFormat.format(Date(millis))
}
