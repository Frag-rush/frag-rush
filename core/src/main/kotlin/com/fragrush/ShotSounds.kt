package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.utils.Disposable

internal class ShotSounds : Disposable {
    private val clips = ShotCue.entries.associateWith { Gdx.audio.newSound(Gdx.files.internal(it.assetPath)) }

    fun play(event: ShotEvent) {
        val sound = clips.getValue(event.cue)
        when (event.cue) {
            ShotCue.LAUNCH -> sound.play(0.55f)
            ShotCue.BOUNCE -> sound.play(0.25f + 0.35f * event.strength, 0.86f + 0.22f * event.strength, 0f)
            ShotCue.RELAY -> {
                sound.stop()
                sound.play(0.7f)
            }
            ShotCue.BLAST -> sound.play(0.55f)
            ShotCue.GUARD_BODY -> sound.play(0.36f + 0.24f * event.strength)
            ShotCue.GUARD_HEAD -> sound.play(0.41f + 0.24f * event.strength)
        }
    }

    fun stop() = clips.values.forEach { it.stop() }

    override fun dispose() = clips.values.forEach { it.dispose() }
}
