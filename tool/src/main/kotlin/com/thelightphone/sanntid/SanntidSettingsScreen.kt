package com.thelightphone.sanntid

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.sanntid.lp3.BuildConfig
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

/** The list of settings, or the page of options for the one that is open. */
@Composable
internal fun SettingsContent(
    choice: SettingChoice?,
    settings: SanntidSettings,
    language: AppLanguage,
    onChange: ((SanntidSettings) -> SanntidSettings) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onOpen: (SettingChoice?) -> Unit,
    onBack: () -> Unit,
    strings: SanntidStrings,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            leftButton = LightBarButton.LightIcon(
                icon = LightIcons.BACK,
                onClick = { if (choice == null) onBack() else onOpen(null) },
                contentDescription = strings.back,
            ),
            center = LightTopBarCenter.Text(if (choice == null) strings.settings else choiceTitle(choice, strings)),
            modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
        )
        // Keyed, so a page of options never opens scrolled to where the list was.
        key(choice) {
            LightScrollView(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 1f.gridUnitsAsDp()),
            ) {
                if (choice == null) {
                    SettingChoice.entries.forEach {
                        SettingRow(choiceTitle(it, strings), choiceValue(it, settings, language, strings)) { onOpen(it) }
                    }
                    // Not interactive — it exists so a bug report can say which build it came from.
                    SettingRow(strings.version, BuildConfig.VERSION_NAME)
                    // Source credit asked for by Entur's open-data licence (NLOD).
                    SettingRow(strings.data, "Entur (NLOD)")
                } else {
                    Options(choice, settings, language, onChange, onSetLanguage, onDone = { onOpen(null) }, strings)
                }
            }
        }
    }
}

/** Picking an option goes back to the list, except for transport, where several can be ticked. */
@Composable
private fun Options(
    choice: SettingChoice,
    settings: SanntidSettings,
    language: AppLanguage,
    onChange: ((SanntidSettings) -> SanntidSettings) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onDone: () -> Unit,
    strings: SanntidStrings,
) {
    fun pick(change: (SanntidSettings) -> SanntidSettings) {
        onChange(change)
        onDone()
    }
    when (choice) {
        SettingChoice.Platforms -> listOf(true, false).forEach { on ->
            OptionRow(if (on) strings.show else strings.hide, settings.showPlatforms == on) {
                pick { it.copy(showPlatforms = on) }
            }
        }
        SettingChoice.LivePosition -> {
            Explanation(strings.livePositionDetail)
            listOf(true, false).forEach { on ->
                OptionRow(if (on) strings.on else strings.off, settings.livePosition == on) {
                    pick { it.copy(livePosition = on) }
                }
            }
        }
        SettingChoice.Departures -> SanntidSettings.DEPARTURE_COUNTS.forEach { count ->
            OptionRow(count.toString(), settings.departuresPerDirection == count) {
                pick { it.copy(departuresPerDirection = count) }
            }
        }
        SettingChoice.WalkTime -> {
            Explanation(strings.walkTimeDetail)
            SanntidSettings.WALK_MINUTES.forEach { minutes ->
                OptionRow(walkLabel(minutes, strings), settings.walkMinutes == minutes) {
                    pick { it.copy(walkMinutes = minutes) }
                }
            }
        }
        SettingChoice.Language -> AppLanguage.entries.forEach { option ->
            OptionRow(option.ownLabel, option == language) {
                onSetLanguage(option)
                onDone()
            }
        }
        SettingChoice.Modes -> TransportMode.entries.forEach { mode ->
            OptionRow(strings.modeLabel(mode), mode !in settings.hiddenModes) {
                onChange { it.toggleMode(mode) }
            }
        }
    }
}

private fun choiceTitle(choice: SettingChoice, strings: SanntidStrings): String = when (choice) {
    SettingChoice.Platforms -> strings.showPlatforms
    SettingChoice.LivePosition -> strings.livePosition
    SettingChoice.Departures -> strings.departuresPerDirection
    SettingChoice.WalkTime -> strings.walkTime
    SettingChoice.Language -> strings.language
    SettingChoice.Modes -> strings.showModes
}

private fun choiceValue(
    choice: SettingChoice,
    settings: SanntidSettings,
    language: AppLanguage,
    strings: SanntidStrings,
): String = when (choice) {
    SettingChoice.Platforms -> if (settings.showPlatforms) strings.show else strings.hide
    SettingChoice.LivePosition -> if (settings.livePosition) strings.on else strings.off
    SettingChoice.Departures -> settings.departuresPerDirection.toString()
    SettingChoice.WalkTime -> walkLabel(settings.walkMinutes, strings)
    SettingChoice.Language -> language.ownLabel
    SettingChoice.Modes -> {
        val all = TransportMode.entries.size
        val shown = all - settings.hiddenModes.size
        if (shown == all) strings.allModes else strings.someModes(shown, all)
    }
}

private fun walkLabel(minutes: Int, strings: SanntidStrings): String =
    if (minutes == 0) strings.off else strings.minutes(minutes.toLong())

@Composable
private fun Explanation(text: String) {
    LightText(
        text = text,
        variant = LightTextVariant.Detail,
        lighten = true,
        modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
    )
}

@Composable
private fun OptionRow(title: String, selected: Boolean, onPick: () -> Unit) {
    LightText(
        text = if (selected) "$title  ✓" else title,
        variant = LightTextVariant.Heading,
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = onPick)
            .padding(vertical = 0.6f.gridUnitsAsDp()),
    )
}

@Composable
private fun SettingRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.lightClickable(onClick = onClick) else it }
            .padding(vertical = 0.6f.gridUnitsAsDp()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LightText(text = label, variant = LightTextVariant.Copy, modifier = Modifier.weight(1f))
        LightText(
            text = value,
            variant = LightTextVariant.Detail,
            lighten = true,
            modifier = Modifier.padding(horizontal = 0.75f.gridUnitsAsDp()),
        )
    }
}
