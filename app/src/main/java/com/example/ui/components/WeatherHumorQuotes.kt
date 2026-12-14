package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WeatherSnapshot
import com.example.ui.theme.FrostWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class HumorWeatherCategory(val emoji: String, val badgeTitle: String) {
    SNOW_WET_COLD("❄️", "24h · Schnee & Nasskälte"),
    FREEZING_FROST("🥶", "24h · Eiskalt & Frost"),
    STORM_THUNDER("⛈️", "24h · Wind & Gewitter"),
    RAIN_HEAVY_ALL_DAY("🌧️", "24h · Dauerregen"),
    RAIN_SHOWERS("🌦️", "24h · Schauer möglich"),
    FOG_MIST("🌫️", "24h · Nebel & Mystik"),
    HOT_SUMMER("🔥", "24h · Sommerhitze"),
    SUNNY_NICE("☀️", "24h · Traumwetter"),
    SUNNY_CRISP("🌤️", "24h · Sonnig & Frisch"),
    CLOUDY_DRY("☁️", "24h · Wolkig & Trocken")
}

data class ActiveHeroQuote(
    val emoji: String,
    val badgeTitle: String,
    val quoteText: String,
    val summaryText: String
)

object WeatherHumorQuoteBank {

    private const val LAUNCH_EVENING_DATE = "2026-12-13"
    private const val LAUNCH_EVENING_QUOTE =
        "Heute hast du wirklich das Recht, am Abend einen Pyjama anzuziehen, denn es wird richtig eisig kalt. Auch Socken sind erlaubt!"

    /**
     * 120 vollständige, abwechslungsreiche und wettergetreue deutsche 24h-Sprüche
     * (10 Wetterkategorien × 12 einzigartige Sprüche).
     * Wechselt automatisch nur bei neuem Tag, Ortswechsel oder unerwartetem Wetterumschwung.
     */
    val quotesByCategory: Map<HumorWeatherCategory, List<String>> = mapOf(
        HumorWeatherCategory.SNOW_WET_COLD to listOf(
            "Bei diesem Hundewetter empfehle ich dir heute nicht rauszugehen, da es nass und kalt ist und Schnee im Anmarsch ist. Schalte lieber Netflix ein oder bestell dir was.",
            "Draußen mischt Frau Holle heute Schneematsch mit Gefrierfach-Luft. Dein Sofa hat dich gerade offiziell zum Ehrenbürger ernannt – bleib drinnen!",
            "Perfektes Wetter für Pinguine, Eisbären und Leute mit Heizdecke. Wenn du raus musst: Zwiebellook wie ein Michelin-Männchen, sonst lieber Kakao und Serie!",
            "In den nächsten 24 Stunden gibt es Schnee- und Matsch-Action vom Feinsten. Lieferdienst anrufen, Wollsocken anziehen und dem Winter durchs Fenster zuwinken.",
            "Wer heute freiwillig ohne Mütze rausgeht, testet freiwillig sein Immunsystem. Nasskalt plus Schneeflocken schreien laut nach Suppe, Decke und Couch-Marathon.",
            "Das Wetter hat heute eindeutig auf „Winter-Drama“ gedrückt: kalt, feucht und schneeverdächtig. Park die Schuhe im Flur und lass den Tee kochen!",
            "Schneeschauer und nasskalte Luft in den nächsten 24 Stunden – ein klassischer Fall von: Termin absagen, Ofen an, Lieblingsfilm starten.",
            "Heute draußen: gratis Schneegestöber-Peeling fürs Gesicht. Heute drinnen: warm, trocken und null Rutschgefahr. Die Entscheidung liegt klar auf der Hand!",
            "Schnee von oben, Matsch von unten: Heute würde selbst ein Schneemann lieber im Wohnzimmer bleiben und eine heiße Suppe löffeln.",
            "Heute ist offizieller Thermosocken- und Kuscheldecken-Tag. Wer trotzdem vor die Tür geht, bekommt mindestens zehn Bonus-Punkte für Mut!",
            "Nasskalt und schneeverdächtig – das Wetter hat heute eindeutig keine Lust auf Frühling. Mach dir einen gemütlichen Winter-Modus drinnen!",
            "Wenn die Flocken tanzen und die Kälte beißt, hilft nur eins: dicke Jacke für draußen oder gleich Pyjama-Pflicht auf der Couch!"
        ),
        HumorWeatherCategory.FREEZING_FROST to listOf(
            "Eiskalte Aussichten für die nächsten 24 Stunden: Wenn du draußen tief einatmest, bekommst du direkt Gehirnfrost. Schal bis zur Nase hochziehen!",
            "Draußen herrscht heute Tiefkühltruhen-Flair. Gute Nachricht: Dein Getränk bleibt am Balkon eiskalt. Schlechte Nachricht: Deine Zehen draußen auch.",
            "Heute friert sogar dem Wetterbericht die Zunge ein! Handschuhe, Mütze und eine extra große Tasse Tee sind in den nächsten 24 Stunden Pflichtprogramm.",
            "Der Eiskratzer feiert heute wieder Comeback. Plane morgens fünf Minuten extra ein – oder bleib einfach unter der Bettdecke, bis es wieder Frühling wird.",
            "Frostige 24 Stunden voraus! Selbst die Vögel draußen tragen heute gefühlt Daunenjacke über ihren Federn. Pack dich ordentlich warm ein!",
            "Kalt wie im Eispalast, aber immerhin knackig frisch: Wer raus muss, bekommt gratis rote Wangen. Danach hast du dir eine heiße Schokolade redlich verdient.",
            "Die Temperaturen machen heute Limbo unter dem Gefrierpunkt. Perfekte Ausrede für dicke Socken, heiße Suppe und null Hektik.",
            "Gefrierfach-Modus aktiviert! Wenn dein Handy draußen schneller Akku verliert als du laufen kannst, weißt du: Es ist richtig zapfig heute.",
            "Heute darfst du die Heizung offiziell als deinen besten Freund bezeichnen. Draußen ist es so zapfig, dass sogar die Eiswürfel eine Jacke wollen!",
            "Knackiger Frost voraus: Zwei Paar Socken sind heute kein modischer Fehltritt, sondern reine Überlebensstrategie!",
            "Draußen kannst du heute problemlos Eis lagern, ohne Strom zu verbrauchen. Drinnen gilt: Decke schnappen, Tee aufgießen und auftauen!",
            "Eisige Luft, klare Kante: Wer heute das Haus verlässt, sollte Schal, Haube und einen richtig guten Grund dabei haben."
        ),
        HumorWeatherCategory.STORM_THUNDER to listOf(
            "Heute brauchst du keinen Friseur – der Wind stylt dir in den nächsten 24 Stunden gratis eine wilde Sturmfrisur. Sicher lieber alles am Balkon!",
            "Stürmische Aussichten: Regenschirme klappen heute schneller um als schlechte Ausreden. Regenjacke mit Kapuze ist dein bester Freund!",
            "Draußen dreht der Himmel gerade den Bass voll auf. Mach es dir drinnen gemütlich, Snacks bereitstellen und dem Naturschauspiel sicher zuschauen!",
            "Gegenwind-Alarm! Falls du heute Rad fährst, zählt jeder Kilometer doppelt als Beintraining – oder du verschiebst den Ausflug ganz entspannt.",
            "Die nächsten 24 Stunden werden ordentlich pustig bis krachend. Blumenkästen festhalten, Fenster zu und ab in den Gemütlichkeits-Modus!",
            "Windböen und Wetter-Action in Sicht: Heute fliegt alles weg, was nicht niet- und nagelfest ist – inklusive deiner guten Vorsätze fürs Joggen.",
            "Wetter-Update: Es bläst kräftig durch! Wer heute leicht gebaut ist, sollte zur Sicherheit ein paar Steine in die Jackentasche stecken.",
            "Wenn es draußen pfeift und rumort, schmeckt der Kaffee drinnen gleich doppelt so gut. Lass den Sturm sich austoben und genieß deine Couch!",
            "Der Wind hat heute eindeutig zu viel Espresso getrunken. Alles auf der Terrasse sichern und drinnen entspannt den Turbo-Föhn beobachten!",
            "Sturmfrisur garantiert! Heute gewinnt nur, wer entweder eine Kapuze trägt oder einfach gleich gemütlich im Trockenen bleibt.",
            "Draußen gibt der Himmel heute ein Rockkonzert mit Windmaschine. Beste Plätze gibt es eindeutig drinnen am Fenster!",
            "Ordentlich Zug in der Luft! Perfekter Tag für Drachensteigen-Profis – und für alle anderen ein starkes Argument für die Couch."
        ),
        HumorWeatherCategory.RAIN_HEAVY_ALL_DAY to listOf(
            "Heute ist offizieller Enten-Tag: draußen nass von oben, nass von unten und dazwischen auch feucht. Netflix an, Lieferdienst bestellen, fertig!",
            "Der Himmel hat heute vergessen, den Wasserhahn zuzudrehen. Perfektes Alibi, um alle Outdoor-Pläne ohne schlechtes Gewissen aufs Sofa zu verlegen.",
            "In den nächsten 24 Stunden regnet es so zuverlässig, dass sogar dein Regenschirm einen eigenen Regenschirm möchte. Gummistiefel oder Hausarrest!",
            "Echtes Hundewetter im Anmarsch – selbst die Hunde schauen heute kurz vor die Tür und drehen wieder um. Mach dir einen entspannten Drinnen-Tag!",
            "Die Pflanzen jubeln, deine Schuhe weinen: Heute wird es ordentlich nass. Wenn du raus musst, schnapp dir die wasserfeste Rüstung!",
            "Regen-Marathon für die nächsten 24 Stunden! Ideal zum Kochen, Zocken, Lesen oder einfach dem Prasseln am Fenster lauschen.",
            "Draußen läuft heute das Waschprogramm „Intensiv-Spülen“. Spar dir die Autowäsche und bestell dir lieber was Leckeres nach Hause!",
            "Kein Wetter für weiße Sneaker: Die Pfützen bekommen heute ordentlich Nachschub. Bleib trocken und gönn dir ein warmes Getränk!",
            "Der Regen macht heute Überstunden! Perfektes Wetter für gemütliche Jogginghose, heißen Kaffee und null schlechtes Gewissen beim Faulenzen.",
            "Heute bräuchte man draußen fast schon ein Schlauchboot statt Schuhen. Drinnen ist es definitiv die trockenere und klügere Wahl!",
            "Dauerregen-Festival vor der Tür! Lass die Wolken ihre Arbeit machen und genieß deinen Tag entspannt im Trockenen.",
            "Einmal tief durchatmen: Heute musst du garantiert nicht gießen, nicht joggen und nicht raus – das Wetter gibt dir offiziell Couch-Frei!"
        ),
        HumorWeatherCategory.RAIN_SHOWERS to listOf(
            "Das Wetter spielt heute wieder „Ich weiß nicht, was ich will“: mal trocken, dann plötzlich Schauer. Kleiner Knirps in der Tasche rettet dir den Tag!",
            "Achtung, Überraschungsdusche möglich! In den nächsten 24 Stunden ziehen immer wieder Schauer durch – also lieber Schirm mitnehmen statt nass sprinten.",
            "Perfektes Timing-Spiel heute: Zwischen den Schauern kannst du locker raus, aber eine Kapuze in Griffweite macht dich zum Wetter-Profi.",
            "Heute gilt die goldene Regel: Nimmst du den Schirm mit, bleibst du entspannt; vergisst du ihn, trifft dich die einzige Regenwolke der Stadt.",
            "Mix-Wetter für die nächsten 24 Stunden – trocken genug für Erledigungen, aber frech genug für plötzliche Tropfen. Jacke mit Kapuze löst alles!",
            "Der Himmel kann sich heute nicht entscheiden und schickt ab und zu eine kurze Gratis-Dusche vorbei. Kurz unterstellen, Kaffee holen, weiter geht’s!",
            "Wechselhaft mit Schauer-Potenzial: Schau kurz in die 24h-Kurve unten, dann erwischst du genau die trockenen Zeitfenster wie ein Profi.",
            "Heute ist ein klassischer Zwiebel-und-Schirm-Tag: Mal denkst du „Geht doch!“, fünf Minuten später tropft es schon wieder. Bleib flexibel!",
            "Typisches „Schirm einpacken, dann regnet’s weniger“-Wetter! Mit Kapuze bist du heute für jede Wolken-Laune bestens gewappnet.",
            "Die Wolken spielen heute Verstecken mit kleinen Regenduschen. Wer die 24h-Vorschau unten checkt, kommt trotzdem trocken durch!",
            "Mal freundlich, mal tropfig – der Himmel hat heute eindeutig Stimmungsschwankungen. Einfach entspannt bleiben und Regenjacke bereitlegen!",
            "Kurze Schauer können jederzeit vorbeischauen. Gute Gelegenheit für einen spontanen Zwischenstopp im Lieblingscafé!"
        ),
        HumorWeatherCategory.FOG_MIST to listOf(
            "Heute spielst du die Hauptrolle in einem Krimi: Sichtweite wie in einer Milchsuppe! Licht am Rad und Auto an – und Kaffee extra stark.",
            "Nebel-Alarm in den nächsten 24 Stunden! Die Landschaft wurde heute aus Gründen der Spannung komplett ausgeblendet.",
            "Draußen sieht es aus, als hätte jemand die Grafik-Sichtweite auf 20 Meter gestellt. Fahr vorsichtig und genieß die geheimnisvolle Stimmung!",
            "Echter London-Vibe vor deiner Haustür: grau, neblig und perfekt für einen warmen Tee und eine gemütliche Runde drinnen.",
            "Wo ist eigentlich der Horizont hin? Heute hat ihn der Nebel einfach verschluckt. Mit warmer Jacke und Musik im Ohr wird’s trotzdem entspannt!",
            "Mystisches Nebelwetter voraus: Gut für geheimnisvolle Fotos, schlecht für eilige Autofahrer. Lass dir heute ruhig etwas mehr Zeit.",
            "Der Himmel hängt heute gefühlt auf Nasenhöhe. Falls du dich verläufst, bist du immerhin noch ganz in deiner Nähe!",
            "Heute sparen wir uns die Sonnenbrille und nehmen stattdessen gute Laune mit – die leuchtet sogar durch diese dicke Nebelsuppe.",
            "Die Berge machen heute offiziell Homeoffice hinter der Nebelwand. Perfekter Tag für gemütliches Licht und eine extra Tasse Kaffee!",
            "Draußen herrscht heute der kostenlose Weichzeichner-Filter. Fahr entspannt, mach das Licht an und lass dich nicht aus der Ruhe bringen!",
            "Sichtweite: „Wo war nochmal mein Auto?“ – aber immerhin kein Sturm! Ideal für einen ruhigen Tag mit warmen Getränken.",
            "Graue Nebelsuppe vor dem Fenster: Genau die richtige Ausrede, es sich daheim richtig kuschelig zu machen!"
        ),
        HumorWeatherCategory.HOT_SUMMER to listOf(
            "Schmelzgefahr! In den nächsten 24 Stunden liefert die Sonne Vollgas. Wasserflasche, Sonnenbrille und der kühlste Schattenplatz sind jetzt Gold wert!",
            "Es wird so warm, dass selbst dein Eis schon beim Anschauen schwitzt. Perfekter Grund für Abkühlung, Freibad oder Ventilator auf Stufe 3!",
            "Sommer-Turbo gezündet! Sonnencreme nicht vergessen, sonst leuchtest du heute Abend heller als jede Warnweste.",
            "Heute ist offiziell Flip-Flop-, Eiskaffee- und Siesta-Wetter. Alles, was nach schweißtreibender Arbeit aussieht, darf auf morgen warten!",
            "Hitze-Prognose für die nächsten 24 Stunden: Viel trinken, Schatten suchen und die warmen Abendstunden für ein kühles Getränk draußen nutzen!",
            "Die Sonne gibt heute wirklich alles – quasi Gratis-Urlaubsfeeling direkt vor der Tür. Fehlt eigentlich nur noch eine Palme und ein Cocktail!",
            "Warm, wärmer, heute! Lass die schwarze Jacke tief im Schrank, schnapp dir luftige Sachen und genieß den echten Hochsommer-Vibe.",
            "Bei diesen Temperaturen zählt ein Weg zum Eisladen offiziell als Ausdauersport. Gönn dir heute eine Extra-Kugel!",
            "Heute brennt die Sonne wie ein Pizzastein! Kalte Melone, viel Wasser und ein schattiger Platz sind jetzt deine besten Freunde.",
            "Sommer pur! Wenn das Lenkrad im Auto wärmer ist als dein Mittagessen, ist es offiziell Zeit für einen Sprung ins kühle Nass!",
            "Hitze-Tipp des Tages: Erstmal ein Eis essen, dann weitersehen. Alles andere läuft dir bei dieser Wärme sowieso nicht weg!",
            "Tropen-Feeling direkt daheim! Perfekter Abend für lange Sommergespräche draußen, sobald die Sonne ein bisschen Pause macht."
        ),
        HumorWeatherCategory.SUNNY_NICE to listOf(
            "Jackpot am Himmel! In den nächsten 24 Stunden erwartet dich echtes Gute-Laune-Wetter. Raus mit dir – die Couch rennt dir nicht weg!",
            "Wenn dieses Wetter ein Restaurant wäre, hätte es fünf Sterne: freundlich, angenehm und trocken. Sonnenbrille auf und ab nach draußen!",
            "Perfektes Wetter für Kaffee in der Sonne, eine Runde spazieren oder einfach mal tief durchatmen. Heute gibt es wirklich null Grund zum Meckern!",
            "Die Wetter-App hat heute richtig gute Nachrichten für dich: Sonnenschein, angenehme Temperaturen und beste Aussichten für alle Outdoor-Pläne!",
            "Wer bei diesem Traumwetter freiwillig den ganzen Tag vor dem Bildschirm klebt, bekommt offiziell Sonnen-Entzug. Schnapp dir kurz frische Luft!",
            "Heute liefert der Himmel Postkarten-Qualität! Ideal fürs Rad, einen Spaziergang mit Freunden oder einfach gemütlich die Nase in die Sonne halten.",
            "Kein Schirm, kein Drama, nur feinstes Wohlfühlwetter in den nächsten 24 Stunden. Lass dir diese Portion Vitamin D nicht entgehen!",
            "So muss das aussehen: angenehm warm, hell und trocken. Mach heute Feierabend für den Alltagsstress und genieß die schönen Stunden draußen!",
            "Sonne satt und Wohlfühl-Grad: Heute darfst du ruhig mal länger draußen sitzen bleiben und das Leben feiern!",
            "Dieses Wetter hat definitiv ein Like verdient! Schnapp dir deine Lieblingsmenschen und nutzt den schönen Tag voll aus.",
            "Perfekte Mischung aus Sonne und angenehmer Luft – heute lächelt sogar der Wetterbericht beim Vorlesen!",
            "Blauer Himmel, gute Laune, null Ausreden: Raus an die frische Luft und Vitamin D auf 100 Prozent aufladen!"
        ),
        HumorWeatherCategory.SUNNY_CRISP to listOf(
            "Lass dich von der strahlenden Sonne nicht austricksen: Es sieht nach Sommer aus, fühlt sich aber knackig frisch an! Sonnenbrille plus Jacke = perfekte Kombi.",
            "Goldene Sonne und klare, frische Luft – das ultimative Wachmacher-Wetter! Einmal kurz rausgehen ersetzt heute glatt den zweiten Espresso.",
            "Trocken, hell und angenehm knackig in den nächsten 24 Stunden: Ideal für einen flotten Spaziergang mit Jacke und guten Gesprächen!",
            "Die Sonne meint es heute richtig gut, nur die Heizung draußen läuft noch auf Sparflamme. Zieh dir was Warmes über und genieß das schöne Licht!",
            "Postkarten-Himmel mit Frische-Kick! Kein Regen weit und breit, dafür beste Sicht und perfektes Wetter für Bewegung an der frischen Luft.",
            "Sonnenschein ohne Schwitzen – viele nennen das heimlich das beste Wetter überhaupt. Jacke an, Sonnenbrille auf und ab geht’s!",
            "Heute scheint die Sonne fürs Gemüt und die frische Luft hält den Kopf klar. Trockener Spaziergang garantiert!",
            "Optisch schon Urlaub, gefühlt noch Übergangsjacke: Genau die richtige Mischung für einen entspannten Tag draußen ohne nass zu werden.",
            "Strahlender Himmel und kühle Brise – das perfekte Wetter für einen warmen Kaffee in der Sonne mit Jacke an!",
            "Heute gibt es Sonnenschein im Deluxe-Sparpaket: 100 Prozent Licht, 0 Prozent Schwitzen. Richtig angenehm für unterwegs!",
            "Klares Licht, frische Luft, trockene Wege: Wenn du heute rausgehst, fühlst du dich danach wie neu gestartet!",
            "Die Sonne poliert heute den Himmel auf Hochglanz – Jacke nicht vergessen, dann wird es ein richtig feiner Tag!"
        ),
        HumorWeatherCategory.CLOUDY_DRY to listOf(
            "Fifty Shades of Grau am Himmel – aber die gute Nachricht: Es bleibt weitgehend trocken! Kein Schirm-Stress, einfach entspannt durch den Tag.",
            "Der Himmel trägt heute seinen gemütlichen grauen Pullover. Kein Wetter-Drama in den nächsten 24 Stunden – du kannst alles locker planen!",
            "Weder brütend heiß noch klatschnass: Heute gibt es solides, entspanntes Alltags-Wetter. Perfekt für Erledigungen oder eine ruhige Runde draußen.",
            "Die Sonne macht heute kurz Pause hinter den Wolken, aber immerhin lässt sie den Regen auch im Urlaub. Guter Deal, oder?",
            "Ruhige 24 Stunden voraus: Bewölkt, aber trocken und gut aushaltbar. Ideal für Sport ohne Sonnenbrand oder einfach einen entspannten Bummel.",
            "Kein Glitzer-Sonnenschein, aber auch kein Hundewetter – quasi der verlässliche Kombi unter den Wetterlagen. Bringt dich trocken durch den Tag!",
            "Heute ist „Null-Ausreden-Wetter“: Es regnet nicht, es stürmt nicht, es schmilzt niemand. Perfekt für alles, was du dir vorgenommen hast!",
            "Sanfte Wolkendecke ohne Regenschock in den nächsten 24 Stunden. Genau richtig für einen guten Kaffee und einen stressfreien Tag.",
            "Der Himmel macht heute auf schlichtes Minimalismus-Design in Grau. Immerhin trocken – also perfekt für einen lockeren Spaziergang!",
            "Kein Sonnenbrand, keine nassen Socken: Manchmal ist genau dieses entspannte Wolken-Wetter das angenehmste für den Alltag!",
            "Die Wolken halten heute dicht – im besten Sinne! Du kannst den Schirm ruhig im Schrank lassen und ganz entspannt rausgehen.",
            "Unaufgeregtes, trockenes Chill-Wetter für die nächsten 24 Stunden. Mach dir einfach selbst ein bisschen Sonnenschein im Kopf!"
        )
    )

    fun resolveHeroQuote(snapshot: WeatherSnapshot, useFahrenheit: Boolean): ActiveHeroQuote {
        val hourly = snapshot.hourlyForecast
        var minT = snapshot.currentTempC
        var maxT = snapshot.currentTempC
        var snowHours = 0
        var firstSnowLabel: String? = null
        var rainHours = 0
        var heavyRainHours = 0
        var firstRainLabel: String? = null
        var stormHours = 0
        var fogHours = 0
        var sunnyHours = 0
        var maxRainChance = snapshot.hourlyForecast.firstOrNull()?.precipitationChance ?: 0

        for (h in hourly) {
            if (h.temperatureC < minT) minT = h.temperatureC
            if (h.temperatureC > maxT) maxT = h.temperatureC
            if (h.precipitationChance > maxRainChance) maxRainChance = h.precipitationChance

            val c = h.weatherCode
            val isSnow = c in listOf(71, 73, 75, 77, 85, 86, 56, 57, 66, 67) ||
                (h.precipitationChance >= 50 && h.temperatureC <= 0.8)
            val isStorm = c in listOf(95, 96, 99)
            val isRain = !isSnow && (c in 51..65 || c in 80..82 || h.precipitationChance >= 50)
            val isHeavyRain = !isSnow && (c in listOf(63, 65, 81, 82) || h.precipitationChance >= 72)
            val isFog = c == 45 || c == 48
            val isSun = c in 0..2

            if (isSnow) {
                snowHours++
                if (firstSnowLabel == null) firstSnowLabel = h.hourLabel
            }
            if (isStorm) stormHours++
            if (isRain) {
                rainHours++
                if (firstRainLabel == null) firstRainLabel = h.hourLabel
            }
            if (isHeavyRain) heavyRainHours++
            if (isFog) fogHours++
            if (isSun) sunnyHours++
        }

        val category = when {
            snowHours >= 1 -> HumorWeatherCategory.SNOW_WET_COLD
            stormHours >= 1 || snapshot.windGustsKmh >= 50 || snapshot.windSpeedKmh >= 36 -> HumorWeatherCategory.STORM_THUNDER
            rainHours >= 6 || heavyRainHours >= 4 || (snapshot.precipitationMm >= 1.5 && rainHours >= 3) -> HumorWeatherCategory.RAIN_HEAVY_ALL_DAY
            rainHours >= 1 || maxRainChance >= 50 -> HumorWeatherCategory.RAIN_SHOWERS
            minT <= -0.5 || maxT <= 3.0 -> HumorWeatherCategory.FREEZING_FROST
            fogHours >= 3 || ((snapshot.weatherCode == 45 || snapshot.weatherCode == 48) && sunnyHours < 6) -> HumorWeatherCategory.FOG_MIST
            maxT >= 27.0 -> HumorWeatherCategory.HOT_SUMMER
            sunnyHours >= 8 && maxT >= 17.0 -> HumorWeatherCategory.SUNNY_NICE
            sunnyHours >= 8 -> HumorWeatherCategory.SUNNY_CRISP
            else -> HumorWeatherCategory.CLOUDY_DRY
        }

        val fmtTemp: (Double) -> String = { c ->
            val v = if (useFahrenheit) (c * 9.0 / 5.0 + 32.0).roundToInt() else c.roundToInt()
            "${v}°"
        }

        val trend = when {
            snowHours >= 1 -> if (firstSnowLabel != null && firstSnowLabel != "Jetzt") {
                "Schnee ab ca. $firstSnowLabel Uhr"
            } else {
                "Schneefall & nasskalt"
            }
            stormHours >= 1 -> "Gewitter & Böen"
            snapshot.windGustsKmh >= 50 -> "Böen bis ${snapshot.windGustsKmh} km/h"
            rainHours >= 6 || heavyRainHours >= 4 -> if (firstRainLabel != null && firstRainLabel != "Jetzt") {
                "Regen ab ca. $firstRainLabel Uhr"
            } else {
                "Anhaltender Regen"
            }
            rainHours >= 1 || maxRainChance >= 50 -> if (firstRainLabel != null && firstRainLabel != "Jetzt") {
                "Schauer ab ca. $firstRainLabel Uhr"
            } else {
                "Schauer ($maxRainChance%)"
            }
            minT <= 0.0 -> "Frostig & trocken"
            fogHours >= 3 -> "Nebelig & trüb"
            maxT >= 27.0 -> "Sommerlich heiß"
            sunnyHours >= 8 && maxT >= 17.0 -> "Sonnig & angenehm"
            sunnyHours >= 8 -> "Sonnig & frisch"
            else -> "Bewölkt & trocken"
        }

        val summary = "${fmtTemp(minT)} bis ${fmtTemp(maxT)} · $trend"
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        // Launch evening special quote today (2026-12-13) while cold/frosty; changes automatically on unexpected weather shift or tomorrow!
        if (dateKey == LAUNCH_EVENING_DATE &&
            minT <= 5.0 &&
            category != HumorWeatherCategory.STORM_THUNDER &&
            category != HumorWeatherCategory.RAIN_HEAVY_ALL_DAY &&
            category != HumorWeatherCategory.HOT_SUMMER
        ) {
            return ActiveHeroQuote(
                emoji = "🥶",
                badgeTitle = "Abend-Special · Eisig kalt",
                quoteText = LAUNCH_EVENING_QUOTE,
                summaryText = summary
            )
        }

        val quotes = quotesByCategory[category]
            ?: quotesByCategory.getValue(HumorWeatherCategory.CLOUDY_DRY)
        val locKey = "${snapshot.location.name}_${String.format(Locale.US, "%.2f_%.2f", snapshot.location.latitude, snapshot.location.longitude)}"
        val seed = "$dateKey|$locKey|${category.name}"
        val idx = abs(seed.hashCode()) % quotes.size

        return ActiveHeroQuote(
            emoji = category.emoji,
            badgeTitle = category.badgeTitle,
            quoteText = quotes[idx],
            summaryText = summary
        )
    }
}

@Composable
fun HeroWeatherQuoteOverlay(
    snapshot: WeatherSnapshot,
    useFahrenheit: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val active = remember(snapshot, useFahrenheit) {
        WeatherHumorQuoteBank.resolveHeroQuote(snapshot, useFahrenheit)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("weather_humor_banner_card"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xB8060E1E),
        border = BorderStroke(1.dp, Color(0x527DD3FC))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.weight(1f, fill = false),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0x2E38BDF8),
                    border = BorderStroke(1.dp, Color(0x557DD3FC))
                ) {
                    Text(
                        text = "${active.emoji} ${active.badgeTitle}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFBAE6FD),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            WeatherShareCardGenerator.shareWeatherQuoteCard(
                                context = context,
                                snapshot = snapshot,
                                quote = active,
                                useFahrenheit = useFahrenheit
                            )
                        }
                        .testTag("share_weather_quote_button"),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0x3810B981),
                    border = BorderStroke(1.dp, Color(0x7534D399))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Wetter-Spruch als Bild teilen",
                            tint = Color(0xFFA7F3D0),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Teilen",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFD1FAE5)
                        )
                    }
                }
            }

            Text(
                text = "„${active.quoteText}“",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.sp
                ),
                color = FrostWhite,
                modifier = Modifier.testTag("weather_humor_quote_text")
            )

            Text(
                text = active.summaryText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = Color(0xFFCBD5E1),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
