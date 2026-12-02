package com.fragrush

internal enum class ShotCue(val assetPath: String) {
    LAUNCH("sfx/launch.wav"),
    BOUNCE("sfx/bounce.wav"),
    RELAY("sfx/relay.wav"),
    BLAST("sfx/blast.wav"),
    GUARD_BODY("sfx/guard-body.wav"),
    GUARD_HEAD("sfx/guard-head.wav"),
}

internal data class ShotEvent(
    val cue: ShotCue,
    val x: Float,
    val y: Float,
    val strength: Float = 1f,
    val target: RelayTarget? = null,
)
