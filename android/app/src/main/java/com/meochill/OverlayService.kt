package com.meochill

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var cat: CatView? = null
    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, f: Int, id: Int): Int {
        if (intent?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("cat", "Mèo chill", NotificationManager.IMPORTANCE_MIN))
        val stop = PendingIntent.getService(this, 0, Intent(this, OverlayService::class.java).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "cat").setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Mèo đang chill 🐱").addAction(Notification.Action.Builder(null, "Tắt mèo", stop).build()).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(1, n)
        if (cat == null) show()
        return START_STICKY
    }

    private fun show() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val d = resources.displayMetrics.density
        val lp = WindowManager.LayoutParams((100 * d).toInt(), (100 * d).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = (40 * d).toInt(); y = (200 * d).toInt() }
        val v = CatView(this)
        v.drag = { dx, dy -> lp.x += dx.toInt(); lp.y += dy.toInt(); wm.updateViewLayout(v, lp) }
        v.onScale = { k ->
            val s = (lp.width * k).toInt().coerceIn((50 * d).toInt(), (300 * d).toInt())
            lp.width = s; lp.height = s; wm.updateViewLayout(v, lp)
        }
        wm.addView(v, lp); cat = v
    }

    override fun onDestroy() { cat?.let { wm.removeView(it) }; cat = null; super.onDestroy() }
}
