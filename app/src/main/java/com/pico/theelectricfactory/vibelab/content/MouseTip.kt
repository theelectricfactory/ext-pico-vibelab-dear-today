package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** For how many drawing sessions the first stroke brings up the mouse tip — see [MouseTip]. */
internal const val MOUSE_TIP_SESSIONS = 3

/** How long the mouse tip stays up after a session's first stroke, in ms. */
internal const val MOUSE_TIP_AFTER_STROKE_MS = 6_000L

/** How long it stays up after the last erase or Undo, in ms: each one starts the wait again. */
internal const val MOUSE_TIP_AFTER_ERASE_MS = 5_000L

/**
 * The hint under the book recommending a mouse for drawing ([Hint.Mouse]), up for a while and then
 * gone. A session is the Draw tool in hand on the open Today page; its first stroke brings the tip
 * up in the first [MOUSE_TIP_SESSIONS] sessions ([DiarySettings.drawSessions]), and every erase or
 * Undo that takes ink brings it up again — a run of them keeps it up until the last one has waited
 * out. HomeVolume decides when, and never while a mouse is connected ([MouseWatch]).
 */
internal class MouseTip {
    var showing by mutableStateOf(false)
        private set

    /** The drawing session under way has not had its first stroke yet. Not state: only callbacks read it. */
    var sessionFresh = false

    private var hide: Job? = null

    fun show(scope: CoroutineScope, forMillis: Long) {
        showing = true
        hide?.cancel()
        hide = scope.launch {
            delay(forMillis)
            showing = false
        }
    }

    fun dismiss() {
        hide?.cancel()
        hide = null
        showing = false
    }
}

/**
 * Whether a mouse is connected, kept up to date as devices come and go. Only an external device
 * counts: PICO OS's own virtual input devices also report a cursor, but they are built in.
 */
internal class MouseWatch(context: Context) : InputManager.InputDeviceListener {
    private val input = context.getSystemService(InputManager::class.java)

    var connected by mutableStateOf(false)
        private set

    fun start() {
        input.registerInputDeviceListener(this, Handler(Looper.getMainLooper()))
        refresh()
    }

    fun stop() {
        input.unregisterInputDeviceListener(this)
    }

    override fun onInputDeviceAdded(deviceId: Int) = refresh()

    override fun onInputDeviceRemoved(deviceId: Int) = refresh()

    override fun onInputDeviceChanged(deviceId: Int) = refresh()

    private fun refresh() {
        connected = input.inputDeviceIds.any { id -> input.getInputDevice(id)?.isMouse == true }
    }
}

private val InputDevice.isMouse: Boolean
    get() = isExternal && supportsSource(InputDevice.SOURCE_MOUSE)
