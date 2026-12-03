package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.physics.box2d.Box2D
import ktx.app.KtxGame
import ktx.app.KtxScreen

class FragRush : KtxGame<KtxScreen>(clearScreen = false) {
    private lateinit var levels: List<Level>
    private lateinit var progress: PlayerProgress
    private lateinit var sounds: ShotSounds

    override fun create() {
        Box2D.init()
        levels = Arena.trainingLevels + TiledLevelLoader().load(Arena.YARD_MAP)
        progress = PlayerProgress(Gdx.app.getPreferences(PlayerProgress.PREFERENCES_NAME), levels.size)
        sounds = ShotSounds()
        addScreen(MenuScreen(levels, progress, ::openLevel))
        setScreen<MenuScreen>()
    }

    private fun openLevel(levelIndex: Int) {
        if (!progress.canPlay(levelIndex)) return
        val run = LevelRun(levels, levelIndex, progress::recordCompletion)
        addScreen(PrototypeScreen(run, sounds, ::returnToMenu))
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
