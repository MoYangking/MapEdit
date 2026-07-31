package com.mapeditor.render.tileselect

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.Disposable
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.models.map.TilesetData

class TileSelectorRenderer(
    var camera: OrthographicCamera,
    private var tileset: TilesetData,
    var mapData: IMapData
) : Disposable {

    private val shapeRenderer = ShapeRenderer()
    private var showGrid = true
    private val gridColor = Color(0f, 0f, 0f, 1f)
    private val selectionColor = Color(1f, 1f, 0f, 0.5f)
    private var selectedTileIndex = -1

    fun render(batch: Batch, parentAlpha: Float) {
        // 渲染瓦片图像
        renderTiles(batch, parentAlpha)

        // 结束批处理准备绘制线条
        batch.end()

        // 设置混合模式
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        // 渲染网格
        if (showGrid) {
            renderGrid()
        }

        // 渲染选中框
        if (selectedTileIndex >= 0) {
            renderSelection()
        }

        // 恢复批处理
        batch.begin()
    }

    private fun renderTiles(batch: Batch, parentAlpha: Float) {
        val tileWidth = tileset.tileWidth.toFloat()
        val tileHeight = tileset.tileHeight.toFloat()

        // 渲染所有瓦片
        for (i in 0 until tileset.tilesTexture.size) {
            val texture = tileset.tilesTexture[i]

            val row = i / tileset.columns
            val col = i % tileset.columns

            val x = col * tileWidth
            val y = (tileset.tileCount / tileset.columns - row - 1) * (tileHeight)

            batch.draw(
                texture,
                x,
                y,
                tileWidth.toFloat() / 2,
                tileHeight.toFloat() / 2,
                tileWidth.toFloat(),
                tileHeight.toFloat(),
                1f,
                1f,
                0f
            )
        }
    }

    private fun renderGrid() {
        val tileWidth = tileset.tileWidth.toFloat()
        val tileHeight = tileset.tileHeight.toFloat()

        shapeRenderer.projectionMatrix = camera.combined
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line)
        shapeRenderer.color = gridColor

        // 计算网格尺寸
        val cols = tileset.columns
        val rows = tileset.tileCount / cols

        val totalWidth = cols * tileWidth
        val totalHeight = rows * tileHeight

        // 绘制水平线
        for (row in 0..rows) {
            val y = row * (tileHeight)
            shapeRenderer.line(0f, y, totalWidth, y)
        }

        // 绘制垂直线
        for (col in 0..cols) {
            val x = col * (tileWidth )
            shapeRenderer.line(x, 0f, x, totalHeight)
        }

        Gdx.gl.glLineWidth(2f)

        shapeRenderer.end()
    }

    private fun renderSelection() {
        val tileWidth = tileset.tileWidth.toFloat()
        val tileHeight = tileset.tileHeight.toFloat()

        val cols = tileset.columns
        val row = selectedTileIndex / cols
        val col = selectedTileIndex % cols

        val x = col * tileWidth
        val y = (tileset.tileCount / cols - row - 1) * (tileHeight)

        // 绘制选中高亮
        shapeRenderer.projectionMatrix = camera.combined
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        shapeRenderer.color = selectionColor
        shapeRenderer.rect(x, y, tileWidth, tileHeight)
        shapeRenderer.end()

        // 绘制选中边框
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line)
        shapeRenderer.color = Color.YELLOW
        shapeRenderer.rect(x, y, tileWidth, tileHeight)
        shapeRenderer.end()
    }

    fun setTileSet(tileset: TilesetData) {
        this.tileset = tileset
        selectedTileIndex = -1
    }

    fun setSelection(index: Int) {
        selectedTileIndex = index
    }


    override fun dispose() {
        shapeRenderer.dispose()
    }

    fun calculateSquareDimensions(size: Int): Pair<Int, Int> {
        // 计算平方根，找到最接近正方形的布局
        val sqrt = Math.sqrt(size.toDouble())

        // 理想情况：完美的正方形
        if (sqrt == sqrt.toInt().toDouble()) {
            val side = sqrt.toInt()
            return Pair(side, side)
        }

        // 非理想情况：找最接近正方形的矩形
        val cols = sqrt.toInt()  // 向下取整作为列数
        val rows = (size + cols - 1) / cols  // 向上取整作为行数

        return Pair(rows, cols)
    }

}