package com.mapeditor.core.models.map.converter

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.utils.Base64Coder
import com.badlogic.gdx.utils.Disposable
import com.mapeditor.core.models.map.ImageData
import com.mapeditor.core.models.map.PropertyData
import com.mapeditor.core.models.map.PropertiesData
import com.mapeditor.core.models.map.TileData
import com.mapeditor.core.models.map.TerrainTypeData
import com.mapeditor.core.models.map.TilesetData
import com.mapeditor.core.models.map.WangColorData
import com.mapeditor.core.models.map.WangSetData
import com.mapeditor.core.models.map.WangTileData
import org.simpleframework.xml.convert.AnnotationStrategy
import org.simpleframework.xml.convert.Converter
import org.simpleframework.xml.stream.InputNode
import org.simpleframework.xml.stream.OutputNode
import org.simpleframework.xml.core.Persister


/**
 * 瓦片集数据转换器 - 优化版本，支持任意顺序的节点读取
 */
class TilesetDataConverter : Converter<TilesetData>, Disposable {
    private val TAG = "TilesetDataConverter"
    private val serializer = Persister(AnnotationStrategy())
    private val createdTextures = mutableListOf<Texture>() // 跟踪纹理以便释放

    override fun read(node: InputNode): TilesetData {
        val tileset = TilesetData().apply {
            image = ImageData()
            tiles = ArrayList()
            // 解析基本属性
            firstGid = node.getAttribute("firstgid")?.value?.toIntOrNull() ?: 0
            name = node.getAttribute("name")?.value
            spacing = node.getAttribute("spacing")?.value?.toIntOrNull() ?: 0
            margin = node.getAttribute("margin")?.value?.toIntOrNull() ?: 0
            tileWidth = node.getAttribute("tilewidth")?.value?.toIntOrNull() ?: 0
            tileHeight = node.getAttribute("tileheight")?.value?.toIntOrNull() ?: 0
            tileCount = node.getAttribute("tilecount")?.value?.toIntOrNull() ?: 0
            columns = node.getAttribute("columns")?.value?.toIntOrNull() ?: 0
            source = node.getAttribute("source")?.value
        }

        try {
            if (tileset.source != null) {
                loadExternalTileset(tileset)
            } else {
                loadEmbeddedTileset(node, tileset)
            }

            // 拆分瓦片集以创建纹理区域
            if (tileset.image?.texture != null) {
                tileset.split()
            }
        } catch (e: Exception) {
            Gdx.app.error(TAG, "读取瓦片集错误: ${e.message}", e)
        }

        return tileset
    }

    private fun loadExternalTileset(tileset: TilesetData) {
        val tsxFile = Gdx.files.internal("tilesets/${tileset.source}")
        if (tsxFile.exists()) {
            try {
                val tsxTileset = serializer.read(TilesetData::class.java, tsxFile.readString("UTF-8"))
                // 从外部瓦片集复制属性
                tileset.image = tsxTileset.image
                tileset.tiles = tsxTileset.tiles
                tileset.tileWidth = tsxTileset.tileWidth
                tileset.tileHeight = tsxTileset.tileHeight
                tileset.spacing = tsxTileset.spacing
                tileset.margin = tsxTileset.margin
                tileset.columns = tsxTileset.columns
                tileset.tileCount = tsxTileset.tileCount
                tileset.properties = tsxTileset.properties
                tileset.terrainTypes = tsxTileset.terrainTypes.toMutableList()
                tileset.wangSets = tsxTileset.wangSets.toMutableList()
            } catch (e: Exception) {
                Gdx.app.error(TAG, "解析TSX文件错误: ${tileset.source}", e)
            }
        } else {
            Gdx.app.error(TAG, "TSX文件未找到: ${tileset.source}")
        }
    }

    private fun loadEmbeddedTileset(node: InputNode, tileset: TilesetData) {
        var childNode = node.next
        while (childNode != null) {
            try {
                when (childNode.name) {
                    "image" -> {
                        val parsedImage = serializer.read(ImageData::class.java, childNode)
                        val existingImage = tileset.image ?: ImageData()
                        val previousTexture = existingImage.texture

                        // 1) ImageDataConverter 可能已经加载了纹理
                        // 2) 尝试用 tilesets/<source> 再加载一次（支持带目录的 source）
                        // 3) 如果都没有，则保留之前通过 embedded_png 解析出来的纹理，避免被覆盖成 null
                        val resolvedTexture =
                            parsedImage.texture
                                ?: parsedImage.source?.let { source ->
                                    val imageFile = Gdx.files.internal("tilesets/$source")
                                    if (imageFile.exists()) {
                                        Texture(imageFile).also { createdTextures.add(it) }
                                    } else {
                                        Gdx.app.debug(TAG, "图像文件未找到: tilesets/$source")
                                        null
                                    }
                                }
                                ?: previousTexture

                        existingImage.source = parsedImage.source
                        existingImage.trans = parsedImage.trans
                        existingImage.width = parsedImage.width
                        existingImage.height = parsedImage.height
                        existingImage.texture = resolvedTexture
                        tileset.image = existingImage
                    }
                    "properties" -> {
                        val properties = serializer.read(PropertiesData::class.java, childNode)
                        tileset.properties = properties

                        // 尝试从属性中获取 base64 编码的嵌入式 PNG（例如：<property name="embedded_png">...</property>）
                        val embeddedPngProperty =
                            properties.properties.firstOrNull { it.name == "embedded_png" && (!it.content.isNullOrBlank() || !it.value.isNullOrBlank()) }
                                ?: properties.properties.firstOrNull { !it.content.isNullOrBlank() || !it.value.isNullOrBlank() }
                        //println("embedded_png 属性: ${properties.properties.map { it.value }}")
                        embeddedPngProperty?.let { property ->
                            println("embedded_png 属性内容: ${property.content + property.value}")
                            val rawBase64 =
                                property.content?.takeIf { it.isNotBlank() }
                                    ?: property.value?.takeIf { it.isNotBlank() && it != "null" }


                            val base64Str = rawBase64?.let(::sanitizeBase64)
                            if (!base64Str.isNullOrBlank()) {
                                try {
                                    val texture = base64ToTexture(base64Str)
                                    createdTextures.add(texture)
                                    tileset.image?.apply {
                                        this.texture = texture
                                        source = null
                                        trans = null
                                        width = texture.width
                                        height = texture.height
                                    }
                                } catch (e: Exception) {
                                    Gdx.app.error(TAG, "解码base64纹理错误: ${e.message}", e)
                                }
                            }
                        }
                    }
                    "terraintypes" -> {
                        processTerrainTypesNode(childNode, tileset)
                    }
                    "wangsets" -> {
                        processWangSetsNode(childNode, tileset)
                    }
                    "tile" -> {
                        processTileNode(childNode, tileset)
                    }
                    // 处理其他可能的节点类型
                }
            } catch (e: Exception) {
                Gdx.app.error(TAG, "处理节点 ${childNode.name} 错误: ${e.message}", e)
            }

            childNode = node.next
        }

        // 计算瓦片集尺寸
        calculateTilesetDimensions(tileset)
    }

    private fun processTerrainTypesNode(terrainTypesNode: InputNode, tileset: TilesetData) {
        try {
            tileset.terrainTypes.clear()

            var terrainNode = terrainTypesNode.next
            while (terrainNode != null) {
                if (terrainNode.name == "terrain") {
                    val terrainType = TerrainTypeData().apply {
                        name = terrainNode.getAttribute("name")?.value
                        tile = terrainNode.getAttribute("tile")?.value?.toIntOrNull() ?: 0
                    }
                    tileset.terrainTypes.add(terrainType)
                }

                terrainNode = terrainTypesNode.next
            }
        } catch (e: Exception) {
            Gdx.app.error(TAG, "处理 terraintypes 节点错误: ${e.message}", e)
        }
    }

    private fun processWangSetsNode(wangSetsNode: InputNode, tileset: TilesetData) {
        try {
            tileset.wangSets.clear()

            var wangSetNode = wangSetsNode.next
            while (wangSetNode != null) {
                if (wangSetNode.name == "wangset") {
                    val wangSet = WangSetData().apply {
                        name = wangSetNode.getAttribute("name")?.value
                        type = wangSetNode.getAttribute("type")?.value
                        tile = wangSetNode.getAttribute("tile")?.value?.toIntOrNull() ?: -1
                    }

                    // children: wangcolor / wangtile
                    var child = wangSetNode.next
                    var colorId = 1
                    while (child != null) {
                        when (child.name) {
                            "wangcolor" -> {
                                val color = WangColorData().apply {
                                    id = colorId++
                                    name = child.getAttribute("name")?.value
                                    this.color = child.getAttribute("color")?.value
                                    tile = child.getAttribute("tile")?.value?.toIntOrNull() ?: -1
                                    probability = child.getAttribute("probability")?.value?.toFloatOrNull() ?: 1f
                                }
                                wangSet.colors.add(color)
                            }
                            "wangtile" -> {
                                val wangTile = WangTileData().apply {
                                    tileId = child.getAttribute("tileid")?.value?.toIntOrNull() ?: 0
                                    wangId = child.getAttribute("wangid")?.value
                                }
                                wangSet.tiles.add(wangTile)
                            }
                        }
                        child = wangSetNode.next
                    }

                    tileset.wangSets.add(wangSet)
                }

                wangSetNode = wangSetsNode.next
            }
        } catch (e: Exception) {
            Gdx.app.error(TAG, "处理 wangsets 节点错误: ${e.message}", e)
        }
    }

    private fun processTileNode(tileNode: InputNode, tileset: TilesetData) {
        try {
            val tile = serializer.read(TileData::class.java, tileNode)

            // 处理瓦片的子节点
            var tileChildNode = tileNode.next
            while (tileChildNode != null) {
                when (tileChildNode.name) {
                    "properties" -> {
                        tile.properties = serializer.read(PropertiesData::class.java, tileChildNode)
                    }
                    // 处理其他可能的瓦片子节点类型
                }
                tileChildNode = tileNode.next
            }

            // 更新瓦片集中的瓦片
            if (tile.id < (tileset.tiles?.size ?: 0)) {
                tileset.tiles?.set(tile.id, tile)
            } else if (tileset.tiles != null) {
                // 如果ID超出范围，扩展瓦片列表
                while (tile.id >= tileset.tiles!!.size) {
                    val newTile = TileData()
                    newTile.id = tileset.tiles!!.size
                    tileset.tiles!!.add(newTile)
                }
                tileset.tiles!![tile.id] = tile
            }
        } catch (e: Exception) {
            Gdx.app.error(TAG, "处理瓦片节点错误: ${e.message}", e)
        }
    }

    private fun calculateTilesetDimensions(tileset: TilesetData) {
        tileset.image?.texture?.let { texture ->
            // 如果未指定列数，则计算
            if (tileset.columns == 0 && tileset.tileWidth > 0) {
                tileset.columns = (texture.width - tileset.margin * 2 + tileset.spacing) /
                        (tileset.tileWidth + tileset.spacing)
            }

            // 计算行数和瓦片总数（如果需要）
            val rows = if (tileset.tileCount > 0 && tileset.columns > 0) {
                (tileset.tileCount + tileset.columns - 1) / tileset.columns // 向上取整
            } else if (tileset.tileHeight > 0) {
                (texture.height - tileset.margin * 2 + tileset.spacing) /
                        (tileset.tileHeight + tileset.spacing)
            } else {
                0
            }

            if (tileset.tileCount == 0 && rows > 0) {
                tileset.tileCount = tileset.columns * rows
            }

            // 用默认属性初始化/补齐所有瓦片，确保 tiles.size == tileCount
            tileset.tiles?.let { tiles ->
                if (tileset.tileCount > 0 && tiles.isEmpty()) {
                    for (id in 0 until tileset.tileCount) {
                        val tile = TileData()
                        tile.id = id
                        tiles.add(tile)
                    }
                } else if (tileset.tileCount > 0 && tiles.size < tileset.tileCount) {
                    for (id in tiles.size until tileset.tileCount) {
                        val tile = TileData()
                        tile.id = id
                        tiles.add(tile)
                    }
                }
            }
        }
    }

    override fun write(node: OutputNode, value: TilesetData) {
        try {
            // 写入必须的属性
            node.setAttribute("firstgid", value.firstGid.toString())
            node.setAttribute("tilewidth", value.tileWidth.toString())
            node.setAttribute("tileheight", value.tileHeight.toString())
            node.setAttribute("tilecount", value.tileCount.toString())
            node.setAttribute("columns", value.columns.toString())

            // 写入可选属性
            value.name?.let { node.setAttribute("name", it) }
            if (value.margin != 0) node.setAttribute("margin", value.margin.toString())
            if (value.spacing != 0) node.setAttribute("spacing", value.spacing.toString())

            // 如果是外部瓦片集，只需引用source
            if (value.source != null) {
                node.setAttribute("source", value.source)
                return
            }

            // 写入嵌入式瓦片集元素
            value.image?.let {
                val imageNode = node.getChild("image")
                writeImage(imageNode, it)
            }

            value.properties?.let {
                val propertiesNode = node.getChild("properties")
                writeProperties(propertiesNode, it)
            }

            value.terrainTypes
                .takeIf { it.isNotEmpty() }
                ?.let { terrainTypes ->
                    val terrainTypesNode = node.getChild("terraintypes")
                    terrainTypes.forEach { terrainType ->
                        val terrainNode = terrainTypesNode.getChild("terrain")
                        terrainType.name?.let { terrainNode.setAttribute("name", it) }
                        terrainNode.setAttribute("tile", terrainType.tile.toString())
                    }
                }

            value.wangSets
                .takeIf { it.isNotEmpty() }
                ?.let { wangSets ->
                    val wangSetsNode = node.getChild("wangsets")
                    wangSets.forEach { wangSet ->
                        val wangSetNode = wangSetsNode.getChild("wangset")
                        wangSet.name?.let { wangSetNode.setAttribute("name", it) }
                        wangSet.type?.let { wangSetNode.setAttribute("type", it) }
                        wangSetNode.setAttribute("tile", wangSet.tile.toString())

                        wangSet.colors.forEach { color ->
                            val colorNode = wangSetNode.getChild("wangcolor")
                            color.name?.let { colorNode.setAttribute("name", it) }
                            color.color?.let { colorNode.setAttribute("color", it) }
                            if (color.tile >= 0) colorNode.setAttribute("tile", color.tile.toString())
                            colorNode.setAttribute("probability", color.probability.toString())
                        }

                        wangSet.tiles.forEach { wt ->
                            val wtNode = wangSetNode.getChild("wangtile")
                            wtNode.setAttribute("tileid", wt.tileId.toString())
                            wt.wangId?.let { wtNode.setAttribute("wangid", it) }
                        }
                    }
                }

            // 写入有属性或 terrain 的瓦片（避免保存时丢失自动平铺元数据）
            value.tiles
                ?.filter { it.properties.properties.isNotEmpty() || !it.terrain.isNullOrBlank() }
                ?.forEach { tile ->
                val tileNode = node.getChild("tile")
                writeTile(tileNode, tile)
            }
        } catch (e: Exception) {
            Gdx.app.error(TAG, "写入瓦片集错误: ${e.message}", e)
        }
    }

    private fun writeImage(imageNode: OutputNode, image: ImageData) {
        image.source?.takeIf { it.isNotBlank() }?.let { imageNode.setAttribute("source", it) }
        if (image.width > 0) {
            imageNode.setAttribute("width", image.width.toString())
        }
        if (image.height > 0) {
            imageNode.setAttribute("height", image.height.toString())
        }
        image.trans?.takeIf { it.isNotBlank() }?.let { imageNode.setAttribute("trans", it) }
    }

    private fun writeTile(tileNode: OutputNode, tile: TileData) {
        tileNode.setAttribute("id", tile.id.toString())
        tile.terrain?.takeIf { it.isNotBlank() }?.let { tileNode.setAttribute("terrain", it) }

        if (tile.properties.properties.isNotEmpty()) {
            val propertiesNode = tileNode.getChild("properties")
            writeProperties(propertiesNode, tile.properties)
        }
    }

    private fun writeProperties(propertiesNode: OutputNode, propertiesData: PropertiesData) {
        propertiesData.properties.forEach { property ->
            val propertyNode = propertiesNode.getChild("property")
            writeProperty(propertyNode, property)
        }
    }

    private fun writeProperty(propertyNode: OutputNode, property: PropertyData) {
        property.name?.takeIf { it.isNotBlank() }?.let { propertyNode.setAttribute("name", it) }
        property.value?.let { propertyNode.setAttribute("value", it) }
        property.content?.takeIf { it.isNotBlank() }?.let { propertyNode.value = it }
    }

    private fun sanitizeBase64(raw: String): String {
        val trimmed = raw.trim().substringAfter("base64,", raw.trim())
        val sb = StringBuilder(trimmed.length)
        for (ch in trimmed) {
            if (!ch.isWhitespace()) sb.append(ch)
        }
        return sb.toString()
    }

    private fun base64ToTexture(base64String: String): Texture {
        val startTime = System.currentTimeMillis()
        var pixmap: Pixmap? = null

        try {
            val decodedBytes = Base64Coder.decode(base64String)
            pixmap = Pixmap(decodedBytes, 0, decodedBytes.size)
            val texture = Texture(pixmap)
            val duration = System.currentTimeMillis() - startTime
            Gdx.app.debug(TAG, "base64ToTexture 耗时: ${duration}ms")
            return texture
        } catch (e: Exception) {
            throw RuntimeException("Base64解码失败: ${e.message}", e)
        } finally {
            pixmap?.dispose() // 始终释放pixmap以防止内存泄漏
        }
    }

    /**
     * 释放所有创建的纹理以防止内存泄漏
     */
    override fun dispose() {
        createdTextures.forEach {
            try {
                it.dispose()
            } catch (e: Exception) {
                Gdx.app.error(TAG, "释放纹理错误: ${e.message}")
            }
        }
        createdTextures.clear()
    }
}

class ImageDataConverter: Converter<ImageData> {
    companion object {
        private const val TAG = "ImageDataConverter"
        private const val TILESETS_PATH = "tilesets/bitmaps"
    }

    private fun findTextureFile(fileName: String): FileHandle? {
        // 首先检查默认路径
        val defaultPath = "$TILESETS_PATH/$fileName"
        val defaultFile = Gdx.files.internal(defaultPath)
        if (defaultFile.exists()) {
            return defaultFile
        }

        // 递归搜索assets目录
        return searchInDirectory(Gdx.files.internal(""), fileName)
    }

    private fun searchInDirectory(dir: FileHandle, fileName: String): FileHandle? {
        if (!dir.isDirectory) return null

        for (file in dir.list()) {
            if (file.name() == fileName) {
                return file
            }

            if (file.isDirectory) {
                val result = searchInDirectory(file, fileName)
                if (result != null) {
                    return result
                }
            }
        }

        return null
    }

    override fun read(node: InputNode): ImageData = ImageData().apply {
        source = node.getAttribute("source")?.value
        width = node.getAttribute("width")?.value?.toIntOrNull() ?: 0
        height = node.getAttribute("height")?.value?.toIntOrNull() ?: 0
        trans = node.getAttribute("trans")?.value

        source?.let { src ->
            val fileName = src.substringAfterLast('/')
            findTextureFile(fileName)?.let { file ->
                try {
                    texture = Texture(file)
                } catch (e: Exception) {
                    Gdx.app.error(TAG, "加载纹理错误: ${file.path()}", e)
                }
            }
        }
    }

    override fun write(node: OutputNode?, value: ImageData?) {
        if (node == null || value == null) return

        try {
            node.setAttribute("source", value.source ?: "")
            node.setAttribute("width", value.width.toString())
            node.setAttribute("height", value.height.toString())
            value.trans?.let { node.setAttribute("trans", it) }
        } catch (e: Exception) {
            Gdx.app.error(TAG, "写入图像数据错误: ${e.message}", e)
        }
    }
}
