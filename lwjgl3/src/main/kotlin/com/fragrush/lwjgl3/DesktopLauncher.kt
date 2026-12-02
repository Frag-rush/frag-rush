package com.fragrush.lwjgl3

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import com.fragrush.FragRush

fun main() {
    val configuration = Lwjgl3ApplicationConfiguration().apply {
        setTitle("Frag Rush")
        setWindowedMode(960, 540)
        setWindowSizeLimits(640, 360, -1, -1)
        setForegroundFPS(60)
        useVsync(true)
    }
    Lwjgl3Application(FragRush(), configuration)
}
