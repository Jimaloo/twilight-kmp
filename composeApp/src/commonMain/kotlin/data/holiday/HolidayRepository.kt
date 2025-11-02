package data.holiday

import co.touchlab.kermit.Logger
import data.holiday.model.Holiday
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class HolidayRepository {
    private val client = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                prettyPrint = true
                isLenient = true
            })
        }
        install(Logging) {
            logger = object : io.ktor.client.plugins.logging.Logger {
                override fun log(message: String) {
                    co.touchlab.kermit.Logger.d("HTTP Client") { message }
                }
            }
            level = LogLevel.INFO
        }
    }

    // Cache holidays by country code
    private val holidayCache = mutableMapOf<String, List<Holiday>>()
    private val _cachedHolidays = MutableStateFlow<Map<String, List<Holiday>>>(emptyMap())
    val cachedHolidays: StateFlow<Map<String, List<Holiday>>> = _cachedHolidays.asStateFlow()

    /**
     * Fetch holidays for a specific country using Nager.Date API
     * API: https://date.nager.at/Api
     *
     * @param countryCode 2-letter ISO country code (e.g., "US", "GB", "JP")
     * @param year Optional year (defaults to current year)
     * @return List of holidays
     */
    suspend fun getHolidays(countryCode: String, year: Int? = null): Result<List<Holiday>> {
        return try {
            val currentYear =
                year ?: Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year
            val cacheKey = "$countryCode-$currentYear"

            // Check cache first
            holidayCache[cacheKey]?.let {
                Logger.d("HolidayRepository") { "Returning cached holidays for $countryCode" }
                return Result.success(it)
            }

            Logger.d("HolidayRepository") { "Fetching holidays for country: $countryCode, year: $currentYear" }

            val response: List<NagerHoliday> =
                client.get("https://date.nager.at/api/v3/PublicHolidays/$currentYear/$countryCode")
                    .body()

            val holidays = response.map { nagerHoliday ->
                Holiday(
                    name = nagerHoliday.name ?: nagerHoliday.localName ?: "Holiday",
                    date = nagerHoliday.date,
                    type = nagerHoliday.types ?: emptyList(),
                    description = null
                )
            }

            // Cache the results
            holidayCache[cacheKey] = holidays
            _cachedHolidays.value = holidayCache.toMap()

            Logger.d("HolidayRepository") { "Fetched ${holidays.size} holidays for $countryCode" }
            Result.success(holidays)
        } catch (e: Exception) {
            Logger.e("HolidayRepository", e) { "Error fetching holidays: ${e.message}" }
            Result.failure(e)
        }
    }

    /**
     * Get the next upcoming holiday for a country
     */
    suspend fun getNextHoliday(countryCode: String): Holiday? {
        return try {
            val currentYear =
                Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year
            val currentDate =
                Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

            val holidays = getHolidays(countryCode, currentYear).getOrNull() ?: emptyList()

            // Find next upcoming holiday
            holidays
                .filter { holiday ->
                    val parts = holiday.date.split("-")
                    if (parts.size == 3) {
                        val year = parts[0].toIntOrNull()
                        val month = parts[1].toIntOrNull()
                        val day = parts[2].toIntOrNull()
                        if (year != null && month != null && day != null) {
                            val holidayDate = kotlinx.datetime.LocalDate(year, month, day)
                            holidayDate >= currentDate
                        } else false
                    } else false
                }
                .minByOrNull { it.date }
        } catch (e: Exception) {
            Logger.e("HolidayRepository", e) { "Error getting next holiday: ${e.message}" }
            null
        }
    }

    /**
     * Get today's holiday if there is one
     */
    suspend fun getTodayHoliday(countryCode: String): Holiday? {
        return try {
            val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            val currentYear = now.year
            val today = now.date.toString() // Format: YYYY-MM-DD

            val holidays = getHolidays(countryCode, currentYear).getOrNull() ?: emptyList()
            holidays.firstOrNull { it.date == today }
        } catch (e: Exception) {
            Logger.e("HolidayRepository", e) { "Error getting today's holiday: ${e.message}" }
            null
        }
    }

    fun clearCache() {
        holidayCache.clear()
        _cachedHolidays.value = emptyMap()
    }
}

@Serializable
private data class NagerHoliday(
    val date: String,
    val localName: String? = null,
    val name: String? = null,
    val countryCode: String? = null,
    val fixed: Boolean? = null,
    val global: Boolean? = null,
    val counties: List<String>? = null,
    val launchYear: Int? = null,
    val types: List<String>? = null
)
