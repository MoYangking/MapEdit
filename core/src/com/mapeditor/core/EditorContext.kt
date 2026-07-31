package com.mapeditor.core

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.Stage
import com.mapeditor.command.CommandManager
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.interfaces.renderer.map.ILayerRenderer
import com.mapeditor.core.interfaces.renderer.map.IObjectGroupRenderer
import com.mapeditor.core.interfaces.tool.ITool
import com.mapeditor.core.managers.CameraController
import com.mapeditor.core.managers.LayerManager
import com.mapeditor.core.managers.ObjectGroupManager
import com.mapeditor.core.managers.RenderingManager
import com.mapeditor.core.managers.SelectionManager
import com.mapeditor.core.managers.ToolManager
import com.mapeditor.core.models.map.LayerData
import com.mapeditor.core.models.map.ObjectGroupData
import com.mapeditor.event.Events
import com.mapeditor.event.MapEvent

/**
 * 编辑器上下文，包含地图编辑器的核心组件和状态
 * 用于降低UI组件之间的耦合度
 * 重构后采用组件化设计，将各个功能拆分为独立的管理器
 */
class EditorContext(
    var mapData: IMapData,
    val mapCamera: OrthographicCamera,
    val stage: Stage
) {
    // 渲染管理器
    var renderingManager = RenderingManager(mapCamera, mapData)

    // 工具管理器
    val toolManager = ToolManager()

    // 图层管理器
    var layerManager = LayerManager(mapData, renderingManager)

    // 对象组管理器
    var objectGroupManager = ObjectGroupManager(mapData, renderingManager)

    // 命令管理器
    val commandManager = CommandManager()

    // 相机控制器
    val cameraController = CameraController(mapCamera)

    // 选择管理器
    val selectionManager = SelectionManager()

    init {
        // 初始化各个组件
        layerManager.initializeLayers()
        objectGroupManager.initializeObjectGroups()

        // 初始化完成后触发事件
        Events.fire(MapEvent.EditorInitialized())
    }

    /**
     * 渲染地图和当前工具
     */
    fun render(batch: Batch, parentAlpha: Float) {
        // 更新相机
        cameraController.update()

        // 保存原始投影矩阵
        val oldProjectionMatrix = batch.projectionMatrix.cpy()

        // 设置地图相机的投影矩阵
        batch.projectionMatrix = mapCamera.combined

        // 渲染地图
        renderingManager.render(batch, parentAlpha)

        // 渲染当前工具
        toolManager.currentTool?.render(batch, parentAlpha)

        // 恢复原始投影矩阵
        batch.projectionMatrix = oldProjectionMatrix
    }

    /**
     * 更新相机视口尺寸
     */
    fun updateViewport(width: Float, height: Float) {
        cameraController.updateViewport(width, height)
    }

    /**
     * 获取当前图层渲染器
     */
    fun getCurrentLayerRenderer(): ILayerRenderer {
        return layerManager.getCurrentLayerRenderer()
    }

    /**
     * 设置当前图层
     */
    fun setCurrentLayer(index: Int) {
        layerManager.setCurrentLayer(index)
    }

    /**
     * 添加新图层
     */
    fun addLayer(layer: LayerData) {
        layerManager.addLayer(layer)
    }

    /**
     * 移除图层
     */
    fun removeLayer(index: Int) {
        layerManager.removeLayer(index)
    }

    /**
     * 获取对象组渲染器
     */
    fun getObjectGroupRenderer(index: Int): IObjectGroupRenderer? {
        return objectGroupManager.getObjectGroupRenderer(index)
    }

    /**
     * 添加对象组
     */
    fun addObjectGroup(objectGroup: ObjectGroupData) {
        objectGroupManager.addObjectGroup(objectGroup)
    }

    /**
     * 移除对象组
     */
    fun removeObjectGroup(index: Int) {
        objectGroupManager.removeObjectGroup(index)
    }

    /**
     * 当前工具
     */
    var currentTool: ITool?
        get() = toolManager.currentTool
        set(value) { toolManager.currentTool = value }

    /**
     * 选中的瓦片ID
     */
    var selectedTileId: Int
        get() = selectionManager.selectedTileId
        set(value) { selectionManager.selectedTileId = value }

    /**
     * 释放资源
     */
    fun dispose() {
        renderingManager.dispose()
        toolManager.dispose()
    }

    fun loadMap(mapData: IMapData) {
        this.mapData = mapData

        // 不要在这里释放旧的渲染管理器，因为这会导致OpenGL资源问题
        // 而是直接重新创建所有组件

        // 重新创建渲染管理器
        renderingManager = RenderingManager(mapCamera, mapData)

        // 重新创建管理器（传入新的renderingManager）
        layerManager = LayerManager(mapData, renderingManager)
        objectGroupManager = ObjectGroupManager(mapData, renderingManager)

        // 重新初始化
        layerManager.initializeLayers()
        objectGroupManager.initializeObjectGroups()

        // 触发重新初始化事件
        Events.fire(MapEvent.EditorInitialized())
    }
}
