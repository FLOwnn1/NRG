package com.example.util

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import com.example.BuildConfig

/**
 * Centralized device-tier detection tailored for 1 GB RAM TV boxes, legacy Android boxes,
 * and standard mobile phones.
 */
object DevicePerformance {

    val isTvEdition: Boolean
        get() = BuildConfig.IS_TV_EDITION

    @Volatile
    private var cachedInfo: PerformanceProfile? = null

    data class PerformanceProfile(
        val totalRamMb: Long,
        val isRealTvDevice: Boolean,
        val isTvMode: Boolean,
        val isUltraLowRam: Boolean,
        val isLowEndDevice: Boolean,
    )

    fun profile(context: Context): PerformanceProfile {
        cachedInfo?.let { return it }
        val appContext = context.applicationContext ?: context
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val uiMode = appContext.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isRealTv = uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION

        val memInfo = ActivityManager.MemoryInfo()
        val totalRamMb = runCatching {
            am?.getMemoryInfo(memInfo)
            memInfo.totalMem / (1024L * 1024L)
        }.getOrDefault(0L)

        // Many cheap Amlogic/Rockchip/Allwinner 1 GB TV boxes report isLowRamDevice=false,
        // so also inspect actual physical RAM.
        val isLowRamFlag = am?.isLowRamDevice == true
        val isUltraLowRam = isLowRamFlag ||
            (totalRamMb in 1L..1650L) ||
            (isTvEdition && totalRamMb in 1L..2200L) ||
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.N_MR1
        val isLowEnd = isUltraLowRam ||
            isTvEdition ||
            (totalRamMb in 1L..2400L) ||
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.P

        return PerformanceProfile(
            totalRamMb = totalRamMb,
            isRealTvDevice = isRealTv,
            isTvMode = isTvEdition || isRealTv,
            isUltraLowRam = isUltraLowRam,
            isLowEndDevice = isLowEnd,
        ).also { cachedInfo = it }
    }
}
