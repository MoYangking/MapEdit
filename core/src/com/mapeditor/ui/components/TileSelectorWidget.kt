// File: TileSelectorWidget.kt
package com.mapeditor.ui.components

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.scenes.scene2d.ui.Widget
import com.mapeditor.core.interfaces.ITilesetData
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.interfaces.selector.ITileSelector
import com.mapeditor.core.models.map.TilesetData
import com.mapeditor.render.tileselect.TileSelectorRenderer
import com.mapeditor.ui.listeners.TileSelectorInputListener
import kotlin.math.floor

class TileSelectorWidget(
    private val tileset: TilesetData,
    val camera: OrthographicCamera,
    var mapData: IMapData
) : Widget(), ITileSelector {

    private val renderer = TileSelectorRenderer(camera, tileset, mapData)
    private val listeners = mutableListOf<(Int) -> Unit>()

    override var selectedTileId: Int = 0
        set(value) {
            val oldValue = field
            field = value
            if (oldValue != value) {
                listeners.forEach { it(value) }
            }
        }

    init {
        // 初始化相机
        camera.setToOrtho(false)

        addListener(TileSelectorInputListener(this))

    }

    override fun draw(batch: Batch, parentAlpha: Float) {
        validate()
        camera.update()
        // 保存原始投影矩阵
        val oldProjectionMatrix = batch.projectionMatrix.cpy()

        // 设置相机投影矩阵
        batch.projectionMatrix = camera.combined

        // 渲染瓦片和网格
        renderer.render(batch, parentAlpha)

        // 恢复原始投影矩阵
        batch.projectionMatrix = oldProjectionMatrix
    }

    override fun layout() {
        // 更新相机视口尺寸
        if (width > 0 && height > 0) {
            camera.viewportWidth = width
            camera.viewportHeight = height
            camera.position.set(width / 2, height / 2, 0f)
            camera.update()
        }
    }

    override fun setTileSet(tilesetData: ITilesetData) {
        renderer.setTileSet(tilesetData as TilesetData)
    }

    override fun getSelectedTile() = tileset.tiles?.find { it.id == selectedTileId - tileset.firstGid }

    override fun addSelectionChangeListener(listener: (Int) -> Unit) {
        listeners.add(listener)
    }

    override fun removeSelectionChangeListener(listener: (Int) -> Unit) {
        listeners.remove(listener)
    }

    // 获取指定坐标的瓦片ID（调用了下面的 getTileId 方法）
    fun getTileIdAt(x: Float, y: Float): Int {

        return getTileId(x, y)
    }

    // 设置选中的瓦片
    fun selectTileAt(index: Int) {
        renderer.setSelection(index)
        if (index >= 0) {
            selectedTileId = tileset.firstGid + index
        }
    }

    /**
     * 根据屏幕坐标获取对应的瓦片ID。这里对 worldCoords 应用了相机缩放，
     * 将点击坐标转换为原始纹理的像素坐标，再进行 y 轴翻转，从而修正缩放带来的误差。
     */
    fun getTileId(screenX: Float, screenY: Float): Int {

        val screenCoords = this.stage.stageToScreenCoordinates(Vector2(screenX, screenY))

        // 1. 转换屏幕坐标到世界坐标
        val worldCoords = camera.unproject(Vector3(screenCoords.x, screenCoords.y, 0f))

        // 3. 将 worldCoords 按相机缩放还原为原始纹理坐标，并翻转 y 轴
        val textureX = worldCoords.x
        val textureY = (tileset.tileCount/tileset.columns) * tileset.tileHeight - worldCoords.y
        val adjustedCoords = Vector2(textureX, textureY)

        // 4. 获取瓦片集参数
        val tileWidth = tileset.tileWidth.toFloat()
        val tileHeight = tileset.tileHeight.toFloat()
        val columns = tileset.columns

        // 5. 计算瓦片在图集中的行列位置（考虑边距和间距）
        val adjustedX = adjustedCoords.x
        val adjustedY = adjustedCoords.y

        val col = floor(adjustedX / (tileWidth)).toInt()
        val row = floor(adjustedY / (tileHeight)).toInt()

        // 6. 验证坐标有效性
        if (col < 0 || row < 0 || col >= columns) {
            return -1
        }

        // 7. 计算一维索引
        val index = row * columns + col

        // 8. 确保索引在有效范围内
        if (index < 0 || index >= tileset.tileCount) {
            return -1
        }

        renderer.setSelection(index)
        return tileset.firstGid + index
    }
}
