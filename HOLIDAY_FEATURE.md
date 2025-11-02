# Holiday Display Feature

## Overview

The Twilight KMP app now displays the next upcoming public holiday for each timezone/location shown
in the app. This feature helps users quickly see what holidays are coming up in different countries
and cities around the world.

## Implementation Details

### 1. Public API Integration

- **API Used**: [Nager.Date Public Holiday API](https://date.nager.at/Api)
- **Why This API**:
    - Free to use, no authentication required
    - Supports 100+ countries
    - Provides comprehensive holiday data
    - RESTful API with JSON responses

### 2. New Components

#### Holiday Data Model (`data/holiday/model/Holiday.kt`)

```kotlin
@Serializable
data class Holiday(
    val name: String,
    val date: String, // ISO date format: YYYY-MM-DD
    val type: List<String>,
    val description: String?
)
```

#### HolidayRepository (`data/holiday/HolidayRepository.kt`)

- Manages API calls to fetch holiday data
- Implements caching to minimize API requests
- Provides methods:
    - `getHolidays(countryCode, year)` - Fetches all holidays for a country/year
    - `getNextHoliday(countryCode)` - Gets the next upcoming holiday
    - `getTodayHoliday(countryCode)` - Gets today's holiday if there is one

### 3. Technical Stack

- **HTTP Client**: Ktor Client (multiplatform HTTP client)
- **Serialization**: kotlinx.serialization
- **Logging**: Kermit logger for debugging
- **Architecture**: Repository pattern with Flow-based state management

### 4. User Experience

- Holidays are displayed below the date/time for each location
- Shows format: "🎉 Holiday Name - Month Day"
- Automatically fetches holidays for:
    - Local device timezone/location
    - All saved locations in the app
- Updates when locations are added or removed

### 5. Performance Optimizations

- **Caching**: Holidays are cached by country and year to avoid redundant API calls
- **Async Loading**: Holiday data is fetched asynchronously without blocking UI
- **Error Handling**: Graceful fallback if API is unavailable

### 6. Dependencies Added

```toml
ktor = "3.0.3"
ktor-client-core
ktor-client-content-negotiation
ktor-serialization-kotlinx-json
ktor-client-android (Android platform)
ktor-client-darwin (iOS platform)
```

**Android Permissions Required:**

- `android.permission.INTERNET` - Required for making HTTP requests to the holiday API

## Code Changes Summary

### Modified Files

1. `Zone.kt` - Added `countryCode` and `countryName` properties
2. `TodayViewModel.kt` - Integrated holiday fetching and state management
3. `TodayScreen.kt` - Added holiday display in UI
4. `Koin.kt` - Registered HolidayRepository in DI container
5. `build.gradle.kts` - Added Ktor dependencies
6. `libs.versions.toml` - Added Ktor version catalog entries

### New Files

1. `data/holiday/HolidayRepository.kt` - Main repository for holiday data
2. `data/holiday/model/Holiday.kt` - Holiday data models

## Future Enhancements

- [ ] Add ability to filter by holiday types (public, national, religious)
- [ ] Display multiple upcoming holidays
- [ ] Show countdown to next holiday
- [ ] Add holiday details/descriptions
- [ ] Support for regional/local holidays
- [ ] Offline caching with database storage
- [ ] Customizable holiday notifications

## Testing

To test the feature:

1. Build and run the app
2. Add locations from different countries
3. Observe the holiday display below each location's time
4. Verify holidays match the country/region

## API Rate Limits

The Nager.Date API has no documented rate limits but recommends responsible usage. The implemented
caching strategy ensures minimal API calls.
