package com.mapeditor.ui.components

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.NinePatch
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import com.badlogic.gdx.scenes.scene2d.ui.Cell
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable
import com.badlogic.gdx.utils.Disposable
import com.mapeditor.event.UiEvent
import com.mapeditor.ui.framework.EventSubscriptions
import com.mapeditor.ui.themes.EditorMetrics
import com.mapeditor.utils.TextureManager

class SlidePanelContainer(
    private val side: Side = Side.RIGHT,
    initialWidth: Float = Gdx.graphics.width * 2f / 3f
) : Table(), Disposable {

    enum class Side { LEFT, RIGHT }

    private val contentTable = Table().apply {
        top()
    }
    private var panelWidth = initialWidth
    private var isOpen = false
    private val animationDuration = 0.3f
    private val subscriptions = EventSubscriptions()

    init {
        val texture = TextureManager["icon/background.png"]
        val split = EditorMetrics.ninePatchSplit
        val ninePatch = NinePatch(texture, split, split, split, split)
        ninePatch.setColor(Color(1f, 1f, 1f, 1f))
        val ninePatchDrawable = NinePatchDrawable(ninePatch)
        background = ninePatchDrawable
        add(contentTable).expand().fill()
        setSize(panelWidth, Gdx.graphics.height.toFloat())
        // 初始位置设置
        x = if (side == Side.RIGHT) Gdx.graphics.width.toFloat() else -panelWidth
        y = 0f

        // 设置Z轴顺序，确保面板显示在最上层
        setZIndex(900)

        // 注册事件监听器
        if (side == Side.LEFT) {
            // 左侧面板事件
            subscriptions.on<UiEvent.PanelEvent.ToggleLeftPanel> { _ -> toggle() }
            subscriptions.on<UiEvent.PanelEvent.OpenLeftPanel> { _ -> open() }
            subscriptions.on<UiEvent.PanelEvent.CloseLeftPanel> { _ -> close() }
        } else {
            // 右侧面板事件
            subscriptions.on<UiEvent.PanelEvent.ToggleRightPanel> { _ -> toggle() }
            subscriptions.on<UiEvent.PanelEvent.OpenRightPanel> { _ -> open() }
            subscriptions.on<UiEvent.PanelEvent.CloseRightPanel> { _ -> close() }
        }

        debug = false
    }

    fun addContent(content: Actor): Cell<Actor> {
        contentTable.clear()
        return contentTable.add(content).top().expand().fill()
    }

    fun toggle() {
        if (isOpen) {
            close()
        } else {
            open()
        }
    }

    fun open() {
        if (!isOpen) {
            isOpen = true
            val targetX = if (side == Side.RIGHT) Gdx.graphics.width.toFloat() - panelWidth else 0f
            clearActions()
            addAction(Actions.moveTo(targetX, y, animationDuration))

            // 确保面板显示在最上层
            setZIndex(900)
            toFront()
        }
    }

    fun close() {
        if (isOpen) {
            isOpen = false
            val targetX = if (side == Side.RIGHT) Gdx.graphics.width.toFloat() else -panelWidth
            clearActions()
            addAction(Actions.moveTo(targetX, y, animationDuration))
        }
    }

    fun updateSize(
        screenWidth: Int = Gdx.graphics.width,
        screenHeight: Int = Gdx.graphics.height,
        widthFraction: Float = 2f / 3f
    ) {
        val safeFraction = widthFraction.coerceIn(0.2f, 1f)
        panelWidth = screenWidth.toFloat() * safeFraction
        setSize(panelWidth, screenHeight.toFloat())

        val openX = if (side == Side.RIGHT) screenWidth.toFloat() - panelWidth else 0f
        val closedX = if (side == Side.RIGHT) screenWidth.toFloat() else -panelWidth

        clearActions()
        setPosition(if (isOpen) openX else closedX, 0f)

        if (isOpen) {
            setZIndex(900)
            toFront()
        }
    }

    fun isOpen(): Boolean {
        return isOpen
    }

    override fun dispose() {
        subscriptions.dispose()
    }
}
