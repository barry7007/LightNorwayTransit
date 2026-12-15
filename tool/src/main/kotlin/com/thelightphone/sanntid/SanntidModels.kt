package com.thelightphone.sanntid

/**
 * A resolved Entur stop place: a validated `NSR:StopPlace:*` id, a short [name]
 * ("Torshov") used for the departures header, and a fuller [label]
 * ("Torshov, Oslo") used in the search picker to tell same-named places apart.
 */
data class StopPlace(
    val id: String,
    val name: String,
    val label: String = name,
)

/**
 * A [StopPlace] paired with how far away it is, as returned by the reverse geocoder. Kept
 * separate from [StopPlace] rather than added as a nullable field so that a stop is still equal
 * to itself whether it arrived from a search, a favourite or a nearby lookup - favourites are
 * matched by identity in several places, and a distance riding along would silently break that.
 */
data class NearbyStop(
    val stop: StopPlace,
    val distanceKm: Double,
) {
    /** Formatted for display; the decimal separator follows the selected language. */
    fun distanceLabel(strings: SanntidStrings): String = strings.distance(distanceKm)
}

/**
 * Transport modes we group departures by, declared in the fixed display order
 * required by the spec (metro → tram → bus → coach → rail → ferry). [enturCode]
 * is the raw `transportMode` string from Entur that maps to each bucket; per
 * Entur's API, ferries are always reported as `water`, never `ferry`.
 */
enum class TransportMode(val enturCode: String) {
    Metro("metro"),
    Tram("tram"),
    Bus("bus"),
    Coach("coach"),
    Rail("rail"),
    Ferry("water"),
    ;

    companion object {
        fun fromEntur(code: String?): TransportMode? {
            val normalized = code?.trim()?.lowercase() ?: return null
            return entries.firstOrNull { it.enturCode == normalized }
        }
    }
}

/** A single processed departure, ready for display. */
data class Departure(
    val mode: TransportMode,
    val lineCode: String,
    /** Entur line id ("RUT:Line:5"); used to fetch more of one line. Blank if unknown. */
    val lineId: String = "",
    val destination: String,
    /** Departure clock in Europe/Oslo, HH:MM. */
    val clock: String,
    /** Whole minutes from "now" (computed at fetch time); always >= 0. */
    val minutesToDeparture: Long,
    /** false → aimed/timetabled only, shown with a ~ prefix. */
    val realtime: Boolean,
    val cancelled: Boolean,
    val hasSituations: Boolean,
    /** expected − aimed, in whole minutes (0 when aimed is unknown). */
    val delayMinutes: Long,
    /** Platform, track or stop letter as signed ("1", "B"); blank if unknown. */
    val platform: String = "",
    /** Entur's own text for the platform, e.g. "Retning øst"; null unless it is a direction. */
    val directionText: String? = null,
    /** Entur's inbound/outbound, only used to count departures per direction. */
    val directionType: String = "",
    /** This one vehicle journey, and this stop's place in it; used to follow it live. */
    val journeyId: String = "",
    val serviceDate: String = "",
    val stopOrder: Int = -1,
)

/** Departures for one [TransportMode], already sorted and capped. */
data class ModeGroup(
    val mode: TransportMode,
    val sections: List<DirectionSection>,
)

/**
 * The departures under one heading. [directionText] is null when the mode is one plain list.
 * [platform] is set when every departure leaves from the same one, so the heading can carry it.
 */
data class DirectionSection(
    val directionText: String?,
    val platform: String?,
    val departures: List<Departure>,
)

/**
 * Buckets departures into [ModeGroup]s in the fixed [TransportMode] order, following
 * [settings]. Modes with nothing left to show are dropped.
 *
 * Headings come from Entur's platform texts. The metro has them at every station and a few
 * train stations do; where any departure lacks one, the mode stays a plain list.
 */
fun List<Departure>.groupedByMode(settings: SanntidSettings): List<ModeGroup> {
    val max = settings.departuresPerDirection
    val reachable = filter { it.mode !in settings.hiddenModes && it.minutesToDeparture >= settings.walkMinutes }
    return TransportMode.entries.mapNotNull { mode ->
        val deps = reachable.filter { it.mode == mode }.sortedBy { it.minutesToDeparture }
        when {
            deps.isEmpty() -> null
            settings.showDirections && deps.all { it.directionText != null } -> ModeGroup(
                mode,
                deps.groupBy { it.directionText }
                    .toList()
                    .sortedBy { (_, list) -> list.minOf { it.platform } }
                    .map { (text, list) ->
                        DirectionSection(
                            directionText = text,
                            platform = list.map { it.platform }.distinct().singleOrNull()?.takeIf { it.isNotBlank() },
                            departures = list.take(max),
                        )
                    },
            )
            else -> ModeGroup(
                mode,
                listOf(
                    DirectionSection(
                        directionText = null,
                        platform = null,
                        departures = deps.groupBy { it.directionType }.values
                            .flatMap { it.take(max) }
                            // the clock settles departures within the same whole minute
                            .sortedWith(compareBy({ it.minutesToDeparture }, { it.clock })),
                    ),
                ),
            )
        }
    }
}

/** Same line, same direction: what the line page shows. */
fun Departure.sameLineAs(other: Departure): Boolean =
    mode == other.mode && lineCode == other.lineCode && destination == other.destination &&
        (lineId.isBlank() || other.lineId.isBlank() || lineId == other.lineId)
