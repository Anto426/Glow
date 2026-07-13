package com.anto426.glo.ui.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf

enum class GloMotionDuration(val millis: Int) {
    Instant(0),
    Short(140),
    Medium(220),
    Long(320)
}

@Stable
data class GloMotionProfile(
    val enabled: Boolean = true
) {
    fun duration(token: GloMotionDuration): Int {
        return if (enabled) token.millis else 0
    }
}

val LocalGloMotionProfile = compositionLocalOf { GloMotionProfile() }

object MotionCenter {
    @Composable
    fun profile(): GloMotionProfile = LocalGloMotionProfile.current

    @Composable
    fun <T> tweenSpec(duration: GloMotionDuration = GloMotionDuration.Medium): FiniteAnimationSpec<T> {
        val profile = profile()
        return if (profile.enabled) {
            tween(durationMillis = profile.duration(duration), easing = EaseInOutCubic)
        } else {
            snap()
        }
    }
}
