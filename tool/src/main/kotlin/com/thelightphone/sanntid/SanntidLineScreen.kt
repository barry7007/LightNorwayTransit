package com.thelightphone.sanntid

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

private const val STOP_ROW_UNITS = 2.2f
private const val TRACK_UNITS = 1.6f

/**
 * One line in one direction, hours ahead. With live position on, the tapped departure sits at
 * the top with where it is now, and tapping another one moves the status to that.
 */
@Composable
internal fun LineDeparturesContent(
    mode: SanntidScreenMode.LineDepartures,
    settings: SanntidSettings,
    onFollow: (Departure) -> Unit,
    onOpenTrip: () -> Unit,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    strings: SanntidStrings,
) {
    val follow = settings.livePosition && mode.followed.journeyId.isNotBlank()
    val departures = if (follow) {
        mode.departures.filter { it.journeyId != mode.followed.journeyId }
    } else {
        mode.departures
    }
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            leftButton = LightBarButton.LightIcon(
                icon = LightIcons.BACK,
                onClick = onBack,
                contentDescription = strings.backToDepartures,
            ),
            center = LightTopBarCenter.Text(formatLineDestination(mode.line)),
            modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
        )
        LightScrollView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 1f.gridUnitsAsDp()),
        ) {
            if (follow) {
                FollowedDeparture(mode, settings, onOpenTrip, strings)
                if (departures.isNotEmpty()) {
                    LightText(
                        text = strings.moreDepartures,
                        variant = LightTextVariant.Fine,
                        lighten = true,
                        modifier = Modifier.padding(top = 1f.gridUnitsAsDp(), bottom = 0.25f.gridUnitsAsDp()),
                    )
                }
            } else if (departures.isEmpty()) {
                LightText(text = strings.noDepartures, variant = LightTextVariant.Copy)
            }
            departures.forEach { departure ->
                LightText(
                    text = formatDepartureDetail(departure, strings),
                    variant = LightTextVariant.Copy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { if (follow) it.lightClickable(onClick = { onFollow(departure) }) else it }
                        .padding(vertical = 0.4f.gridUnitsAsDp()),
                )
            }
        }
        RefreshBar(onRefresh, strings)
    }
}

@Composable
private fun FollowedDeparture(
    mode: SanntidScreenMode.LineDepartures,
    settings: SanntidSettings,
    onOpenTrip: () -> Unit,
    strings: SanntidStrings,
) {
    val trip = mode.trip
    val canOpen = trip != null && trip.stops.isNotEmpty()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (canOpen) it.lightClickable(onClick = onOpenTrip) else it }
            .padding(vertical = 0.25f.gridUnitsAsDp()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            LightText(
                // Once it has left, "now" would be wrong: the clock alone stays true.
                text = if (trip?.hasLeftYourStop == true) {
                    formatDepartureTime(mode.followed, strings)
                } else {
                    formatDepartureDetail(mode.followed, strings, showPlatform = settings.showDirections)
                },
                variant = LightTextVariant.Copy,
            )
            LightText(
                text = when {
                    trip != null -> formatTripPosition(trip, strings)
                    mode.tripFailed -> strings.noLivePosition
                    else -> strings.loadingPosition
                },
                variant = LightTextVariant.Copy,
            )
            trip?.let { formatStopsAway(it, strings) }?.let {
                LightText(text = it, variant = LightTextVariant.Detail, lighten = true)
            }
        }
        if (canOpen) {
            LightIcon(
                icon = LightIcons.ARROW_RIGHT,
                contentDescription = null,
                modifier = Modifier.padding(horizontal = 0.5f.gridUnitsAsDp()),
            )
        }
    }
}

/**
 * The whole line as a straight one, top to bottom, with the vehicle between its last and next
 * stop. Stops long passed are counted rather than listed, so the vehicle is in view at once.
 */
@Composable
internal fun TripContent(
    line: Departure,
    trip: Trip,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    strings: SanntidStrings,
) {
    val last = trip.position.lastIndex
    val first = (last - 1).coerceAtLeast(0)
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            leftButton = LightBarButton.LightIcon(
                icon = LightIcons.BACK,
                onClick = onBack,
                contentDescription = strings.back,
            ),
            center = LightTopBarCenter.Text(formatLineDestination(line)),
            modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
        )
        LightScrollView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 1f.gridUnitsAsDp()),
        ) {
            if (last < 0) {
                LightText(
                    text = formatTripPosition(trip, strings),
                    variant = LightTextVariant.Detail,
                    lighten = true,
                    modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
                )
            }
            if (first > 0) {
                TrackRow(lineAbove = false, lineBelow = true, marker = Marker.None) {
                    LightText(
                        text = strings.earlierStops(first),
                        variant = LightTextVariant.Detail,
                        lighten = true,
                    )
                }
            }
            for (index in first..trip.stops.lastIndex) {
                val stop = trip.stops[index]
                val here = (trip.position as? TripPosition.AtStop)?.index == index
                TrackRow(
                    lineAbove = index > 0,
                    lineBelow = index < trip.stops.lastIndex,
                    marker = when {
                        here -> Marker.Vehicle
                        index <= last -> Marker.Passed
                        else -> Marker.Ahead
                    },
                ) {
                    LightText(
                        text = stop.name,
                        variant = LightTextVariant.Copy,
                        lighten = index <= last && !here,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val time = stop.expected?.let { (if (stop.realtime) "" else "~") + osloClock(it) }
                    val notes = listOfNotNull(
                        strings.yourStop.takeIf { index == trip.yourIndex },
                        strings.aboutHere.takeIf { here && index != trip.yourIndex },
                        strings.cancelled.takeIf { stop.cancelled },
                        time,
                    )
                    LightText(
                        text = notes.joinToString("  ·  "),
                        variant = LightTextVariant.Detail,
                        // Your stop stands out from the grey times around it.
                        lighten = index != trip.yourIndex,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 0.75f.gridUnitsAsDp()),
                    )
                }
                if ((trip.position as? TripPosition.After)?.index == index) {
                    TrackRow(lineAbove = true, lineBelow = true, marker = Marker.Vehicle) {
                        LightText(text = strings.aboutHere, variant = LightTextVariant.Detail)
                    }
                }
            }
        }
        RefreshBar(onRefresh, strings)
    }
}

private enum class Marker { None, Passed, Ahead, Vehicle }

/** A row with its piece of the line drawn down the left side. */
@Composable
private fun TrackRow(
    lineAbove: Boolean,
    lineBelow: Boolean,
    marker: Marker,
    content: @Composable RowScope.() -> Unit,
) {
    val colour = LightThemeTokens.colors.content
    val background = LightThemeTokens.colors.background
    Row(
        modifier = Modifier.fillMaxWidth().height(STOP_ROW_UNITS.gridUnitsAsDp()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(TRACK_UNITS.gridUnitsAsDp())
                .fillMaxHeight()
                .drawBehind {
                    val unit = size.width / TRACK_UNITS
                    val x = unit * 0.5f
                    val middle = Offset(x, size.height / 2)
                    val stroke = unit * 0.08f
                    if (lineAbove) drawLine(colour, Offset(x, 0f), middle, stroke)
                    if (lineBelow) drawLine(colour, middle, Offset(x, size.height), stroke)
                    when (marker) {
                        Marker.None -> Unit
                        Marker.Passed -> drawCircle(colour, unit * 0.14f, middle)
                        Marker.Ahead -> {
                            drawCircle(background, unit * 0.24f, middle)
                            drawCircle(colour, unit * 0.24f, middle, style = Stroke(stroke))
                        }
                        Marker.Vehicle -> drawCircle(colour, unit * 0.42f, middle)
                    }
                },
        )
        content()
    }
}

@Composable
private fun RefreshBar(onRefresh: () -> Unit, strings: SanntidStrings) {
    LightBottomBar(
        items = listOf(
            LightBarButton.LightIcon(
                icon = LightIcons.REFRESH,
                onClick = onRefresh,
                contentDescription = strings.refresh,
            ),
        ),
    )
}
