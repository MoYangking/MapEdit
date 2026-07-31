package com.mapeditor

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputMultiplexer
import com.badlogic.gdx.Screen
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.viewport.ScreenViewport
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.models.map.TilesetData
import com.mapeditor.ui.components.button.BaseImageButton
import com.mapeditor.ui.components.TileSelectorWidget
import com.mapeditor.ui.themes.EditorFontManager
import com.mapeditor.ui.themes.EditorTheme
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.utils.TextureManager

/**
 * 优化后的瓦片选择器屏幕，新增ID预览和改进UI
 */
class TileSelectorScreen(
    private val game: MainEditor,
    private val tileset: TilesetData,
    private val onTileSelected: (Int) -> Unit,
    var mapData: IMapData
) : Screen {
    private lateinit var stage: Stage
    private lateinit var uiStage: Stage
    private lateinit var camera: OrthographicCamera

    // UI组件
    private lateinit var headerTable: Table
    private lateinit var footerTable: Table
    private lateinit var selector: TileSelectorWidget
    private lateinit var titleLabel: Label
    private lateinit var selectedTileLabel: Label
    private lateinit var hoverInfoLabel: Label
    private lateinit var zoomLabel: Label
    private lateinit var backButton: BaseImageButton

    override fun show() {
        EditorTheme.update()

        // 初始化相机
        camera = OrthographicCamera()
        camera.setToOrtho(false, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())

        // 初始化舞台
        stage = Stage(ScreenViewport())
        uiStage = Stage(ScreenViewport())

        // 设置输入处理
        val inputMultiplexer = InputMultiplexer()
        inputMultiplexer.addProcessor(uiStage)
        inputMultiplexer.addProcessor(stage)
        Gdx.input.inputProcessor = inputMultiplexer

        // 创建UI
        setupUI()

        // 创建选择器组件
        selector = TileSelectorWidget(tileset, camera, mapData)
        selector.setSize(Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())

        // 设置悬停效果，用于瓦片ID预览
        selector.addListener(object : InputListener() {
            override fun mouseMoved(event: InputEvent?, x: Float, y: Float): Boolean {
                val tileId = selector.getTileIdAt(x, y)
                updateHoverLabel(tileId, event!!.stageX, event.stageY)
                return true
            }

            override fun touchDragged(event: InputEvent?, x: Float, y: Float, pointer: Int) {
                val tileId = selector.getTileIdAt(x, y)
                updateHoverLabel(tileId, event!!.stageX, event.stageY)
            }

            override fun exit(event: InputEvent?, x: Float, y: Float, pointer: Int, toActor: Actor?) {
                hoverInfoLabel.isVisible = false
            }
        })

        // 当瓦片被选中时更新选择标签
        selector.addSelectionChangeListener { tileId ->
            selectedTileLabel.setText("已选择: ${if (tileId >= 0) "瓦片ID $tileId" else "无"}")
        }

        stage.addActor(selector)
        uiStage.addActor(hoverInfoLabel)
    }

    private fun setupUI() {
        // 创建顶部栏
        headerTable = Table().apply {
            pad(10f)
            setFillParent(true)
            top()
        }

        // 创建底部栏
        footerTable = Table().apply {
            pad(10f)
            setFillParent(true)
            bottom()
        }

        // 创建标题标签，显示瓦片集名称
        val fontBig = EditorFontManager.get(28, EditorFontManager.Role.Title, "font.ttf")
        titleLabel = Label(tileset.name ?: "选择瓦片", Label.LabelStyle(fontBig, Color.WHITE))

        // 创建已选瓦片标签
        val fontMedium = EditorFontManager.get(20, EditorFontManager.Role.Body, "font.ttf")
        selectedTileLabel = Label("已选择: 无", Label.LabelStyle(fontMedium, Color.WHITE))

        // 创建悬停信息标签
        val fontSmall = EditorFontManager.get(18, EditorFontManager.Role.Small, "font.ttf")
        hoverInfoLabel = Label("", Label.LabelStyle(fontSmall, Color.WHITE))
        hoverInfoLabel.isVisible = false

        // 创建缩放标签
        zoomLabel = Label("缩放: 1.0x", Label.LabelStyle(fontSmall, Color.WHITE))

        // 创建返回按钮
        backButton = BaseImageButton(
            "完成", TextureManager["icon/undo.png"],
            EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT, 0.6f
        )
        backButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                onTileSelected(selector.selectedTileId)
                game.setScreen(game.editorScreen)
                dispose()
            }
        })

        // 添加组件到顶部栏
        headerTable.add(titleLabel).expandX().left()
        headerTable.add(selectedTileLabel).padRight(20f)
        headerTable.add(backButton).size(backButton.width, backButton.height).right()

        // 添加组件到底部栏
        footerTable.add(zoomLabel).left().expandX()

        uiStage.addActor(headerTable)
        uiStage.addActor(footerTable)
    }

    private fun updateHoverLabel(tileId: Int, x: Float, y: Float) {
        if (tileId >= 0) {
            hoverInfoLabel.setText("瓦片ID: $tileId")

            // 将标签放在光标附近，但确保它不会超出屏幕边界
            val labelX = (x + 15).coerceIn(0f, Gdx.graphics.width - hoverInfoLabel.width)
            val labelY = (y + 15).coerceIn(0f, Gdx.graphics.height - hoverInfoLabel.height)

            hoverInfoLabel.setPosition(labelX, labelY)
            hoverInfoLabel.isVisible = true
        } else {
            hoverInfoLabel.isVisible = false
        }
    }

    private fun updateZoomLabel() {
        zoomLabel.setText("缩放: ${String.format("%.1f", 1f/camera.zoom)}x")
    }

    override fun render(delta: Float) {
        // 清除屏幕
        Gdx.gl.glClearColor(0.2f, 0.2f, 0.2f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        // 更新缩放标签
        updateZoomLabel()

        // 更新和绘制舞台
        stage.act(delta)
        stage.draw()

        uiStage.act(delta)
        uiStage.draw()
    }

    override fun resize(width: Int, height: Int) {
        EditorTheme.update(width, height)
        stage.viewport.update(width, height, true)
        uiStage.viewport.update(width, height, true)
        selector.setSize(width.toFloat(), height.toFloat())

        if (::backButton.isInitialized) {
            backButton.resize(EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT)
            headerTable.getCell(backButton)?.size(backButton.width, backButton.height)
            headerTable.invalidateHierarchy()
        }
    }

    override fun pause() {}
    override fun resume() {}
    override fun hide() {}

    override fun dispose() {
        stage.dispose()
        uiStage.dispose()
    }
}
