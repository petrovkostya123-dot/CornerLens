package ua.cornerlens.app

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

class LensAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun captureScreenAndOpenLens() {
        takeScreenshot(
            Display.DEFAULT_DISPLAY,
            mainExecutor,
            object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    val buffer = screenshot.hardwareBuffer
                    val bitmap = try {
                        val wrapped = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                        wrapped?.copy(Bitmap.Config.ARGB_8888, false)
                    } finally {
                        buffer.close()
                    }
                    if (bitmap != null) {
                        LensLauncher.shareBitmapToLens(this@LensAccessibilityService, bitmap)
                    }
                }

                override fun onFailure(errorCode: Int) {
                    val msg = when (errorCode) {
                        ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT ->
                            "Зачекайте секунду перед наступним знімком"
                        6 ->
                            "Цей екран захищено від створення знімків"
                        else ->
                            "Не вдалося зробити знімок екрана (код $errorCode)"
                    }
                    Toast.makeText(this@LensAccessibilityService, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    companion object {
        @Volatile
        var instance: LensAccessibilityService? = null
    }
}

class AssistActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val service = LensAccessibilityService.instance
        finish()
        if (service != null) {
            Handler(Looper.getMainLooper()).postDelayed({
                service.captureScreenAndOpenLens()
            }, 120L)
        } else {
            Toast.makeText(
                applicationContext,
                "Увімкніть Службу доступності CornerLens для резервного захоплення екрана",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
