package com.example.game.render3d

import android.opengl.GLSurfaceView
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.model.BattleMapId
import com.example.game.model.TimeOfDay
import com.example.game.systems.GameEngine

@Composable
fun GameGLSurfaceView(
    engine: GameEngine,
    lobbyMode: Boolean,
    modifier: Modifier = Modifier,
    lobbyVictoryPose: Boolean = false,
    lobbyPoseIndex: Int = 0,
    lobbyMapId: BattleMapId = BattleMapId.KAVERI_VALLEY,
    lobbyTimeOfDay: TimeOfDay = TimeOfDay.DAY,
    enableLobbyDragRotate: Boolean = false,
) {
    val renderer = remember(engine, lobbyMode) {
        BattlezoneRenderer(engine, lobbyMode)
    }
    renderer.lobbyVictoryPose = lobbyVictoryPose
    renderer.lobbyPoseIndex = lobbyPoseIndex
    renderer.lobbyMapId = lobbyMapId
    renderer.lobbyTimeOfDay = lobbyTimeOfDay

    val lifecycleOwner = LocalLifecycleOwner.current
    val surfaceHolder = remember { mutableStateOf<GLSurfaceView?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> surfaceHolder.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> surfaceHolder.value?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val finalModifier = if (enableLobbyDragRotate) {
        modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                renderer.lobbyYawDeg = (renderer.lobbyYawDeg + dragAmount.x * 0.6f) % 360f
            }
        }
    } else modifier

    AndroidView(
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                surfaceHolder.value = this
            }
        },
        modifier = finalModifier,
    )
}
