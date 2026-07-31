package com.mapeditor.core.service

import com.mapeditor.core.models.map.MapData

class MapResizeService {

    fun resizeMap(
        mapData: MapData,
        newWidth: Int,
        newHeight: Int,
        anchor: MapResizeAnchor,
        fillTileId: Int = 0
    ) {
        require(newWidth > 0) { "newWidth 必须大于 0" }
        require(newHeight > 0) { "newHeight 必须大于 0" }

        val oldWidth = mapData.width
        val oldHeight = mapData.height
        if (oldWidth <= 0 || oldHeight <= 0) {
            mapData.width = newWidth
            mapData.height = newHeight
            mapData.layers.forEach { layer ->
                layer.width = newWidth
                layer.height = newHeight
                layer.data.tileIds = MutableList(newWidth * newHeight) { fillTileId }
            }
            return
        }

        val overlapWidth = minOf(oldWidth, newWidth)
        val overlapHeight = minOf(oldHeight, newHeight)

        val oldStartX: Int
        val oldStartY: Int
        val newStartX: Int
        val newStartY: Int

        when (anchor) {
            MapResizeAnchor.TOP_LEFT -> {
                oldStartX = 0
                oldStartY = 0
                newStartX = 0
                newStartY = 0
            }

            MapResizeAnchor.CENTER -> {
                oldStartX = (oldWidth - overlapWidth) / 2
                oldStartY = (oldHeight - overlapHeight) / 2
                newStartX = (newWidth - overlapWidth) / 2
                newStartY = (newHeight - overlapHeight) / 2
            }

            MapResizeAnchor.BOTTOM_RIGHT -> {
                oldStartX = oldWidth - overlapWidth
                oldStartY = oldHeight - overlapHeight
                newStartX = newWidth - overlapWidth
                newStartY = newHeight - overlapHeight
            }
        }

        mapData.layers.forEach { layer ->
            val oldTiles = layer.data.tileIds.toList()
            val resizedTiles = MutableList(newWidth * newHeight) { fillTileId }

            for (offsetY in 0 until overlapHeight) {
                for (offsetX in 0 until overlapWidth) {
                    val sourceX = oldStartX + offsetX
                    val sourceY = oldStartY + offsetY
                    val targetX = newStartX + offsetX
                    val targetY = newStartY + offsetY

                    val sourceIndex = sourceX + sourceY * oldWidth
                    val targetIndex = targetX + targetY * newWidth

                    if (sourceIndex in oldTiles.indices && targetIndex in resizedTiles.indices) {
                        resizedTiles[targetIndex] = oldTiles[sourceIndex]
                    }
                }
            }

            layer.width = newWidth
            layer.height = newHeight
            layer.data.tileIds = resizedTiles
        }

        mapData.width = newWidth
        mapData.height = newHeight
    }
}

