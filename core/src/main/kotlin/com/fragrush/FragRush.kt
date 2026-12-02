package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.physics.box2d.Box2D
import ktx.app.KtxGame
import ktx.app.KtxScreen

class FragRush : KtxGame<KtxScreen>(clearScreen = false) {
    private lateinit var progress: PlayerProgress
    private lateinit var sounds: ShotSounds

    override fun create() {
        Box2D.init()
        progress = PlayerProgress(Gdx.app.getPreferences(PlayerProgress.PREFERENCES_NAME))
        sounds = ShotSounds()
        addScreen(MenuScreen(progress, ::openLevel))
        setScreen<MenuScreen>()
    }

    private fun openLevel(levelIndex: Int) {
        if (!progress.canPlay(levelIndex)) return
        addScreen(PrototypeScreen(levelIndex, progress::recordCompletion, sounds, ::returnToMenu))
        setScreen<PrototypeScreen>()
    }

    private fun returnToMenu() {
        setScreen<MenuScreen>()
        removeScreen<PrototypeScreen>()?.dispose()
    }

    override fun dispose() {
        super.dispose()
        if (::sounds.isInitialized) sounds.dispose()
    }
}
