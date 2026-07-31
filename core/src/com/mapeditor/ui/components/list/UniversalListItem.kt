package com.mapeditor.ui.components.list

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable
import com.badlogic.gdx.utils.Align
import com.mapeditor.ui.components.button.BaseImageButton
import com.mapeditor.ui.themes.EditorFontManager
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.utils.TextureManager

/**
 * 通用列表项视图组件
 * 可以显示图标、主文本和副文本
 */
class UniversalListItem : Table() {
    private var boundData: ListItemData? = null
    private var itemClickListener: ((ListItemData) -> Unit)? = null

    private val labelMain: Label
    private val labelSub: Label
    private val imageButton: BaseImageButton
    private val textContainer: Table

    companion object {
        fun loadDefaultTexture() {
            // Warm up cache / ensure the default icon exists.
            TextureManager["icon/none.png"]
        }

        // Texture lifecycle is owned by TextureManager.
    }

    init {
        // 确保默认纹理已加载
        loadDefaultTexture()

        // 设置表格对齐
        align(Align.left)

        // 初始化主标签
        val mainFont = EditorFontManager.get(20, EditorFontManager.Role.Body, "font.ttf")
        labelMain = Label("", Label.LabelStyle(mainFont, Color.BLACK)).apply {
            setEllipsis("...")
            setAlignment(Align.left)
            setWrap(false)
        }

        // 初始化副标签
        val subFont = EditorFontManager.get(16, EditorFontManager.Role.Small, "font.ttf")
        labelSub = Label("", Label.LabelStyle(subFont, Color.GRAY)).apply {
            setEllipsis("...")
            setAlignment(Align.left)
            setWrap(false)
        }

        // 初始化图标按钮
        val initialTexture = TextureManager["icon/none.png"]
        imageButton = BaseImageButton("", initialTexture, EditorStyles.BUTTON_SMALL_WiDTH * 0.6f, EditorStyles.BUTTON_SMALL_HEIGHT * 0.6f, 0.9f).apply {
            isTransform = true
        }

        // 创建文本容器，用于垂直排列主文本和副文本
        textContainer = Table().apply {
            align(Align.left)
            add(labelMain).expandX().fillX().align(Align.left).row()
            add(labelSub).expandX().fillX().align(Align.left)
        }

        // 布局：图标在左，文本容器在右
        add(imageButton).padLeft(10f).padRight(10f).align(Align.left)
        add(textContainer).expandX().fillX().align(Align.left).padRight(10f)

        // 设置整体边距
        pad(5f)

        // 添加点击监听器
        addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                boundData?.let { data ->
                    itemClickListener?.invoke(data)
                }
            }
        })
    }

    /**
     * 绑定数据到视图
     */
    fun bind(data: ListItemData, itemHeight: Float, clickListener: ((ListItemData) -> Unit)? = null) {
        this.boundData = data
        this.itemClickListener = clickListener

        // 更新主文本
        labelMain.setText(data.getDisplayText())

        // 更新副文本
        val subText = data.getSubText()
        if (subText != null && subText.isNotEmpty()) {
            labelSub.setText(subText)
            labelSub.isVisible = true
        } else {
            labelSub.isVisible = false
        }

        // 更新图标
        val path = data.getIconPath()
        val texture = if (path.isNullOrEmpty()) TextureManager["icon/none.png"] else TextureManager[path]
        imageButton.layoutManager.iconImage.setDrawable(TextureRegionDrawable(TextureRegion(texture)))
        imageButton.isVisible = true
    }

    /**
     * 获取绑定的数据
     */
    fun getBoundData(): ListItemData? = boundData

    /**
     * 重置视图状态，用于对象池复用
     */
    fun resetView() {
        boundData = null
        itemClickListener = null
        labelMain.setText("")
        labelSub.setText("")
        labelSub.isVisible = false
        imageButton.isVisible = true
    }
}
