package com.meochill

import android.content.Context
import android.graphics.*
import android.os.*
import android.view.*
import kotlin.math.*

class CatView(c: Context) : View(c) {
    var drag: ((Float, Float) -> Unit)? = null   // kéo (nhấn giữ) - chỉ dùng ở chế độ nổi
    var onScale: ((Float) -> Unit)? = null       // chụm 2 ngón để đổi cỡ
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ui = Handler(Looper.getMainLooper())
    private var happy = false; private var wag = false; private var sleep = false; private var blink = false
    private val press = BooleanArray(2); private val hit = intArrayOf(-1, -1)
    private val pawX = floatArrayOf(75f, 125f)
    private class Fly(val ch: String, val x: Float, val t0: Long)
    private val flies = ArrayList<Fly>()
    private val happyOff = Runnable { happy = false; wag = false; invalidate() }
    private val wagOff = Runnable { wag = false; invalidate() }
    private val sleepOn = Runnable { sleep = true; wag = false; invalidate() }
    private val rel = Array(2) { i -> Runnable { press[i] = false; hit[i] = -1; invalidate() } }
    private val back = Array(2) { i -> Runnable { pawX[i] = if (i == 0) 75f else 125f; invalidate() } }
    private val blinkR = object : Runnable {
        override fun run() {
            blink = true; invalidate()
            ui.postDelayed({ blink = false; invalidate() }, 120)
            ui.postDelayed(this, 2500L + (Math.random() * 3500).toLong())
        }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); wake(); ui.postDelayed(blinkR, 3000) }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); ui.removeCallbacksAndMessages(null) }

    private fun wake() { sleep = false; ui.removeCallbacks(sleepOn); ui.postDelayed(sleepOn, 30000) }
    private fun wagFor(ms: Long) { wag = true; ui.removeCallbacks(wagOff); ui.postDelayed(wagOff, ms); invalidate() }

    fun typeKey(ch: String, right: Boolean) {
        wake(); wagFor(1200)
        var h = 0; for (x in ch) h = h * 31 + x.code; h = h and 0x7fffffff
        val s = if (right) 1 else 0
        val idx = if (right) 5 + h % 5 else h % 5
        val row = (h shr 3) and 1
        hit[s] = row * 10 + idx; pawX[s] = 36f + idx * 13 + 5.5f; press[s] = true
        flies.add(Fly(ch.uppercase(), pawX[s], SystemClock.uptimeMillis()))
        ui.removeCallbacks(rel[s]); ui.postDelayed(rel[s], 90)
        ui.removeCallbacks(back[s]); ui.postDelayed(back[s], 500)
        invalidate()
    }

    override fun onDraw(cv: Canvas) {
        val s = min(width, height) / 200f
        cv.save(); cv.translate((width - 200 * s) / 2, (height - 200 * s) / 2); cv.scale(s, s)
        val now = SystemClock.uptimeMillis()
        // đuôi
        cv.save(); cv.rotate(if (wag) sin(now / 60.0).toFloat() * 14f else 0f, 146f, 150f)
        p.style = Paint.Style.STROKE; p.strokeWidth = 11f; p.strokeCap = Paint.Cap.ROUND; p.color = 0xFF111111.toInt()
        cv.drawPath(Path().apply { moveTo(146f, 150f); quadTo(192f, 150f, 186f, 112f) }, p)
        cv.restore()
        p.style = Paint.Style.FILL
        cv.drawOval(RectF(54f, 102f, 146f, 178f), p)
        // tai + đầu
        cv.drawPath(Path().apply { moveTo(68f, 62f); lineTo(72f, 28f); lineTo(94f, 50f); close() }, p)
        cv.drawPath(Path().apply { moveTo(132f, 62f); lineTo(128f, 28f); lineTo(106f, 50f); close() }, p)
        cv.drawOval(RectF(64f, 46f, 136f, 106f), p)
        // mắt
        p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = 0xFFC8F542.toInt()
        when {
            happy -> { cv.drawArc(RectF(80f, 72f, 94f, 86f), 180f, 180f, false, p); cv.drawArc(RectF(106f, 72f, 120f, 86f), 180f, 180f, false, p) }
            sleep -> { cv.drawArc(RectF(80f, 66f, 94f, 80f), 0f, 180f, false, p); cv.drawArc(RectF(106f, 66f, 120f, 80f), 0f, 180f, false, p) }
            blink -> { cv.drawLine(80f, 74f, 94f, 74f, p); cv.drawLine(106f, 74f, 120f, 74f, p) }
            else -> { cv.drawLine(80f, 73f, 94f, 75f, p); cv.drawLine(106f, 75f, 120f, 73f, p) }
        }
        p.color = 0xFFE8A0B0.toInt(); p.strokeWidth = 2.5f
        cv.drawArc(RectF(96f, 82f, 104f, 90f), 0f, 180f, false, p)
        p.color = 0xFFCCCCCC.toInt(); p.strokeWidth = 1.2f
        for (dy in intArrayOf(-3, 3)) { cv.drawLine(64f, 82f + dy, 48f, 82f + dy * 2, p); cv.drawLine(136f, 82f + dy, 152f, 82f + dy * 2, p) }
        // chữ trạng thái
        p.style = Paint.Style.FILL; p.textSize = 18f
        if (sleep) { p.color = 0xFF8899AA.toInt(); cv.drawText("z Z", 140f, 40f, p) }
        if (happy) { p.color = 0xFFE8708A.toInt(); cv.drawText("♥ grừ~", 124f, 42f, p) }
        // bàn phím
        p.color = 0xFFF3EFE6.toInt(); cv.drawRoundRect(RectF(30f, 166f, 170f, 194f), 6f, 6f, p)
        for (r in 0..1) for (i in 0..9) {
            val k = r * 10 + i; val dn = hit[0] == k || hit[1] == k
            p.color = if (dn) 0xFFBBBBBB.toInt() else if (k == 9) 0xFFF5A623.toInt() else 0xFFFFFFFF.toInt()
            val y = 170f + r * 11 + (if (dn) 2 else 0)
            cv.drawRoundRect(RectF(36f + i * 13, y, 47f + i * 13, y + 9f), 2f, 2f, p)
        }
        // tay
        for (i in 0..1) {
            p.color = 0xFF111111.toInt(); p.style = Paint.Style.FILL
            cv.drawCircle(pawX[i], if (press[i]) 174f else 168f, 11f, p)
        }
        // chữ bay
        p.textAlign = Paint.Align.CENTER; p.textSize = 13f
        val it = flies.iterator()
        while (it.hasNext()) {
            val f = it.next(); val t = (now - f.t0) / 650f
            if (t >= 1f) { it.remove(); continue }
            p.color = Color.argb(((1 - t) * 255).toInt(), 255, 255, 255)
            cv.drawText(f.ch, f.x + ((f.t0 % 40) - 20) * t, 165f - 55f * t, p)
        }
        p.textAlign = Paint.Align.LEFT
        cv.restore()
        if (flies.isNotEmpty() || wag) postInvalidateOnAnimation()
    }

    // vuốt ve
    private fun pet(x: Float, y: Float) {
        val nx = x / width; val ny = y / height
        val head = nx in 0.25f..0.75f && ny in .1f..0.5f
        val bk = nx in .2f..0.8f && ny in .5f..0.82f
        val tail = nx >= .75f && ny in .4f..0.85f
        if (head || bk || tail) {
            wake(); happy = head || happy; wag = !head || wag
            ui.removeCallbacks(happyOff); ui.postDelayed(happyOff, 900); invalidate()
        }
    }

    private val sd = ScaleGestureDetector(c, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean { onScale?.invoke(d.scaleFactor); return true }
    })
    private var lx = 0f; private var ly = 0f; private var dragging = false
    private val longPress = Runnable { if (drag != null) dragging = true }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (onScale != null) { sd.onTouchEvent(e); if (sd.isInProgress) { ui.removeCallbacks(longPress); dragging = false; return true } }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { lx = e.rawX; ly = e.rawY; dragging = false; ui.postDelayed(longPress, 450); pet(e.x, e.y) }
            MotionEvent.ACTION_MOVE -> if (dragging) { drag?.invoke(e.rawX - lx, e.rawY - ly); lx = e.rawX; ly = e.rawY }
                else { if (hypot(e.rawX - lx, e.rawY - ly) > 20) ui.removeCallbacks(longPress); pet(e.x, e.y) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { ui.removeCallbacks(longPress); dragging = false }
        }
        return true
    }
}
