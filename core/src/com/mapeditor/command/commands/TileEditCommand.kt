package com.mapeditor.command.commands

import com.badlogic.gdx.Gdx
import com.mapeditor.core.interfaces.command.ICommand
import com.mapeditor.core.interfaces.renderer.map.ILayerRenderer
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.models.map.LayerData
import com.mapeditor.event.Events
import com.mapeditor.event.MapEvent

/**
 * 瓦片编辑命令
 */
class TileEditCommand(
    private val layerRenderer: ILayerRenderer,
    private val changes: List<Triple<Int, Int, Int>>,
    private val mapData: IMapData
) : ICommand {
    private val originalTiles = mutableListOf<Triple<Int, Int, Int>>()
    private val layer = layerRenderer.layerData
    // 保存一个不可变的变更列表副本，确保在重做时使用正确的数据
    private val changesSnapshot = changes.toList()

    init {
        // 记录原始瓦片状态
        for ((x, y, _) in changes) {
            val index = x + y * mapData.width
            if (index >= 0 && index < layer.data.tileIds.size) {
                val originalTileId = layer.data.tileIds[index]
                originalTiles.add(Triple(x, y, originalTileId))
                Gdx.app.log("TileEditCommand", "记录原始瓦片 - 位置: ($x, $y), 原始ID: $originalTileId, 新ID: ${changes.find { it.first == x && it.second == y }?.third}")
            }
        }
    }

    override fun execute() {
        Gdx.app.log("TileEditCommand", "执行命令 - 应用 ${changesSnapshot.size} 个瓦片变更")
        layerRenderer.updateTiles(changesSnapshot)
        fireLayerContentChanged(changesSnapshot.size)
    }

    override fun undo() {
        Gdx.app.log("TileEditCommand", "撤销命令 - 恢复 ${originalTiles.size} 个原始瓦片")
        layerRenderer.updateTiles(originalTiles)
        fireLayerContentChanged(originalTiles.size)
    }

    private fun fireLayerContentChanged(changedCount: Int) {
        val layerIndex = (layerRenderer.layerData as? LayerData)?.let { mapData.layers.indexOf(it) } ?: -1
        if (layerIndex < 0) return
        Events.fire(MapEvent.LayerContentChanged(layerIndex, changedCount))
    }

    override fun getDescription(): String {
        return if (changes.size == 1) {
            "修改单个瓦片"
        } else {
            "修改${changes.size}个瓦片"
        }
    }
}
