package com.github.ljarka.toad.data.forest

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import com.github.ljarka.toad.R
import java.time.LocalDate

enum class ForestSound(
    val labelPl: String,
    @RawRes val audioRes: Int,
) {
    FOREST_WIND("Las", R.raw.ambient_forest_wind),
    RAIN("Deszcz", R.raw.ambient_forest_rain),
    STREAM("Strumień", R.raw.ambient_forest_stream),
    WATERFALL("Wodospad", R.raw.ambient_forest_waterfall),
}

data class ForestScene(
    val id: String,
    val titlePl: String,
    val subtitlePl: String,
    @DrawableRes val imageRes: Int,
    @RawRes val videoRes: Int,
    val defaultSound: ForestSound,
)

/**
 * Curated set of 10 predefined forest scenes.
 * Both hero photos, vertical looping forest videos, and ambient audio tracks are bundled
 * offline so the app stays calm and instant even deep in the woods without signal.
 */
object DailyForestCatalog {
    val scenes: List<ForestScene> = listOf(
        ForestScene(
            id = "morning_fog",
            titlePl = "Poranna mgła w borze",
            subtitlePl = "Promienie słońca między sosnami",
            imageRes = R.drawable.forest_scene_01_morning_fog,
            videoRes = R.raw.forest_video_01_morning_fog,
            defaultSound = ForestSound.FOREST_WIND,
        ),
        ForestScene(
            id = "forest_rain",
            titlePl = "Deszcz na paprociach",
            subtitlePl = "Spokojny deszcz w wilgotnym lesie",
            imageRes = R.drawable.forest_scene_02_forest_rain,
            videoRes = R.raw.forest_video_02_forest_rain,
            defaultSound = ForestSound.RAIN,
        ),
        ForestScene(
            id = "forest_stream",
            titlePl = "Leśny strumień",
            subtitlePl = "Woda płynąca po omszałych kamieniach",
            imageRes = R.drawable.forest_scene_03_forest_stream,
            videoRes = R.raw.forest_video_03_forest_stream,
            defaultSound = ForestSound.STREAM,
        ),
        ForestScene(
            id = "forest_waterfall",
            titlePl = "Leśny wodospad",
            subtitlePl = "Ukryty wodospad wśród świerków",
            imageRes = R.drawable.forest_scene_04_forest_waterfall,
            videoRes = R.raw.forest_video_04_forest_waterfall,
            defaultSound = ForestSound.WATERFALL,
        ),
        ForestScene(
            id = "beech_evening",
            titlePl = "Wieczór w buczynie",
            subtitlePl = "Ciepły zmierzch pod koronami buków",
            imageRes = R.drawable.forest_scene_05_beech_evening,
            videoRes = R.raw.forest_video_05_beech_evening,
            defaultSound = ForestSound.FOREST_WIND,
        ),
        ForestScene(
            id = "golden_morning",
            titlePl = "Złoty poranek",
            subtitlePl = "Rosa na mchu o wschodzie słońca",
            imageRes = R.drawable.forest_scene_06_golden_morning,
            videoRes = R.raw.forest_video_06_golden_morning,
            defaultSound = ForestSound.FOREST_WIND,
        ),
        ForestScene(
            id = "deep_pine",
            titlePl = "Głęboki bór sosnowy",
            subtitlePl = "Cisza wśród wysokich sosen",
            imageRes = R.drawable.forest_scene_07_deep_pine,
            videoRes = R.raw.forest_video_07_deep_pine,
            defaultSound = ForestSound.FOREST_WIND,
        ),
        ForestScene(
            id = "after_rain",
            titlePl = "Las po deszczu",
            subtitlePl = "Świeża ściółka i unosząca się mgiełka",
            imageRes = R.drawable.forest_scene_08_after_rain,
            videoRes = R.raw.forest_video_08_after_rain,
            defaultSound = ForestSound.RAIN,
        ),
        ForestScene(
            id = "autumn_path",
            titlePl = "Jesienna ścieżka",
            subtitlePl = "Cichy trakt wyścielony liśćmi",
            imageRes = R.drawable.forest_scene_09_autumn_path,
            videoRes = R.raw.forest_video_09_autumn_path,
            defaultSound = ForestSound.FOREST_WIND,
        ),
        ForestScene(
            id = "forest_dusk",
            titlePl = "Zmierzch nad stawem",
            subtitlePl = "Spokojna tafla wody o zmroku",
            imageRes = R.drawable.forest_scene_10_forest_dusk,
            videoRes = R.raw.forest_video_10_forest_dusk,
            defaultSound = ForestSound.STREAM,
        ),
    )

    fun sceneForDate(date: LocalDate = LocalDate.now()): ForestScene {
        val index = Math.floorMod(date.toEpochDay().toInt(), scenes.size)
        return scenes[index]
    }

    fun sceneById(id: String?): ForestScene =
        scenes.firstOrNull { it.id == id } ?: sceneForDate()
}
