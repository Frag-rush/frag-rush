package com.fragrush

import com.badlogic.gdx.physics.box2d.Box2D
import ktx.app.KtxGame
import ktx.app.KtxScreen

class FragRush : KtxGame<KtxScreen>(clearScreen = false) {
    override fun create() {
        Box2D.init()
        addScreen(PrototypeScreen())
        setScreen<PrototypeScreen>()
    }
}
