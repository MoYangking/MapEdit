package com.mapeditor.autotile

import com.mapeditor.core.models.map.TilesetData

/**
 * terrain corners pattern（TL,TR,BL,BR）
 */
data class TerrainPattern(
    val tl: Int,
    val tr: Int,
    val bl: Int,
    val br: Int
)

/**
 * 为单个 TilesetData 预构建 terrain pattern -> local tileId(候选) 的索引，
 * 供自动平铺工具在绘制时快速查询。
 */
class TerrainAutotileIndex(val tileset: TilesetData) {
    val patternToLocalIds: Map<Int, IntArray>
    val terrainIndexToBaseLocalId: IntArray

    init {
        val temp = mutableMapOf<Int, MutableList<Int>>()

        tileset.tiles?.forEach { tile ->
            val corners = parseTerrainCorners(tile.terrain) ?: return@forEach
            val key = packKey(corners[0], corners[1], corners[2], corners[3])
            temp.getOrPut(key) { mutableListOf() }.add(tile.id)
        }

        patternToLocalIds = temp.mapValues { (_, ids) -> ids.toIntArray() }

        val base = IntArray(tileset.terrainTypes.size) { -1 }
        for (i in tileset.terrainTypes.indices) {
            base[i] = tileset.terrainTypes[i].tile
        }
        terrainIndexToBaseLocalId = base
    }

    fun findBestLocalId(pattern: TerrainPattern, x: Int, y: Int): Int? {
        val key = packKey(pattern.tl, pattern.tr, pattern.bl, pattern.br)
        val candidates = patternToLocalIds[key] ?: return null
        if (candidates.isEmpty()) return null
        if (candidates.size == 1) return candidates[0]

        val hash = (x * 73856093) xor (y * 19349663)
        val idx = (hash and Int.MAX_VALUE) % candidates.size
        return candidates[idx]
    }
}

