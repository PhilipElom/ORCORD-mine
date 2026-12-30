package com.music.ochord.data.stats

internal fun replayOwner(email: String?, id: String?) =
    email.orEmpty().trim().lowercase(java.util.Locale.ROOT).ifEmpty { if (id.isNullOrBlank()) "" else "id:" + id.lowercase(java.util.Locale.ROOT) }

object PrivateListening {
    val active = kotlinx.coroutines.flow.MutableStateFlow(false)
}
