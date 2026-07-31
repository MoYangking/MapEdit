package com.mapeditor.core.managers

import com.mapeditor.event.Events
import com.mapeditor.event.UiEvent

/**
 * 选择管理器，负责管理选择状态
 */
class SelectionManager {
    // 当前选中的瓦片ID
    var selectedTileId = 1
        set(value) {
            if (field == value) return
            field = value
            // 触发瓦片ID变更事件
            Events.fire(UiEvent.ChangeSelectTiledId(value))
        }
}
