package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FavoritePlace
import com.example.data.model.RouteWeatherUiState
import com.example.data.model.formatTemperature
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MistSilver
import com.example.ui.theme.RainAqua
import com.example.ui.theme.SunGold

@Composable
fun RouteWeatherCard(
    routeState: RouteWeatherUiState,
    currentLocationName: String,
    favoritePlaces: List<FavoritePlace>,
    useFahrenheit: Boolean,
    onStartChange: (String) -> Unit,
    onEndChange: (String) -> Unit,
    onSwap: () -> Unit,
    onSelectDepartOffset: (Int) -> Unit,
    onQuickPickDestination: (String) -> Unit,
    onCheckRoute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeText = routeState.report?.let {
        "~${it.distanceKm} km · ${formatRouteDuration(it.durationMinutes)}"
    } ?: if (routeState.isLoading) "Berechnet…" else "Wegstrecke"

    GlassWeatherCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pro_route_weather_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                        imageVector = Icons.Rounded.AltRoute,
                        contentDescription = null,
                        tint = RainAqua,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Strecken-Wetter (Start → Ziel)",
                        style = MaterialTheme.typography.titleMedium,
                        color = FrostWhite
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = RainAqua.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, RainAqua.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = FrostWhite,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Start -> Swap -> Ziel inputs
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = routeState.startQuery.ifBlank { currentLocationName },
                    onValueChange = onStartChange,
                    singleLine = true,
                    placeholder = { Text("Startort", color = MistSilver) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FrostWhite,
                        unfocusedTextColor = FrostWhite,
                        focusedBorderColor = RainAqua,
                        unfocusedBorderColor = GlassBorder,
                        focusedContainerColor = Color(0x44081122),
                        unfocusedContainerColor = Color(0x44081122)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("route_start_input")
                )

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSwap)
                        .testTag("route_swap_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x22FFFFFF),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Start und Ziel tauschen",
                        tint = FrostWhite,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }

                OutlinedTextField(
                    value = routeState.endQuery,
                    onValueChange = onEndChange,
                    singleLine = true,
                    placeholder = { Text("Zielort", color = MistSilver) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onCheckRoute() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FrostWhite,
                        unfocusedTextColor = FrostWhite,
                        focusedBorderColor = RainAqua,
                        unfocusedBorderColor = GlassBorder,
                        focusedContainerColor = Color(0x44081122),
                        unfocusedContainerColor = Color(0x44081122)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("route_end_input")
                )
            }

            // Departure offset selector
            val offsets = listOf(0 to "Jetzt", 1 to "+1 Std", 2 to "+2 Std", 3 to "+3 Std", 6 to "+6 Std")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                offsets.forEach { (hours, label) ->
                    val selected = routeState.departOffsetHours == hours
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectDepartOffset(hours) },
                        shape = CircleShape,
                        color = if (selected) RainAqua.copy(alpha = 0.28f) else Color(0x18FFFFFF),
                        border = BorderStroke(1.dp, if (selected) RainAqua else GlassBorder)
                    ) {
                        Text(
                            text = if (hours == 0) "Abfahrt: $label" else label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) FrostWhite else MistSilver,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // 1-tap quick targets from saved favorite places
            val quickTargets = favoritePlaces.filterNot { it.name.equals(currentLocationName, ignoreCase = true) }
            if (quickTargets.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTargets.forEach { fav ->
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onQuickPickDestination(fav.name) },
                            shape = CircleShape,
                            color = Color(0x1CFFFFFF),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Text(
                                text = "→ ${fav.name}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFBAE6FD),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onCheckRoute,
                enabled = !routeState.isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0284C7),
                    contentColor = FrostWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("route_check_button")
            ) {
                if (routeState.isLoading) {
                    CircularProgressIndicator(
                        color = FrostWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = "Wetter auf der Wegstrecke checken",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (routeState.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SunGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SunGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = routeState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFEF3C7),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }

            routeState.report?.let { report ->
                val verdictAccent = when (report.verdictSeverity) {
                    2 -> Color(0xFFF87171)
                    1 -> SunGold
                    else -> AuroraMint
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = verdictAccent.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, verdictAccent.copy(alpha = 0.48f))
                ) {
                    Text(
                        text = report.verdictText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = FrostWhite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                // 5 ETA checkpoints along the driving route
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    report.checkpoints.forEach { cp ->
                        val sym = weatherSymbolFor(cp.weatherCode, true)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (cp.isHazard) Color(0x38991B1B) else Color(0x20081122),
                            border = BorderStroke(
                                1.dp,
                                if (cp.isHazard) Color(0x88F87171) else GlassBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = cp.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF93C5FD),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cp.etaLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MistSilver
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(sym.icon, null, tint = sym.tint, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = formatTemperature(cp.tempC, useFahrenheit),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = FrostWhite
                                    )
                                }
                                Text(
                                    text = "${cp.rainChance}% · ${cp.windGustsKmh} km/h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MistSilver
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatRouteDuration(minutes: Int): String {
    val m = minutes.coerceAtLeast(5)
    if (m < 60) return "ca. $m Min."
    val h = m / 60
    val rem = m % 60
    return if (rem > 0) "ca. $h Std. $rem Min." else "ca. $h Std."
}
