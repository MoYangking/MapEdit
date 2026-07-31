package com.mapeditor.autotile

import com.mapeditor.core.models.map.TilesetData
import com.mapeditor.core.models.map.WangSetData

/**
 * 基于 WangSet(type="corner") 的自动平铺索引：
 * (TL,TR,BL,BR) -> local tileId(候选)
 */
class WangAutotileIndex(
    val tileset: TilesetData,
    val wangSet: WangSetData,
) {
    val patternToLocalIds: Map<Int, IntArray>

    /**
     * colorId(1..N) -> base local tileId（来自 wangcolor.tile）
     */
    val colorIdToBaseLocalId: Map<Int, Int>

    /**
     * local tileId -> corners4(TL,TR,BL,BR)
     */
    private val localIdToCorners: Map<Int, IntArray>

    init {
        val temp = mutableMapOf<Int, MutableList<Int>>()
        val cornersMap = mutableMapOf<Int, IntArray>()

        for (wt in wangSet.tiles) {
            val localId = wt.tileId
            val wang8 = parseWangId(wt.wangId) ?: continue
            val corners4 = wangCornersToTLTRBLBR(wang8)
            cornersMap[localId] = corners4

            val key = packKey(corners4[0], corners4[1], corners4[2], corners4[3])
            temp.getOrPut(key) { mutableListOf() }.add(localId)
        }

        patternToLocalIds = temp.mapValues { (_, ids) -> ids.toIntArray() }
        localIdToCorners = cornersMap

        val base = mutableMapOf<Int, Int>()
        for (color in wangSet.colors) {
            if (color.id > 0 && color.tile >= 0) {
                base[color.id] = color.tile
            }
        }
        colorIdToBaseLocalId = base
    }

    fun cornersForLocalId(localId: Int): IntArray? = localIdToCorners[localId]
}

