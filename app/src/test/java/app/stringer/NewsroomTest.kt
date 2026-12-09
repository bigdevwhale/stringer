package app.stringer

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.stringer.data.Catalogue
import app.stringer.data.Newsroom
import app.stringer.data.Rubric
import app.stringer.data.SettingsStore
import app.stringer.data.StringerDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import kotlin.random.Random

/** The evening flash on top of the walk's telegram (#11), and a frame moved to another rubric (#18). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NewsroomTest {
    private val c = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(c, StringerDatabase::class.java).allowMainThreadQueries().build()
    private val settings = SettingsStore(c)
    private val room = Newsroom(c, db, settings, Catalogue.load(c))

    @After fun close() = db.close()

    @Test fun theFlashComesOnTopOfTheTelegram() = runBlocking {
        val walk = room.telegram(null, LocalDateTime.of(2026, 10, 15, 12, 0), Random(1))
        assertNotNull(walk)
        val flash = room.flash(LocalDateTime.of(2026, 10, 15, 17, 30), Random(2))
        assertNotNull(flash)
        var s = settings.now()
        assertEquals(walk!!.id, s.telegram.id)
        assertEquals(flash!!.id, s.flashTg.id)
        assertNotEquals(walk.id, flash.id)

        // the flash filed: the walk's telegram is still in hand
        val id = room.file("p.jpg", "Закат", false, flash = true)
        s = settings.now()
        assertFalse(s.flashTg.open)
        assertEquals(walk.id, s.telegram.id)
        assertEquals(flash.id, db.shots().get(id)!!.assignment)
        // and no second flash the same day
        assertEquals(null, room.flash(LocalDateTime.of(2026, 10, 15, 17, 40), Random(3)))
        assertTrue(settings.now().telegram.open)
    }

    @Test fun aFrameMovesToAnotherRubric() = runBlocking {
        room.telegram(null, LocalDateTime.of(2026, 10, 15, 12, 0), Random(1))
        val id = room.file("p.jpg", "Небо", false)
        room.rubric(id, Rubric.WEATHER)
        assertEquals(Rubric.WEATHER, db.shots().get(id)!!.rubricOf)
    }
}
