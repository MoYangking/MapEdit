package com.mapeditor.core.interfaces.renderer.map

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.utils.Disposable

interface IRenderer : Disposable {
    var camera: OrthographicCamera
    fun render(batch: Batch, delta: Float)
}