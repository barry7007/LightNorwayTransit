package com.thelightphone.sanntid

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.rememberKeyboardOptions
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightFullscreenModal
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIconConfiguration
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextInputEditor
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

@InitialScreen
class SanntidHomeScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, SanntidViewModel>(sealedActivity) {

    override val viewModelClass: Class<SanntidViewModel>
        get() = SanntidViewModel::class.java

    override fun createViewModel(): SanntidViewModel = SanntidViewModel(lightContext.dataStore)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.uiState.collectAsState()
        val keyboardOptionsFlow = rememberKeyboardOptions()
        val session = state.editorSession
        val strings = state.strings
        val nearMe = rememberNearMeLocation(lightContext)

        LightTheme(colors = themeColors) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                when (val mode = state.mode) {
                    is SanntidScreenMode.Loading -> LoadingContent(strings)

                    is SanntidScreenMode.SearchInput -> {
                        val textState = remember(session) { TextFieldState("") }
                        LightTextInputEditor(
                            title = strings.searchStopTitle,
                            editorKey = session,
                            keyboardOptionsFlow = keyboardOptionsFlow,
                            state = textState,
                            onSubmit = viewModel::submitSearch,
                            onBack = viewModel::cancelSearch,
                            submitIcon = LightIcons.SEARCH,
                            leftBottomBarItem = rememberKeyboardToggleItem(),
                            showBackButton = state.canCancelSearch,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    is SanntidScreenMode.SearchResults -> {
                        SearchResultsContent(
                            query = mode.query,
                            results = mode.results,
                            onSelect = viewModel::selectStop,
                            onBack = viewModel::searchNewStop,
                            strings = strings,
                        )
                    }

                    is SanntidScreenMode.Departures -> {
                        DeparturesContent(
                            stop = mode.stop,
                            groups = mode.groups,
                            allHidden = mode.allHidden,
                            settings = state.settings,
                            isFavourite = state.favourites.any { it.id == mode.stop.id },
                            onOpenPicker = viewModel::openStopPicker,
                            onToggleFavourite = viewModel::toggleFavourite,
                            onRefresh = viewModel::refresh,
                            onSelectLine = viewModel::openLine,
                            strings = strings,
                        )
                    }

                    is SanntidScreenMode.LineDepartures -> {
                        val trip = mode.trip
                        if (mode.showTrip && trip != null) {
                            TripContent(
                                line = mode.line,
                                trip = trip,
                                onBack = viewModel::closeTrip,
                                onRefresh = viewModel::refresh,
                                strings = strings,
                            )
                        } else {
                            LineDeparturesContent(
                                mode = mode,
                                settings = state.settings,
                                onFollow = viewModel::follow,
                                onOpenTrip = viewModel::openTrip,
                                onBack = viewModel::closeLine,
                                onRefresh = viewModel::refresh,
                                strings = strings,
                            )
                        }
                    }

                    is SanntidScreenMode.Settings -> {
                        SettingsContent(
                            settings = state.settings,
                            language = state.language,
                            onChange = viewModel::changeSettings,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onBack = viewModel::openStopPicker,
                            strings = strings,
                        )
                    }

                    is SanntidScreenMode.StopPicker -> {
                        StopPickerContent(
                            favourites = state.favourites,
                            canGoBack = state.canCancelSearch,
                            onSelect = viewModel::selectStop,
                            onRemoveFavourite = viewModel::removeFavourite,
                            onSearch = viewModel::searchNewStop,
                            onBack = viewModel::closeStopPicker,
                            onNearMe = {
                                viewModel.loadNearby(
                                    hasPermission = {
                                        nearMe.hasPermission().also { if (!it) nearMe.requestPermission() }
                                    },
                                    coordinates = nearMe::coordinates,
                                )
                            },
                            onSettings = viewModel::openSettings,
                            strings = strings,
                        )
                    }

                    is SanntidScreenMode.NearbyResults -> {
                        NearbyResultsContent(
                            stops = mode.stops,
                            onSelect = viewModel::selectStop,
                            onBack = viewModel::openStopPicker,
                            strings = strings,
                        )
                    }
                }

                state.errorModal?.let { message ->
                    LightFullscreenModal(
                        message = message,
                        onClose = viewModel::dismissError,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingContent(strings: SanntidStrings) {
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            center = LightTopBarCenter.Text(strings.appTitle),
            modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
        )
        LightText(
            text = strings.loading,
            variant = LightTextVariant.Copy,
            modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp()),
        )
    }
}

@Composable
private fun SearchResultsContent(
    query: String,
    results: List<StopPlace>,
    onSelect: (StopPlace) -> Unit,
    onBack: () -> Unit,
    strings: SanntidStrings,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            leftButton = LightBarButton.LightIcon(
                icon = LightIcons.BACK,
                onClick = onBack,
                contentDescription = strings.backToSearch,
            ),
            center = LightTopBarCenter.Text("\"$query\""),
            modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
        )

        LightScrollView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 1f.gridUnitsAsDp()),
        ) {
            results.forEach { stop ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .lightClickable(onClick = { onSelect(stop) })
                        .padding(vertical = 0.75f.gridUnitsAsDp()),
                ) {
                    LightText(
                        text = stop.label,
                        variant = LightTextVariant.Heading,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StopPickerContent(
    favourites: List<StopPlace>,
    canGoBack: Boolean,
    onSelect: (StopPlace) -> Unit,
    onRemoveFavourite: (StopPlace) -> Unit,
    onSearch: () -> Unit,
    onNearMe: () -> Unit,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    strings: SanntidStrings,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            leftButton = if (canGoBack) {
                LightBarButton.LightIcon(
                    icon = LightIcons.BACK,
                    onClick = onBack,
                    contentDescription = strings.backToDepartures,
                )
            } else {
                null
            },
            center = LightTopBarCenter.Text(strings.changePlace),
            modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
        )

        LightScrollView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 1f.gridUnitsAsDp()),
        ) {
            if (favourites.isNotEmpty()) {
                LightText(
                    text = strings.favouritesHeading,
                    variant = LightTextVariant.Fine,
                    lighten = true,
                    modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
                )
                favourites.forEach { stop ->
                    FavouriteRow(
                        stop = stop,
                        onSelect = { onSelect(stop) },
                        onRemove = { onRemoveFavourite(stop) },
                        strings = strings,
                    )
                }
            }

            LightText(
                text = strings.findStopHeading,
                variant = LightTextVariant.Fine,
                lighten = true,
                modifier = Modifier.padding(top = 1f.gridUnitsAsDp(), bottom = 0.25f.gridUnitsAsDp()),
            )
            PickerAction(icon = LightIcons.CROSSHAIR, text = strings.nearMe, onClick = onNearMe)
            PickerAction(icon = LightIcons.SEARCH, text = strings.searchStopTitle, onClick = onSearch)

            PickerAction(icon = LightIcons.SETTINGS, text = strings.settings, onClick = onSettings)
        }
    }
}

@Composable
private fun FavouriteRow(
    stop: StopPlace,
    onSelect: () -> Unit,
    onRemove: () -> Unit,
    strings: SanntidStrings,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LightText(
            text = stop.name,
            variant = LightTextVariant.Heading,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .lightClickable(onClick = onSelect)
                .padding(vertical = 0.6f.gridUnitsAsDp()),
        )
        LightIcon(
            icon = LightIcons.STAR,
            contentDescription = strings.removeFavourite(stop.name),
            modifier = Modifier
                .lightClickable(onClick = onRemove)
                .padding(horizontal = 0.75f.gridUnitsAsDp(), vertical = 0.6f.gridUnitsAsDp()),
        )
    }
}

@Composable
private fun PickerAction(
    icon: LightIconConfiguration,
    text: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = onClick)
            .padding(vertical = 0.6f.gridUnitsAsDp()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LightIcon(
            icon = icon,
            contentDescription = null,
            modifier = Modifier.padding(end = 0.75f.gridUnitsAsDp()),
        )
        LightText(text = text, variant = LightTextVariant.Heading)
    }
}

@Composable
private fun NearbyResultsContent(
    stops: List<NearbyStop>,
    onSelect: (StopPlace) -> Unit,
    onBack: () -> Unit,
    strings: SanntidStrings,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            leftButton = LightBarButton.LightIcon(
                icon = LightIcons.BACK,
                onClick = onBack,
                contentDescription = strings.back,
            ),
            center = LightTopBarCenter.Text(strings.nearMe),
            modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
        )

        LightScrollView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 1f.gridUnitsAsDp()),
        ) {
            stops.forEach { nearby ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .lightClickable(onClick = { onSelect(nearby.stop) })
                        .padding(vertical = 0.6f.gridUnitsAsDp()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LightText(
                        text = nearby.stop.name,
                        variant = LightTextVariant.Heading,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    LightText(
                        text = nearby.distanceLabel(strings),
                        variant = LightTextVariant.Detail,
                        lighten = true,
                        modifier = Modifier.padding(horizontal = 0.75f.gridUnitsAsDp()),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeparturesContent(
    stop: StopPlace,
    groups: List<ModeGroup>,
    allHidden: Boolean,
    settings: SanntidSettings,
    isFavourite: Boolean,
    onOpenPicker: () -> Unit,
    onToggleFavourite: () -> Unit,
    onRefresh: () -> Unit,
    onSelectLine: (Departure) -> Unit,
    strings: SanntidStrings,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            center = LightTopBarCenter.Text(stop.name),
            modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
        )

        if (groups.isEmpty()) {
            LightText(
                text = if (allHidden) strings.allHidden else strings.noDepartures,
                variant = LightTextVariant.Copy,
                modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp()),
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth())
        } else {
            LightScrollView(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 1f.gridUnitsAsDp()),
            ) {
                if (settings.walkMinutes > 0) {
                    // Otherwise the missing first departures would look like an error.
                    LightText(
                        text = strings.fromMinutes(settings.walkMinutes),
                        variant = LightTextVariant.Fine,
                        lighten = true,
                        modifier = Modifier.padding(bottom = 0.5f.gridUnitsAsDp()),
                    )
                }
                groups.forEach { group ->
                    ModeSection(group, settings.showDirections, onSelectLine, strings)
                }
            }
        }

        LightBottomBar(
            items = listOf(
                LightBarButton.LightIcon(
                    icon = if (isFavourite) LightIcons.STAR else LightIcons.STAR_OUTLINE,
                    onClick = onToggleFavourite,
                    contentDescription = if (isFavourite) {
                        strings.removeFavourite(stop.name)
                    } else {
                        strings.addFavourite(stop.name)
                    },
                ),
                LightBarButton.Text(text = strings.changePlaceBar, onClick = onOpenPicker),
                LightBarButton.LightIcon(
                    icon = LightIcons.REFRESH,
                    onClick = onRefresh,
                    contentDescription = strings.refresh,
                ),
            ),
        )
    }
}

@Composable
private fun ModeSection(
    group: ModeGroup,
    showPlatforms: Boolean,
    onSelectLine: (Departure) -> Unit,
    strings: SanntidStrings,
) {
    Column(modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp())) {
        LightText(
            text = strings.modeLabel(group.mode),
            variant = LightTextVariant.Heading,
        )
        group.sections.forEach { section ->
            formatSectionHeading(section, group.mode, strings)?.let { heading ->
                LightText(
                    text = heading,
                    variant = LightTextVariant.Detail,
                    modifier = Modifier.padding(top = 0.5f.gridUnitsAsDp(), bottom = 0.1f.gridUnitsAsDp()),
                )
            }
            section.departures.forEach { departure ->
                DepartureRow(
                    departure = departure,
                    // Not repeated on every row when the heading already says it.
                    showPlatform = showPlatforms && section.platform == null,
                    strings = strings,
                    onClick = { onSelectLine(departure) },
                )
            }
        }
    }
}

@Composable
private fun DepartureRow(
    departure: Departure,
    showPlatform: Boolean,
    strings: SanntidStrings,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = onClick)
            .padding(vertical = 0.25f.gridUnitsAsDp()),
    ) {
        LightText(
            text = formatLineDestination(departure),
            variant = LightTextVariant.Copy,
        )
        LightText(
            text = formatDepartureDetail(departure, strings, showPlatform),
            variant = LightTextVariant.Detail,
            lighten = true,
        )
    }
}
