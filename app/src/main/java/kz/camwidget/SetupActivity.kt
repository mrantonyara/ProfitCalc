package kz.camwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class SetupActivity : Activity() {
    private lateinit var urlField: EditText
    private lateinit var soundBox: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()

        urlField = EditText(this).apply {
            hint = "rtsp://логин:пароль@192.168.1.10:554/..."
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setText(Store.url(this@SetupActivity))
        }
        soundBox = CheckBox(this).apply {
            text = "Со звуком"
            isChecked = Store.sound(this@SetupActivity)
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            addView(TextView(context).apply {
                text = "RTSP-ссылка камеры"
                textSize = 18f
            })
            addView(urlField)
            addView(soundBox)
            addView(Button(context).apply {
                text = "Сохранить и проверить"
                setOnClickListener {
                    if (save()) startActivity(Intent(context, PlayerActivity::class.java))
                }
            })
            addView(Button(context).apply {
                text = "Добавить виджет на экран"
                setOnClickListener { if (save()) pinWidget() }
            })
        }
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(form)
        })
    }

    private fun save(): Boolean {
        val url = urlField.text.toString().trim()
        if (!url.startsWith("rtsp://", ignoreCase = true)) {
            toast("Ссылка должна начинаться с rtsp://")
            return false
        }
        Store.save(this, url, soundBox.isChecked)
        return true
    }

    private fun pinWidget() {
        val manager = AppWidgetManager.getInstance(this)
        val asked = manager.isRequestPinAppWidgetSupported &&
            manager.requestPinAppWidget(ComponentName(this, CamWidget::class.java), null, null)
        if (!asked) toast("Добавьте вручную: долгое нажатие на рабочем столе, «Виджеты», «Камера»")
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
