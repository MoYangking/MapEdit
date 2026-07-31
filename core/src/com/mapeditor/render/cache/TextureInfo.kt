package com.mapeditor.render.cache

import com.badlogic.gdx.graphics.g2d.TextureRegion

/**
 * 纹理信息类
 */
data class TextureInfo(
    val texture: TextureRegion,  // 纹理对象
    val regionX: Int,  // 区域X坐标
    val regionY: Int,  // 区域Y坐标
    val regionWidth: Int,  // 区域宽度
    val regionHeight: Int  // 区域高度
)