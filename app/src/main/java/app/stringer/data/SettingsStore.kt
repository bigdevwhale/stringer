package app.stringer.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

/** The telegram in hand: which assignment, when it came, the weather reported, and swaps used. */
data class Telegram(
    val id: String = "",
    val at: Long = 0,
    val weather: String = "",
    val swaps: Int = 0,
    /** Sent as an urgent "flash" for the evening light, not the walk's own task. */
    val flash: Boolean = false,
) {
    val open: Boolean get() = id.isNotEmpty()
}

/**
 * The press: black dots on newsprint, a four-colour screen, the photo in the paper's ink without dots
 * ([TONE]), in its own colours on newsprint ([FADED]), or printed as it was shot (#17).
 */
enum class Press {
    MONO, COLOUR, TONE, FADED, PHOTO;

    /** Printed with a screen of dots, whose size the correspondent chooses (#15). */
    val dots: Boolean get() = this == MONO || this == COLOUR

    companion object {
        fun of(s: String?) = entries.firstOrNull { it.name == s } ?: MONO
    }
}

/** The look of the paper (#17): its newsprint, its ink, and the colour of its masthead and rules. */
enum class Design {
    CLASSIC, EVENING, OLD;

    companion object {
        fun of(s: String?) = entries.firstOrNull { it.name == s } ?: CLASSIC
    }
}

data class Settings(
    val onboarded: Boolean = false,
    /** The paper's masthead. Blank: the default name in the app's language. */
    val paper: String = "",
    /** The correspondent's byline. */
    val name: String = "",
    /** Russian assignments and the editor speak to the correspondent as a woman. */
    val feminine: Boolean = false,
    /** The big-city daily: trickier twists mixed in. Off: the district weekly, the plain ones. */
    val daily: Boolean = false,
    /** How the photos go into print: the black screen, four colour plates, or as shot. */
    val press: Press = Press.MONO,
    val telegram: Telegram = Telegram(),
    /** The evening flash in hand: sent on top of the walk's own telegram, not instead of it (#11). */
    val flashTg: Telegram = Telegram(flash = true),
    /** The screen's dots: 0 coarse, as a district paper's, 1 finer, 2 finest (#15). */
    val screen: Int = 1,
    val design: Design = Design.CLASSIC,
    /** Investigations shown in colour, with a little grain, instead of as printed (#14). */
    val casesColour: Boolean = false,
    /** Frames taken through the app go to the phone's gallery too (#9). */
    val gallery: Boolean = false,
    /** Assignments swapped away lately, kept out of the next few telegrams. */
    val skipped: List<String> = emptyList(),
    /** The day (since the epoch) an evening flash was last sent. */
    val flashDay: Long = 0,
)

class SettingsStore(context: Context) {
    private val store = context.applicationContext.dataStore

    val settings: Flow<Settings> = store.data.map { it.read() }

    private fun Preferences.read() = Settings(
        onboarded = this[ONBOARDED] ?: false,
        paper = this[PAPER] ?: "",
        name = this[NAME] ?: "",
        feminine = this[FEMININE] ?: false,
        daily = this[DAILY] ?: false,
        press = Press.of(this[PRESS]),
        telegram = Telegram(
            id = this[TG_ID] ?: "",
            at = this[TG_AT] ?: 0,
            weather = this[TG_WEATHER] ?: "",
            swaps = this[TG_SWAPS] ?: 0,
            flash = this[TG_FLASH] ?: false,
        ),
        flashTg = Telegram(
            id = this[FL_ID] ?: "",
            at = this[FL_AT] ?: 0,
            weather = this[FL_WEATHER] ?: "",
            swaps = this[FL_SWAPS] ?: 0,
            flash = true,
        ),
        screen = this[SCREEN] ?: 1,
        design = Design.of(this[DESIGN]),
        casesColour = this[CASES_COLOUR] ?: false,
        gallery = this[GALLERY] ?: false,
        skipped = (this[SKIPPED] ?: "").split(',').filter { it.isNotBlank() },
        flashDay = this[FLASH_DAY] ?: 0,
    )

    suspend fun now(): Settings = settings.first()

    suspend fun update(change: (Settings) -> Settings) {
        store.edit {
            val s = change(it.read())
            it[ONBOARDED] = s.onboarded
            it[PAPER] = s.paper
            it[NAME] = s.name
            it[FEMININE] = s.feminine
            it[DAILY] = s.daily
            it[PRESS] = s.press.name
            it[TG_ID] = s.telegram.id
            it[TG_AT] = s.telegram.at
            it[TG_WEATHER] = s.telegram.weather
            it[TG_SWAPS] = s.telegram.swaps
            it[TG_FLASH] = s.telegram.flash
            it[FL_ID] = s.flashTg.id
            it[FL_AT] = s.flashTg.at
            it[FL_WEATHER] = s.flashTg.weather
            it[FL_SWAPS] = s.flashTg.swaps
            it[SCREEN] = s.screen
            it[DESIGN] = s.design.name
            it[CASES_COLOUR] = s.casesColour
            it[GALLERY] = s.gallery
            it[SKIPPED] = s.skipped.takeLast(40).joinToString(",")
            it[FLASH_DAY] = s.flashDay
        }
    }

    private companion object {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val PAPER = stringPreferencesKey("paper")
        val NAME = stringPreferencesKey("name")
        val FEMININE = booleanPreferencesKey("feminine")
        val DAILY = booleanPreferencesKey("daily")
        val PRESS = stringPreferencesKey("press")
        val TG_ID = stringPreferencesKey("tg_id")
        val TG_AT = longPreferencesKey("tg_at")
        val TG_WEATHER = stringPreferencesKey("tg_weather")
        val TG_SWAPS = intPreferencesKey("tg_swaps")
        val TG_FLASH = booleanPreferencesKey("tg_flash")
        val FL_ID = stringPreferencesKey("fl_id")
        val FL_AT = longPreferencesKey("fl_at")
        val FL_WEATHER = stringPreferencesKey("fl_weather")
        val FL_SWAPS = intPreferencesKey("fl_swaps")
        val SCREEN = intPreferencesKey("screen")
        val DESIGN = stringPreferencesKey("design")
        val CASES_COLOUR = booleanPreferencesKey("cases_colour")
        val GALLERY = booleanPreferencesKey("gallery")
        val SKIPPED = stringPreferencesKey("skipped")
        val FLASH_DAY = longPreferencesKey("flash_day")
    }
}
