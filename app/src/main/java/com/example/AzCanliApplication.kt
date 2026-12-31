package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.util.DevicePerformance
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AzCanliApplication : Application(), ImageLoaderFactory {

    val performanceProfile by lazy { DevicePerformance.profile(this) }

    val isLowEndDevice: Boolean
        get() = performanceProfile.isLowEndDevice

    private var cachedImageLoader: ImageLoader? = null

    override fun newImageLoader(): ImageLoader {
        val perf = performanceProfile
        val ultraLow = perf.isUltraLowRam
        val tvMode = perf.isTvMode

        val logoDispatcher = Dispatcher().apply {
            maxRequests = when {
                ultraLow && tvMode -> 2
                ultraLow || tvMode -> 3
                perf.isLowEndDevice -> 4
                else -> 8
            }
            maxRequestsPerHost = if (ultraLow || tvMode) 1 else 2
        }

        val logoHttpClient = OkHttpClient.Builder()
            .dispatcher(logoDispatcher)
            .connectionPool(
                if (ultraLow || tvMode) ConnectionPool(2, 15, TimeUnit.SECONDS)
                else ConnectionPool(4, 30, TimeUnit.SECONDS)
            )
            .connectTimeout(if (ultraLow || tvMode) 8 else 12, TimeUnit.SECONDS)
            .readTimeout(if (ultraLow || tvMode) 10 else 15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header(
                        "User-Agent",
                        "NRG/2.0 (Android; IPTV Channel Logo Loader)"
                    )
                    .header("Accept", "image/webp,image/png,image/jpeg,image/*,*/*;q=0.8")
                    .build()
                var response = chain.proceed(request)
                // Only retry HTTP 429 on non-low-RAM mobile devices; avoid blocking threads on 1 GB TV boxes
                if (response.code == 429 && !ultraLow && !tvMode) {
                    response.close()
                    runCatching { Thread.sleep(500) }
                    response = chain.proceed(request)
                }
                response
            }
            .build()

        val memoryPercent = when {
            ultraLow -> 0.04
            tvMode || perf.isLowEndDevice -> 0.06
            else -> 0.12
        }
        val diskBytes = when {
            ultraLow -> 8L * 1024L * 1024L
            tvMode || perf.isLowEndDevice -> 12L * 1024L * 1024L
            else -> 24L * 1024L * 1024L
        }

        return ImageLoader.Builder(this)
            .okHttpClient(logoHttpClient)
            // Disable hardware bitmaps on low-RAM/TV boxes to avoid Mali-400/450 driver crashes & stalls
            .allowHardware(!ultraLow && !tvMode && !perf.isLowEndDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            .allowRgb565(true)
            .bitmapConfig(if (ultraLow || tvMode) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
            .crossfade(!perf.isLowEndDevice && !tvMode)
            .respectCacheHeaders(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(memoryPercent)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("channel_logos_cache"))
                    .maxSizeBytes(diskBytes)
                    .build()
            }
            .build()
            .also { cachedImageLoader = it }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        ) {
            cachedImageLoader?.memoryCache?.clear()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        cachedImageLoader?.memoryCache?.clear()
    }
}
