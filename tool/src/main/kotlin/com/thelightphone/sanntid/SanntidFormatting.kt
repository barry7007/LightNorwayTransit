package com.thelightphone.sanntid

/** Flag appended to a departure that has active `situations` (avvik). */
const val SITUATION_FLAG = "⚠"

/**
 * The time cell for a departure: the cancellation notice when cancelled, otherwise
 * the Oslo clock — prefixed with `~` when the time is timetabled only (not realtime).
 */
fun formatDepartureTime(departure: Departure, strings: SanntidStrings): String = when {
    departure.cancelled -> strings.cancelled
    !departure.realtime -> "~${departure.clock}"
    else -> departure.clock
}

/** Human "minutes until" label; blank for cancelled departures. */
fun formatMinutes(departure: Departure, strings: SanntidStrings): String = when {
    departure.cancelled -> ""
    departure.minutesToDeparture <= 0L -> strings.now
    else -> strings.minutes(departure.minutesToDeparture)
}

/** Delay suffix (e.g. "+3 min forsinket") when a realtime departure runs late. */
fun formatDelay(departure: Departure, strings: SanntidStrings): String? =
    if (!departure.cancelled && departure.realtime && departure.delayMinutes > 0L) {
        strings.delaySuffix(departure.delayMinutes)
    } else {
        null
    }

/** Line + full (untruncated) destination, e.g. "31 Tonsenhagen". */
fun formatLineDestination(departure: Departure): String {
    val code = departure.lineCode.trim()
    val destination = departure.destination.trim().ifBlank { "—" }
    return if (code.isBlank()) destination else "$code  $destination"
}

/**
 * The secondary line under each departure: time · minutes · delay · avviksflagg,
 * omitting empty parts.
 */
fun formatDepartureDetail(
    departure: Departure,
    strings: SanntidStrings,
    showPlatform: Boolean = false,
): String {
    val parts = buildList {
        add(formatDepartureTime(departure, strings))
        formatMinutes(departure, strings).takeIf { it.isNotBlank() }?.let { add(it) }
        formatDelay(departure, strings)?.let { add(it) }
        if (showPlatform && departure.platform.isNotBlank()) {
            add(strings.platform(departure.mode, departure.platform))
        }
        if (departure.hasSituations) add(SITUATION_FLAG)
    }
    return parts.joinToString("  ·  ")
}

/** The heading above one direction: "Retning øst  ·  spor 1". */
fun formatSectionHeading(section: DirectionSection, mode: TransportMode, strings: SanntidStrings): String? {
    val direction = section.directionText?.let { strings.direction(directionTarget(it)) } ?: return null
    return listOfNotNull(direction, section.platform?.let { strings.platform(mode, it) }).joinToString("  ·  ")
}

/** "tog retning Drammen" / "Retning øst" → "Drammen" / "øst". */
internal fun directionTarget(text: String): String =
    text.substring(text.lowercase().indexOf("retning ") + "retning ".length).trim()

/** Where the followed vehicle is, in one line. */
fun formatTripPosition(trip: Trip, strings: SanntidStrings): String = when (val position = trip.position) {
    is TripPosition.NotStarted -> strings.notStarted(position.start?.let(::osloClock).orEmpty())
    is TripPosition.AtStop -> strings.atStop(trip.stops[position.index].name)
    is TripPosition.After -> strings.between(trip.stops[position.index].name, trip.stops[position.index + 1].name)
    TripPosition.Finished -> strings.tripFinished
    TripPosition.Cancelled -> strings.cancelled
    TripPosition.Unknown -> strings.noLivePosition
}

/** How far that is from your stop, or null when there is nothing sensible to say. */
fun formatStopsAway(trip: Trip, strings: SanntidStrings): String? = when {
    trip.position is TripPosition.Finished -> null
    trip.hasLeftYourStop -> strings.hasLeft
    else -> trip.stopsAway?.takeIf { it > 0 }?.let(strings::stopsAway)
}
