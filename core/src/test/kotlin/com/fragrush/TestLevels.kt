package com.fragrush

import com.badlogic.gdx.files.FileHandle
import java.io.File

internal object TestLevels {
    val yardFile = FileHandle(File(requireNotNull(javaClass.getResource("/loading-yard.tmx")).toURI()))
    val yard = TiledLevelLoader { yardFile }.load(Arena.YARD_MAP)
    val campaign = Arena.trainingLevels + yard
}
