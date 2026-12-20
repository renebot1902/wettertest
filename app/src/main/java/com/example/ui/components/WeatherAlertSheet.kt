package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HazardType
import com.example.data.model.UpcomingHazard
import com.example.data.model.WeatherAlertSettings
import com.example.data.model.WeatherAlertSound
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LocalAtmosphereColors
import com.example.ui.theme.MistSilver
import com.example.ui.theme.RainAqua
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.SnowIce
import com.example.ui.theme.SunGold

@Composable
fun UpcomingHazardBanner(
    hazard: UpcomingHazard,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCold = hazard.type == HazardType.BLACK_ICE || hazard.type == HazardType.SNOW
    val borderColor = if (isCold) Color(0x997DD3FC) else Color(0x99FFB547)
    val bgBrush = if (isCold) {
        Brush.horizontalGradient(listOf(Color(0x4038BDF8), Color(0x36A78BFA)))
    } else {
        Brush.horizontalGradient(listOf(Color(0x40FF6B6B), Color(0x36FFB547)))
    }
    val icon = when (hazard.type) {
        HazardType.RAIN -> Icons.Rounded.WaterDrop
        HazardType.SNOW -> Icons.Rounded.AcUnit
        HazardType.BLACK_ICE -> Icons.Rounded.Warning
        HazardType.STORM -> Icons.Rounded.Thunderstorm
    }
    val tint = if (isCold) SnowIce else SunGold

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSettings)
            .testTag("upcoming_hazard_banner"),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0x55081224)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .padding(9.dp)
                        .size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hazard.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = FrostWhite
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = hazard.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE2EEFF)
                )
            }
        }
    }
}

@Composable
fun PushOnboardingBanner(
    onEnablePush: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("push_onboarding_banner"),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0x3834D399), Color(0x2838BDF8))
                    )
                )
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0x55081224)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = AuroraMint,
                    modifier = Modifier
                        .padding(9.dp)
                        .size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.alerts_push_banner_title),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = FrostWhite
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.alerts_push_banner_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD7ECFF)
                )
            }
            Button(
                onClick = onEnablePush,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuroraMint,
                    contentColor = SkyObsidian
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("push_onboarding_enable_button")
            ) {
                Text(
                    text = stringResource(R.string.alerts_push_banner_cta),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("push_onboarding_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_dismiss_push_banner),
                    tint = MistSilver
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherAlertSheet(
    settings: WeatherAlertSettings,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onToggleRain: () -> Unit,
    onToggleSnow: () -> Unit,
    onToggleBlackIce: () -> Unit,
    onToggleStorm: () -> Unit,
    onToggleMorningBriefing: () -> Unit,
    onToggleBackgroundCheck: () -> Unit,
    onSelectCheckInterval: (Int) -> Unit,
    onToggleQuietHours: () -> Unit,
    onSelectLeadMinutes: (Int) -> Unit,
    onSelectThreshold: (Int) -> Unit,
    onSelectSound: (WeatherAlertSound) -> Unit,
    onPreviewSound: (WeatherAlertSound) -> Unit,
    onSendTestAlert: () -> Unit,
    onRunBackgroundCheckNow: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val atmosphere = LocalAtmosphereColors.current
    val intervalOptions = listOf(
        15 to "15 Min",
        30 to "30 Min",
        60 to "60 Min"
    )
    val leadOptions = listOf(
        30 to "30 Min",
        60 to "1 Std",
        120 to "2 Std",
        180 to "3 Std",
        360 to "6 Std"
    )
    val thresholdOptions = listOf(
        25 to "Früh (25%)",
        45 to "Normal (45%)",
        65 to "Sicher (65%)"
    )
    val lastCheckFormatted = if (settings.lastBackgroundCheckEpochMs > 0L) {
        SimpleDateFormat("HH:mm", Locale.GERMAN).format(Date(settings.lastBackgroundCheckEpochMs))
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8030812))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .clickable(enabled = false, onClick = {})
                .testTag("weather_alert_sheet"),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xF50C1A33),
            border = BorderStroke(1.dp, GlassBorder),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = atmosphere.accentPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.alerts_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = FrostWhite
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_alerts_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_search),
                            tint = MistSilver
                        )
                    }
                }

                // Push Permission & Background Status Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (hasNotificationPermission) Color(0x2234D399) else Color(0x22FFB547),
                    border = BorderStroke(
                        1.dp,
                        if (hasNotificationPermission) Color(0x5534D399) else Color(0x66FFB547)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (hasNotificationPermission) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.NotificationsActive
                                },
                                contentDescription = null,
                                tint = if (hasNotificationPermission) AuroraMint else SunGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(
                                        if (hasNotificationPermission) R.string.alerts_push_active
                                        else R.string.alerts_enable_push
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = FrostWhite
                                )
                                if (hasNotificationPermission) {
                                    Text(
                                        text = if (settings.backgroundCheckEnabled && settings.anyEnabled) {
                                            stringResource(
                                                R.string.alerts_bg_active_subtitle,
                                                settings.checkIntervalMinutes
                                            )
                                        } else {
                                            stringResource(R.string.alerts_bg_paused_subtitle)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MistSilver
                                    )
                                    if (lastCheckFormatted != null) {
                                        Text(
                                            text = stringResource(R.string.alerts_last_check_label, lastCheckFormatted),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AuroraMint
                                        )
                                    }
                                }
                            }
                        }
                        if (!hasNotificationPermission) {
                            Button(
                                onClick = onRequestNotificationPermission,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AuroraMint,
                                    contentColor = SkyObsidian
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("enable_push_permission_button")
                            ) {
                                Text("Erlauben", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Hazard Toggles (2x2 Grid)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.alerts_section_hazards),
                        style = MaterialTheme.typography.labelMedium,
                        color = MistSilver
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HazardToggleTile(
                            title = "Regen-Alarm",
                            subtitle = "Regen & Schauer",
                            icon = Icons.Rounded.WaterDrop,
                            active = settings.rainEnabled,
                            accent = RainAqua,
                            onClick = onToggleRain,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_rain_alert")
                        )
                        HazardToggleTile(
                            title = "Schnee-Alarm",
                            subtitle = "Schneefall",
                            icon = Icons.Rounded.AcUnit,
                            active = settings.snowEnabled,
                            accent = SnowIce,
                            onClick = onToggleSnow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_snow_alert")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HazardToggleTile(
                            title = "Glatteis-Alarm",
                            subtitle = "Gefr. Regen & Frost",
                            icon = Icons.Rounded.Warning,
                            active = settings.blackIceEnabled,
                            accent = Color(0xFF7DD3FC),
                            onClick = onToggleBlackIce,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_ice_alert")
                        )
                        HazardToggleTile(
                            title = "Sturm & Gewitter",
                            subtitle = "Böen ab 55 km/h",
                            icon = Icons.Rounded.Thunderstorm,
                            active = settings.stormEnabled,
                            accent = SunGold,
                            onClick = onToggleStorm,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_storm_alert")
                        )
                    }
                    // Full-width Morning Briefing + Eiskratz Toggle
                    HazardToggleTile(
                        title = stringResource(R.string.alerts_morning_title),
                        subtitle = stringResource(R.string.alerts_morning_subtitle),
                        icon = Icons.Rounded.WbSunny,
                        active = settings.morningBriefingEnabled,
                        accent = AuroraMint,
                        onClick = onToggleMorningBriefing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_morning_briefing")
                    )
                }

                // Background Schedule & Quiet Hours
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.alerts_section_bg_schedule),
                        style = MaterialTheme.typography.labelMedium,
                        color = MistSilver
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x14FFFFFF),
                        border = BorderStroke(1.dp, Color(0x28FFFFFF))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = if (settings.backgroundCheckEnabled) AuroraMint else MistSilver,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Automatisch im Hintergrund prüfen",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = FrostWhite
                                        )
                                        Text(
                                            text = "Läuft zuverlässig auch bei geschlossener App",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MistSilver
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.backgroundCheckEnabled,
                                    onCheckedChange = { onToggleBackgroundCheck() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = SkyObsidian,
                                        checkedTrackColor = AuroraMint
                                    ),
                                    modifier = Modifier.testTag("toggle_bg_check_switch")
                                )
                            }

                            if (settings.backgroundCheckEnabled) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    intervalOptions.forEach { (mins, label) ->
                                        ChoiceChipPill(
                                            label = label,
                                            selected = settings.checkIntervalMinutes == mins,
                                            accent = AuroraMint,
                                            onClick = { onSelectCheckInterval(mins) },
                                            testTagName = "interval_chip_$mins"
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = null,
                                        tint = if (settings.quietHoursEnabled) Color(0xFFC4B5FD) else MistSilver,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = stringResource(R.string.alerts_quiet_title),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = FrostWhite
                                        )
                                        Text(
                                            text = stringResource(R.string.alerts_quiet_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MistSilver
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.quietHoursEnabled,
                                    onCheckedChange = { onToggleQuietHours() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = SkyObsidian,
                                        checkedTrackColor = Color(0xFFC4B5FD)
                                    ),
                                    modifier = Modifier.testTag("toggle_quiet_hours_switch")
                                )
                            }
                        }
                    }
                }

                // Lead Time Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.alerts_section_lead_time),
                        style = MaterialTheme.typography.labelMedium,
                        color = MistSilver
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        leadOptions.forEach { (minutes, label) ->
                            val selected = settings.leadMinutes == minutes
                            ChoiceChipPill(
                                label = label,
                                selected = selected,
                                accent = atmosphere.accentPrimary,
                                onClick = { onSelectLeadMinutes(minutes) },
                                testTagName = "lead_chip_$minutes"
                            )
                        }
                    }
                }

                // Sensitivity Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.alerts_section_threshold),
                        style = MaterialTheme.typography.labelMedium,
                        color = MistSilver
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        thresholdOptions.forEach { (pct, label) ->
                            val selected = settings.thresholdPercent == pct
                            ChoiceChipPill(
                                label = label,
                                selected = selected,
                                accent = atmosphere.accentPrimary,
                                onClick = { onSelectThreshold(pct) },
                                testTagName = "threshold_chip_$pct"
                            )
                        }
                    }
                }

                // Cool Sound Selector with Live Preview
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.alerts_section_sounds),
                        style = MaterialTheme.typography.labelMedium,
                        color = MistSilver
                    )
                    WeatherAlertSound.entries.forEach { sound ->
                        val selected = settings.sound == sound
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectSound(sound) }
                                .testTag("sound_option_${sound.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) Color(0x2834D399) else Color(0x12FFFFFF),
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color(0x8834D399) else Color(0x24FFFFFF)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (selected) "✓ ${sound.label}" else sound.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = FrostWhite
                                    )
                                    Text(
                                        text = sound.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MistSilver
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0x28FFFFFF),
                                    border = BorderStroke(1.dp, Color(0x30FFFFFF))
                                ) {
                                    IconButton(
                                        onClick = { onPreviewSound(sound) },
                                        modifier = Modifier.testTag("play_sound_${sound.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = stringResource(R.string.cd_play_sound),
                                            tint = if (selected) AuroraMint else FrostWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Test Push & Sound Button
                Button(
                    onClick = onSendTestAlert,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("send_test_alert_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = atmosphere.accentPrimary,
                        contentColor = SkyObsidian
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.alerts_test_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (hasNotificationPermission && settings.backgroundCheckEnabled) {
                    OutlinedButton(
                        onClick = onRunBackgroundCheckNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("run_bg_check_now_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FrostWhite)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.alerts_bg_check_now),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HazardToggleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (active) accent.copy(alpha = 0.20f) else Color(0x10FFFFFF),
        border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.72f) else Color(0x22FFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) accent else MistSilver,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = FrostWhite
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MistSilver
            )
        }
    }
}

@Composable
private fun ChoiceChipPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTagName: String
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTagName),
        shape = CircleShape,
        color = if (selected) accent else Color(0x14FFFFFF),
        border = BorderStroke(1.dp, if (selected) accent else Color(0x2AFFFFFF))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (selected) SkyObsidian else FrostWhite,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}
