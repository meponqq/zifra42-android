package ru.zifra42.app.core.notifications

import android.content.Context

/** Pure FOSS no-op push transport for the `community` flavor (zero Google dependencies). */
internal object FlavorPushTransport {
    fun isFcmActive(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = false

    suspend fun fetchToken(@Suppress("UNUSED_PARAMETER") context: Context): String? = null
}
