package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.MistSilver
import com.example.ui.theme.RainAqua
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SnowIce
import com.example.ui.theme.StormViolet
import com.example.ui.theme.SunAmber
import com.example.ui.theme.SunGold

data class WeatherSymbolStyle(
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun weatherSymbolFor(weatherCode: Int, isDay: Boolean = true): WeatherSymbolStyle =
    when (weatherCode) {
        0 -> if (isDay) {
            WeatherSymbolStyle(Icons.Rounded.WbSunny, SunAmber)
        } else {
            WeatherSymbolStyle(Icons.Rounded.NightsStay, SnowIce)
        }
        1, 2 -> if (isDay) {
            WeatherSymbolStyle(Icons.Rounded.WbCloudy, SunGold)
        } else {
            WeatherSymbolStyle(Icons.Rounded.NightsStay, MistSilver)
        }
        3 -> WeatherSymbolStyle(Icons.Rounded.Cloud, MistSilver)
        45, 48 -> WeatherSymbolStyle(Icons.Rounded.Dehaze, MistSilver)
        51, 53, 55, 56, 57 -> WeatherSymbolStyle(Icons.Rounded.Grain, SkyCyan)
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherSymbolStyle(Icons.Rounded.WaterDrop, RainAqua)
        71, 73, 75, 77, 85, 86 -> WeatherSymbolStyle(Icons.Rounded.AcUnit, SnowIce)
        95, 96, 99 -> WeatherSymbolStyle(Icons.Rounded.Thunderstorm, StormViolet)
        else -> WeatherSymbolStyle(Icons.Rounded.Cloud, MistSilver)
    }
