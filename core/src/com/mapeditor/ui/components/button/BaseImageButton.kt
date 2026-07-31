package com.mapeditor.ui.components.button

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable
import com.mapeditor.ui.themes.EditorFontManager
import com.mapeditor.ui.themes.EditorStyles
import kotlin.math.max
import kotlin.math.min

open class BaseImageButton(
    var labelText: String,
    var iconTexture: Texture,
    var buttonWidth: Float,
    var buttonHeight: Float,
    var iconSize: Float,
    var textSize: Float = 0.2f
) : ImageButton(ImageButtonStyle()) {

    val layoutManager = ButtonLayoutManager(
        labelText, iconTexture, buttonWidth, buttonHeight, iconSize, textSize
    )

    override fun getPrefWidth(): Float = buttonWidth
    override fun getPrefHeight(): Float = buttonHeight


    // 增强对按钮禁用状态的控制
    // 注意：libGDX中的isDisabled是一个字段，而不是属性，所以不能重写

    /**
     * 设置按钮的禁用状态
     * 这是一个自定义方法，用于替代重写isDisabled属性
     */
    fun setButtonDisabled(disabled: Boolean) {
        isDisabled = disabled
        // 当按钮被禁用时，不要改变透明度，这将由外部代码控制
    }

    /**
     * 检查按钮是否被禁用
     */
    fun isButtonDisabled(): Boolean {
        return isDisabled
    }

    init {
        style = ImageButtonStyle().apply {
            up = EditorStyles.upDrawable
            down = EditorStyles.downDrawable
            over = EditorStyles.hoverDrawable
            checked = EditorStyles.selectedDrawable
            checkedOver = EditorStyles.focusDrawable
            disabled = EditorStyles.disabledDrawable

        }

        add(layoutManager.layoutTable).size(buttonWidth, buttonHeight).center()

        setSize(buttonWidth, buttonHeight)
    }

    open fun resize(width: Float, height: Float) {

        buttonWidth = width
        buttonHeight = height
        layoutManager.resize(width, height)
        setSize(buttonWidth, buttonHeight)
    }

    fun updateIconTexture(texture: Texture) {
        iconTexture = texture
        layoutManager.setIconTexture(texture)
        invalidateHierarchy()
    }

    fun updateLabelText(text: String) {
        labelText = text
        layoutManager.setLabelText(text)
        invalidateHierarchy()
    }

}

class ButtonLayoutManager(
    private var labelText: String,
    private var iconTexture: Texture,
    private var buttonWidth: Float,
    private var buttonHeight: Float,
    private val iconSize: Float,
    var textSize: Float = 0.2f
) {
    var label: Label
    var iconImage: Image
    var layoutTable: Table = Table()
    var font: BitmapFont
    private var labelColor = Color(1f, 1f, 1f, 1f) // 默认白色

    init {
        // 初始化字体
        font = EditorFontManager.get(calculateFontSize(), EditorFontManager.Role.Body, "font.ttf")

        label = Label(labelText, Label.LabelStyle(font, labelColor))

        // 初始化图标
        val iconDrawable = TextureRegionDrawable(TextureRegion(iconTexture))
        iconImage = Image(iconDrawable)

        // 设置布局
        updateLayout()
    }

    /**
     * 设置图标和文字的透明度
     */
    fun setAlpha(alpha: Float) {
        // 设置图标的透明度
        iconImage.color.a = alpha

        // 设置文字的透明度
        labelColor.a = alpha
        label.style.fontColor = labelColor
        label.invalidate() // 刷新标签显示
    }

    fun updateLayout() {
        val (scaledWidth, scaledHeight) = calculateScaledSize()
        layoutTable.clear()
        layoutTable.apply {
            add(iconImage).size(scaledWidth, scaledHeight).center()
            if (labelText.isNotEmpty()) {
                row()
                add(label).center().padTop(buttonHeight * 0.02f)
            }
        }
    }

    fun setIconTexture(texture: Texture) {
        iconTexture = texture
        iconImage.drawable = TextureRegionDrawable(TextureRegion(texture))
        updateLayout()
    }

    fun setLabelText(text: String) {
        labelText = text
        label.setText(text)
        updateLayout()
    }

    fun resize(width: Float, height: Float) {

        buttonWidth = width
        buttonHeight = height
        setTxtSize(calculateFontSize().toFloat())
        val (scaledWidth, scaledHeight) = calculateScaledSize()
        iconImage.setSize(scaledWidth, scaledHeight)
        updateLayout()
    }

    fun calculateFontSize(): Int {

        val size = min(buttonWidth, buttonHeight)

        return max((size * textSize).toInt(), 20)
    }

    fun calculateScaledSize(): Pair<Float, Float> {
        val scaleX = buttonWidth / iconTexture.width
        val scaleY = buttonHeight / iconTexture.height
        val scale = min(scaleX, scaleY) * iconSize
        val scaledWidth = iconTexture.width * scale
        val scaledHeight = iconTexture.height * scale
        return Pair(scaledWidth, scaledHeight)
    }

    fun setTxtSize(size: Float) {
        val fontSize = max(size.toInt(), 20)
        font = EditorFontManager.get(fontSize, EditorFontManager.Role.Body, "font.ttf")
        label.style = Label.LabelStyle(font, Color.WHITE)
    }




}
