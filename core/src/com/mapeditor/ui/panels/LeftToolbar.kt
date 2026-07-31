package com.mapeditor.ui.panels

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.ui.Container
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.VerticalGroup
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Disposable
import com.mapeditor.core.EditorContext
import com.mapeditor.event.Events
import com.mapeditor.event.UiEvent
import com.mapeditor.ui.framework.EventSubscriptions
import com.mapeditor.ui.framework.UiLog
import com.mapeditor.ui.UiStrings
import com.mapeditor.ui.components.ScrollPane
import com.mapeditor.ui.components.button.SelectableImageButton
import com.mapeditor.ui.components.SlidePanelContainer
import com.mapeditor.ui.components.button.BaseImageButton
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.utils.TextureManager
import kotlin.text.get

class LeftToolbar(private val context: EditorContext) : Table(), Disposable {
    private val subscriptions = EventSubscriptions()
    // 使用VerticalGroup组织按钮，设置更紧凑的间距
    private val buttonGroup = VerticalGroup().apply {
        space(8f) // 较小的间距
        align(Align.center)
    }

    // 滚动面板
    val scrollPane = ScrollPane(buttonGroup).apply {
        setScrollingDisabled(true, false)  // 禁用水平滚动，只启用垂直滚动
        setFadeScrollBars(false)           // 滚动条始终可见
        setOverscroll(false, false)        // 禁用过度滚动效果
        setScrollBarPositions(true, true)  // 滚动条位置：底部和右侧
    }

    private val tileButtonMap = mutableMapOf<SelectableImageButton, Int>()
    private var currentSelectedButton: SelectableImageButton? = null

    // 定义更小的按钮尺寸
    private val buttonWidth = EditorStyles.BUTTON_SMALL_WiDTH * 0.7f
    private val buttonHeight = EditorStyles.BUTTON_SMALL_HEIGHT * 0.7f

    init {
        align(Align.top)

        // 添加滚动面板到主表格
        add(scrollPane).fill().expand()

        // 添加地块选择按钮（使用预设ID）
        createTileSelectionButton()
        createTileSelectionButton()
        createTileSelectionButton()
        createTileSelectionButton()
        createTileSelectionButton()
        createTileSelectionButton()
        createTileSelectionButton()
        createTileSelectionButton()
        createTileSelectionButton()
        createTileSelectionButton()
        createTileSelectionButton()
        createTileSelectionButton()

        //恢复上次选择图块
        for(i in 1..context.mapData.properties.properties.size){
            if(i>buttonGroup.children.size) break
            val actor = buttonGroup.children[i-1] as SelectableImageButton
            //如果.toint是文字怎么办

            val value = context.mapData.properties.properties[i - 1].value
            val id = value?.toIntOrNull() // Safely convert to Int or return null if not numeric

            if (id != null) {
                UiLog.d("LeftToolbar") { "Restoring previously selected tile: $id" }
                setSelectedTileId(actor, id)
            } else {
                UiLog.d("LeftToolbar") { "Invalid tile ID: $value" }
                // Handle non-numeric value (e.g., skip or log an error)
            }
        }

        // 设置背景和尺寸
        width = buttonWidth * 1.5f  // 更窄的工具栏
        height = Gdx.graphics.height / 2.5f  // 适当高度

        // 添加焦点管理
        addListener(object : InputListener() {
            override fun touchDown(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int): Boolean {
                // 当点击工具栏时，设置scrollPane为滚动焦点
                stage?.setScrollFocus(scrollPane)
                return false // 返回false以继续传播事件
            }
        })

        // 监听侧栏选择瓦片事件，避免通过 parent 链查找组件
        subscriptions.on<UiEvent.ChangeSelectTiledId> { event ->
            setCurrentSelectedButtonId(event.id)
        }
    }


    private fun createTileSelectionButton(){
        val button = SelectableImageButton(
            UiStrings.Tile,  TextureManager["icon/none.png"],
            buttonWidth, buttonHeight, 0.7f
        )

        button.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                // 取消所有按钮的选择状态
                buttonGroup.children.forEach { actor ->
                    if (actor is SelectableImageButton) {
                        if (actor != button)
                            actor.isSelect = false
                    }
                }
                if (button.isSelect) {
                    Events.fire(UiEvent.PanelEvent.OpenLeftPanel())
                }
                // 选择当前按钮
                button.isSelect = true
                currentSelectedButton = button
                if (tileButtonMap[currentSelectedButton] == null )
                    Events.fire(UiEvent.PanelEvent.OpenLeftPanel())
                else {
                    context.selectedTileId = tileButtonMap[currentSelectedButton]!!
                }
            }
        })
        buttonGroup.addActor(button)
    }



    fun setCurrentSelectedButtonId(id: Int){
        currentSelectedButton?.let {
            tileButtonMap[it] = id
        }
        val newDrawable = context.mapData.getTileTextureInfo(id)?.let { TextureRegionDrawable(it.texture) }
        currentSelectedButton?.layoutManager?.iconImage?.setDrawable(newDrawable)
        if (context.selectedTileId != id) {
            context.selectedTileId = id
        }
    }

    fun setSelectedTileId(button: SelectableImageButton, id: Int) {
        button.let {
            tileButtonMap[it] = id
        }
        val newDrawable = context.mapData.getTileTextureInfo(id)?.let { TextureRegionDrawable(it.texture) }
        button.layoutManager.iconImage.setDrawable(newDrawable)
        if (context.selectedTileId != id) {
            context.selectedTileId = id
        }
    }


    private fun addTileButton(name: String, iconPath: String, tileId: Int) {
        // 创建更小的按钮
        val button = SelectableImageButton(
            name, if (iconPath.startsWith("icon/")) TextureManager[iconPath] else com.badlogic.gdx.graphics.Texture(iconPath),
            buttonWidth, buttonHeight, 0.5f
        )

        // 使用Container包装按钮，便于管理
        val container = Container(button)
        container.size(buttonWidth, buttonHeight)

        // 添加点击事件
        button.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                if (tileId == -1) {
                    // "更多"按钮，打开左侧滑栏
                    Events.fire(UiEvent.PanelEvent.OpenLeftPanel())
                } else {
                    selectTile(button, tileId)
                }
            }
        })

        buttonGroup.addActor(container)
        if (tileId != -1) {
            tileButtonMap[button] = tileId
        }

        // 默认选中第一个地块
        if (tileId == 1) {
            selectTile(button, tileId)
        }
    }

    private fun selectTile(button: SelectableImageButton, tileId: Int) {
        // 取消所有按钮的选择状态
        buttonGroup.children.forEach { actor ->
            if (actor is Container<*> && actor.actor is SelectableImageButton) {
                (actor.actor as SelectableImageButton).isSelect = false
            }
        }

        // 设置当前按钮为选中状态
        button.isSelect = true
        currentSelectedButton = button

        // 更新选中的瓦片ID
        context.selectedTileId = tileId
    }


    // 获取当前选中的地块ID
    fun getSelectedTileId(): Int {
        return context.selectedTileId
    }

    // 动态调整大小方法
    fun resize() {
        // 重新计算按钮尺寸
        val newButtonWidth = EditorStyles.BUTTON_SMALL_WiDTH * 0.7f
        val newButtonHeight = EditorStyles.BUTTON_SMALL_HEIGHT * 0.7f

        // 调整所有按钮的大小（Container 包装和直接添加的按钮）
        buttonGroup.children.forEach { actor ->
            when (actor) {
                is Container<*> -> {
                    val btn = actor.actor as? SelectableImageButton ?: return@forEach
                    btn.resize(newButtonWidth, newButtonHeight)
                    actor.size(newButtonWidth, newButtonHeight)
                }
                is SelectableImageButton -> {
                    actor.resize(newButtonWidth, newButtonHeight)
                }
            }
        }

        // 更新工具栏尺寸
        width = newButtonWidth * 1.3f
        height = Gdx.graphics.height / 2.5f
    }

    override fun dispose() {
        subscriptions.dispose()
        tileButtonMap.clear()
    }
}
