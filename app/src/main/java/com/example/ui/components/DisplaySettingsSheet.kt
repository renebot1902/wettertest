package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ViewDisplaySettings
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MistSilver
import com.example.ui.theme.RainAqua
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.SunGold

@Composable
fun ExtrasControlStrip(
    viewSettings: ViewDisplaySettings,
    onToggleExpandAll: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allOpen = (viewSettings.activeProCount == 0 || viewSettings.proExpanded) &&
        (!viewSettings.showDetails || viewSettings.detailsExpanded)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xC20D1C34),
        border = BorderStroke(1.dp, RainAqua.copy(alpha = 0.34f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Weitere Wetter-Tools & Detail-Grafiken",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = FrostWhite
                )
                Text(
                    text = "Kompakt eingeklappt für schnelles Scrollen · jederzeit anpassbar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistSilver
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onToggleExpandAll)
                        .testTag("toggle_expand_all_button"),
                    shape = CircleShape,
                    color = Color(0x1FFFFFFF),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (allOpen) "Alle einklappen" else "Alle ausklappen",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFDBEAFE),
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSettings)
                        .testTag("open_settings_inline_button"),
                    shape = CircleShape,
                    color = RainAqua.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, RainAqua.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = SunGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_button_full),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = FrostWhite,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CollapsibleSectionDrawer(
    title: String,
    subtitle: String,
    expanded: Boolean,
    testTagPrefix: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onToggle)
                .testTag("${testTagPrefix}_drawer_toggle"),
            shape = RoundedCornerShape(22.dp),
            color = if (expanded) Color(0xD9122946) else Color(0xBF10203A),
            border = BorderStroke(
                1.dp,
                if (expanded) RainAqua.copy(alpha = 0.55f) else GlassBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = FrostWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MistSilver,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = RainAqua.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, RainAqua.copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (expanded) {
                                stringResource(R.string.drawer_collapse)
                            } else {
                                stringResource(R.string.drawer_expand)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFFBAE6FD)
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color(0xFFBAE6FD),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            content()
        }
    }
}

@Composable
fun DisplaySettingsSheet(
    settings: ViewDisplaySettings,
    useFahrenheit: Boolean,
    onSelectCompactPreset: () -> Unit,
    onSelectFullPreset: () -> Unit,
    onUpdateSettings: ((ViewDisplaySettings) -> ViewDisplaySettings) -> Unit,
    onOpenAlerts: () -> Unit,
    onToggleUnit: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8020712))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .heightIn(max = 720.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
                .testTag("display_settings_sheet"),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xF50B1628),
            border = BorderStroke(1.dp, RainAqua.copy(alpha = 0.36f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF10223E), SkyObsidian)
                        )
                    )
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = SunGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = FrostWhite
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_settings),
                            tint = FrostWhite
                        )
                    }
                }

                // Quick presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionLabel("Schnell-Modus (Seitenlänge)")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PresetCardButton(
                            title = "Kompakt",
                            subtitle = "4 Kern-Karten oben, Extras per Tipp aufklappbar",
                            selected = settings.isCompactPreset,
                            testTag = "preset_compact_button",
                            onClick = onSelectCompactPreset,
                            modifier = Modifier.weight(1f)
                        )
                        PresetCardButton(
                            title = "Alles offen",
                            subtitle = "Alle Pro-Extras & Grafiken direkt sichtbar",
                            selected = settings.isFullPreset,
                            testTag = "preset_full_button",
                            onClick = onSelectFullPreset,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Startup drawer defaults
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionLabel("Beim Start automatisch aufgeklappt")
                    SettingsToggleRow(
                        title = "Pro-Extras aufgeklappt",
                        subtitle = "Strecke, Orte, Trockene Lücke, Eis-Check & Sterne",
                        checked = settings.proExpanded,
                        testTag = "switch_pro_expanded",
                        onCheckedChange = { on -> onUpdateSettings { it.copy(proExpanded = on) } }
                    )
                    SettingsToggleRow(
                        title = "Detail-Grafiken aufgeklappt",
                        subtitle = "Wind, Sonne, UV-Index, Feuchte & Luftdruck",
                        checked = settings.detailsExpanded,
                        testTag = "switch_details_expanded",
                        onCheckedChange = { on -> onUpdateSettings { it.copy(detailsExpanded = on) } }
                    )
                }

                // Individual modules
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionLabel("Einzelne Module ein- oder ausblenden")
                    SettingsToggleRow(
                        title = "Strecken-Wetter (Start → Ziel)",
                        subtitle = "Wetter-Check entlang deiner Fahrtstrecke",
                        checked = settings.showRoute,
                        testTag = "switch_mod_route",
                        onCheckedChange = { on -> onUpdateSettings { it.copy(showRoute = on) } }
                    )
                    SettingsToggleRow(
                        title = "Gespeicherte Orte & Wochenende",
                        subtitle = "Bis zu 8 Orte merken & direkt vergleichen",
                        checked = settings.showFavorites,
                        testTag = "switch_mod_favorites",
                        onCheckedChange = { on -> onUpdateSettings { it.copy(showFavorites = on) } }
                    )
                    SettingsToggleRow(
                        title = "Beste trockene Lücke & Outfit",
                        subtitle = "Ideales Zeitfenster für Gassi & Sport",
                        checked = settings.showDryWindow,
                        testTag = "switch_mod_dry",
                        onCheckedChange = { on -> onUpdateSettings { it.copy(showDryWindow = on) } }
                    )
                    SettingsToggleRow(
                        title = "Auto-Eiskratz & Biowetter",
                        subtitle = "Morgenfrost-Warnung & Luftdruck-Kopfweh-Check",
                        checked = settings.showIceBio,
                        testTag = "switch_mod_ice_bio",
                        onCheckedChange = { on -> onUpdateSettings { it.copy(showIceBio = on) } }
                    )
                    SettingsToggleRow(
                        title = "Prognose-Sicherheit & Schneegrenze",
                        subtitle = "Modell-Vergleich (ICON / ECMWF / GeoSphere)",
                        checked = settings.showConfidence,
                        testTag = "switch_mod_confidence",
                        onCheckedChange = { on -> onUpdateSettings { it.copy(showConfidence = on) } }
                    )
                    SettingsToggleRow(
                        title = "Luftqualität & Pollen-Radar",
                        subtitle = "Feinstaub, Birke, Gräser & Erle live",
                        checked = settings.showAirQuality,
                        testTag = "switch_mod_air",
                        onCheckedChange = { on -> onUpdateSettings { it.copy(showAirQuality = on) } }
                    )
                    SettingsToggleRow(
                        title = "Goldene Stunde, Sterne & Zeitreise",
                        subtitle = "Fotolicht, Sternenhimmel & Heute vor 1 Jahr",
                        checked = settings.showSkyHistory,
                        testTag = "switch_mod_sky",
                        onCheckedChange = { on -> onUpdateSettings { it.copy(showSkyHistory = on) } }
                    )
                    SettingsToggleRow(
                        title = "Detail-Grafiken (Wind, Sonne, UV)",
                        subtitle = "Kompletter Grafik-Bereich unter den Pro-Extras",
                        checked = settings.showDetails,
                        testTag = "switch_mod_details",
                        onCheckedChange = { on -> onUpdateSettings { it.copy(showDetails = on) } }
                    )
                }

                // Quick actions
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionLabel("Weitere Einstellungen")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onDismiss()
                                    onOpenAlerts()
                                }
                                .testTag("settings_open_alerts_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0x1FFFFFFF),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = AuroraMint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Wetter-Alarme",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = FrostWhite,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onToggleUnit)
                                .testTag("settings_toggle_unit_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0x1FFFFFFF),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Thermostat,
                                    contentDescription = null,
                                    tint = SunGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (useFahrenheit) "Einheit: °F" else "Einheit: °C",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = FrostWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = Color(0xFF7DD3FC)
    )
}

@Composable
private fun PresetCardButton(
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) RainAqua.copy(alpha = 0.22f) else Color(0x14FFFFFF),
        border = BorderStroke(
            1.2.dp,
            if (selected) RainAqua.copy(alpha = 0.8f) else GlassBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = FrostWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MistSilver
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0x12FFFFFF),
        border = BorderStroke(1.dp, Color(0x1FFFFFFF))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = FrostWhite
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MistSilver
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = FrostWhite,
                    checkedTrackColor = RainAqua,
                    uncheckedThumbColor = MistSilver,
                    uncheckedTrackColor = Color(0x33FFFFFF)
                )
            )
        }
    }
}
