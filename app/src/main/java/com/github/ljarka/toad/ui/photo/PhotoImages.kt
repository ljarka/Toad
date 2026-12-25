package com.github.ljarka.toad.ui.photo

import android.content.Context
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.github.ljarka.toad.BuildConfig
import io.github.jan.supabase.storage.authenticatedStorageItem

/**
 * Coil request for an uploaded photo in the private `mushroom-photos` bucket (ADR-0009).
 * `Coil3Integration` adds the session token (or the anon key for guests); storage RLS decides access.
 */
internal fun photoImageRequest(context: Context, storagePath: String): ImageRequest =
    ImageRequest.Builder(context)
        .data(authenticatedStorageItem("mushroom-photos", storagePath))
        .memoryCacheKey(storagePath)
        // The integration sends only Authorization; publishable keys also need the apikey header.
        .httpHeaders(NetworkHeaders.Builder().set("apikey", BuildConfig.SUPABASE_ANON_KEY).build())
        .build()
