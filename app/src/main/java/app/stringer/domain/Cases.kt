package app.stringer.domain

import app.stringer.data.Shot

/**
 * Investigations: long assignments that take weeks. Each has slots to fill with a frame, in any
 * order, on any walk. When every slot is filled the paper runs a special edition.
 */
enum class Case(val key: String) {
    /** Every letter of the alphabet on the district's signs. */
    ALPHABET("alphabet"),

    /** The digits 0 to 9 on house numbers, prices, anything. */
    DIGITS("digits"),

    /** Twelve different doors of the district. */
    DOORS("doors"),

    /** Ten cats of the district. */
    CATS("cats"),

    /**
     * The birds of the district, as a birdwatcher keeps them (#13): five frames open, each captioned with
     * the bird's name; when all five are filled, five more open. A better frame of a bird takes its place.
     * Never closed: there is always another bird.
     */
    BIRDS("birds");

    /** Grows five at a time, and is never solved. */
    val open: Boolean get() = this == BIRDS

    /** The slots, in the paper's language; the birds' as many as [shots] have opened. */
    fun slots(ru: Boolean, shots: List<Shot> = emptyList()): List<String> = when (this) {
        ALPHABET -> (if (ru) "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ" else "ABCDEFGHIJKLMNOPQRSTUVWXYZ").map { it.toString() }
        DIGITS -> (0..9).map { it.toString() }
        DOORS -> (1..12).map { it.toString() }
        CATS -> (1..10).map { it.toString() }
        BIRDS -> {
            val f = filed(shots)
            var n = BATCH
            while ((1..n).all { it.toString() in f }) n += BATCH
            (1..n).map { it.toString() }
        }
    }

    fun filed(shots: List<Shot>): Map<String, Shot> = shots.filter { it.case == key }.associateBy { it.slot }

    fun done(shots: List<Shot>, ru: Boolean): Boolean {
        if (open) return false
        val f = filed(shots)
        return slots(ru).all { it in f }
    }

    companion object {
        /** How many birds open at a time. */
        const val BATCH = 5

        fun of(key: String) = entries.firstOrNull { it.key == key }
    }
}
