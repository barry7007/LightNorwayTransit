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
        Departure(mode, "1", "L", "D", "12:00", min, true, false, 0, platform, direction, type)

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

    @Test fun metroIsOneListByTimeWithTheTrackLast() {
        val deps = listOf(
            dep(TransportMode.Metro, 3, "Retning vest", "2"),
            dep(TransportMode.Metro, 1, "Retning øst", "1").copy(delayMinutes = 1),
        ).groupedByMode(SanntidSettings()).single().departures
        assertEquals(listOf(1L, 3L), deps.map { it.minutesToDeparture })
        assertEquals("12:00  ·  1 min  ·  +1 min forsinket  ·  spor 1", formatDepartureDetail(deps[0], NbStrings, showPlatform = true))
        assertEquals("12:00  ·  1 min  ·  +1 min", formatDepartureDetail(deps[0], NbStrings, shortDelay = true))
    }

    @Test fun metroCapCountsPlatformDirections() {
        val deps = (0L..9L).flatMap { listOf(dep(TransportMode.Metro, it, "Retning øst"), dep(TransportMode.Metro, it, "Retning vest")) }
        val shown = deps.groupedByMode(SanntidSettings(departuresPerDirection = 4)).single().departures
        assertEquals(mapOf<String?, Int>("Retning øst" to 4, "Retning vest" to 4), shown.groupingBy { it.directionText }.eachCount())
    }

    @Test fun settingsLimitTheList() {
        val many = (0L..19L).flatMap {
            listOf(dep(TransportMode.Bus, it, type = "inbound"), dep(TransportMode.Bus, it, type = "outbound"))
        } + dep(TransportMode.Tram, 4)
        val four = SanntidSettings(departuresPerDirection = 4, walkMinutes = 6, hiddenModes = setOf(TransportMode.Tram))
        val bus = many.groupedByMode(four).single()
        assertEquals(listOf(6L, 6L, 7L, 7L, 8L, 8L, 9L, 9L), bus.departures.map { it.minutesToDeparture })
        assertTrue(many.groupedByMode(SanntidSettings(hiddenModes = TransportMode.entries.toSet())).isEmpty())
    }

    @Test fun sameMinuteIsSortedByClock() {
        val list = listOf(
            dep(TransportMode.Bus, 9, type = "outbound").copy(clock = "19:36"),
            dep(TransportMode.Bus, 9, type = "inbound").copy(clock = "19:35"),
        ).groupedByMode(SanntidSettings()).single().departures
        assertEquals(listOf("19:35", "19:36"), list.map { it.clock })
    }

    @Test fun noticeFollowsTheLanguage() {
        val notice = ServiceNotice(
            summary = listOf(NoticeText("no", "Færre vogner"), NoticeText("en", "Fewer carriages")),
            description = listOf(NoticeText("no", "Kort tog."), NoticeText("en", "Short train.")),
            advice = listOf(NoticeText(null, "")),
        )
        assertEquals(listOf("Færre vogner", "Kort tog."), notice.paragraphs(AppLanguage.NB))
        assertEquals(listOf("Fewer carriages", "Short train."), notice.paragraphs(AppLanguage.EN))
    }

    @Test fun noticeFallsBackAndDropsRepeats() {
        val text = listOf(NoticeText("no", "Innstilt"))
        assertEquals(listOf("Innstilt"), ServiceNotice(text, text).paragraphs(AppLanguage.EN))
        assertTrue(ServiceNotice(emptyList()).paragraphs(AppLanguage.NB).isEmpty())
    }

    @Test fun flagOnlyWithNotices() {
        val plain = dep(TransportMode.Rail, 3)
        assertFalse(SITUATION_FLAG in formatDepartureDetail(plain, NbStrings))
        val flagged = plain.copy(notices = listOf(ServiceNotice(listOf(NoticeText("no", "Innstilt")))))
        assertTrue(formatDepartureDetail(flagged, NbStrings).endsWith(SITUATION_FLAG))
    }
}
