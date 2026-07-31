package com.mapeditor.core.managers

import com.mapeditor.core.interfaces.tool.ITool
import com.mapeditor.event.Events
import com.mapeditor.event.MapEvent

/**
 * 工具管理器，负责管理编辑工具
 */
class ToolManager {
    // 当前工具
    var currentTool: ITool? = null
        set(tool) {
            field?.deactivate()
            field = tool
            field?.activate()
            tool?.let { Events.fire(MapEvent.ToolChanged(it)) }
        }

    /**
     * 释放资源
     */
    fun dispose() {
        currentTool?.dispose()
    }
}
