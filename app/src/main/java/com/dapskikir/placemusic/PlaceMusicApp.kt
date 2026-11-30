package com.dapskikir.placemusic

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.dapskikir.placemusic.data.remote.HttpClientProvider
import com.dapskikir.placemusic.data.remote.MusicRepository

class PlaceMusicApp : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        HttpClientProvider.init(this)
        MusicRepository.init()
    }

    /**
     * Small image memory footprint on purpose — PlaceMusic targets low-RAM
     * devices, so covers are decoded at thumbnail size only.
     */
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.12)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .crossfade(120)
            .respectCacheHeaders(false)
            .build()
    }
}
