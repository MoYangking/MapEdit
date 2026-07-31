package com.mapeditor.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.Align
import com.mapeditor.ui.components.button.BaseImageButton
import com.mapeditor.ui.components.list.ExplorerList
import com.mapeditor.ui.components.list.FileListItemData
import com.mapeditor.ui.components.list.ListItemData
import com.mapeditor.ui.components.list.UniversalListItem
import com.mapeditor.ui.themes.EditorFontManager
import com.mapeditor.ui.themes.EditorMetrics
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.utils.TextureManager
import java.io.File

class PathPickerDialog(
    private val startDirectory: String,
    private val mode: Mode,
    style: WindowStyle,
    private val onPathSelected: (String) -> Unit
) : Dialog(
    if (mode == Mode.OPEN_MAP) UiStrings.PathPickerOpenTitle else UiStrings.PathPickerSaveTitle,
    style
) {

    enum class Mode {
        OPEN_MAP,
        SELECT_SAVE_DIRECTORY
    }

    private val fileList: ExplorerList<ListItemData, UniversalListItem>
    private var selectedFile: File? = null
    private var selectedDirectory: File? = null
    private var currentDirectory: File = File(startDirectory)

    private val breadcrumbLabel = Label(
        "",
        Label.LabelStyle(EditorFontManager.get(18, EditorFontManager.Role.Small, "font.ttf"), Color.LIGHT_GRAY)
    )

    private val backButton: BaseImageButton = BaseImageButton(
        UiStrings.Back,
        TextureManager["icon/redo.png"],
        EditorStyles.BUTTON_SMALL_WiDTH * 0.55f,
        EditorStyles.BUTTON_SMALL_HEIGHT * 0.55f,
        0.5f
    )

    private val confirmButton: BaseImageButton = BaseImageButton(
        UiStrings.Confirm,
        TextureManager["icon/selection.png"],
        EditorStyles.BUTTON_SMALL_WiDTH * 0.55f,
        EditorStyles.BUTTON_SMALL_HEIGHT * 0.55f,
        0.5f
    )

    private val cancelButton: BaseImageButton = BaseImageButton(
        UiStrings.Cancel,
        TextureManager["icon/cancel.png"],
        EditorStyles.BUTTON_SMALL_WiDTH * 0.55f,
        EditorStyles.BUTTON_SMALL_HEIGHT * 0.55f,
        0.5f
    )

    private val buttonBar = Table()

    init {
        fileList = ExplorerList(
            itemHeight = EditorMetrics.listItemHeight,
            itemSpacing = EditorMetrics.spacing,
            mode = ExplorerList.Mode.AUTO,
            adapter = object : ExplorerList.Adapter<ListItemData, UniversalListItem> {
                override fun createView(item: ListItemData): UniversalListItem = UniversalListItem()

                override fun bindView(view: UniversalListItem, item: ListItemData, index: Int, itemHeight: Float) {
                    view.bind(item, itemHeight, ::onItemClicked)
                }

                override fun onViewRecycled(view: UniversalListItem) {
                    view.resetView()
                }
            }
        )

        setupActions()
        buildLayout()
        loadDirectory(currentDirectory)
        updateButtons()
        applyResponsiveSize()
    }

    private fun setupActions() {
        backButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                currentDirectory.parentFile?.takeIf { it.exists() }?.let { loadDirectory(it) }
            }
        })

        confirmButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                when (mode) {
                    Mode.OPEN_MAP -> {
                        val selected = selectedFile ?: return
                        onPathSelected.invoke(selected.absolutePath)
                        hide()
                    }

                    Mode.SELECT_SAVE_DIRECTORY -> {
                        val selected = selectedDirectory ?: currentDirectory
                        onPathSelected.invoke(selected.absolutePath)
                        hide()
                    }
                }
            }
        })

        cancelButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                hide()
            }
        })
    }

    private fun buildLayout() {
        contentTable.clear()
        contentTable.pad(EditorMetrics.padding)

        breadcrumbLabel.setWrap(true)
        breadcrumbLabel.setAlignment(Align.left)
        contentTable.add(breadcrumbLabel)
            .expandX()
            .fillX()
            .padBottom(EditorMetrics.spacing)
            .row()

        contentTable.add(fileList)
            .expand()
            .fill()
            .padBottom(EditorMetrics.spacing)
            .row()

        buttonBar.clear()
        buttonBar.add(backButton).padRight(EditorMetrics.spacing)
        buttonBar.add().expandX().fillX()
        buttonBar.add(confirmButton).padRight(EditorMetrics.spacing)
        buttonBar.add(cancelButton)

        contentTable.add(buttonBar)
            .expandX()
            .fillX()
            .row()
    }

    private fun onItemClicked(data: ListItemData) {
        val fileData = data as? FileListItemData ?: return
        val file = fileData.getFile()

        if (file.isDirectory) {
            selectedDirectory = file
            selectedFile = null
            loadDirectory(file)
            return
        }

        if (mode == Mode.OPEN_MAP && file.isFile && file.extension.lowercase() == "tmx") {
            selectedFile = file
        }

        updateButtons()
    }

    private fun loadDirectory(directory: File) {
        if (!directory.exists() || !directory.isDirectory) {
            return
        }

        currentDirectory = directory
        if (mode == Mode.SELECT_SAVE_DIRECTORY) {
            selectedDirectory = directory
        }

        val files = directory.listFiles().orEmpty()
        val rows = files
            .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            .filter { file ->
                when (mode) {
                    Mode.OPEN_MAP -> file.isDirectory || (file.isFile && file.extension.lowercase() == "tmx")
                    Mode.SELECT_SAVE_DIRECTORY -> file.isDirectory
                }
            }
            .map { FileListItemData(it) }

        fileList.setData(rows)
        breadcrumbLabel.setText(currentDirectory.absolutePath)
        updateButtons()
    }

    private fun updateButtons() {
        backButton.isDisabled = currentDirectory.parentFile?.exists() != true
        confirmButton.isDisabled = when (mode) {
            Mode.OPEN_MAP -> selectedFile == null
            Mode.SELECT_SAVE_DIRECTORY -> false
        }

        val confirmText = when (mode) {
            Mode.OPEN_MAP -> UiStrings.Select
            Mode.SELECT_SAVE_DIRECTORY -> UiStrings.Confirm
        }
        confirmButton.updateLabelText(confirmText)
    }

    private fun applyResponsiveSize() {
        val stageWidth = stage?.viewport?.worldWidth ?: Gdx.graphics.width.toFloat()
        val stageHeight = stage?.viewport?.worldHeight ?: Gdx.graphics.height.toFloat()

        val dialogWidth = stageWidth * 0.9f
        val dialogHeight = stageHeight * 0.88f
        setSize(dialogWidth, dialogHeight)
        setPosition((stageWidth - dialogWidth) / 2f, (stageHeight - dialogHeight) / 2f)

        val buttonW = EditorStyles.BUTTON_SMALL_WiDTH * 0.55f
        val buttonH = EditorStyles.BUTTON_SMALL_HEIGHT * 0.55f

        backButton.resize(buttonW, buttonH)
        confirmButton.resize(buttonW, buttonH)
        cancelButton.resize(buttonW, buttonH)

        buttonBar.getCell(backButton)?.size(buttonW, buttonH)
        buttonBar.getCell(confirmButton)?.size(buttonW, buttonH)
        buttonBar.getCell(cancelButton)?.size(buttonW, buttonH)
    }

    override fun act(delta: Float) {
        super.act(delta)
        applyResponsiveSize()
    }
}

