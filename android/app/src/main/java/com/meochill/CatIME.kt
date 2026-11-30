package com.meochill

import android.inputmethodservice.InputMethodService
import android.view.View
import android.widget.*

// Bàn phím riêng có mèo: chỉ xử lý phím gõ NGAY TRÊN bàn phím này, không lưu, không gửi đi đâu (app không có quyền Internet).
class CatIME : InputMethodService() {
    override fun onCreateInputView(): View {
        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFF2B2B33.toInt()) }
        val cat = CatView(this)
        root.addView(cat, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (110 * d).toInt()))
        fun key(label: String, w: Float, idx: Int, act: () -> Unit) = Button(this).apply {
            text = label; isAllCaps = false; setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, (46 * d).toInt(), w).apply { setMargins(2, 2, 2, 2) }
            setOnClickListener { act(); cat.typeKey(if (label.length == 1) label else "✦", idx >= 5) }
        }
        fun type(s: String) { currentInputConnection?.commitText(s, 1) }
        for (row in listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")) {
            val r = LinearLayout(this); r.gravity = android.view.Gravity.CENTER
            row.forEachIndexed { i, c -> r.addView(key(c.toString(), 1f, i) { type(c.toString()) }) }
            if (row.startsWith("z")) r.addView(key("⌫", 1.5f, 9) { currentInputConnection?.deleteSurroundingText(1, 0) })
            root.addView(r)
        }
        val last = LinearLayout(this)
        last.addView(key(",", 1f, 0) { type(",") })
        last.addView(key("space", 5f, 4) { type(" ") })
        last.addView(key(".", 1f, 9) { type(".") })
        last.addView(key("↵", 1.5f, 9) { type("\n") })
        root.addView(last)
        return root
    }
}
