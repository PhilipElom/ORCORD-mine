package com.music.ochord.ui.performance

import kotlinx.coroutines.flow.MutableStateFlow

internal object PowerState {
    val saving = MutableStateFlow(false)
}

internal fun requestFastFrames(enabled: Boolean, focused: Boolean, saving: Boolean, interactive: Boolean) =
    enabled && focused && !saving && interactive
