package ua.cornerlens.app

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors

object LensLauncher {
    private const val STANDALONE_LENS_PKG = "com.google.ar.lens"
    private const val GOOGLE_APP_PKG = "com.google.android.googlequicksearchbox"
    private const val GOOGLE_LENS_ENTRY_ACTIVITY =
        "com.google.android.apps.search.lens.LensShareEntryPointActivity"

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun shareBitmapToLens(context: Context, bitmap: Bitmap, onLaunched: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        val safeBitmap: Bitmap? = if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            bitmap
        }
        if (safeBitmap == null) {
            showToast(appContext, "Не вдалося обробити знімок екрана")
            onLaunched?.invoke()
            return
        }

        ioExecutor.execute {
            try {
                val dir = File(appContext.cacheDir, "shared_screens").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val file = File(dir, "screen_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { out ->
                    safeBitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
                }
                val uri = FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    file
                )
                mainHandler.post {
                    launchLensWithUri(context, uri)
                    onLaunched?.invoke()
                }
            } catch (e: Exception) {
                mainHandler.post {
                    showToast(appContext, "Помилка підготовки знімка: ${e.localizedMessage}")
                    onLaunched?.invoke()
                }
            }
        }
    }

    private fun launchLensWithUri(callerContext: Context, uri: Uri) {
        val pm = callerContext.packageManager

        fun buildSendIntent(): Intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("screen_capture", uri)
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }

        val standaloneIntent = buildSendIntent().apply { setPackage(STANDALONE_LENS_PKG) }
        if (standaloneIntent.resolveActivity(pm) != null) {
            runCatching {
                callerContext.grantUriPermission(
                    STANDALONE_LENS_PKG,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                callerContext.startActivity(standaloneIntent)
                return
            }
        }

        val embeddedLensIntent = buildSendIntent().apply {
            component = ComponentName(GOOGLE_APP_PKG, GOOGLE_LENS_ENTRY_ACTIVITY)
        }
        if (embeddedLensIntent.resolveActivity(pm) != null) {
            runCatching {
                callerContext.grantUriPermission(
                    GOOGLE_APP_PKG,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                callerContext.startActivity(embeddedLensIntent)
                return
            }
        }

        val googleGenericIntent = buildSendIntent().apply { setPackage(GOOGLE_APP_PKG) }
        if (googleGenericIntent.resolveActivity(pm) != null) {
            runCatching {
                callerContext.grantUriPermission(
                    GOOGLE_APP_PKG,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                callerContext.startActivity(googleGenericIntent)
                return
            }
        }

        showToast(callerContext, "Встановіть «Google Об’єктив» із Play Маркету")
        val chooser = Intent.createChooser(buildSendIntent(), "Відкрити в Google Об’єктиві")
            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { callerContext.startActivity(chooser) }
    }

    private fun showToast(context: Context, message: String) {
        mainHandler.post {
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_LONG).show()
        }
    }
}
