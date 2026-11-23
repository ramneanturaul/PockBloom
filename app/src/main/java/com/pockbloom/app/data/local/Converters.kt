package com.pockbloom.app.data.local

import androidx.room.TypeConverter
import java.time.LocalDate
import java.time.YearMonth

/** Dates are stored as ISO text (`2026-11-23`, `2026-11`) so they sort and read naturally. */
class Converters {
    @TypeConverter
    fun localDateToString(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun yearMonthToString(value: YearMonth?): String? = value?.toString()

    @TypeConverter
    fun stringToYearMonth(value: String?): YearMonth? = value?.let(YearMonth::parse)
}
