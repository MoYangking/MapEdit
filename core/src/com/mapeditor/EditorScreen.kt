package com.mapeditor

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputMultiplexer
import com.badlogic.gdx.Screen
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.viewport.ScreenViewport
import com.mapeditor.command.CommandManager
import com.mapeditor.core.EditorContext
import com.mapeditor.core.models.map.MapData
import com.mapeditor.core.models.map.PropertyData
import com.mapeditor.core.models.map.PropertiesData
import com.mapeditor.core.service.MapPersistenceService
import com.mapeditor.core.service.MapResizeAnchor
import com.mapeditor.core.service.MapResizeService
import com.mapeditor.event.Events
import com.mapeditor.event.MapEvent
import com.mapeditor.event.UiEvent
import com.mapeditor.ui.ConfirmDialog
import com.mapeditor.ui.MapManageDialog
import com.mapeditor.ui.MapManageState
import com.mapeditor.ui.PathPickerDialog
import com.mapeditor.ui.SimpleMessageDialog
import com.mapeditor.ui.UiStrings
import com.mapeditor.ui.components.MapEditorWidget
import com.mapeditor.ui.components.SlidePanelContainer
import com.mapeditor.ui.components.button.BaseImageButton
import com.mapeditor.ui.controller.LeftSideDrawerController
import com.mapeditor.ui.controller.RightSideDrawerController
import com.mapeditor.ui.framework.EventSubscriptions
import com.mapeditor.ui.framework.UiLog
import com.mapeditor.ui.panels.LeftSideDrawer
import com.mapeditor.ui.panels.LeftToolbar
import com.mapeditor.ui.panels.RightSideDrawer
import com.mapeditor.ui.panels.RightToolbar
import com.mapeditor.ui.panels.TopToolbar
import com.mapeditor.ui.themes.EditorFontManager
import com.mapeditor.ui.themes.EditorMetrics
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.ui.themes.EditorTheme
import com.mapeditor.utils.TextureManager
import org.simpleframework.xml.Serializer
import org.simpleframework.xml.convert.AnnotationStrategy
import org.simpleframework.xml.core.Persister
import java.io.File

class EditorScreen : Screen {

    var mapCamera = OrthographicCamera().apply {
        setToOrtho(false, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
    }

    private val mapPersistenceService = MapPersistenceService()
    private val mapResizeService = MapResizeService()

    private var currentMapPath: String? = null
    private var isMapDirty: Boolean = false
    private var mapDialog: MapManageDialog? = null

    private val subscriptions = EventSubscriptions()

    private val map = loadMap("la.tmx")

    val editorStage: Stage = Stage(ScreenViewport())
    val uiStage: Stage = Stage(ScreenViewport())

    var editorContext = EditorContext(map!!, mapCamera, editorStage)
    var mapEditor: MapEditorWidget = MapEditorWidget(editorContext)

    var topToolbar: TopToolbar = TopToolbar(editorContext)
    var leftToolbar: LeftToolbar = LeftToolbar(editorContext)
    var rightToolbar: RightToolbar = RightToolbar(editorContext)

    val rightPanel = SlidePanelContainer(SlidePanelContainer.Side.RIGHT)
    val leftPanel = SlidePanelContainer(SlidePanelContainer.Side.LEFT)

    var rightSideDrawer = RightSideDrawer(rightPanel)
    var leftSideDrawer = LeftSideDrawer(leftPanel)

    private var rightSideDrawerController: RightSideDrawerController? = null
    private var leftSideDrawerController: LeftSideDrawerController? = null

    private var isInitialized = false

    val rootTable = Table().apply {
        setFillParent(true)
        setSize(Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
    }

    val layerButton = BaseImageButton(
        UiStrings.Layers, TextureManager["icon/layers.png"],
        EditorStyles.BUTTON_MEDIUM_WiDTH, EditorStyles.BUTTON_MEDIUM_HEIGHT, 0.6f
    )

    val mapButton = BaseImageButton(
        UiStrings.Map, TextureManager["icon/file.png"],
        EditorStyles.BUTTON_MEDIUM_WiDTH, EditorStyles.BUTTON_MEDIUM_HEIGHT, 0.6f
    )

    val menuButton = BaseImageButton(
        UiStrings.Menu, TextureManager["icon/menu.png"],
        EditorStyles.BUTTON_MEDIUM_WiDTH, EditorStyles.BUTTON_MEDIUM_HEIGHT, 0.6f
    )

    companion object {
        lateinit var game: MainEditor
    }

    constructor(game: MainEditor) {
        EditorScreen.game = game
    }

    override fun show() {
        EditorTheme.update()

        if (!isInitialized) {
            setupInputProcessor()
            setupMap()
            setupUI()
            setupDirtyTracking()
            isInitialized = true
        } else {
            restoreInputProcessor()
        }

        resize(Gdx.graphics.width, Gdx.graphics.height)
    }

    private fun setupDirtyTracking() {
        subscriptions.on<MapEvent.LayerContentChanged> {
            isMapDirty = true
            refreshMapDialogState()
        }
        subscriptions.on<MapEvent.LayerAdded> {
            isMapDirty = true
            refreshMapDialogState()
        }
        subscriptions.on<MapEvent.LayerRemoved> {
            isMapDirty = true
            refreshMapDialogState()
        }
        subscriptions.on<MapEvent.LayerReordered> {
            isMapDirty = true
            refreshMapDialogState()
        }
        subscriptions.on<MapEvent.ObjectGroupAdded> {
            isMapDirty = true
            refreshMapDialogState()
        }
        subscriptions.on<MapEvent.ObjectGroupRemoved> {
            isMapDirty = true
            refreshMapDialogState()
        }
    }

    private fun setupInputProcessor() {
        val inputMultiplexer = InputMultiplexer()
        inputMultiplexer.addProcessor(uiStage)
        inputMultiplexer.addProcessor(editorStage)
        Gdx.input.inputProcessor = inputMultiplexer
    }

    private fun restoreInputProcessor() {
        val inputMultiplexer = InputMultiplexer()
        inputMultiplexer.addProcessor(uiStage)
        inputMultiplexer.addProcessor(editorStage)
        Gdx.input.inputProcessor = inputMultiplexer
    }

    private fun setupUI() {
        leftPanel.name = "leftPanel"
        rightPanel.name = "rightPanel"
        leftToolbar.name = "leftToolbar"
        rightToolbar.name = "rightToolbar"

        rightPanel.top()
        rightPanel.addContent(rightSideDrawer)
        leftPanel.addContent(leftSideDrawer)

        layerButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                Events.fire(UiEvent.PanelEvent.ToggleRightPanel())
            }
        })

        mapButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                openMapManageDialog()
            }
        })

        menuButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                SimpleMessageDialog(
                    UiStrings.Menu,
                    UiStrings.Dev,
                    createWindowStyle()
                ).show(uiStage)
            }
        })

        uiStage.addActor(rootTable)
        rebuildRootLayout()

        uiStage.addActor(leftPanel)
        uiStage.addActor(rightPanel)
    }

    private fun rebuildRootLayout() {
        val padding = EditorMetrics.padding

        rootTable.clearChildren()
        rootTable.top().left()

        rootTable.add(topToolbar)
            .colspan(3)
            .expandX()
            .fillX()
            .top()
            .row()

        rootTable.add(leftToolbar)
            .left()
            .pad(padding)

        rootTable.add()
            .expand()
            .fill()

        rootTable.add(rightToolbar)
            .right()
            .pad(padding)
            .row()

        val bottomLeftTable = Table().apply {
            bottom().left()
            add(mapButton)
                .size(EditorStyles.BUTTON_MEDIUM_WiDTH, EditorStyles.BUTTON_MEDIUM_HEIGHT)
                .left()
                .row()
            add(menuButton)
                .size(EditorStyles.BUTTON_MEDIUM_WiDTH, EditorStyles.BUTTON_MEDIUM_HEIGHT)
                .left()
                .padTop(padding * 0.5f)
        }

        rootTable.add(bottomLeftTable)
            .left()
            .bottom()
            .pad(padding)

        rootTable.add().expandX().fillX()

        rootTable.add(layerButton)
            .size(EditorStyles.BUTTON_MEDIUM_WiDTH, EditorStyles.BUTTON_MEDIUM_HEIGHT)
            .right()
            .bottom()
            .pad(padding)

        rootTable.invalidateHierarchy()
    }

    private fun setupMap() {
        mapEditor.setBounds(0f, 0f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        mapEditor.setCurrentLayer(editorContext.renderingManager.layerRenderers.size - 1)

        editorStage.addActor(mapEditor)
        editorStage.setScrollFocus(mapEditor)

        rightSideDrawerController?.dispose()
        leftSideDrawerController?.dispose()
        rightSideDrawerController = RightSideDrawerController(rightSideDrawer, editorContext)
        leftSideDrawerController = LeftSideDrawerController(leftSideDrawer, editorContext)
    }

    override fun render(delta: Float) {
        Gdx.gl.glClearColor(0.2f, 0.2f, 0.2f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        editorStage.act()
        editorStage.draw()

        uiStage.act()
        uiStage.draw()
    }

    override fun resize(width: Int, height: Int) {
        EditorTheme.update(width, height)

        editorStage.viewport.update(width, height, true)
        uiStage.viewport.update(width, height, true)

        mapEditor.setBounds(0f, 0f, width.toFloat(), height.toFloat())

        layerButton.resize(EditorStyles.BUTTON_MEDIUM_WiDTH, EditorStyles.BUTTON_MEDIUM_HEIGHT)
        mapButton.resize(EditorStyles.BUTTON_MEDIUM_WiDTH, EditorStyles.BUTTON_MEDIUM_HEIGHT)
        menuButton.resize(EditorStyles.BUTTON_MEDIUM_WiDTH, EditorStyles.BUTTON_MEDIUM_HEIGHT)

        topToolbar.resize(width.toFloat())
        leftToolbar.resize()
        rightToolbar.resize()

        leftPanel.updateSize(width, height)
        rightPanel.updateSize(width, height)

        rightSideDrawerController?.updateLayerButtons()
        leftSideDrawerController?.updateTilesetButtons()

        rebuildRootLayout()
    }

    override fun pause() {
    }

    override fun resume() {
    }

    override fun hide() {
    }

    override fun dispose() {
        try {
            cleanupResources()
        } catch (_: Exception) {
        }

        subscriptions.dispose()

        try {
            leftPanel.dispose()
        } catch (_: Exception) {
        }
        try {
            rightPanel.dispose()
        } catch (_: Exception) {
        }

        uiStage.dispose()
        editorStage.dispose()
    }

    private fun createWindowStyle(): WindowStyle {
        return WindowStyle().apply {
            background = EditorStyles.upDrawable
            titleFont = EditorFontManager.get(20, EditorFontManager.Role.Title, "font.ttf")
            titleFontColor = Color.BLACK
            stageBackground = EditorStyles.downDrawable
        }
    }

    private fun loadMap(fileName: String): MapData? {
        val serializer: Serializer = Persister(AnnotationStrategy())
        return Gdx.files.internal(fileName).reader("UTF-8").use { reader ->
            serializer.read(MapData::class.java, reader)
        }
    }

    private fun openMapManageDialog() {
        val dialog = mapDialog ?: MapManageDialog(
            state = buildMapManageState(),
            style = createWindowStyle(),
            onApplyProperties = { state ->
                applyMapProperties(state)
            },
            onSave = {
                saveMap()
            },
            onSaveAs = {
                saveMapAs()
            },
            onImport = {
                importMapWithConfirm()
            },
            onCreateNew = {
                createNewMapWithConfirm()
            }
        ).also { mapDialog = it }

        dialog.refreshState(buildMapManageState())
        dialog.show(uiStage)
    }

    private fun buildMapManageState(): MapManageState {
        val currentMap = editorContext.mapData as MapData
        return MapManageState(
            width = currentMap.width,
            height = currentMap.height,
            tileWidth = currentMap.tileWidth,
            tileHeight = currentMap.tileHeight,
            orientation = "orthogonal",
            renderOrder = currentMap.renderOrder,
            resizeAnchor = MapResizeAnchor.TOP_LEFT,
            properties = currentMap.properties.properties.map {
                PropertyData().apply {
                    name = it.name
                    value = it.value
                    content = it.content
                }
            }.toMutableList(),
            currentFilePath = currentMapPath,
            isDirty = isMapDirty
        )
    }

    private fun refreshMapDialogState() {
        mapDialog?.refreshState(buildMapManageState())
    }

    private fun applyMapProperties(state: MapManageState) {
        val mapData = editorContext.mapData as? MapData ?: return
        val needResize = mapData.width != state.width || mapData.height != state.height

        mapData.tileWidth = state.tileWidth
        mapData.tileHeight = state.tileHeight
        mapData.orientation = "orthogonal"
        mapData.renderOrder = state.renderOrder

        if (needResize) {
            mapResizeService.resizeMap(
                mapData = mapData,
                newWidth = state.width,
                newHeight = state.height,
                anchor = state.resizeAnchor,
                fillTileId = 0
            )
        }

        mapData.properties = PropertiesData().apply {
            properties = state.properties.map {
                PropertyData().apply {
                    name = it.name
                    value = it.value
                    content = it.content
                }
            }.toMutableList()
        }

        replaceMapData(mapData)
        isMapDirty = true
        refreshMapDialogState()
    }

    private fun saveMap() {
        val path = currentMapPath
        if (path.isNullOrBlank()) {
            saveMapAs()
            return
        }

        val mapData = editorContext.mapData as? MapData ?: return
        runCatching {
            mapPersistenceService.saveToTmx(mapData, path)
        }.onSuccess {
            isMapDirty = false
            refreshMapDialogState()
            SimpleMessageDialog(UiStrings.MapOpSuccess, "${UiStrings.Save}: $path", createWindowStyle()).show(uiStage)
        }.onFailure { e ->
            SimpleMessageDialog(UiStrings.MapOpFailed, e.message ?: UiStrings.MapOpFailed, createWindowStyle()).show(uiStage)
        }
    }

    private fun saveMapAs() {
        PathPickerDialog(
            startDirectory = resolveDefaultDirectory(),
            mode = PathPickerDialog.Mode.SELECT_SAVE_DIRECTORY,
            style = createWindowStyle()
        ) { directoryPath ->
            requestFileNameAndSave(directoryPath)
        }.show(uiStage)
    }

    private fun requestFileNameAndSave(directoryPath: String) {
        Gdx.input.getTextInput(
            object : Input.TextInputListener {
                override fun input(text: String) {
                    val inputName = text.trim()
                    if (inputName.isBlank()) {
                        SimpleMessageDialog(UiStrings.MapOpFailed, UiStrings.NeedFilename, createWindowStyle()).show(uiStage)
                        return
                    }

                    val finalName = if (inputName.lowercase().endsWith(".tmx")) inputName else "$inputName.tmx"
                    val targetFile = File(directoryPath, finalName)

                    if (targetFile.exists()) {
                        ConfirmDialog(
                            title = UiStrings.SaveAs,
                            message = UiStrings.ConfirmOverwrite,
                            style = createWindowStyle(),
                            onConfirmed = {
                                saveMapToPath(targetFile.absolutePath)
                            }
                        ).show(uiStage)
                        return
                    }

                    saveMapToPath(targetFile.absolutePath)
                }

                override fun canceled() {
                }
            },
            UiStrings.InputFilenameTitle,
            "",
            UiStrings.InputFilenameHint
        )
    }

    private fun saveMapToPath(path: String) {
        val mapData = editorContext.mapData as? MapData ?: return
        runCatching {
            mapPersistenceService.saveToTmx(mapData, path)
        }.onSuccess {
            currentMapPath = path
            isMapDirty = false
            refreshMapDialogState()
            SimpleMessageDialog(UiStrings.MapOpSuccess, "${UiStrings.SaveAs}: $path", createWindowStyle()).show(uiStage)
        }.onFailure { e ->
            SimpleMessageDialog(UiStrings.MapOpFailed, e.message ?: UiStrings.MapOpFailed, createWindowStyle()).show(uiStage)
        }
    }

    private fun importMapWithConfirm() {
        val action: () -> Unit = {
            PathPickerDialog(
                startDirectory = resolveDefaultDirectory(),
                mode = PathPickerDialog.Mode.OPEN_MAP,
                style = createWindowStyle()
            ) { selectedPath ->
                importMap(selectedPath)
            }.show(uiStage)
        }

        if (!isMapDirty) {
            action.invoke()
            return
        }

        ConfirmDialog(
            title = UiStrings.ImportMap,
            message = UiStrings.ConfirmImportWithUnsaved,
            style = createWindowStyle(),
            onConfirmed = action
        ).show(uiStage)
    }

    private fun importMap(path: String) {
        runCatching {
            mapPersistenceService.loadFromTmx(path)
        }.onSuccess { mapData ->
            replaceMapData(mapData)
            currentMapPath = path
            isMapDirty = false
            refreshMapDialogState()
            SimpleMessageDialog(UiStrings.MapOpSuccess, "${UiStrings.ImportMap}: $path", createWindowStyle()).show(uiStage)
        }.onFailure { e ->
            SimpleMessageDialog(UiStrings.MapOpFailed, e.message ?: UiStrings.MapOpFailed, createWindowStyle()).show(uiStage)
        }
    }

    private fun createNewMapWithConfirm() {
        if (!isMapDirty) {
            val mapData = editorContext.mapData as? MapData ?: return
            val newMap = createBlankMap(mapData)
            replaceMapData(newMap)
            currentMapPath = null
            isMapDirty = true
            refreshMapDialogState()
            return
        }

        ConfirmDialog(
            title = UiStrings.NewMap,
            message = UiStrings.ConfirmNewWithUnsaved,
            style = createWindowStyle(),
            onConfirmed = {
                val mapData = editorContext.mapData as? MapData ?: return@ConfirmDialog
                val newMap = createBlankMap(mapData)
                replaceMapData(newMap)
                currentMapPath = null
                isMapDirty = true
                refreshMapDialogState()
            }
        ).show(uiStage)
    }

    private fun createBlankMap(template: MapData): MapData {
        val mapData = MapData().apply {
            version = template.version
            nextObjectId = template.nextObjectId
            width = template.width
            height = template.height
            tileWidth = template.tileWidth
            tileHeight = template.tileHeight
            orientation = "orthogonal"
            renderOrder = template.renderOrder
            tileSets = template.tileSets
            objectGroup = template.objectGroup
            properties = template.properties
        }

        mapData.layers = template.layers.mapIndexed { index, layer ->
            com.mapeditor.core.models.map.LayerData().apply {
                name = if (layer.name.isBlank()) "图层 ${index + 1}" else layer.name
                width = mapData.width
                height = mapData.height
                isVisible = layer.isVisible
                opacity = layer.opacity
                data.encoding = layer.data.encoding
                data.compression = layer.data.compression
                data.content = ""
                data.tileIds = MutableList(mapData.width * mapData.height) { 0 }
            }
        }.toMutableList()

        if (mapData.layers.isEmpty()) {
            mapData.layers.add(
                com.mapeditor.core.models.map.LayerData().apply {
                    name = "图层 1"
                    width = mapData.width
                    height = mapData.height
                    isVisible = true
                    opacity = 1f
                    data.encoding = "base64"
                    data.compression = ""
                    data.content = ""
                    data.tileIds = MutableList(mapData.width * mapData.height) { 0 }
                }
            )
        }

        mapData.registerTMXTextures()
        return mapData
    }

    private fun replaceMapData(newMapData: MapData) {
        reloadEditor(newMapData)
        (editorContext.commandManager as? CommandManager)?.clear()
    }

    private fun resolveDefaultDirectory(): String {
        val current = currentMapPath?.let { File(it).parentFile?.absolutePath }
        if (!current.isNullOrBlank()) {
            return current
        }

        val candidate = "/storage/emulated/0/Download"
        return if (File(candidate).exists()) candidate else File(".").absolutePath
    }

    private fun reloadEditor(newMapData: MapData) {
        try {
            UiLog.d("EditorScreen") { "开始重新加载编辑器..." }

            cleanupResourcesSafely()
            editorContext.loadMap(newMapData)

            val newMapEditor = MapEditorWidget(editorContext)
            val newTopToolbar = TopToolbar(editorContext)
            newTopToolbar.setWidth(Gdx.graphics.width.toFloat())
            val newLeftToolbar = LeftToolbar(editorContext)
            val newRightToolbar = RightToolbar(editorContext)

            val newRightSideDrawer = RightSideDrawer(rightPanel)
            val newLeftSideDrawer = LeftSideDrawer(leftPanel)

            mapEditor = newMapEditor
            topToolbar = newTopToolbar
            leftToolbar = newLeftToolbar
            rightToolbar = newRightToolbar
            rightSideDrawer = newRightSideDrawer
            leftSideDrawer = newLeftSideDrawer

            setupMapAfterReload()
            updateUIAfterReload()
            resize(Gdx.graphics.width, Gdx.graphics.height)

            UiLog.d("EditorScreen") { "编辑器重新加载完成" }
        } catch (e: Exception) {
            UiLog.d("EditorScreen") { "重新加载编辑器失败: ${e.message}" }
            e.printStackTrace()
        }
    }

    private fun cleanupResourcesSafely() {
        editorStage.clear()

        try {
            rightSideDrawerController?.dispose()
        } catch (_: Exception) {
        }
        try {
            leftSideDrawerController?.dispose()
        } catch (_: Exception) {
        }
        rightSideDrawerController = null
        leftSideDrawerController = null

        try {
            topToolbar.dispose()
        } catch (_: Exception) {
        }
        try {
            leftToolbar.dispose()
        } catch (_: Exception) {
        }
        try {
            rightToolbar.dispose()
        } catch (_: Exception) {
        }
        rootTable.clearChildren()
    }

    private fun cleanupResources() {
        editorStage.clear()

        try {
            rightSideDrawerController?.dispose()
        } catch (_: Exception) {
        }
        try {
            leftSideDrawerController?.dispose()
        } catch (_: Exception) {
        }
        rightSideDrawerController = null
        leftSideDrawerController = null

        try {
            topToolbar.dispose()
        } catch (_: Exception) {
        }
        try {
            leftToolbar.dispose()
        } catch (_: Exception) {
        }
        try {
            rightToolbar.dispose()
        } catch (_: Exception) {
        }
        rootTable.clearChildren()

        mapEditor.dispose()
    }

    private fun setupMapAfterReload() {
        mapEditor.setBounds(0f, 0f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        mapEditor.setCurrentLayer(editorContext.renderingManager.layerRenderers.size - 1)

        editorStage.addActor(mapEditor)
        editorStage.setScrollFocus(mapEditor)

        rightSideDrawerController?.dispose()
        leftSideDrawerController?.dispose()
        rightSideDrawerController = RightSideDrawerController(rightSideDrawer, editorContext)
        leftSideDrawerController = LeftSideDrawerController(leftSideDrawer, editorContext)
    }

    private fun updateUIAfterReload() {
        rightPanel.addContent(rightSideDrawer)
        leftPanel.addContent(leftSideDrawer)
        rebuildRootLayout()
    }
}
