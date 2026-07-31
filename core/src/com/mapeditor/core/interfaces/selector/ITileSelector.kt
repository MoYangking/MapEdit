package com.mapeditor.core.interfaces.selector

import com.mapeditor.core.interfaces.ITileData
import com.mapeditor.core.interfaces.ITilesetData

interface ITileSelector {
    // 当前选中的瓦片ID
    var selectedTileId: Int

    // 设置瓦片集
    fun setTileSet(tilesetData: ITilesetData)

    // 获取选中的瓦片信息
    fun getSelectedTile(): ITileData?

    // 添加选择变更监听器
    fun addSelectionChangeListener(listener: (Int) -> Unit)

    // 移除选择变更监听器
    fun removeSelectionChangeListener(listener: (Int) -> Unit)
}