package com.example.kurdishkeyboard

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class KurdishImeService : InputMethodService() {

    private var symbolsMode = false
    private val letterRows = mutableListOf<View>()
    private var symbolPanel: LinearLayout? = null

    override fun onCreateInputView(): View {
        val main = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(Color.parseColor("#EEF1F6"))
            setPadding(dp(4), dp(4), dp(4), dp(6))
        }

        main.addView(buildToolbar())

        main.addView(buildRow(listOf("1","2","3","4","5","6","7","8","9","0"), 42, 20, false))

        letterRows.add(buildRow(listOf("چ","پ","ق","ف","غ","ع","هـ","خ","ح","ج"), 44, 19, false))
        letterRows.add(buildRow(listOf("ش","س","ی","ب","ل","ا","ت","ن","م","ک"), 44, 19, false))
        letterRows.add(buildRow(listOf("ئ","ۆ","ێ","ر","ڵ","ە","و","ز","ق","گ"), 44, 19, false))

        val punct = buildRow(listOf("،","!","؟","ڕ","د",":","-","ژ"), 44, 19, false)
        punct.addView(makeKey("⌫", "#BACKSPACE", 44, 20, true, 1.8f))
        letterRows.add(punct)

        letterRows.forEach { main.addView(it) }

        val sym = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        sym.addView(buildRow(listOf("+","−","×","÷","=","%","(",")","[","]"), 44, 19, false))
        sym.addView(buildRow(listOf("@","#","$","&","*","_","/","\\","|","~"), 44, 19, false))
        sym.addView(buildRow(listOf("«","»","“","”","‘","’","٬","٫","<",">"), 44, 19, false))
        symbolPanel = sym
        main.addView(sym)

        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bottom.addView(makeKey("⚙ ١٢٣", "#SYM", 44, 18, true, 1.6f))
        bottom.addView(makeKey("🎤 ،", "#MIC", 44, 18, true, 1f))
        bottom.addView(makeKey("🌐", "#GLOBE", 44, 19, false, 1f))
        bottom.addView(makeKey("کوردی", "#SPACE", 44, 18, false, 4.2f))
        bottom.addView(makeKey(".", "c:.", 44, 19, false, 1f))
        bottom.addView(makeKey("↵", "#ENTER", 44, 22, true, 1.5f))
        main.addView(bottom)

        return main
    }

    private fun buildToolbar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val tools = listOf(
            Triple("ك", "#TRANSLATE", true),
            Triple("<I>", "#CURSOR", false),
            Triple("🎨", "#THEME", false),
            Triple("📋", "#CLIPBOARD", false),
            Triple("🏷️", "#STICKER", false),
            Triple("😊", "#EMOJI", false),
            Triple("✨", "#AI", false)
        )
        tools.forEach { (text, tag, purple) ->
            val tv = TextView(this).apply {
                this.text = text
                this.tag = tag
                gravity = Gravity.CENTER
                textSize = 18f
                setTextColor(if (purple) Color.parseColor("#6D28D9") else Color.parseColor("#111827"))
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                    setMargins(dp(2), dp(2), dp(2), dp(2))
                }
                background = if (purple) {
                    GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor("#EDE9FE"))
                        setStroke(dp(2), Color.parseColor("#A78BFA"))
                    }
                } else null
                setOnClickListener { onKey(tag) }
            }
            bar.addView(tv)
        }
        return bar
    }

    private fun buildRow(keys: List<String>, height: Int, textSize: Int, blue: Boolean): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        keys.forEach { key ->
            row.addView(makeKey(key, "c:$key", height, textSize, blue, 1f))
        }
        return row
    }

    private fun makeKey(
        text: String,
        tag: String,
        heightDp: Int,
        textSizeSp: Int,
        blue: Boolean,
        weight: Float
    ): TextView {
        return TextView(this).apply {
            this.text = text
            this.tag = tag
            gravity = Gravity.CENTER
            textSize = textSizeSp.toFloat()
            setTextColor(Color.parseColor("#0F172A"))
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(0, dp(heightDp), weight).apply {
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(9).toFloat()
                setColor(Color.parseColor(if (blue) "#D6E6F5" else "#FFFFFF"))
            }
            isClickable = true
            isFocusable = false
            setOnClickListener { onKey(tag) }
        }
    }

    private fun onKey(tag: String) {
        val ic = currentInputConnection ?: return
        when {
            tag.startsWith("c:") -> ic.commitText(tag.substring(2), 1)
            tag == "#SPACE" -> ic.commitText(" ", 1)
            tag == "#ENTER" -> sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
            tag == "#BACKSPACE" -> backspace()
            tag == "#SYM" -> toggleSymbols()
            tag == "#CLIPBOARD" -> pasteClipboard()
            tag == "#EMOJI" -> ic.commitText("😊", 1)
            tag == "#STICKER" -> ic.commitText("🏷️", 1)
            tag == "#MIC" -> ic.commitText("،", 1)
            tag == "#CURSOR" -> {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT))
            }
            tag == "#GLOBE" -> {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
            else -> toast("بەم زووانە")
        }
    }

    private fun backspace() {
        val ic = currentInputConnection ?: return
        if (!ic.getSelectedText(0).isNullOrEmpty()) {
            ic.commitText("", 1)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            ic.deleteSurroundingTextInCodePoints(1, 0)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
    }

    private fun pasteClipboard() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (text.isNullOrEmpty()) toast("کلیپبۆرد بەتاڵە")
        else currentInputConnection?.commitText(text, 1)
    }

    private fun toggleSymbols() {
        symbolsMode = !symbolsMode
        letterRows.forEach { it.visibility = if (symbolsMode) View.GONE else View.VISIBLE }
        symbolPanel?.visibility = if (symbolsMode) View.VISIBLE else View.GONE
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
