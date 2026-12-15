package com.thelightphone.sanntid

import java.time.Instant

/** One stop on a vehicle's way. [order] is its place in the journey, so a ring line that calls
 *  twice at the same station still has two different stops. */
data class TripStop(
    val order: Int,
    val name: String,
    /** Best known departure (arrival at the last stop). */
    val expected: Instant?,
    val aimed: Instant?,
    val arrived: Boolean,
    val departed: Boolean,
    val realtime: Boolean,
    val cancelled: Boolean,
)

/**
 * Where a vehicle is, worked out from the stops it has reported passing. Entur has no GPS
 * positions for Ruter, so "between two stops" is the most that can honestly be said.
 */
sealed class TripPosition {
    data class NotStarted(val start: Instant?) : TripPosition()
    data class AtStop(val index: Int) : TripPosition()
    /** Left stop [index], not yet reported at the next one. */
    data class After(val index: Int) : TripPosition()
    data object Finished : TripPosition()
    data object Cancelled : TripPosition()
    data object Unknown : TripPosition()

    /** Index of the last stop reached, or -1. */
    val lastIndex: Int get() = when (this) {
        is AtStop -> index
        is After -> index
        else -> -1
    }
}

data class Trip(val stops: List<TripStop>, val yourIndex: Int, val position: TripPosition) {
    val yourStop: TripStop? get() = stops.getOrNull(yourIndex)

    /** Stops left until yours, yours included; null when that cannot be said. 0 = at your stop. */
    val stopsAway: Int? get() =
        if (yourIndex < 0 || position.lastIndex < 0) null else (yourIndex - position.lastIndex).takeIf { it >= 0 }

    val hasLeftYourStop: Boolean get() =
        position is TripPosition.Finished ||
            (yourIndex >= 0 && (position.lastIndex > yourIndex || position == TripPosition.After(yourIndex)))
}

fun tripOf(stops: List<TripStop>, yourOrder: Int, now: Instant): Trip {
    val ordered = stops.sortedBy { it.order }
    return Trip(ordered, ordered.indexOfFirst { it.order == yourOrder }, positionOf(ordered, yourOrder, now))
}

private fun positionOf(stops: List<TripStop>, yourOrder: Int, now: Instant): TripPosition {
    if (stops.isEmpty()) return TripPosition.Unknown
    if (stops.all { it.cancelled } || stops.any { it.order == yourOrder && it.cancelled }) return TripPosition.Cancelled

    // A stop can be missing its report while later ones have theirs, so the last report counts.
    val last = stops.indexOfLast { it.arrived || it.departed }
    if (last >= 0) {
        return when {
            last == stops.lastIndex -> TripPosition.Finished
            stops[last].departed -> TripPosition.After(last)
            else -> TripPosition.AtStop(last)
        }
    }
    val start = stops.first().expected
    // Should have left, but nothing has been reported: saying "not started" would be a guess.
    if (start == null || start.isBefore(now)) return TripPosition.Unknown
    return TripPosition.NotStarted(start)
}
