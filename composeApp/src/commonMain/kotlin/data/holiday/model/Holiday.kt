package data.holiday.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class Holiday(
    val name: String,
    val date: String, // ISO date format: YYYY-MM-DD
    val type: List<String> = emptyList(),
    val description: String? = null
) {
    fun toDisplayDate(): String {
        // Parse and format the date for display
        val parts = date.split("-")
        if (parts.size == 3) {
            val month = parts[1].toIntOrNull()
            val day = parts[2].toIntOrNull()
            if (month != null && day != null) {
                return "${getMonthName(month)} $day"
            }
        }
        return date
    }

    private fun getMonthName(month: Int): String {
        return when (month) {
            1 -> "Jan"
            2 -> "Feb"
            3 -> "Mar"
            4 -> "Apr"
            5 -> "May"
            6 -> "Jun"
            7 -> "Jul"
            8 -> "Aug"
            9 -> "Sep"
            10 -> "Oct"
            11 -> "Nov"
            12 -> "Dec"
            else -> ""
        }
    }
}

@Serializable
data class HolidayResponse(
    val holidays: List<Holiday> = emptyList()
)
