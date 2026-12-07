package dev.jackque.roamed.core.model

import kotlin.math.max
import kotlin.math.min

/**
 * Combines two records of the same square into one.
 *
 * This is what makes two phones add up rather than one of them simply winning. Importing a backup
 * already unions the squares - nothing has ever been overwritten or removed - but a square both
 * devices had kept only the local copy's dates, so the other phone's earlier visit was thrown
 * away. That is not a detail: "tracking since" and the new-ground-each-year chart are both built
 * from [CellRecord.firstSeen], so discarding the earlier of the two quietly backdates nothing and
 * loses a year.
 *
 * Every rule here is idempotent - earliest, latest, highest, ground-beats-air - so importing the
 * same file twice changes nothing the second time. That matters more than it sounds: the obvious
 * way to find out what an import does is to run it again.
 */
fun CellRecord.mergedWith(other: CellRecord): CellRecord {
    require(x == other.x && y == other.y) {
        "refusing to merge different squares: ($x, $y) and (${other.x}, ${other.y})"
    }
    return CellRecord(
        x = x,
        y = y,
        firstSeen = earliest(firstSeen, other.firstSeen),
        lastSeen = max(lastSeen, other.lastSeen),
        // Deliberately not a sum. A visit count that grows every time you re-import the same file
        // would make the import unsafe to repeat, and nothing on screen is counting visits.
        visits = max(visits, other.visits),
        // Having actually been somewhere outranks having flown over it, whichever copy says so.
        source = if (source == CellSource.GROUND || other.source == CellSource.GROUND) {
            CellSource.GROUND
        } else {
            CellSource.AIR
        },
    )
}

/**
 * The earlier of two timestamps, treating zero as "no idea when".
 *
 * Imported tracks with no times in them store zero, and a plain minimum would let that unknown
 * swallow a real date - dating the square to 1970 and dropping it out of the yearly breakdown.
 */
private fun earliest(a: Long, b: Long): Long = when {
    a <= 0L -> b
    b <= 0L -> a
    else -> min(a, b)
}
