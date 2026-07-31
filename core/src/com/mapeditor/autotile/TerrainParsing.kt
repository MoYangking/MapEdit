package com.mapeditor.autotile

/**
 * terrain corners 顺序：TL, TR, BL, BR
 *
 * 例：terrain="1,1,0,0"
 */
fun parseTerrainCorners(terrain: String?): IntArray? {
    val raw = terrain?.trim() ?: return null
    if (raw.isEmpty()) return null

    val parts = raw.split(',')
    if (parts.size != 4) return null

    val corners = IntArray(4)
    for (i in 0 until 4) {
        val v = parts[i].trim().toIntOrNull() ?: return null
        corners[i] = v
    }
    return corners
}

/**
 * 从四个角的 terrain index 中取众数（忽略 -1），用于把“非纯地形”的 tile 也当作画笔来源。
 */
fun dominantTerrainIndex(corners: IntArray): Int? {
    if (corners.size != 4) return null

    var bestValue: Int? = null
    var bestCount = 0

    for (i in 0 until 4) {
        val value = corners[i]
        if (value < 0) continue

        var count = 0
        for (j in 0 until 4) {
            if (corners[j] == value) count++
        }

        if (count > bestCount) {
            bestCount = count
            bestValue = value
        }
    }

    return bestValue
}

/**
 * 将 4 个角点的 terrain index 打包为一个 Int key。
 * 每个 corner 用 8bit 存 (value + 1)，因此可表达 -1..254。
 */
fun packKey(tl: Int, tr: Int, bl: Int, br: Int): Int {
    fun packCorner(value: Int): Int {
        val safe = if (value < -1 || value > 254) -1 else value
        return (safe + 1) and 0xFF
    }

    val a = packCorner(tl)
    val b = packCorner(tr) shl 8
    val c = packCorner(bl) shl 16
    val d = packCorner(br) shl 24
    return a or b or c or d
}

