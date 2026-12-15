package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AnalyticsConsent
import com.example.data.model.FriendsAdminStats
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LocalAtmosphereColors
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.SunGold

@Composable
fun FriendsPrivacyConsentCard(
    onAccept: () -> Unit,
    onEssentialOnly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atmosphere = LocalAtmosphereColors.current
    GlassWeatherCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AuroraMint.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cookie,
                        contentDescription = null,
                        tint = AuroraMint,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.privacy_friends_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = FrostWhite
                )
            }

            Text(
                text = stringResource(R.string.privacy_friends_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MistSilver
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEssentialOnly,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("privacy_essential_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FrostWhite)
                ) {
                    Text(
                        text = stringResource(R.string.privacy_essential),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Button(
                    onClick = onAccept,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("privacy_accept_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = atmosphere.accentPrimary,
                        contentColor = SkyObsidian
                    )
                ) {
                    Text(
                        text = stringResource(R.string.privacy_accept),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun FriendsFooterRow(
    onOpenPrivacyNotice: () -> Unit,
    onOpenAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "${stringResource(R.string.footer_private_note)} · v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall,
            color = MistSilver.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("footer_version_text")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenPrivacyNotice)
                    .testTag("footer_privacy_button"),
                shape = RoundedCornerShape(999.dp),
                color = Color(0x1FFFFFFF),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cookie,
                        contentDescription = null,
                        tint = MistSilver,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.footer_privacy_btn),
                        style = MaterialTheme.typography.labelMedium,
                        color = MistSilver
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenAdmin)
                    .testTag("footer_admin_button"),
                shape = RoundedCornerShape(999.dp),
                color = Color(0x1FFFFFFF),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = AuroraMint,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.footer_admin_btn),
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostWhite
                    )
                }
            }
        }
    }
}

@Composable
fun AdminAnalyticsSheet(
    expectedPin: String,
    stats: FriendsAdminStats,
    localOpenCount: Int,
    consent: AnalyticsConsent,
    friendDeviceId: String,
    regionalSourceLabel: String,
    isAdminOwner: Boolean,
    onAdminUnlocked: () -> Unit,
    onToggleAdminOwnerExcluded: (Boolean) -> Unit,
    onRefreshStats: () -> Unit,
    onChangePin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val atmosphere = LocalAtmosphereColors.current
    var isUnlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    var newPinInput by remember { mutableStateOf("") }
    var pinSavedMessage by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xF5091426),
                        Color(0xFA0E1D36)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = AuroraMint,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.admin_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = FrostWhite
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isUnlocked) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0x28FFFFFF),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            IconButton(
                                onClick = onRefreshStats,
                                modifier = Modifier.testTag("admin_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh_weather),
                                    tint = FrostWhite
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0x28FFFFFF),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("admin_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_admin),
                                tint = FrostWhite
                            )
                        }
                    }
                }
            }

            if (!isUnlocked) {
                GlassWeatherCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = atmosphere.accentPrimary.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, atmosphere.accentPrimary.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = atmosphere.accentPrimary,
                                modifier = Modifier
                                    .padding(14.dp)
                                    .size(28.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.admin_pin_prompt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistSilver,
                            textAlign = TextAlign.Center
                        )

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = {
                                pinInput = it.filter { ch -> ch.isDigit() }.take(8)
                                pinError = false
                            },
                            label = { Text(stringResource(R.string.admin_pin_placeholder)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = pinError,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_pin_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = FrostWhite,
                                unfocusedTextColor = FrostWhite,
                                focusedBorderColor = atmosphere.accentPrimary,
                                unfocusedBorderColor = GlassBorder,
                                focusedLabelColor = atmosphere.accentPrimary,
                                unfocusedLabelColor = MistSilver
                            )
                        )

                        if (pinError) {
                            Text(
                                text = stringResource(R.string.admin_pin_error),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF87171)
                            )
                        }

                        Button(
                            onClick = {
                                if (pinInput.trim() == expectedPin) {
                                    isUnlocked = true
                                    pinError = false
                                    onAdminUnlocked()
                                } else {
                                    pinError = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_unlock_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = atmosphere.accentPrimary,
                                contentColor = SkyObsidian
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.admin_pin_unlock),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            } else {
                if (stats.isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = atmosphere.accentPrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Live-Zahlen werden abgerufen…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSilver
                        )
                    }
                }

                // 2x3 Live Stats Grid
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminStatTile(
                            label = stringResource(R.string.admin_stat_opens),
                            value = stats.totalOpens?.toString() ?: "—",
                            accent = Color(0xFF38BDF8),
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatTile(
                            label = stringResource(R.string.admin_stat_friends),
                            value = stats.totalFriends?.toString() ?: "—",
                            accent = AuroraMint,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminStatTile(
                            label = stringResource(R.string.admin_stat_installs),
                            value = stats.totalInstalls?.toString() ?: "—",
                            accent = SunGold,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatTile(
                            label = stringResource(R.string.admin_stat_radar),
                            value = stats.totalRadarViews?.toString() ?: "—",
                            accent = Color(0xFFA78BFA),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminStatTile(
                            label = stringResource(R.string.admin_stat_alerts),
                            value = stats.totalAlertsTriggered?.toString() ?: "—",
                            accent = Color(0xFFFB923C),
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatTile(
                            label = stringResource(R.string.admin_stat_local),
                            value = localOpenCount.toString(),
                            accent = Color(0xFF2DD4BF),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Exclude Own Admin Device Toggle Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isAdminOwner) AuroraMint.copy(alpha = 0.14f) else Color(0x16FFFFFF),
                    border = BorderStroke(
                        1.dp,
                        if (isAdminOwner) AuroraMint.copy(alpha = 0.45f) else GlassBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.admin_exclude_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = FrostWhite
                            )
                            Text(
                                text = stringResource(
                                    if (isAdminOwner) R.string.admin_exclude_active else R.string.admin_exclude_inactive
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MistSilver
                            )
                        }
                        Switch(
                            checked = isAdminOwner,
                            onCheckedChange = onToggleAdminOwnerExcluded,
                            modifier = Modifier.testTag("admin_exclude_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SkyObsidian,
                                checkedTrackColor = AuroraMint,
                                uncheckedThumbColor = FrostWhite,
                                uncheckedTrackColor = Color(0x33FFFFFF)
                            )
                        )
                    }
                }

                // Status & Sync Info Card
                GlassWeatherCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = AuroraMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Status & Synchronisierung",
                                style = MaterialTheme.typography.titleSmall,
                                color = FrostWhite
                            )
                        }
                        Text(
                            text = "Zählung: Kombiniert Web-App (GitHub) + Android-App (ohne Admin-Gerät)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSilver
                        )
                        Text(
                            text = if (isAdminOwner) {
                                "Geräte-Status: Admin-Gerät (wird ignoriert)"
                            } else {
                                "Einwilligung dieses Geräts: ${
                                    when (consent) {
                                        AnalyticsConsent.ACCEPTED -> "Aktiv (ID: ${friendDeviceId.ifBlank { "neu" }})"
                                        AnalyticsConsent.ESSENTIAL -> "Nur notwendig (kein Zähler)"
                                        AnalyticsConsent.UNSET -> "Noch nicht gewählt"
                                    }
                                }"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSilver
                        )
                        Text(
                            text = "Wetterquelle: $regionalSourceLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSilver
                        )
                        Text(
                            text = "App-Version: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF7DD3FC)
                        )
                        if (stats.lastRefreshedLabel.isNotBlank()) {
                            Text(
                                text = "Zuletzt aktualisiert: ${stats.lastRefreshedLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF7DD3FC)
                            )
                        }
                    }
                }

                // Change PIN Card
                GlassWeatherCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = SunGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.admin_change_pin_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = FrostWhite
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newPinInput,
                                onValueChange = {
                                    newPinInput = it.filter { ch -> ch.isDigit() }.take(8)
                                    pinSavedMessage = false
                                },
                                placeholder = { Text("z. B. 4820") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_new_pin_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = FrostWhite,
                                    unfocusedTextColor = FrostWhite,
                                    focusedBorderColor = atmosphere.accentPrimary,
                                    unfocusedBorderColor = GlassBorder
                                )
                            )

                            Button(
                                onClick = {
                                    if (newPinInput.length >= 4) {
                                        onChangePin(newPinInput)
                                        newPinInput = ""
                                        pinSavedMessage = true
                                    }
                                },
                                enabled = newPinInput.length >= 4,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("admin_save_pin_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AuroraMint,
                                    contentColor = SkyObsidian
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_save_pin),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (pinSavedMessage) {
                            Text(
                                text = stringResource(R.string.admin_pin_saved),
                                style = MaterialTheme.typography.bodySmall,
                                color = AuroraMint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassWeatherCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MistSilver
            )
        }
    }
}
