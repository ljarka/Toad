package com.github.ljarka.toad.ui.species

import androidx.annotation.DrawableRes
import com.github.ljarka.toad.R

/** Bundled offline Wikimedia Commons photographs for all 25 catalog species. */
@DrawableRes
internal fun speciesImageRes(speciesId: Int): Int = when (speciesId) {
    1 -> R.drawable.species_01
    2 -> R.drawable.species_02
    3 -> R.drawable.species_03
    4 -> R.drawable.species_04
    5 -> R.drawable.species_05
    6 -> R.drawable.species_06
    7 -> R.drawable.species_07
    8 -> R.drawable.species_08
    9 -> R.drawable.species_09
    10 -> R.drawable.species_10
    11 -> R.drawable.species_11
    12 -> R.drawable.species_12
    13 -> R.drawable.species_13
    14 -> R.drawable.species_14
    15 -> R.drawable.species_15
    16 -> R.drawable.species_16
    17 -> R.drawable.species_17
    18 -> R.drawable.species_18
    19 -> R.drawable.species_19
    20 -> R.drawable.species_20
    21 -> R.drawable.species_21
    22 -> R.drawable.species_22
    23 -> R.drawable.species_23
    24 -> R.drawable.species_24
    25 -> R.drawable.species_25
    else -> R.drawable.forest_scene_01_morning_fog
}
