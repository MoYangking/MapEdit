package com.mapeditor.core.managers

import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.interfaces.renderer.map.IObjectGroupRenderer
import com.mapeditor.core.models.map.ObjectGroupData
import com.mapeditor.event.Events
import com.mapeditor.event.MapEvent

/**
 * 对象组管理器，负责管理地图对象组
 */
class ObjectGroupManager(
    private val mapData: IMapData,
    private val renderingManager: RenderingManager
) {
    /**
     * 初始化对象组渲染器
     */
    fun initializeObjectGroups() {
        for (objectGroup in mapData.objectGroup) {
            val objectGroupRenderer = renderingManager.createObjectGroupRenderer(objectGroup)
            renderingManager.addObjectGroupRenderer(objectGroupRenderer)
        }
    }

    /**
     * 获取对象组渲染器
     */
    fun getObjectGroupRenderer(index: Int): IObjectGroupRenderer? {
        return if (index >= 0 && index < renderingManager.objectGroupRenderers.size) {
            renderingManager.objectGroupRenderers[index]
        } else {
            null
        }
    }

    /**
     * 添加对象组
     */
    fun addObjectGroup(objectGroup: ObjectGroupData) {
        mapData.objectGroup.add(objectGroup)
        val objectGroupRenderer = renderingManager.createObjectGroupRenderer(objectGroup)
        renderingManager.addObjectGroupRenderer(objectGroupRenderer)

        Events.fire(MapEvent.ObjectGroupAdded(renderingManager.objectGroupRenderers.size - 1))
    }

    /**
     * 移除对象组
     */
    fun removeObjectGroup(index: Int) {
        if (index >= 0 && index < renderingManager.objectGroupRenderers.size) {
            mapData.objectGroup.removeAt(index)
            renderingManager.removeObjectGroupRenderer(index)

            Events.fire(MapEvent.ObjectGroupRemoved(index))
        }
    }
}
