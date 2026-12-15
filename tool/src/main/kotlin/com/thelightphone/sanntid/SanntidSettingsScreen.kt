package com.thelightphone.sanntid

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.sanntid.lp3.BuildConfig
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

/** Every setting on one page. Switches flip, the others step to their next value when tapped. */
@Composable
internal fun SettingsContent(
    settings: SanntidSettings,
    language: AppLanguage,
    onChange: ((SanntidSettings) -> SanntidSettings) -> Unit,
    onToggleLanguage: () -> Unit,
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
            center = LightTopBarCenter.Text(strings.settings),
            modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
        )
        LightScrollView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 1f.gridUnitsAsDp()),
        ) {
            SwitchRow(strings.showDirections, settings.showDirections) {
                onChange { it.copy(showDirections = !it.showDirections) }
            }
            SwitchRow(strings.livePosition, settings.livePosition) {
                onChange { it.copy(livePosition = !it.livePosition) }
            }
            ValueRow(strings.departuresPerDirection, settings.departuresPerDirection.toString()) {
                onChange { it.nextDepartureCount() }
            }
            ValueRow(
                strings.walkTime,
                if (settings.walkMinutes == 0) strings.off else strings.minutes(settings.walkMinutes.toLong()),
            ) {
                onChange { it.nextWalk() }
            }
            ValueRow(strings.language, language.ownLabel, onToggleLanguage)

            LightText(
                text = strings.showModes,
                variant = LightTextVariant.Fine,
                lighten = true,
                modifier = Modifier.padding(top = 1f.gridUnitsAsDp(), bottom = 0.25f.gridUnitsAsDp()),
            )
            TransportMode.entries.forEach { mode ->
                SwitchRow(strings.modeLabel(mode), mode !in settings.hiddenModes) {
                    onChange { it.toggleMode(mode) }
                }
            }

            // Not interactive — it exists so a bug report can say which build it came from.
            ValueRow(strings.version, BuildConfig.VERSION_NAME)
            // Source credit asked for by Entur's open-data licence (NLOD).
            ValueRow(strings.data, "Entur (NLOD)")
        }
    }
}

@Composable
private fun SwitchRow(label: String, on: Boolean, onClick: () -> Unit) {
    SettingRow(label, onClick) {
        LightIcon(
            icon = if (on) LightIcons.TOGGLE_STATE_ON else LightIcons.TOGGLE_STATE_OFF,
            contentDescription = null,
            modifier = Modifier.padding(horizontal = 0.75f.gridUnitsAsDp()),
        )
    }
}

@Composable
private fun ValueRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    SettingRow(label, onClick) {
        LightText(
            text = value,
            variant = LightTextVariant.Detail,
            lighten = true,
            modifier = Modifier.padding(horizontal = 0.75f.gridUnitsAsDp()),
        )
    }
}

@Composable
private fun SettingRow(label: String, onClick: (() -> Unit)?, value: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.lightClickable(onClick = onClick) else it }
            .padding(vertical = 0.6f.gridUnitsAsDp()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LightText(text = label, variant = LightTextVariant.Copy, modifier = Modifier.weight(1f))
        value()
    }
}
