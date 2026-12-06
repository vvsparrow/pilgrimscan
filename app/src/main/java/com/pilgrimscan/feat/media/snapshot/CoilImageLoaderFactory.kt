package com.pilgrimscan.feat.media.snapshot

import android.content.Context
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.Call

object CoilImageLoaderFactory {
    fun create(
        context: Context,
        callFactory: Call.Factory,
    ): ImageLoader =
        ImageLoader
            .Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { callFactory }))
            }.build()
}
