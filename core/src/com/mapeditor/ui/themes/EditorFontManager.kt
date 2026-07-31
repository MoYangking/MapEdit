package com.mapeditor.ui.themes

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import com.badlogic.gdx.utils.Disposable

/**
 * Centralized font cache using incremental glyph generation.
 *
 * This avoids caching by dynamic text content and prevents missing glyphs for runtime strings.
 *
 * NOTE: When `incremental = true`, the returned [BitmapFont] keeps a reference to the underlying
 * [FreeTypeFontGenerator] for on-demand glyph generation. Therefore the generator MUST stay alive
 * for the lifetime of the font, otherwise it may crash on Android in libgdx-freetype (SIGSEGV).
 */
object EditorFontManager : Disposable {
    enum class Role { Title, Body, Small }

    private data class Key(val fontFilePath: String, val size: Int, val role: Role)

    private data class Entry(val font: BitmapFont, val generator: FreeTypeFontGenerator)

    private val fontMap = mutableMapOf<Key, Entry>()

    fun get(
        fontSize: Int,
        role: Role = Role.Body,
        fontFilePath: String = "font.ttf"
    ): BitmapFont {
        val safeSize = fontSize.coerceIn(12, 96)
        val key = Key(fontFilePath, safeSize, role)
        return fontMap.getOrPut(key) {
            val generator = FreeTypeFontGenerator(Gdx.files.internal(fontFilePath))
            val parameter = FreeTypeFontGenerator.FreeTypeFontParameter().apply {
                size = safeSize
                color = Color.WHITE
                incremental = true
                characters = FreeTypeFontGenerator.DEFAULT_CHARS
            }
            val font = generator.generateFont(parameter)
            Entry(font, generator)
        }.font
    }

    override fun dispose() {
        // Dispose fonts first, then their generators (incremental fonts depend on generator lifetime).
        fontMap.values.forEach { entry ->
            try {
                entry.font.dispose()
            } catch (_: Exception) {
            }
        }
        fontMap.values.forEach { entry ->
            try {
                entry.generator.dispose()
            } catch (_: Exception) {
            }
        }
        fontMap.clear()
    }
}
