package com.mapeditor.autotile

/**
 * 解析 wangid="a,b,c,d,e,f,g,h"（8 个数）
 */
fun parseWangId(wangId: String?): IntArray? {
    val raw = wangId?.trim() ?: return null
    if (raw.isEmpty()) return null

    val parts = raw.split(',')
    if (parts.size != 8) return null

    val out = IntArray(8)
    for (i in 0 until 8) {
        val v = parts[i].trim().toIntOrNull() ?: return null
        out[i] = v
    }
    return out
}

/**
 * 将 corner wangset 的 8位 wangid 映射到 4个角（TL,TR,BL,BR）。
 *
 * Tiled 的 corner wangset：角点位于索引 1,3,5,7（分别是 TR,BR,BL,TL）
 */
fun wangCornersToTLTRBLBR(wang8: IntArray): IntArray {
    // 0 表示无颜色，统一映射成 -1，便于复用 packKey / dominantTerrainIndex
    fun norm(v: Int): Int = if (v <= 0) -1 else v

    val tl = norm(wang8[7])
    val tr = norm(wang8[1])
    val bl = norm(wang8[5])
    val br = norm(wang8[3])
    return intArrayOf(tl, tr, bl, br)
}

