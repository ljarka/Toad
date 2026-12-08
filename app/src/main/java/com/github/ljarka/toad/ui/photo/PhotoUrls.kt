package com.github.ljarka.toad.ui.photo

import com.github.ljarka.toad.BuildConfig

/** Public Storage URL of an uploaded photo (bucket `mushroom-photos`, ADR-0005). */
internal fun photoPublicUrl(storagePath: String): String =
    "${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/public/mushroom-photos/" +
        storagePath.split('/').joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8") }
