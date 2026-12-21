package ua.cornerlens.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast

class CornerVoiceInteractionService : VoiceInteractionService()

class CornerVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return CornerVoiceInteractionSession(this)
    }
}

class CornerVoiceInteractionSession(context: Context) : VoiceInteractionSession(context) {
    private var screenshotHandled = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private val fallbackRunnable = Runnable {
        if (!screenshotHandled) {
            screenshotHandled = true
            triggerAccessibilityFallback()
        }
    }

    override fun onCreate() {
        super.onCreate()
        makeWindowTransparent()
    }

    override fun onCreateContentView(): View {
        makeWindowTransparent()
        return View(context).apply {
            layoutParams = ViewGroup.LayoutParams(1, 1)
        }
    }

    private fun makeWindowTransparent() {
        runCatching {
            window?.window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0f)
            }
        }
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        screenshotHandled = false
        mainHandler.removeCallbacks(fallbackRunnable)
        mainHandler.postDelayed(fallbackRunnable, 350L)
    }

    override fun onHandleScreenshot(screenshot: Bitmap?) {
        mainHandler.removeCallbacks(fallbackRunnable)
        if (screenshotHandled) return
        screenshotHandled = true

        if (screenshot != null) {
            LensLauncher.shareBitmapToLens(context, screenshot) {
                hide()
            }
        } else {
            triggerAccessibilityFallback()
        }
    }

    private fun triggerAccessibilityFallback() {
        hide()
        val service = LensAccessibilityService.instance
        if (service != null) {
            mainHandler.postDelayed({
                service.captureScreenAndOpenLens()
            }, 120L)
        } else {
            Toast.makeText(
                context.applicationContext,
                "Увімкніть «Використовувати знімок екрана» у налаштуваннях помічника або Службу доступності CornerLens",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
