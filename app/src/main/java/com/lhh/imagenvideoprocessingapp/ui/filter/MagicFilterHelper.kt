package com.lhh.imagenvideoprocessingapp.ui.filter

import android.content.Context
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.lhh.imagenvideoprocessingapp.R
import com.seu.magicfilter.filter.helper.MagicFilterType

object MagicFilterHelper {

    @StringRes
    fun labelRes(type: MagicFilterType): Int = when (type) {
        MagicFilterType.NONE -> R.string.filter_none
        MagicFilterType.WHITECAT -> R.string.filter_whitecat
        MagicFilterType.BLACKCAT -> R.string.filter_blackcat
        MagicFilterType.ROMANCE -> R.string.filter_romance
        MagicFilterType.SAKURA -> R.string.filter_sakura
        MagicFilterType.AMARO -> R.string.filter_amaro
        MagicFilterType.BRANNAN -> R.string.filter_brannan
        MagicFilterType.BROOKLYN -> R.string.filter_brooklyn
        MagicFilterType.EARLYBIRD -> R.string.filter_earlybird
        MagicFilterType.FREUD -> R.string.filter_freud
        MagicFilterType.HEFE -> R.string.filter_hefe
        MagicFilterType.HUDSON -> R.string.filter_hudson
        MagicFilterType.INKWELL -> R.string.filter_inkwell
        MagicFilterType.KEVIN -> R.string.filter_kevin
        MagicFilterType.LOMO -> R.string.filter_lomo
        MagicFilterType.N1977 -> R.string.filter_n1977
        MagicFilterType.NASHVILLE -> R.string.filter_nashville
        MagicFilterType.PIXAR -> R.string.filter_pixar
        MagicFilterType.RISE -> R.string.filter_rise
        MagicFilterType.SIERRA -> R.string.filter_sierra
        MagicFilterType.SUTRO -> R.string.filter_sutro
        MagicFilterType.TOASTER2 -> R.string.filter_toaster2
        MagicFilterType.VALENCIA -> R.string.filter_valencia
        MagicFilterType.WALDEN -> R.string.filter_walden
        MagicFilterType.XPROII -> R.string.filter_xproii
        MagicFilterType.ANTIQUE -> R.string.filter_antique
        MagicFilterType.CALM -> R.string.filter_calm
        MagicFilterType.COOL -> R.string.filter_cool
        MagicFilterType.EMERALD -> R.string.filter_emerald
        MagicFilterType.EVERGREEN -> R.string.filter_evergreen
        MagicFilterType.FAIRYTALE -> R.string.filter_fairytale
        MagicFilterType.HEALTHY -> R.string.filter_healthy
        MagicFilterType.NOSTALGIA -> R.string.filter_nostalgia
        MagicFilterType.TENDER -> R.string.filter_tender
        MagicFilterType.SWEETS -> R.string.filter_sweets
        MagicFilterType.LATTE -> R.string.filter_latte
        MagicFilterType.WARM -> R.string.filter_warm
        MagicFilterType.SUNRISE -> R.string.filter_sunrise
        MagicFilterType.SUNSET -> R.string.filter_sunset
        MagicFilterType.SKINWHITEN -> R.string.filter_skinwhiten
        MagicFilterType.CRAYON -> R.string.filter_crayon
        MagicFilterType.SKETCH -> R.string.filter_sketch
        else -> R.string.filter_none
    }

    fun label(context: Context, type: MagicFilterType): String =
        context.getString(labelRes(type))

    @ColorInt
    fun accentColor(context: Context, type: MagicFilterType): Int {
        @ColorInt val color = when (type) {
            MagicFilterType.NONE -> R.color.filter_chip_grey
            MagicFilterType.WHITECAT, MagicFilterType.BLACKCAT,
            MagicFilterType.SUNRISE, MagicFilterType.SUNSET,
            -> R.color.filter_chip_brown_light
            MagicFilterType.COOL -> R.color.filter_chip_blue_dark
            MagicFilterType.EMERALD, MagicFilterType.EVERGREEN -> R.color.filter_chip_blue_darker
            MagicFilterType.FAIRYTALE -> R.color.filter_chip_blue
            MagicFilterType.ROMANCE, MagicFilterType.SAKURA, MagicFilterType.WARM -> R.color.filter_chip_pink
            MagicFilterType.AMARO, MagicFilterType.BRANNAN, MagicFilterType.BROOKLYN,
            MagicFilterType.EARLYBIRD, MagicFilterType.FREUD, MagicFilterType.HEFE,
            MagicFilterType.HUDSON, MagicFilterType.INKWELL, MagicFilterType.KEVIN,
            MagicFilterType.LOMO, MagicFilterType.N1977, MagicFilterType.NASHVILLE,
            MagicFilterType.PIXAR, MagicFilterType.RISE, MagicFilterType.SIERRA,
            MagicFilterType.SUTRO, MagicFilterType.TOASTER2, MagicFilterType.VALENCIA,
            MagicFilterType.WALDEN, MagicFilterType.XPROII,
            -> R.color.filter_chip_brown_dark
            MagicFilterType.ANTIQUE, MagicFilterType.NOSTALGIA -> R.color.filter_chip_green_dark
            MagicFilterType.SKINWHITEN, MagicFilterType.HEALTHY -> R.color.filter_chip_red
            MagicFilterType.SWEETS -> R.color.filter_chip_red_dark
            MagicFilterType.CALM, MagicFilterType.LATTE, MagicFilterType.TENDER -> R.color.filter_chip_brown
            else -> R.color.filter_chip_grey
        }
        return ContextCompat.getColor(context, color)
    }
}
