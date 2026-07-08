package com.inputmapper.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Path
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import com.inputmapper.data.ActionMapping
import com.inputmapper.data.AppDatabase
import com.inputmapper.data.ActionMappingRepository
import com.inputmapper.data.TriggerType
import com.inputmapper.utils.CoordinateMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Detects mouse/pointer button triggers and dispatches a tap at the mapped coordinate.
 *
 * Two trigger paths are supported:
 *  1. Real pointer input: on API 34+ the service receives pointer [MotionEvent]s via
 *     [onMotionEvent] (enabled by flagSendMotionEvents in the service config) and reacts to
 *     mouse-button presses.
 *  2. Manual/test trigger: any process can send [ACTION_TRIGGER] with an [EXTRA_TRIGGER_TYPE]
 *     to exercise a mapping (used by the Settings "Run test action" button). This also gives a
 *     working path on devices below API 34 where pointer MotionEvents are not delivered.
 */
class InputMapperAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var repository: ActionMappingRepository

    private val triggerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val raw = intent?.getStringExtra(EXTRA_TRIGGER_TYPE) ?: return
            val trigger = TriggerType.fromStorage(raw)
            Log.i(TAG, "Received manual trigger: ${trigger.storageValue}")
            handleTrigger(trigger)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        repository = ActionMappingRepository(AppDatabase.getInstance(this).actionMappingDao())
        isRunning = true

        enableMotionEventsIfSupported()

        // The trigger broadcast is sent by this same app (Settings "Run test action"), so the
        // receiver is intentionally NOT exported.
        val filter = IntentFilter(ACTION_TRIGGER)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(triggerReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(triggerReceiver, filter)
        }
        Log.i(TAG, "Accessibility service connected and listening")
    }

    /**
     * On API 34+ enable pointer MotionEvent delivery (from the mouse) so [onMotionEvent] fires.
     * Done at runtime with a version guard to keep the manifest config buildable on all platforms.
     */
    private fun enableMotionEventsIfSupported() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        try {
            val info = serviceInfo ?: return
            info.flags = info.flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_SEND_MOTION_EVENTS
            info.setMotionEventSources(android.view.InputDevice.SOURCE_MOUSE)
            serviceInfo = info
            Log.i(TAG, "Motion event delivery enabled (API ${Build.VERSION.SDK_INT})")
        } catch (t: Throwable) {
            Log.e(TAG, "Could not enable motion events", t)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not used for trigger detection; pointer input is handled in onMotionEvent.
    }

    override fun onInterrupt() {
        Log.w(TAG, "Accessibility service interrupted")
    }

    /**
     * Receives pointer MotionEvents (API 34+). We treat a primary/secondary/tertiary mouse button
     * DOWN as the corresponding click trigger.
     */
    override fun onMotionEvent(event: MotionEvent) {
        if (event.actionMasked != MotionEvent.ACTION_BUTTON_PRESS &&
            event.actionMasked != MotionEvent.ACTION_DOWN
        ) return

        val trigger = when {
            event.isButtonPressed(MotionEvent.BUTTON_PRIMARY) -> TriggerType.LEFT_CLICK
            event.isButtonPressed(MotionEvent.BUTTON_SECONDARY) -> TriggerType.RIGHT_CLICK
            event.isButtonPressed(MotionEvent.BUTTON_TERTIARY) -> TriggerType.MIDDLE_CLICK
            else -> return
        }
        Log.d(TAG, "Detected pointer trigger: ${trigger.storageValue}")
        handleTrigger(trigger)
    }

    private fun handleTrigger(trigger: TriggerType) {
        scope.launch {
            try {
                val mapping = repository.getEnabledByTrigger(trigger) ?: run {
                    Log.d(TAG, "No enabled mapping for ${trigger.storageValue}")
                    return@launch
                }
                dispatchTap(mapping)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to handle trigger ${trigger.storageValue}", t)
            }
        }
    }

    private fun dispatchTap(mapping: ActionMapping) {
        val metrics = resources.displayMetrics
        val point = CoordinateMapper.mapToScreen(
            mapping.coordinateX,
            mapping.coordinateY,
            metrics.widthPixels,
            metrics.heightPixels,
        )

        val path = Path().apply { moveTo(point.x.toFloat(), point.y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, TAP_DURATION_MS))
            .build()

        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(description: GestureDescription?) {
                Log.i(TAG, "Tap executed at (${point.x}, ${point.y}) for mapping ${mapping.id}")
                vibrate()
            }

            override fun onCancelled(description: GestureDescription?) {
                Log.w(TAG, "Tap cancelled for mapping ${mapping.id}")
            }
        }, null)

        if (!dispatched) {
            Log.e(TAG, "dispatchGesture rejected the tap for mapping ${mapping.id}")
        }
    }

    private fun vibrate() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(VIBRATION_MS, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(VIBRATION_MS)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Vibration failed", t)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        try {
            unregisterReceiver(triggerReceiver)
        } catch (_: IllegalArgumentException) {
            // Receiver already unregistered; safe to ignore.
        }
        scope.cancel()
        Log.i(TAG, "Accessibility service destroyed")
    }

    companion object {
        private const val TAG = "InputMapperService"
        private const val TAP_DURATION_MS = 50L
        private const val VIBRATION_MS = 100L

        const val ACTION_TRIGGER = "com.inputmapper.action.TRIGGER"
        const val EXTRA_TRIGGER_TYPE = "com.inputmapper.extra.TRIGGER_TYPE"

        /** Live status flag, read by the Settings screen. */
        @Volatile
        var isRunning: Boolean = false
            private set

        /** Sends a manual trigger to the running service (used by the Test button). */
        fun sendTestTrigger(context: Context, trigger: TriggerType) {
            val intent = Intent(ACTION_TRIGGER)
                .setPackage(context.packageName)
                .putExtra(EXTRA_TRIGGER_TYPE, trigger.storageValue)
            context.sendBroadcast(intent)
        }
    }
}
