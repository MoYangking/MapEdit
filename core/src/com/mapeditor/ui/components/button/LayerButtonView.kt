package com.mapeditor.ui.components.button

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable
import com.mapeditor.core.interfaces.renderer.map.ILayerRenderer
import com.mapeditor.core.interfaces.renderer.map.IObjectGroupRenderer
import com.mapeditor.render.map.ObjectGroupRenderer
import com.mapeditor.utils.TextureManager

sealed class LayerManagerItem {
    abstract val displayName: String
    abstract var isVisible: Boolean
    abstract fun renderToTexture(scale: Float): Texture

    data class TileLayer(val renderer: ILayerRenderer) : LayerManagerItem() {
        override val displayName: String
            get() = renderer.layerData.name

        override var isVisible: Boolean
            get() = renderer.layerData.isVisible
            set(value) {
                renderer.layerData.isVisible = value
            }

        override fun renderToTexture(scale: Float): Texture = renderer.renderToTexture(scale)
    }

    data class ObjectGroup(val renderer: IObjectGroupRenderer) : LayerManagerItem() {
        override val displayName: String
            get() = renderer.objectGroupData.name

        override var isVisible: Boolean
            get() = renderer.isVisible
            set(value) {
                renderer.isVisible = value
            }

        override fun renderToTexture(scale: Float): Texture {
            val impl = renderer as? ObjectGroupRenderer
            return impl?.renderToTexture(scale) ?: TextureManager["icon/none.png"]
        }
    }

    val identity: Any
        get() = when (this) {
            is TileLayer -> renderer
            is ObjectGroup -> renderer
        }
}

class LayerButtonView(
    labelText: String,
    iconTexture: Texture,
    buttonWidth: Float,
    buttonHeight: Float,
    iconSize: Float,
    var item: LayerManagerItem
) : SelectableImageButton(labelText, iconTexture, buttonWidth, buttonHeight, iconSize) {

    private val viewDrawable = TextureRegionDrawable(TextureManager["icon/view.png"])
    private val viewOffDrawable = TextureRegionDrawable(TextureManager["icon/viewoff.png"])
    internal val viewImage = Image(viewDrawable)

    val tileLayerRenderer: ILayerRenderer?
        get() = (item as? LayerManagerItem.TileLayer)?.renderer

    val objectGroupRenderer: IObjectGroupRenderer?
        get() = (item as? LayerManagerItem.ObjectGroup)?.renderer

    var isVisibleItem: Boolean = item.isVisible
        set(value) {
            field = value
            viewImage.drawable = if (value) viewDrawable else viewOffDrawable
            item.isVisible = value
        }

    init {
        // 创建新的布局表格
        val newLayoutTable = Table().apply {
            // 添加原有的布局表格
            add(layoutManager.layoutTable).center()
            // 添加新的行
            row()
            // 添加可见性图标
            add(viewImage)
                .size(buttonWidth * iconSize * 0.2f, buttonHeight * iconSize * 0.2f)
                .center()
                .padTop(if (buttonHeight * 0.02f > 20) 20f else buttonHeight * 0.02f)
        }

        // 清除原有的单元格内容并添加新的布局表格
        clearChildren()
        add(newLayoutTable).size(buttonWidth, buttonHeight).center()
    }

    override fun resize(width: Float, height: Float) {
        super.resize(width, height)

        // 更新可见性图标的大小
        val scaleX = width / iconTexture.width
        val scaleY = height / iconTexture.height
        val scale = if (scaleX < scaleY) scaleX else scaleY
        val scaledWidth = iconTexture.width * scale
        val scaledHeight = iconTexture.height * scale

        // 获取包含layoutManager.layoutTable的单元格
        val cell = (getChild(0) as Table).getCell(viewImage)
        cell.size(scaledWidth * iconSize * 0.2f, scaledHeight * iconSize * 0.2f)
            .padTop(if (height * 0.02f > 20) 20f else height * 0.02f)

        // 更新可见性图标状态
        viewImage.drawable = if (isVisibleItem) viewDrawable else viewOffDrawable
    }
}
