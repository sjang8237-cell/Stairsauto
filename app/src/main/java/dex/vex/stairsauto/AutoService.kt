package dev.vex.stairsauto

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class AutoService : AccessibilityService() {

    companion object {
        @Volatile var instance: AutoService? = null
        const val TAG = "StairsAuto"
        const val SCAN_FRAC_Y = 0.47f
        const val BRIGHT = 120
        const val INTERVAL_MS = 90L
    }

    private val running = AtomicBoolean(false)
    private var worker: Thread? = null

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    fun start() {
        if (!running.compareAndSet(false, true)) return
        worker = Thread {
            while (running.get()) {
                try {
                    step()
                } catch (t: Throwable) {
                    Log.w(TAG, "step fail", t)
                }
                Thread.sleep(INTERVAL_MS)
            }
        }.also { it.start() }
    }

    fun stop() {
        running.set(false)
        worker?.join(500)
        worker = null
    }

    private fun step() {
        if (Build.VERSION.SDK_INT < 30) return
        takeScreenshot(
            android.view.Display.DEFAULT_DISPLAY,
            Executors.newSingleThreadExecutor(),
            object : TakeScreenshotCallback {
                override fun onSuccess(result: ScreenshotResult) {
                    val bmp = Bitmap.wrapHardwareBuffer(result.hardwareBuffer, result.colorSpace)
                    val sw = bmp?.width ?: return
                    val sh = bmp?.height ?: return
                    val sy = (sh * SCAN_FRAC_Y).toInt()

                    val leftHit = scan(bmp, 0.09f, 0.46f, sy, sw)
                    val rightHit = scan(bmp, 0.54f, 0.91f, sy, sw)

                    val dir = if (leftHit < rightHit) -1 else 1
                    val jumpX = sw / 2f + dir * (sw * 0.07f)
                    val jumpY = sh * 0.83f
                    swipe(jumpX, jumpY, jumpX, jumpY - sh * 0.12f)
                    result.hardwareBuffer.close()
                }

                override fun onFailure(errorCode: Int) {
                    Log.w(TAG, "screenshot fail $errorCode")
                }
            })
    }

    private fun scan(bmp: Bitmap, x0f: Float, x1f: Float, y: Int, w: Int): Float {
        val x0 = (w * x0f).toInt()
        val x1 = (w * x1f).toInt()
        var x = x0
        while (x < x1) {
            val px = bmp.getPixel(x, y)
            val b = ((px shr 16 and 0xff) + (px shr 8 and 0xff) + (px and 0xff)) / 3
            if (b > BRIGHT) return x.toFloat() / w
            x += 8
        }
        return 1f
    }

    private fun swipe(x1: Float, y1: Float, x2: Float, y2: Float) {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 40))
            .build()
        dispatchGesture(g, null, null)
    }
}
