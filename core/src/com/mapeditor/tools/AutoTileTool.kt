package com.mapeditor.tools

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.mapeditor.autotile.TerrainAutotileIndex
import com.mapeditor.autotile.WangAutotileIndex
import com.mapeditor.autotile.dominantTerrainIndex
import com.mapeditor.autotile.packKey
import com.mapeditor.autotile.parseTerrainCorners
import com.mapeditor.command.commands.TileEditCommand
import com.mapeditor.core.EditorContext
import com.mapeditor.core.models.map.TilesetData
import com.mapeditor.core.models.map.WangSetData
import kotlin.math.abs

/**
 * 自动平铺工具：
 * - 优先适配 WangSet(type="corner")
 * - 若无 WangSet，则退回到旧 terrain(terraintypes + tile terrain="a,b,c,d")
 * - 都没有则退化为普通画笔（直接涂抹 selectedTileId）
 *
 * 多级过渡：
 * - 读取周边真实地形角点作为目标
 * - 对每个角点做 brushType -> originalType 的最短路径，并按距离取 step，从而实现多圈平滑衔接
 */
class AutoTileTool(
    context: EditorContext,
) : AbstractTool("自动平铺", null, context) {

    private var isLongPress = false
    private var lastTileX = -1
    private var lastTileY = -1

    private var cachedBackendKey: BackendKey? = null
    private var cachedAdjacency: Array<IntArray>? = null
    private var cachedPathCache: MutableMap<Int, IntArray?>? = null

    override fun onTouchDown(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            isLongPress = false
            val coords = screenToTileCoordinates(x, y)
            lastTileX = coords.x.toInt()
            lastTileY = coords.y.toInt()
        }
        return false
    }

    override fun onDrag(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer != 0) return false
        if (!isLongPress) return false

        val coords = screenToTileCoordinates(x, y)
        val tileX = coords.x.toInt()
        val tileY = coords.y.toInt()
        if (tileX == lastTileX && tileY == lastTileY) return false

        lastTileX = tileX
        lastTileY = tileY
        applyAutotileAt(tileX, tileY)
        return true
    }

    override fun onTouchUp(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer != 0) return false

        if (!isLongPress) {
            val coords = screenToTileCoordinates(x, y)
            applyAutotileAt(coords.x.toInt(), coords.y.toInt())
        }

        isLongPress = false
        allowMapDragging = true
        allowMapZooming = true
        return true
    }

    override fun render(batch: Batch, parentAlpha: Float) {
        // V1：不做预览
    }

    override fun onScroll(
        event: InputEvent,
        x: Float,
        y: Float,
        amountX: Float,
        amountY: Float
    ): Boolean = false

    override fun onLongPress(event: InputEvent?, x: Float, y: Float): Boolean {
        isLongPress = true
        val coords = screenToTileCoordinates(x, y)
        lastTileX = coords.x.toInt()
        lastTileY = coords.y.toInt()
        applyAutotileAt(lastTileX, lastTileY)

        allowMapDragging = false
        allowMapZooming = false
        return true
    }

    private fun applyAutotileAt(tileX: Int, tileY: Int) {
        if (!isValidTileCoordinate(tileX, tileY)) return

        val mapData = context.mapData
        val selectedTileId = context.selectedTileId

        val selectedTileset = findTilesetForTileId(selectedTileId) ?: run {
            paintSingleTile(tileX, tileY, selectedTileId)
            return
        }

        val backend = selectBackend(selectedTileset, selectedTileId) ?: run {
            paintSingleTile(tileX, tileY, selectedTileId)
            return
        }

        val brushType = backend.getBrushType(selectedTileId) ?: run {
            paintSingleTile(tileX, tileY, selectedTileId)
            return
        }

        val width = mapData.width
        val height = mapData.height

        val layerRenderer = context.getCurrentLayerRenderer()
        val tileIds = layerRenderer.layerData.data.tileIds
        if (tileIds.size < width * height) {
            paintSingleTile(tileX, tileY, selectedTileId)
            return
        }

        val backgroundType = guessBackgroundType(
            backend = backend,
            brushType = brushType,
            tileX = tileX,
            tileY = tileY,
            tileIds = tileIds,
            width = width,
            height = height,
        ) ?: run {
            paintSingleTile(tileX, tileY, selectedTileId)
            return
        }

        val adjacency = getAdjacencyForBackend(backend)
        val pathCache = getPathCacheForBackend(backend)

        val maxRadius = computeUpdateRadius(
            backend = backend,
            adjacency = adjacency,
            pathCache = pathCache,
            brushType = brushType,
            tileX = tileX,
            tileY = tileY,
            tileIds = tileIds,
            width = width,
            height = height,
        )

        val inputX0 = (tileX - maxRadius).coerceAtLeast(0)
        val inputY0 = (tileY - maxRadius).coerceAtLeast(0)
        val inputX1 = (tileX + maxRadius).coerceAtMost(width - 1)
        val inputY1 = (tileY + maxRadius).coerceAtMost(height - 1)

        val inputW = inputX1 - inputX0 + 1
        val inputH = inputY1 - inputY0 + 1
        val gridW = inputW + 1

        val UNKNOWN = Int.MIN_VALUE
        val cornerGrid = IntArray((inputW + 1) * (inputH + 1)) { UNKNOWN }

        fun gridIndex(cornerX: Int, cornerY: Int): Int {
            val lx = cornerX - inputX0
            val ly = cornerY - inputY0
            return lx + ly * gridW
        }

        fun writeCorner(cornerX: Int, cornerY: Int, value: Int) {
            val idx = gridIndex(cornerX, cornerY)
            val current = cornerGrid[idx]
            when {
                current == UNKNOWN -> cornerGrid[idx] = value
                current == -1 && value != -1 -> cornerGrid[idx] = value
                else -> Unit
            }
        }

        fun readCorner(cornerX: Int, cornerY: Int): Int {
            val idx = gridIndex(cornerX, cornerY)
            val v = cornerGrid[idx]
            return if (v == UNKNOWN) backgroundType else v
        }

        // 1) 读取真实地图中的角点类型（只读取目标 tileset 的瓦片）
        for (y in inputY0..inputY1) {
            for (x in inputX0..inputX1) {
                val currentTileId = tileIds[x + y * width]
                val localId = backend.localIdOrNull(currentTileId) ?: continue
                val corners = backend.cornersForLocalId(localId) ?: continue
                writeCorner(x, y, corners[0])         // TL
                writeCorner(x + 1, y, corners[1])     // TR
                writeCorner(x, y + 1, corners[2])     // BL
                writeCorner(x + 1, y + 1, corners[3]) // BR
            }
        }

        // 2) 对每个角点：以“角点原始类型”为目标，按最短路径生成多级过渡
        val cornerX0 = inputX0
        val cornerY0 = inputY0
        val cornerX1 = inputX1 + 1
        val cornerY1 = inputY1 + 1

        for (cy in cornerY0..cornerY1) {
            for (cx in cornerX0..cornerX1) {
                var minDist = Int.MAX_VALUE
                val candidates = arrayOf(
                    Pair(cx - 1, cy - 1),
                    Pair(cx, cy - 1),
                    Pair(cx - 1, cy),
                    Pair(cx, cy),
                )
                for ((tx, ty) in candidates) {
                    if (tx < 0 || ty < 0 || tx >= width || ty >= height) continue
                    val dx = abs(tx - tileX)
                    val dy = abs(ty - tileY)
                    val d = maxOf(dx, dy)
                    if (d < minDist) minDist = d
                }

                val original = readCorner(cx, cy).takeIf { it >= 0 } ?: backgroundType
                val path = shortestPathCached(adjacency, pathCache, brushType, original)
                val newType = when {
                    minDist <= 0 -> brushType
                    path == null || path.isEmpty() -> original
                    else -> path[minDist.coerceAtMost(path.size - 1)]
                }

                cornerGrid[gridIndex(cx, cy)] = newType
            }
        }

        // 3) 重算区域内 tiles，并更新
        val changes = mutableListOf<Triple<Int, Int, Int>>()
        for (y in inputY0..inputY1) {
            for (x in inputX0..inputX1) {
                val tl = readCorner(x, y)
                val tr = readCorner(x + 1, y)
                val bl = readCorner(x, y + 1)
                val br = readCorner(x + 1, y + 1)

                val desiredLocalId = backend.pickBestLocalId(tl, tr, bl, br, x, y)
                    ?: (if (tl == tr && tl == bl && tl == br && tl >= 0) backend.baseLocalIdForType(tl) else null)
                    ?: continue

                val desiredTileId = backend.firstGid + desiredLocalId
                val curTileId = tileIds[x + y * width]

                val canModify = curTileId == 0 || backend.localIdOrNull(curTileId) != null
                if (!canModify) continue
                if (curTileId != desiredTileId) {
                    changes.add(Triple(x, y, desiredTileId))
                }
            }
        }

        if (changes.isNotEmpty()) {
            val command = TileEditCommand(layerRenderer, changes, mapData)
            context.commandManager.execute(command)
        }
    }

    private fun paintSingleTile(x: Int, y: Int, tileId: Int) {
        if (!isValidTileCoordinate(x, y)) return

        val mapData = context.mapData
        val width = mapData.width
        val tileIds = context.getCurrentLayerRenderer().layerData.data.tileIds
        val idx = x + y * width
        if (idx < 0 || idx >= tileIds.size) return
        if (tileIds[idx] == tileId) return

        val command = TileEditCommand(context.getCurrentLayerRenderer(), listOf(Triple(x, y, tileId)), mapData)
        context.commandManager.execute(command)
    }

    private fun findTilesetForTileId(tileId: Int): TilesetData? {
        val mapData = context.mapData
        return mapData.tileSets.firstOrNull { tileset ->
            val first = tileset.firstGid
            val count = tileset.tileCount
            if (count <= 0) return@firstOrNull false
            tileId in first..(first + count - 1)
        }
    }

    private fun selectBackend(tileset: TilesetData, selectedTileId: Int): CornerBackend? {
        val localId = selectedTileId - tileset.firstGid

        // 1) 优先 WangSet(type="corner")
        val wang = tileset.wangSets.firstOrNull { it.type == "corner" }
            ?.takeIf { ws -> ws.tiles.any { it.tileId == localId } }
        if (wang != null) {
            return WangBackend(tileset, wang)
        }

        // 2) 旧 terrain
        if (tileset.terrainTypes.isNotEmpty()) {
            return TerrainBackend(tileset)
        }

        return null
    }

    private fun guessBackgroundType(
        backend: CornerBackend,
        brushType: Int,
        tileX: Int,
        tileY: Int,
        tileIds: MutableList<Int>,
        width: Int,
        height: Int,
    ): Int? {
        val centerTileId = tileIds[tileX + tileY * width]
        val centerType = backend.typeFromTileId(centerTileId)
        if (centerType != null && centerType != brushType) return centerType

        val counts = mutableMapOf<Int, Int>()
        val scanRadius = 2
        val x0 = (tileX - scanRadius).coerceAtLeast(0)
        val y0 = (tileY - scanRadius).coerceAtLeast(0)
        val x1 = (tileX + scanRadius).coerceAtMost(width - 1)
        val y1 = (tileY + scanRadius).coerceAtMost(height - 1)

        for (y in y0..y1) {
            for (x in x0..x1) {
                val id = tileIds[x + y * width]
                val t = backend.typeFromTileId(id) ?: continue
                counts[t] = (counts[t] ?: 0) + 1
            }
        }

        return counts.entries
            .filter { it.key != brushType }
            .maxByOrNull { it.value }
            ?.key
            ?: centerType
            ?: counts.entries.maxByOrNull { it.value }?.key
    }

    private fun computeUpdateRadius(
        backend: CornerBackend,
        adjacency: Array<IntArray>,
        pathCache: MutableMap<Int, IntArray?>,
        brushType: Int,
        tileX: Int,
        tileY: Int,
        tileIds: MutableList<Int>,
        width: Int,
        height: Int,
    ): Int {
        val scanRadius = 8
        val x0 = (tileX - scanRadius).coerceAtLeast(0)
        val y0 = (tileY - scanRadius).coerceAtLeast(0)
        val x1 = (tileX + scanRadius).coerceAtMost(width - 1)
        val y1 = (tileY + scanRadius).coerceAtMost(height - 1)

        var maxLen = 0
        for (y in y0..y1) {
            for (x in x0..x1) {
                val id = tileIds[x + y * width]
                val t = backend.typeFromTileId(id) ?: continue
                if (t == brushType) continue
                val path = shortestPathCached(adjacency, pathCache, brushType, t) ?: continue
                if (path.size > maxLen) maxLen = path.size
            }
        }

        return (maxLen - 1).coerceIn(1, scanRadius)
    }

    private fun getAdjacencyForBackend(backend: CornerBackend): Array<IntArray> {
        val key = backend.key()
        if (cachedBackendKey != key) {
            cachedBackendKey = key
            cachedAdjacency = null
            cachedPathCache = null
        }

        if (cachedAdjacency == null) {
            cachedAdjacency = backend.buildAdjacency()
        }
        return cachedAdjacency!!
    }

    private fun getPathCacheForBackend(backend: CornerBackend): MutableMap<Int, IntArray?> {
        val key = backend.key()
        if (cachedBackendKey != key) {
            cachedBackendKey = key
            cachedAdjacency = null
            cachedPathCache = null
        }

        if (cachedPathCache == null) {
            cachedPathCache = HashMap()
        }
        return cachedPathCache!!
    }

    private fun shortestPathCached(
        adjacency: Array<IntArray>,
        cache: MutableMap<Int, IntArray?>,
        from: Int,
        to: Int,
    ): IntArray? {
        if (from == to) return intArrayOf(from)
        val key = (from shl 16) xor (to and 0xFFFF)
        if (cache.containsKey(key)) return cache[key]
        val path = shortestPath(adjacency, from, to)
        cache[key] = path
        return path
    }

    private fun shortestPath(adjacency: Array<IntArray>, from: Int, to: Int): IntArray? {
        if (from == to) return intArrayOf(from)
        if (from !in adjacency.indices || to !in adjacency.indices) return null

        val n = adjacency.size
        val prev = IntArray(n) { -1 }
        val queue = IntArray(n)
        var qh = 0
        var qt = 0

        prev[from] = from
        queue[qt++] = from

        while (qh < qt) {
            val cur = queue[qh++]
            if (cur == to) break
            for (next in adjacency[cur]) {
                if (prev[next] != -1) continue
                prev[next] = cur
                queue[qt++] = next
            }
        }

        if (prev[to] == -1) return null

        var len = 1
        var t = to
        while (t != from) {
            t = prev[t]
            len++
        }

        val path = IntArray(len)
        var i = len - 1
        t = to
        while (true) {
            path[i--] = t
            if (t == from) break
            t = prev[t]
        }
        return path
    }

    override fun dispose() {
        cachedBackendKey = null
        cachedAdjacency = null
        cachedPathCache = null
    }

    private data class BackendKey(
        val tilesetFirstGid: Int,
        val kind: String,
        val wangSetName: String?,
    )

    private interface CornerBackend {
        val tileset: TilesetData
        val firstGid: Int
        val lastGid: Int
        val kind: String
        val wangSetName: String?

        fun getBrushType(selectedTileId: Int): Int?
        fun typeFromTileId(tileId: Int): Int?
        fun localIdOrNull(tileId: Int): Int?
        fun cornersForLocalId(localId: Int): IntArray?
        fun baseLocalIdForType(type: Int): Int?
        fun pickBestLocalId(tl: Int, tr: Int, bl: Int, br: Int, x: Int, y: Int): Int?
        fun buildAdjacency(): Array<IntArray>

        fun key(): BackendKey = BackendKey(firstGid, kind, wangSetName)
    }

    private class TerrainBackend(
        override val tileset: TilesetData,
    ) : CornerBackend {
        override val firstGid: Int = tileset.firstGid
        override val lastGid: Int = tileset.firstGid + tileset.tileCount - 1
        override val kind: String = "terrain"
        override val wangSetName: String? = null

        private val index = TerrainAutotileIndex(tileset)

        override fun getBrushType(selectedTileId: Int): Int? = typeFromTileId(selectedTileId)

        override fun typeFromTileId(tileId: Int): Int? {
            val localId = localIdOrNull(tileId) ?: return null
            val corners = cornersForLocalId(localId) ?: return null
            return dominantTerrainIndex(corners)
        }

        override fun localIdOrNull(tileId: Int): Int? {
            if (tileId !in firstGid..lastGid) return null
            return tileId - firstGid
        }

        override fun cornersForLocalId(localId: Int): IntArray? {
            val tile = tileset.tiles?.getOrNull(localId) ?: return null
            return parseTerrainCorners(tile.terrain)
        }

        override fun baseLocalIdForType(type: Int): Int? {
            return index.terrainIndexToBaseLocalId.getOrNull(type)?.takeIf { it >= 0 }
        }

        override fun pickBestLocalId(tl: Int, tr: Int, bl: Int, br: Int, x: Int, y: Int): Int? {
            val key = packKey(tl, tr, bl, br)
            val candidates = index.patternToLocalIds[key] ?: return null
            if (candidates.isEmpty()) return null
            if (candidates.size == 1) return candidates[0]
            val hash = (x * 73856093) xor (y * 19349663)
            val idx = (hash and Int.MAX_VALUE) % candidates.size
            return candidates[idx]
        }

        override fun buildAdjacency(): Array<IntArray> {
            val n = tileset.terrainTypes.size
            val sets = Array(n) { mutableSetOf<Int>() }
            tileset.tiles?.forEach { tile ->
                val corners = parseTerrainCorners(tile.terrain) ?: return@forEach
                val uniq = corners.filter { it >= 0 }.toSet()
                if (uniq.size == 2) {
                    val it = uniq.iterator()
                    val a = it.next()
                    val b = it.next()
                    if (a in 0 until n && b in 0 until n) {
                        sets[a].add(b)
                        sets[b].add(a)
                    }
                } else if (uniq.size > 2) {
                    val list = uniq.filter { it in 0 until n }
                    for (i in list.indices) {
                        for (j in i + 1 until list.size) {
                            sets[list[i]].add(list[j])
                            sets[list[j]].add(list[i])
                        }
                    }
                }
            }
            return Array(n) { i -> sets[i].toIntArray() }
        }
    }

    private class WangBackend(
        override val tileset: TilesetData,
        private val wangSet: WangSetData,
    ) : CornerBackend {
        override val firstGid: Int = tileset.firstGid
        override val lastGid: Int = tileset.firstGid + tileset.tileCount - 1
        override val kind: String = "wang"
        override val wangSetName: String? = wangSet.name

        private val index = WangAutotileIndex(tileset, wangSet)
        private val maxColorId = wangSet.colors.maxOfOrNull { it.id } ?: 0

        override fun getBrushType(selectedTileId: Int): Int? = typeFromTileId(selectedTileId)

        override fun typeFromTileId(tileId: Int): Int? {
            val localId = localIdOrNull(tileId) ?: return null
            val corners = cornersForLocalId(localId) ?: return null
            return dominantTerrainIndex(corners)
        }

        override fun localIdOrNull(tileId: Int): Int? {
            if (tileId !in firstGid..lastGid) return null
            return tileId - firstGid
        }

        override fun cornersForLocalId(localId: Int): IntArray? = index.cornersForLocalId(localId)

        override fun baseLocalIdForType(type: Int): Int? = index.colorIdToBaseLocalId[type]

        override fun pickBestLocalId(tl: Int, tr: Int, bl: Int, br: Int, x: Int, y: Int): Int? {
            val key = packKey(tl, tr, bl, br)
            val candidates = index.patternToLocalIds[key] ?: return null
            if (candidates.isEmpty()) return null
            if (candidates.size == 1) return candidates[0]
            val hash = (x * 73856093) xor (y * 19349663)
            val idx = (hash and Int.MAX_VALUE) % candidates.size
            return candidates[idx]
        }

        override fun buildAdjacency(): Array<IntArray> {
            val sets = Array(maxColorId + 1) { mutableSetOf<Int>() }
            wangSet.tiles.forEach { wt ->
                val corners = index.cornersForLocalId(wt.tileId) ?: return@forEach
                val uniq = corners.filter { it >= 0 }.toSet()
                if (uniq.size == 2) {
                    val it = uniq.iterator()
                    val a = it.next()
                    val b = it.next()
                    if (a in sets.indices && b in sets.indices) {
                        sets[a].add(b)
                        sets[b].add(a)
                    }
                } else if (uniq.size > 2) {
                    val list = uniq.filter { it in sets.indices }
                    for (i in list.indices) {
                        for (j in i + 1 until list.size) {
                            sets[list[i]].add(list[j])
                            sets[list[j]].add(list[i])
                        }
                    }
                }
            }
            return Array(sets.size) { i -> sets[i].toIntArray() }
        }
    }
}

