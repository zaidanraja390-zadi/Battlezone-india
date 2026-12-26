package com.example.game.render3d

import android.opengl.GLSurfaceView
import android.view.SurfaceHolder
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.BattleMapId
import com.example.game.model.CharacterCustomization
import com.example.game.model.TimeOfDay
import com.example.game.systems.GameEngine
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay

@Composable
fun GameGLSurfaceView(
    engine: GameEngine,
    lobbyMode: Boolean,
    modifier: Modifier = Modifier,
    lobbyVictoryPose: Boolean = false,
    lobbyPoseIndex: Int = 0,
    lobbyMapId: BattleMapId = BattleMapId.DECCAN_ISLAND,
    lobbyTimeOfDay: TimeOfDay = TimeOfDay.DAY,
    lobbyPreviewCustomization: CharacterCustomization? = null,
    enableLobbyDragRotate: Boolean = false,
) {
    val settings by engine.settingsManager.settings.collectAsStateWithLifecycle()
    val renderer = remember(engine, lobbyMode) {
        BattlezoneRenderer(engine, lobbyMode)
    }
    renderer.lobbyVictoryPose = lobbyVictoryPose
    renderer.lobbyPoseIndex = lobbyPoseIndex
    renderer.lobbyMapId = lobbyMapId
    renderer.lobbyTimeOfDay = lobbyTimeOfDay
    renderer.lobbyPreviewCustomization = lobbyPreviewCustomization

    val lifecycleOwner = LocalLifecycleOwner.current
    var glView by remember { mutableStateOf<GLSurfaceView?>(null) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(glView, viewSize, settings.graphicsQuality) {
        val v = glView ?: return@LaunchedEffect
        if (viewSize.width <= 0 || viewSize.height <= 0) return@LaunchedEffect
        val scale = settings.graphicsQuality.renderScale.coerceIn(0.65f, 1.0f)
        val rw = (viewSize.width * scale).toInt().coerceAtLeast(320)
        val rh = (viewSize.height * scale).toInt().coerceAtLeast(180)
        v.holder.setFixedSize(rw, rh)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView?.onResume()
                Lifecycle.Event.ON_PAUSE -> glView?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val sizedModifier = modifier.onSizeChanged { viewSize = it }
    val finalModifier = if (enableLobbyDragRotate) {
        sizedModifier.pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = { },
                onDrag = { change, dragAmount ->
                    change.consume()
                    renderer.onLobbyDrag(dragAmount.x)
                },
            )
        }
    } else sizedModifier

    AndroidView(
        factory = { ctx ->
            renderer.attachContext(ctx.applicationContext)
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                setEGLConfigChooser(MsaaConfigChooser())
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                glView = this
                holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) = Unit
                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit
                    override fun surfaceDestroyed(holder: SurfaceHolder) = Unit
                })
            }
        },
        modifier = finalModifier,
    )
}

/**
 * Requests 4x MSAA anti-aliasing with 16-bit/24-bit depth when supported by the GPU,
 * and gracefully falls back to 2x MSAA or standard RGBA8888 if unavailable.
 */
private class MsaaConfigChooser : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val attempts = listOf(
            // 4x MSAA RGBA8888 + D24
            intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 24, EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_SAMPLE_BUFFERS, 1, EGL10.EGL_SAMPLES, 4, EGL10.EGL_NONE,
            ),
            // 2x MSAA RGBA8888 + D16
            intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_SAMPLE_BUFFERS, 1, EGL10.EGL_SAMPLES, 2, EGL10.EGL_NONE,
            ),
            // Fallback: RGBA8888 + D16
            intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_NONE,
            ),
            // Minimal fallback: RGB565 + D16
            intArrayOf(
                EGL10.EGL_RED_SIZE, 5, EGL10.EGL_GREEN_SIZE, 6, EGL10.EGL_BLUE_SIZE, 5,
                EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_NONE,
            ),
        )
        val num = IntArray(1)
        val configs = arrayOfNulls<EGLConfig>(1)
        for (spec in attempts) {
            if (egl.eglChooseConfig(display, spec, configs, 1, num) && num[0] > 0 && configs[0] != null) {
                return configs[0]!!
            }
        }
        throw IllegalStateException("No compatible EGLConfig found")
    }
}
