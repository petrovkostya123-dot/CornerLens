package ua.cornerlens.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootScroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#121318"))
            isFillViewport = true
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }

        val title = TextView(this).apply {
            text = "CornerLens для Motorola"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.DEFAULT_BOLD
        }

        val subtitle = TextView(this).apply {
            text = "Свайп із нижнього кута → миттєвий знімок екрана → пошук і переклад у Google Об’єктиві."
            setTextColor(Color.parseColor("#B0B5C0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, dp(8), 0, dp(20))
        }

        statusView = TextView(this).apply {
            setTextColor(Color.parseColor("#E2E6EE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            background = cardDrawable("#1E222B")
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }

        container.addView(title)
        container.addView(subtitle)
        container.addView(statusView)

        container.addView(
            stepButton("1. Обрати CornerLens цифровим помічником") {
                val intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
                if (intent.resolveActivity(packageManager) != null) {
                    startActivity(intent)
                } else {
                    startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                }
            }
        )

        container.addView(
            hintText("У вікні помічника оберіть CornerLens і обов’язково увімкніть перемикач «Використовувати знімок екрана» (або «Використання тексту й зображень з екрана»).")
        )

        container.addView(
            stepButton("2. Дозволити обмежені налаштування (Android 14/15)") {
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:$packageName")
                    )
                )
            }
        )

        container.addView(
            hintText("Потрібно лише якщо вмикатимете крок 3: на екрані «Про додаток» натисніть ⋮ у правому верхньому куті → «Дозволити обмежені налаштування».")
        )

        container.addView(
            stepButton("3. Увімкнути Службу доступності (резерв)") {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        )

        container.addView(
            stepButton("4. Тест: відкрити Google Об’єктив зараз", "#2A4B7C") {
                val bmp = createTestBitmap()
                LensLauncher.shareBitmapToLens(this, bmp)
            }
        )

        rootScroll.addView(container)
        setContentView(rootScroll)
    }

    override fun onResume() {
        super.onResume()
        val a11yActive = LensAccessibilityService.instance != null
        val lensInstalled = packageManager.getLaunchIntentForPackage("com.google.ar.lens") != null
        statusView.text = buildString {
            append("Стан налаштування:\n")
            append("• Окремий додаток Google Об’єктив: ")
            append(if (lensInstalled) "встановлено ✅\n" else "не знайдено (рекомендовано встановити з Play Маркету)\n")
            append("• Резервна Служба доступності: ")
            append(if (a11yActive) "увімкнено ✅" else "вимкнено (необов’язково, якщо працює крок 1)")
        }
    }

    private fun stepButton(text: String, bgHex: String = "#1A73E8", onClick: () -> Unit): Button {
        return Button(this).apply {
            this.text = text
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            background = cardDrawable(bgHex)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(16) }
            layoutParams = params
            setOnClickListener { onClick() }
        }
    }

    private fun hintText(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#8E95A5"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dp(4), dp(6), dp(4), 0)
        }
    }

    private fun cardDrawable(hex: String) = GradientDrawable().apply {
        cornerRadius = dp(12).toFloat()
        setColor(Color.parseColor(hex))
    }

    private fun createTestBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(800, 400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#202124"))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
        }
        canvas.drawText("Hello from Motorola Edge 40!", 80f, 180f, paint)
        canvas.drawText("Тест пошуку та перекладу в Lens", 80f, 250f, paint)
        return bmp
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
