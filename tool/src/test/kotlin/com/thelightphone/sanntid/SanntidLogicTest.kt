package com.thelightphone.sanntid

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SanntidLogicTest {
    private val now = Instant.parse("2026-12-15T17:48:00Z")

    private fun stops(reached: Int, departed: Boolean = true, count: Int = 5, startsIn: Long = -600) = List(count) { i ->
        TripStop(
            order = i, name = "S$i", expected = now.plusSeconds(startsIn + i * 120L), aimed = null,
            arrived = i <= reached, departed = i < reached || (i == reached && departed),
            realtime = true, cancelled = false,
        )
    }

    private fun dep(mode: TransportMode, min: Long, direction: String? = null, platform: String = "1", type: String = "inbound") =
        Departure(mode, "1", "L", "D", "12:00", min, true, false, false, 0, platform, direction, type)

    @Test fun betweenStops() {
        val trip = tripOf(stops(1), 3, now)
        assertEquals(TripPosition.After(1), trip.position)
        assertEquals(2, trip.stopsAway)
        assertEquals("Mellom S1 og S2", formatTripPosition(trip, NbStrings))
        assertEquals("2 stopp unna", formatStopsAway(trip, NbStrings))
    }

    @Test fun nextStopIsYours() = assertEquals("Next stop is yours", formatStopsAway(tripOf(stops(2), 3, now), EnStrings))

    @Test fun standingAtYourStop() {
        val trip = tripOf(stops(3, departed = false), 3, now)
        assertEquals(TripPosition.AtStop(3), trip.position)
        assertFalse(trip.hasLeftYourStop)
        assertNull(formatStopsAway(trip, NbStrings))
    }

    @Test fun leftYourStop() {
        assertTrue(tripOf(stops(3), 3, now).hasLeftYourStop)
        assertEquals("Har gått fra stoppet ditt", formatStopsAway(tripOf(stops(3), 2, now), NbStrings))
    }

    @Test fun missingReportsAreSkipped() {
        val gap = stops(2).map { if (it.order == 1) it.copy(arrived = false, departed = false) else it }
        assertEquals(TripPosition.After(2), tripOf(gap, 4, now).position)
    }

    @Test fun notStartedAndUnknown() {
        assertEquals(TripPosition.NotStarted(now.plusSeconds(300)), tripOf(stops(-1, startsIn = 300), 3, now).position)
        assertEquals(TripPosition.Unknown, tripOf(stops(-1), 3, now).position)
        assertEquals(TripPosition.Unknown, tripOf(emptyList(), 3, now).position)
    }

    @Test fun finishedAndCancelled() {
        assertEquals(TripPosition.Finished, tripOf(stops(4, departed = false), 2, now).position)
        assertEquals(TripPosition.Cancelled, tripOf(stops(1).map { it.copy(cancelled = it.order == 3) }, 3, now).position)
    }

    @Test fun metroIsGroupedByDirection() {
        val groups = listOf(
            dep(TransportMode.Metro, 3, "Retning vest", "2"),
            dep(TransportMode.Metro, 1, "Retning øst", "1"),
            dep(TransportMode.Metro, 5, "Retning øst", "1"),
        ).groupedByMode(SanntidSettings())
        assertEquals(listOf("Retning øst", "Retning vest"), groups.single().sections.map { it.directionText })
        assertEquals("Retning øst  ·  spor 1", formatSectionHeading(groups[0].sections[0], TransportMode.Metro, NbStrings))
        assertEquals("Eastbound  ·  platform 1", formatSectionHeading(groups[0].sections[0], TransportMode.Metro, EnStrings))
    }

    @Test fun twoPlatformsForOneDirectionStayOnTheRows() {
        val section = listOf(
            dep(TransportMode.Rail, 1, "tog retning Drammen", "1"),
            dep(TransportMode.Rail, 2, "tog retning Drammen", "2"),
        ).groupedByMode(SanntidSettings()).single().sections.single()
        assertNull(section.platform)
        assertEquals("Retning Drammen", formatSectionHeading(section, TransportMode.Rail, NbStrings))
    }

    @Test fun settingsLimitTheList() {
        val many = (0L..19L).flatMap {
            listOf(dep(TransportMode.Bus, it, type = "inbound"), dep(TransportMode.Bus, it, type = "outbound"))
        } + dep(TransportMode.Tram, 4)
        val four = SanntidSettings(departuresPerDirection = 4, walkMinutes = 6, hiddenModes = setOf(TransportMode.Tram))
        val bus = many.groupedByMode(four).single()
        assertEquals(listOf(6L, 6L, 7L, 7L, 8L, 8L, 9L, 9L), bus.sections.single().departures.map { it.minutesToDeparture })
        assertTrue(many.groupedByMode(SanntidSettings(hiddenModes = TransportMode.entries.toSet())).isEmpty())
    }

    @Test fun sameMinuteIsSortedByClock() {
        val list = listOf(
            dep(TransportMode.Bus, 9, type = "outbound").copy(clock = "19:36"),
            dep(TransportMode.Bus, 9, type = "inbound").copy(clock = "19:35"),
        ).groupedByMode(SanntidSettings()).single().sections.single().departures
        assertEquals(listOf("19:35", "19:36"), list.map { it.clock })
    }

    @Test fun directionsOffIsOnePlainList() {
        val section = listOf(dep(TransportMode.Metro, 1, "Retning øst")).groupedByMode(SanntidSettings(showDirections = false))
            .single().sections.single()
        assertNull(formatSectionHeading(section, TransportMode.Metro, NbStrings))
    }

    @Test fun valuesStepAround() {
        assertEquals(4, SanntidSettings(departuresPerDirection = 12).nextDepartureCount().departuresPerDirection)
        assertEquals(0, SanntidSettings(walkMinutes = 15).nextWalk().walkMinutes)
    }
}
