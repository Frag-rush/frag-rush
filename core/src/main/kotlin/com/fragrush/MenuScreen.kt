package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.InputMultiplexer
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.PixmapTextureData
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable
import com.badlogic.gdx.utils.viewport.FitViewport
import ktx.app.KtxScreen
import ktx.app.clearScreen

internal class MenuScreen(
    private val levels: List<Level>,
    private val progress: PlayerProgress,
    private val openLevel: (Int) -> Unit,
) : KtxScreen {
    private val stage = Stage(FitViewport(960f, 540f))
    private val shapes = ShapeRenderer()
    private val pixelData = Pixmap(1, 1, Pixmap.Format.RGBA8888).apply {
        setColor(Color.WHITE)
        fill()
    }
    private val pixel = Texture(PixmapTextureData(pixelData, null, false, false, true))
    private val swatch = TextureRegionDrawable(TextureRegion(pixel))
    private val titleFont = font(3.5f)
    private val bodyFont = font(1.65f)
    private val white = Color.valueOf("F2F7FC")
    private val pale = Color.valueOf("ADBED4")
    private val mint = Color.valueOf("62E6A7")
    private val navy = Color.valueOf("0C1729")
    private val grid = Color.valueOf("17273F")
    private val teal = Color.valueOf("48C7F4")
    private val amber = Color.valueOf("FFAE5C")
    private val primaryStyle = buttonStyle("48C7F4", "8ADCFA", "27A8D7", navy)
    private val secondaryStyle = buttonStyle("263953", "334D6C", "1B2A40", white)
    private val clearedStyle = buttonStyle("203C3C", "2A4D4C", "182F31", mint)
    private var selectingLevel = false

    private val navigation = object : InputAdapter() {
        override fun keyDown(keycode: Int): Boolean {
            if (!selectingLevel || (keycode != Input.Keys.ESCAPE && keycode != Input.Keys.BACK)) return false
            showHome()
            return true
        }
    }
    private val input = InputMultiplexer(navigation, stage)

    override fun show() {
        showHome()
        Gdx.input.inputProcessor = input
    }

    private fun showHome() {
        val layout = resetPage()
        selectingLevel = false
        Gdx.input.setCatchKey(Input.Keys.BACK, false)
        val playLabel = when {
            progress.allCleared -> "Play again"
            progress.completedCount == 0 -> "Play"
            else -> "Continue"
        }
        layout.add(Label("FRAG RUSH", Label.LabelStyle(titleFont, white))).left().padTop(50f).row()
        val progressLabel = "${progress.completedCount} / ${levels.size} levels cleared"
        layout.add(Label(progressLabel, Label.LabelStyle(bodyFont, pale))).left().padTop(10f).row()
        layout.add(button(playLabel, primaryStyle) { openLevel(progress.continueLevelIndex) })
            .size(288f, 64f).left().padTop(42f).row()
        layout.add(button("Select level", secondaryStyle, ::showLevels)).size(288f, 64f).left().padTop(14f)
    }

    private fun showLevels() {
        val layout = resetPage()
        selectingLevel = true
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        layout.add(Label("SELECT LEVEL", Label.LabelStyle(titleFont, white)))
            .colspan(levels.size).left().padTop(24f).padBottom(32f).row()
        val cardWidth = minOf(260f, (848f - 16f * levels.lastIndex) / levels.size)
        for ((index, level) in levels.withIndex()) {
            val cleared = index < progress.completedCount
            val available = progress.canPlay(index)
            val status = when {
                cleared -> "Cleared"
                available -> "Ready"
                else -> "Locked"
            }
            val style = when {
                cleared -> clearedStyle
                available -> primaryStyle
                else -> secondaryStyle
            }
            val card = button("${index + 1}\n${level.name}\n$status", style) { openLevel(index) }
            card.isDisabled = !available
            val rightGap = if (index == levels.lastIndex) 0f else 16f
            layout.add(card).width(cardWidth).height(150f).padRight(rightGap)
        }
        layout.row()
        layout.add(button("Back", secondaryStyle, ::showHome)).size(176f, 56f).left().padTop(30f)
    }

    private fun resetPage(): Table {
        stage.clear()
        val layout = Table().apply {
            setFillParent(true)
            top().left().pad(56f)
        }
        stage.addActor(layout)
        return layout
    }

    private fun button(text: String, style: TextButton.TextButtonStyle, onClick: () -> Unit): TextButton =
        TextButton(text, style).apply {
            addListener(object : ChangeListener() {
                override fun changed(event: ChangeEvent, actor: Actor) {
                    if (!isDisabled) onClick()
                }
            })
        }

    private fun buttonStyle(up: String, over: String, down: String, text: Color) =
        TextButton.TextButtonStyle(swatch.tint(Color.valueOf(up)), swatch.tint(Color.valueOf(down)), null, bodyFont)
            .apply {
                this.over = swatch.tint(Color.valueOf(over))
                disabled = swatch.tint(Color.valueOf("182338"))
                fontColor = text
                disabledFontColor = pale
            }

    override fun render(delta: Float) {
        clearScreen(0.021f, 0.036f, 0.065f, 1f)
        stage.viewport.apply()
        shapes.projectionMatrix = stage.camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = navy
        shapes.rect(0f, 0f, 960f, 540f)
        shapes.color = grid
        for (x in 48..912 step 48) shapes.rect(x.toFloat(), 0f, 1f, 540f)
        for (y in 48..528 step 48) shapes.rect(0f, y.toFloat(), 960f, 1f)
        if (!selectingLevel) drawRelay()
        shapes.end()
        stage.act(delta)
        stage.draw()
    }

    private fun drawRelay() {
        shapes.color = grid
        shapes.circle(690f, 270f, 163f, 96)
        shapes.color = navy
        shapes.circle(690f, 270f, 160f, 96)
        shapes.color = if (progress.allCleared) mint else teal
        shapes.circle(690f, 270f, 103f, 96)
        shapes.color = navy
        shapes.circle(690f, 270f, 79f, 96)
        shapes.color = if (progress.allCleared) mint else teal
        shapes.circle(690f, 270f, 35f, 48)
        shapes.color = white
        shapes.circle(690f, 270f, 11f, 32)
        shapes.color = amber
        shapes.circle(808f, 381f, 13f, 32)
    }

    override fun resize(width: Int, height: Int) = stage.viewport.update(width, height, true)

    override fun hide() {
        stage.unfocusAll()
        if (Gdx.input.inputProcessor === input) Gdx.input.inputProcessor = null
    }

    override fun dispose() {
        hide()
        stage.dispose()
        shapes.dispose()
        titleFont.dispose()
        bodyFont.dispose()
        pixel.dispose()
        pixelData.dispose()
    }

    private fun font(scale: Float) = BitmapFont().apply {
        data.setScale(scale)
        region.texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
    }
}
