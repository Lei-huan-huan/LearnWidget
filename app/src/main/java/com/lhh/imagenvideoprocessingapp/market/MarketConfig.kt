package com.lhh.imagenvideoprocessingapp.market

import com.lhh.imagenvideoprocessingapp.BuildConfig

object MarketConfig {
    val isChina: Boolean get() = BuildConfig.MARKET == "china"
    val isGlobal: Boolean get() = BuildConfig.MARKET == "global"
    val useMlKit: Boolean get() = BuildConfig.USE_ML_KIT
}
