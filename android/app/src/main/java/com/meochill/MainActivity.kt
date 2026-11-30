package com.meochill

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        val d = resources.displayMetrics.density
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding((20 * d).toInt(), (40 * d).toInt(), (20 * d).toInt(), 20) }
        fun btn(t: String, a: () -> Unit) = l.addView(Button(this).apply { text = t; isAllCaps = false; setOnClickListener { a() } })
        l.addView(TextView(this).apply { text = "MeoChill 🐱\nKhông xin quyền Internet, không lưu gì cả."; textSize = 18f })
        btn("1. Cấp quyền hiện trên ứng dụng khác") { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        btn("2. Bật mèo nổi (giữ 0.5s để kéo, chụm 2 ngón để đổi cỡ)") {
            if (Settings.canDrawOverlays(this)) startForegroundService(Intent(this, OverlayService::class.java))
            else Toast.makeText(this, "Hãy làm bước 1 trước", Toast.LENGTH_SHORT).show()
        }
        btn("Tắt mèo nổi") { startService(Intent(this, OverlayService::class.java).setAction("STOP")) }
        btn("3. Bật bàn phím mèo (trong Cài đặt)") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        btn("4. Chọn dùng bàn phím mèo") { (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }
        setContentView(l)
    }
}
