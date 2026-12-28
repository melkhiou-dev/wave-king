package com.example

import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.game.core.ControlInput
import com.example.game.core.WaterAudioEngine
import com.example.game.ui.GameScreen
import com.example.ui.theme.LagoonApexTheme
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    private val input = ControlInput()
    private val audio = WaterAudioEngine()
    private var anyKeySeq by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveBars()

        setContent {
            LagoonApexTheme {
                GameScreen(
                    input = input,
                    audio = audio,
                    anyKeySeq = anyKeySeq
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) configureImmersiveBars()
    }

    private fun configureImmersiveBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    // ─── Keyboard & Gamepad Support (PC / Chromebook / Bluetooth Controllers) ──
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.repeatCount == 0 && keyCode != KeyEvent.KEYCODE_BACK && keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
            // Press anything to start on the intro screen!
            anyKeySeq++
        }
        return when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> {
                input.keyThrottle = true; true
            }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
                input.keyBrake = true; true
            }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> {
                input.keyLeft = true; true
            }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                input.keyRight = true; true
            }
            KeyEvent.KEYCODE_BUTTON_A -> {
                input.padThrottle = 1f; true
            }
            KeyEvent.KEYCODE_BUTTON_X -> {
                input.padBrake = 1f; true
            }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
                input.keyNitro = true; true
            }
            KeyEvent.KEYCODE_BUTTON_R1 -> {
                input.padNitro = true; true
            }
            KeyEvent.KEYCODE_R, KeyEvent.KEYCODE_BUTTON_B -> {
                if (event.repeatCount == 0 && input.isRacing) input.pendingReset = true
                true
            }
            KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_BUTTON_Y -> {
                if (event.repeatCount == 0 && input.isRacing) input.pendingCameraCycle = true
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> {
                input.keyThrottle = false; true
            }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
                input.keyBrake = false; true
            }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> {
                input.keyLeft = false; true
            }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                input.keyRight = false; true
            }
            KeyEvent.KEYCODE_BUTTON_A -> {
                input.padThrottle = 0f; true
            }
            KeyEvent.KEYCODE_BUTTON_X -> {
                input.padBrake = 0f; true
            }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
                input.keyNitro = false; true
            }
            KeyEvent.KEYCODE_BUTTON_R1 -> {
                input.padNitro = false; true
            }
            else -> super.onKeyUp(keyCode, event)
        }
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK &&
            event.action == MotionEvent.ACTION_MOVE
        ) {
            val rawX = event.getAxisValue(MotionEvent.AXIS_X)
            input.padSteer = if (abs(rawX) > 0.12f) rawX.coerceIn(-1f, 1f) else 0f

            val rt = maxOf(
                event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_GAS)
            )
            val lt = maxOf(
                event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_BRAKE)
            )
            input.padThrottle = if (rt > 0.08f) rt.coerceIn(0f, 1f) else 0f
            input.padBrake = if (lt > 0.08f) lt.coerceIn(0f, 1f) else 0f
            if (rt > 0.25f) anyKeySeq++
            return true
        }
        return super.onGenericMotionEvent(event)
    }
}
