package com.mapeditor.core.models.map

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.mapeditor.core.interfaces.IImageData
import com.mapeditor.core.interfaces.ITileData
import com.mapeditor.core.interfaces.ITilesetData
import com.mapeditor.core.models.map.converter.ImageDataConverter
import com.mapeditor.core.models.map.converter.TilesetDataConverter
import org.simpleframework.xml.Attribute
import org.simpleframework.xml.Element
import org.simpleframework.xml.ElementList
import org.simpleframework.xml.Root
import org.simpleframework.xml.Transient
import org.simpleframework.xml.convert.Convert

/**
 * 瓦片集数据类
 */
@Root(name = "tileset", strict = false)
@Convert(TilesetDataConverter::class)
class TilesetData:ITilesetData {
    @field:Attribute(name = "firstgid", required = false)
    override var firstGid: Int = 0

    @field:Attribute(name = "name", required = false)
    override var name: String? = null

    @field:Attribute(name = "spacing", required = false)
    override var spacing: Int = 0

    @field:Attribute(name = "margin", required = false)
    override var margin: Int = 0

    @field:Attribute(name = "columns", required = false)
    override var columns: Int = 0

    @field:Attribute(name = "tilecount", required = false)
    override var tileCount: Int = 0

    @field:Attribute(name = "tileheight", required = false)
    override var tileHeight: Int = 0

    @field:Attribute(name = "tilewidth", required = false)
    override var tileWidth: Int = 0

    @field:Attribute(name = "source", required = false)
    override var source: String? = null

    @field:Element(name = "image", required = false)
    override var image: ImageData? = null

    @field:ElementList(name = "tile", inline = true, required = false)
    override var tiles: MutableList<TileData>? = null

    @field:Element(name = "properties", required = false)
    override var properties: PropertiesData? = null

    @field:Transient
    var tilesTexture: MutableList<TextureRegion> = ArrayList()

    /**
     * Tiled (TMX/TSX) 旧版 terrain 系统的地形类型列表（按出现顺序保存 terrain index）
     *
     * 注意：该字段由 TilesetDataConverter 手动读写，不依赖 SimpleXML 注解。
     */
    var terrainTypes: MutableList<TerrainTypeData> = mutableListOf()

    /**
     * Tiled WangSet（用于自动平铺，常见为 type="corner"）
     *
     * 注意：该字段由 TilesetDataConverter 手动读写，不依赖 SimpleXML 注解。
     */
    var wangSets: MutableList<WangSetData> = mutableListOf()

    /**
     * 拆分瓦片图像为纹理区域
     */
    fun split() {
        // 添加空值检查，防止 NullPointerException
        if (image?.texture == null) {
            throw IllegalStateException("TilesetData.split(): image or image.texture is null.")
        }

        val tileWidth: Int = this.tileWidth
        val tileHeight: Int = this.tileHeight
        val textureWidth = image!!.texture!!.width
        val textureHeight = image!!.texture!!.height

        // 计算列数和行数
        val actualColumns = if (this.columns != 0) {
            this.columns
        } else {
            (textureWidth - margin * 2 + spacing) / (tileWidth + spacing)
        }

        val rows = if (tileCount != 0 && columns != 0) {
            tileCount / columns
        } else {
            (textureHeight - margin * 2 + spacing) / (tileHeight + spacing)
        }

        // 如果未指定 tilecount，计算总的 tile 数量
        if (tileCount == 0) {
            tileCount = actualColumns * rows
        }

        // 初始化 tilesTexture 列表
        tilesTexture = ArrayList(tileCount)

        // 填充 tilesTexture 列表
        var tileIndex = 0
        for (row in 0 until rows) {
            for (col in 0 until actualColumns) {
                if (tileIndex >= tileCount) break
                val x = margin + col * (tileWidth + spacing)
                val y = margin + row * (tileHeight + spacing)
                val textureRegion = TextureRegion(image!!.texture!!, x, y, tileWidth, tileHeight)
                tilesTexture.add(textureRegion)
                tileIndex++
            }
            if (tileIndex >= tileCount) break
        }
    }

    override fun toString(): String {
        return "TilesetData(firstGid=$firstGid, name=$name, spacing=$spacing, margin=$margin, columns=$columns, tileCount=$tileCount, tileHeight=$tileHeight, tileWidth=$tileWidth, source=$source, tiles.size = ${tiles?.size}, properties=$properties)"
    }
}

/**
 * 地形类型（对应 TMX/TSX 中 <terraintypes><terrain .../></terraintypes>）
 */
class TerrainTypeData {
    var name: String? = null
    var tile: Int = 0
}

/**
 * WangSet 数据（对应 TMX/TSX 中 <wangsets><wangset .../></wangsets>）
 */
class WangSetData {
    var name: String? = null
    var type: String? = null
    var tile: Int = -1

    /**
     * wangcolor 的 ID 是隐式的（在 wangid 中用 1..N 表示），按解析顺序赋值。
     */
    var colors: MutableList<WangColorData> = mutableListOf()

    /**
     * tileid -> wangid（8 个数，逗号分隔）
     */
    var tiles: MutableList<WangTileData> = mutableListOf()
}

class WangColorData {
    var id: Int = 0
    var name: String? = null
    var color: String? = null
    var tile: Int = -1
    var probability: Float = 1f
}

class WangTileData {
    var tileId: Int = 0
    var wangId: String? = null
}

@Convert(ImageDataConverter::class)
@Root(name = "image", strict = false)
class ImageData: IImageData {

    @field:Attribute(name = "source", required = false)
    override var source: String? = null

    @field:Attribute(name = "width", required = false)
    override var width: Int = 0

    @field:Attribute(name = "height", required = false)
    override var height: Int = 0

    @field:Attribute(name = "trans", required = false)
    override var trans: String? = null

    @Transient
    override var texture: Texture? = null


}

/**
 * 瓦片数据实现类
 */
@Root(name = "tile", strict = false)
class TileData : ITileData {
    @field:Attribute(name = "id", required = false)
    override var id: Int = 0

    /**
     * Tiled terrain corners（TL,TR,BL,BR），例如 "1,1,0,0"
     */
    @field:Attribute(name = "terrain", required = false)
    var terrain: String? = null

    @field:Element(name = "properties", required = false)
    override var properties: PropertiesData = PropertiesData()
}
