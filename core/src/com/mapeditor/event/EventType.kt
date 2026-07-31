package com.mapeditor.event

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.mapeditor.core.interfaces.tool.ITool

/**
 * 地图事件类型定义
 */
sealed class MapEvent {
    // 编辑器初始化完成事件
    class EditorInitialized : MapEvent()

    // 工具激活事件
    data class ToolActivated(val tool: ITool) : MapEvent()

    // 工具停用事件
    data class ToolDeactivated(val tool: ITool) : MapEvent()

    // 工具切换事件
    data class ToolChanged(val newTool: ITool) : MapEvent()

    // 图层切换事件
    data class LayerChanged(val layerIndex: Int) : MapEvent()

    // 图层添加事件
    data class LayerAdded(val layerIndex: Int) : MapEvent()

    // 图层移除事件
    data class LayerRemoved(val layerIndex: Int) : MapEvent()

    // 图层可见性改变事件
    data class LayerVisibilityChanged(val layerIndex: Int, val isVisible: Boolean) : MapEvent()

    // 图层重新排序事件
    data class LayerReordered(val fromIndex: Int, val toIndex: Int) : MapEvent()

    // 瓦片修改事件
    data class TileChanged(val layerIndex: Int, val x: Int, val y: Int, val oldTileId: Int, val newTileId: Int) : MapEvent()

    data class LayerContentChanged(val layerIndex: Int, val changedCount: Int) : MapEvent()

    // 对象组添加事件
    data class ObjectGroupAdded(val objectGroupIndex: Int) : MapEvent()

    // 对象组移除事件
    data class ObjectGroupRemoved(val objectGroupIndex: Int) : MapEvent()

    // 对象组可见性改变事件
    data class ObjectGroupVisibilityChanged(val objectGroupIndex: Int, val isVisible: Boolean) : MapEvent()

    // 选区改变事件
    data class SelectionChanged(val selection: Rectangle) : MapEvent()

    // 选区清除事件
    class SelectionCleared : MapEvent()

    // 相机移动事件
    data class CameraMoved(val camera: OrthographicCamera) : MapEvent()

    // 相机缩放事件
    data class CameraZoomed(val camera: OrthographicCamera) : MapEvent()

    // 命令执行事件
    data class CommandExecuted(val description: String) : MapEvent()

    // 命令撤销事件
    data class CommandUndone(val description: String) : MapEvent()

    // 命令重做事件
    data class CommandRedone(val description: String) : MapEvent()
}
/**
 * UI事件类型定义
 */
sealed class UiEvent {
    // 瓦片改变事件
    data class TileChange(val x: Int, val y: Int, val oldTileId: Int, val newTileId: Int) : UiEvent()

    // 选中瓦片ID改变事件
    data class ChangeSelectTiledId(val id: Int) : UiEvent()

    // 选择工具操作事件
    sealed class SelectionToolEvent : UiEvent() {
        // 开始粘贴模式
        data class StartPasteMode(val isCut: Boolean) : SelectionToolEvent()

        // 确认粘贴
        class ConfirmPaste : SelectionToolEvent()

        // 取消粘贴
        class CancelPaste : SelectionToolEvent()

        // 删除选中区域
        class DeleteSelection : SelectionToolEvent()

        // 隐藏选择菜单
        class HideSelectionMenu : SelectionToolEvent()

        // 显示选择菜单
        data class ShowSelectionMenu(val position: Vector2) : SelectionToolEvent()
    }

    // 面板操作事件
    sealed class PanelEvent : UiEvent() {
        // 切换左侧面板
        class ToggleLeftPanel : PanelEvent()

        // 切换右侧面板
        class ToggleRightPanel : PanelEvent()

        // 打开左侧面板
        class OpenLeftPanel : PanelEvent()

        // 打开右侧面板
        class OpenRightPanel : PanelEvent()

        // 关闭左侧面板
        class CloseLeftPanel : PanelEvent()

        // 关闭右侧面板
        class CloseRightPanel : PanelEvent()
    }

    // 工具栏操作事件
    sealed class ToolbarEvent : UiEvent() {
        // 选择工具
        data class SelectTool(val toolType: Class<out ITool>) : ToolbarEvent()
    }

    // 图层操作事件
    sealed class LayerEvent : UiEvent() {
        // 切换图层可见性
        data class ToggleLayerVisibility(val layerIndex: Int) : LayerEvent()

        // 选择图层
        data class SelectLayer(val layerIndex: Int) : LayerEvent()
    }

    // 对象组操作事件
    sealed class ObjectGroupEvent : UiEvent() {
        // 切换对象组可见性
        data class ToggleObjectGroupVisibility(val objectGroupIndex: Int) : ObjectGroupEvent()

        // 选择对象组
        data class SelectObjectGroup(val objectGroupIndex: Int) : ObjectGroupEvent()
    }
}
