package br.com.novais.controletv

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var ir: IrSender
    private val prefs by lazy { getSharedPreferences("atalhos", MODE_PRIVATE) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ir = IrSender(this)
        setContentView(buildRemote())
    }

    override fun onDestroy() {
        ir.close()
        super.onDestroy()
    }

    private fun key(
        icon: Icon, description: String, command: Int,
        ink: Int = INK, hold: Boolean = false,
    ) = KeyView(this, icon, "", description, ink).apply {
        setOnClickListener { ir.tap(command) }
        if (hold) onHold = { ir.repeat(command) }
    }

    private fun textKey(label: String, command: Int) =
        KeyView(this, Icon.NONE, label, label).apply { setOnClickListener { ir.tap(command) } }

    private fun buildRemote(): View {
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(16), dp(20), dp(20))
        }

        if (!ir.available) {
            column.addView(TextView(this).apply {
                text = getString(R.string.no_ir)
                setTextColor(RED_INK)
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(12))
            })
        }

        val numbers = numberPanel().apply { visibility = View.GONE }
        val colors = colorPanel().apply { visibility = View.GONE }
        fun toggle(panel: View, other: View) {
            other.visibility = View.GONE
            panel.visibility = if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        val power = key(Icon.POWER, "Ligar ou desligar", Samsung32.POWER, RED_INK).apply {
            // Alguns modelos novos só respondem ao código alternativo.
            setOnLongClickListener { ir.tap(Samsung32.POWER_ALT); true }
        }
        column.addView(row(power, key(Icon.MUTE, "Mudo", Samsung32.MUTE), textKey("Fonte", Samsung32.SOURCE)))
        column.addView(row(
            KeyView(this, Icon.NONE, "123", "Mostrar números").apply { setOnClickListener { toggle(numbers, colors) } },
            KeyView(this, Icon.COLORS, "", "Mostrar teclas coloridas").apply { setOnClickListener { toggle(colors, numbers) } },
        ))
        column.addView(numbers)
        column.addView(colors)

        column.addView(DirectionPad(this, ir::tap, ir::repeat), LinearLayout.LayoutParams(dp(232), dp(232)).apply {
            topMargin = dp(12)
            bottomMargin = dp(12)
        })

        column.addView(row(
            key(Icon.BACK, "Voltar", Samsung32.BACK),
            key(Icon.HOME, "Início", Samsung32.HOME),
            key(Icon.PLAY_PAUSE, "Reproduzir ou pausar", Samsung32.PLAY_PAUSE),
        ))
        column.addView(captions("Volume", "Canal"))
        column.addView(row(
            key(Icon.PLUS, "Aumentar volume", Samsung32.VOL_UP, hold = true),
            key(Icon.UP, "Próximo canal", Samsung32.CH_UP, hold = true),
        ))
        column.addView(row(
            key(Icon.MINUS, "Diminuir volume", Samsung32.VOL_DOWN, hold = true),
            key(Icon.DOWN, "Canal anterior", Samsung32.CH_DOWN, hold = true),
        ))
        column.addView(captions("Atalhos"))
        column.addView(row(
            shortcut("Netflix", Samsung32.NETFLIX),
            shortcut("Prime Video", Samsung32.PRIME),
            shortcut("Globoplay", null),
        ))

        return ScrollView(this).apply {
            fitsSystemWindows = true
            isFillViewport = true
            setBackgroundColor(BODY)
            addView(FrameLayout(context).apply {
                addView(column, FrameLayout.LayoutParams(
                    minOf(resources.displayMetrics.widthPixels, dp(400)), WRAP_CONTENT, Gravity.CENTER,
                ))
            })
        }
    }

    private fun row(vararg keys: View) = LinearLayout(this).apply {
        keys.forEach {
            addView(it, LinearLayout.LayoutParams(0, dp(56), 1f).apply {
                setMargins(dp(6), dp(5), dp(6), dp(5))
            })
        }
    }

    private fun captions(vararg names: String) = LinearLayout(this).apply {
        names.forEach { name ->
            addView(TextView(context).apply {
                text = name
                textSize = 13f
                setTextColor(0xFFA9AEB8.toInt())
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(2))
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
    }

    private fun numberPanel() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        for (line in listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9), listOf(0))) {
            addView(row(*line.map { textKey(it.toString(), Samsung32.DIGITS[it]) }.toTypedArray()), MATCH_PARENT, WRAP_CONTENT)
        }
    }

    private fun colorPanel() = row(
        colorKey("Vermelho", "#FF5A5F", Samsung32.RED),
        colorKey("Verde", "#3FB984", Samsung32.GREEN),
        colorKey("Amarelo", "#F6C945", Samsung32.YELLOW),
        colorKey("Azul", "#5B9BFF", Samsung32.BLUE),
    )

    private fun colorKey(name: String, hex: String, command: Int) =
        KeyView(this, Icon.NONE, name, name, android.graphics.Color.parseColor(hex)).apply {
            setOnClickListener { ir.tap(command) }
        }

    /** Atalho com código editável: tocar e segurar troca o código. */
    private fun shortcut(name: String, default: Int?) =
        KeyView(this, Icon.NONE, name, "$name. Toque e segure para trocar o código").apply {
            setOnClickListener {
                val saved = prefs.getInt(name, default ?: -1)
                if (saved in 0..0xFF) ir.tap(saved) else editShortcut(name, null)
            }
            setOnLongClickListener { editShortcut(name, prefs.getInt(name, default ?: -1)); true }
        }

    private fun editShortcut(name: String, current: Int?) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            filters = arrayOf(InputFilter.LengthFilter(2))
            hint = "F3"
            if (current != null && current >= 0) setText("%02X".format(current))
        }
        val box = FrameLayout(this).apply {
            setPadding(dp(24), dp(8), dp(24), 0)
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.edit_title, name))
            .setMessage(R.string.edit_message)
            .setView(box)
            .setPositiveButton(R.string.save) { _, _ ->
                val code = input.text.toString().trim().toIntOrNull(16)
                if (code == null) {
                    Toast.makeText(this, R.string.bad_code, Toast.LENGTH_LONG).show()
                } else {
                    prefs.edit().putInt(name, code).apply()
                    ir.tap(code)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
