package com.mapeditor.core.models.map

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.mapeditor.core.interfaces.ITileData
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.models.map.converter.MapDataConverter
import com.mapeditor.render.cache.TextureInfo
import org.simpleframework.xml.Attribute
import org.simpleframework.xml.ElementList
import org.simpleframework.xml.Root
import org.simpleframework.xml.convert.Convert
import java.io.ByteArrayOutputStream
import java.io.ObjectOutputStream
import java.io.ByteArrayInputStream
import java.io.ObjectInputStream

/**
 * 地图数据实现类
 */
@Root(name = "map", strict = false)
@Convert(MapDataConverter::class)
class MapData(
) : IMapData {
    @field:Attribute(name = "version", required = false)
    var version: String = "1.2"

    @field:Attribute(name = "nextobjectid", required = false)
    var nextObjectId: Int = 1

    @field:Attribute(name = "width", required = false)
    override var width: Int = 0

    @field:Attribute(name = "height", required = false)
    override var height: Int = 0

    @field:Attribute(name = "tilewidth", required = false)
    override var tileWidth: Int = 0

    @field:Attribute(name = "tileheight", required = false)
    override var tileHeight: Int = 0

    @field:ElementList(name = "layer", inline = true, required = false)
    override var layers: MutableList<LayerData> = mutableListOf()

    @field:ElementList(name = "tileset", inline = true, required = false)
    override var tileSets: MutableList<TilesetData> = mutableListOf()

    @field:Attribute(name = "orientation", required = false)
    override var orientation: String = "orthogonal"

    @field:Attribute(name = "renderorder", required = false)
    override var renderOrder: String = "right-down"

    @field:ElementList(name = "objectgroup", inline = true, required = false)
    override var objectGroup: MutableList<ObjectGroupData> = mutableListOf()

    @field:ElementList(name = "properties", inline = true, required = false)
    override var properties: PropertiesData = PropertiesData()

    override var tileTextureMap = mutableMapOf<Int, TextureInfo>()

    override fun getTile(layerIndex: Int, x: Int, y: Int): ITileData? {
        return null
    }

    override fun setTile(layerIndex: Int, x: Int, y: Int, tileId: Int): Boolean {
        if (x < 0 || y < 0 || x >= width || y >= height || layerIndex < 0 || layerIndex >= layers.size) {
            return false
        }
        layers[layerIndex].data!!.tileIds?.let { it[x + y * width] = tileId }
        return true
    }

    override fun addLayer(layer: LayerData) {
        layers.add(layer)
    }

    override fun removeLayer(layerIndex: Int) {
        if (layerIndex >= 0 && layerIndex < layers.size) {
            layers.removeAt(layerIndex)
        }
    }

    override fun getTileTextureInfo(tileId: Int): TextureInfo? {
        return tileTextureMap[tileId]
    }

    override fun exportData(): ByteArray {
        val byteStream = ByteArrayOutputStream()
        ObjectOutputStream(byteStream).use { out ->
            out.writeInt(width)
            out.writeInt(height)
            out.writeInt(tileWidth)
            out.writeInt(tileHeight)
            out.writeInt(layers.size)

            for (layer in layers) {
                out.writeUTF(layer.name)
                out.writeBoolean(layer.isVisible)
                out.writeFloat(layer.opacity)
                out.writeInt(layer.data.tileIds .size)

                for (tileId in layer.data.tileIds) {
                    out.writeInt(tileId)
                }
            }
        }
        return byteStream.toByteArray()
    }

    override fun importData(data: ByteArray) {
        ByteArrayInputStream(data).use { byteStream ->
            ObjectInputStream(byteStream).use { input ->
                val width = input.readInt()
                val height = input.readInt()
                val tileWidth = input.readInt()
                val tileHeight = input.readInt()
                val layerCount = input.readInt()

                layers.clear()

                for (i in 0 until layerCount) {
                    val name = input.readUTF()
                    val isVisible = input.readBoolean()
                    val opacity = input.readFloat()
                    val dataSize = input.readInt()

                    val tileData = mutableListOf<Int>()
                    for (j in 0 until dataSize) {
                        tileData.add(input.readInt())
                    }

                    val layer = LayerData()
                    layer.name = name
                    layer.width = width
                    layer.height = height
                    layer.isVisible = isVisible
                    layer.opacity = opacity
                    layer.data.tileIds.clear()
                    layer.data.tileIds.addAll(tileData)

                    layers.add(layer)
                }
            }
        }
    }

    /**
     * 注册瓦片纹理信息
     */
    fun registerTileTexture(tileId: Int, texture: TextureRegion, regionX: Int, regionY: Int,
                            regionWidth: Int, regionHeight: Int) {
        tileTextureMap[tileId] = TextureInfo(texture, regionX, regionY, regionWidth, regionHeight)
    }

    fun registerTMXTextures() {
        this.tileSets.forEach { tileset ->
            val firstGid = tileset.firstGid

            tileset.tilesTexture.forEachIndexed { localIndex, texture ->
                val tileId = firstGid + localIndex
                // 假设每个瓦片都是相同大小
                registerTileTexture(
                    tileId,
                    texture,
                    0, // regionX
                    0, // regionY
                    this.tileWidth,// regionWidth
                    this.tileHeight// regionHeight
                )
            }
        }
    }

    /**
     * 添加新的瓦片集
     */
    fun addTileset(tileset: TilesetData) {
        tileSets.add(tileset)

        // 注册瓦片纹理
        if (tileset.image?.texture != null) {
            tileset.split()
            val firstGid = tileset.firstGid
            tileset.tilesTexture.forEachIndexed { localIndex, texture ->
                val tileId = firstGid + localIndex
                registerTileTexture(
                    tileId,
                    texture,
                    0,
                    0,
                    tileset.tileWidth,
                    tileset.tileHeight
                )
            }
        }
    }
}
