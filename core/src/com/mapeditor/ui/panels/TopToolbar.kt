package com.mapeditor.ui.panels

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.mapeditor.core.EditorContext
import com.mapeditor.event.Events
import com.mapeditor.event.MapEvent
import com.mapeditor.event.UiEvent
import com.mapeditor.ui.framework.EventSubscriptions
import com.mapeditor.ui.components.button.BaseImageButton
import com.mapeditor.ui.UiStrings
import com.mapeditor.ui.themes.EditorMetrics
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.utils.TextureManager
import com.badlogic.gdx.utils.Disposable

/**
 * 顶部工具栏，包含撤销/重做按钮和当前图层显示
 */
class TopToolbar(private val context: EditorContext) : Table(), Disposable {

    private val subscriptions = EventSubscriptions()

    // 撤销按钮 - 使用不同的图标
    private val undoButton = BaseImageButton(UiStrings.Undo, TextureManager["icon/undo.png"], EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT, 0.6f)

    // 重做按钮 - 使用不同的图标
    private val redoButton = BaseImageButton(UiStrings.Redo, TextureManager["icon/redo.png"], EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT, 0.6f)

    val layerButton = BaseImageButton(
        UiStrings.LayerManager, TextureManager["icon/redo.png"],
        EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT, 0f
    )
    init {

        setFillParent(false)

        // 设置按钮点击事件
        setupButtonListeners()

        // 监听图层变化事件
        setupEventListeners()

        // 更新UI状态
        updateUndoRedoButtons()
        updateLayerLabel(context.layerManager.currentLayerIndex)

        resize(Gdx.graphics.width.toFloat())

    }

    fun resize(screenWidth: Float = Gdx.graphics.width.toFloat()) {
        val padding = EditorMetrics.padding

        undoButton.resize(EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT)
        redoButton.resize(EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT)
        layerButton.resize(EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT)

        clearChildren()
        top().left()
        add(undoButton).pad(padding)
        add(layerButton).height(layerButton.buttonHeight).fillX().expandX()
        add(redoButton).pad(padding)
        layerButton.layoutManager.setTxtSize(layerButton.height * 0.3f)

        setSize(screenWidth, EditorStyles.BUTTON_SMALL_HEIGHT + padding * 2f)
        setWidth(screenWidth)
        invalidateHierarchy()
    }

    /**
     * 设置按钮点击事件
     */
    private fun setupButtonListeners() {
        // 撤销按钮点击事件
        undoButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                if (context.commandManager.canUndo()) {
                    context.commandManager.undo()
                    updateUndoRedoButtons()
                }
            }
        })

        // 重做按钮点击事件
        redoButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                if (context.commandManager.canRedo()) {
                    context.commandManager.redo()
                    updateUndoRedoButtons()
                }
            }
        })

        // 图层管理按钮：打开右侧抽屉
        layerButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                Events.fire(UiEvent.PanelEvent.ToggleRightPanel())
            }
        })
    }

    /**
     * 设置事件监听器
     */
    private fun setupEventListeners() {
        // 监听图层变化事件
        subscriptions.on<MapEvent.LayerChanged> { event ->
            updateLayerLabel(event.layerIndex)
        }

        // 监听命令执行事件
        subscriptions.on<MapEvent.CommandExecuted> { _ ->
            updateUndoRedoButtons()
        }

        // 监听命令撤销事件
        subscriptions.on<MapEvent.CommandUndone> { _ ->
            updateUndoRedoButtons()
        }

        // 监听命令重做事件
        subscriptions.on<MapEvent.CommandRedone> { _ ->
            updateUndoRedoButtons()
        }
    }

    /**
     * 更新撤销/重做按钮状态
     * 根据是否有可撤销/重做的命令来调整按钮的透明度
     */
    private fun updateUndoRedoButtons() {
        val canUndo = context.commandManager.canUndo()
        val canRedo = context.commandManager.canRedo()

        // 设置按钮的禁用状态
        undoButton.setButtonDisabled(!canUndo)
        redoButton.setButtonDisabled(!canRedo)


        val activeAlpha = 1.0f
        val inactiveAlpha = 0.6f

        undoButton.color.a = if (canUndo) activeAlpha else inactiveAlpha
        redoButton.color.a = if (canRedo) activeAlpha else inactiveAlpha

        // 调整图标和文字的透明度
        undoButton.layoutManager.setAlpha(if (canUndo) activeAlpha else inactiveAlpha)
        redoButton.layoutManager.setAlpha(if (canRedo) activeAlpha else inactiveAlpha)

    }

    /**
     * 更新图层标签
     */
    private fun updateLayerLabel(layerIndex: Int) {
        val layers = context.mapData.layers
        val name = layers.getOrNull(layerIndex)?.name ?: UiStrings.Unnamed
        val text = "图层 ${layerIndex + 1}/${layers.size}: $name"
        layerButton.layoutManager.label.setText(text)
    }

    override fun dispose() {
        subscriptions.dispose()
    }
}
