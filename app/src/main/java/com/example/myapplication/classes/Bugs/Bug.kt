package com.example.myapplication.classes.Bugs

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import com.example.myapplication.classes.Bonus.TiltController
import com.example.myapplication.classes.SoundManager
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

abstract class Bug(
    context: Context,
    var data: BugData
) {
    val view: ImageView = ImageView(context)

    var rHitbox: Float = data.size / 2f * 1.5f

    private var lastScreamTime = 0L

    init {
        view.setImageResource(data.photoResId)
        view.scaleType = ImageView.ScaleType.FIT_CENTER
        view.layoutParams = FrameLayout.LayoutParams(data.size, data.size)
        view.translationX = data.x
        view.translationY = data.y
    }

    fun setImage(res: Int) {
        view.setImageResource(res)
    }

    fun getImageRes(): Int = data.photoResId

    fun markAsDead() {
        data = data.copy(dead = true)
        view.visibility = View.GONE
    }

    fun scream() {
        val now = System.currentTimeMillis()
        if (now - lastScreamTime < 200) return
        lastScreamTime = now
        val rate = 0.8f + (data.size % 5) * 0.1f
        SoundManager.play(data.screamResId, volume = 0.6f, rate = rate)
    }

    fun applyTilt() {
        if (!TiltController.enabled) return

        var vx = data.vx + TiltController.ax * TILT_ACCEL
        var vy = data.vy + TiltController.ay * TILT_ACCEL

        vx *= 0.99f
        vy *= 0.99f

        val len = hypot(vx, vy)
        if (len > MAX_TILT_SPEED) {
            vx = vx / len * MAX_TILT_SPEED
            vy = vy / len * MAX_TILT_SPEED
        }

        data = data.copy(vx = vx, vy = vy)
    }

    fun restoreNormalSpeed() {
        val len = hypot(data.vx, data.vy)
        if (len > 0.001f) {
            data = data.copy(vx = data.vx / len, vy = data.vy / len)
        } else {
            val a = Random.nextDouble() * 2.0 * Math.PI
            data = data.copy(vx = cos(a).toFloat(), vy = sin(a).toFloat())
        }
    }

    protected fun applyBoundsAndDraw(boardWidth: Int, boardHeight: Int) {
        val maxX = (boardWidth - data.size).toFloat()
        val maxY = (boardHeight - data.size).toFloat()

        val bounce = if (TiltController.enabled) 0.3f else 1f
        var hardHit = false

        var x = data.x
        var y = data.y
        var vx = data.vx
        var vy = data.vy

        if (x <= 0f) {
            x = 0f
            if (abs(vx) > HIT_THRESHOLD) hardHit = true
            vx = abs(vx) * bounce
        } else if (x >= maxX) {
            x = maxX
            if (abs(vx) > HIT_THRESHOLD) hardHit = true
            vx = -abs(vx) * bounce
        }

        if (y <= 0f) {
            y = 0f
            if (abs(vy) > HIT_THRESHOLD) hardHit = true
            vy = abs(vy) * bounce
        } else if (y >= maxY) {
            y = maxY
            if (abs(vy) > HIT_THRESHOLD) hardHit = true
            vy = -abs(vy) * bounce
        }

        if (hardHit && TiltController.enabled) scream()

        view.translationX = x
        view.translationY = y

        data = data.copy(x = x, y = y, vx = vx, vy = vy)
    }

    open fun move(boardWidth: Int, boardHeight: Int, speedMultiplier: Float, activeBonuses: BooleanArray) {
    }

    fun contains(touchX: Float, touchY: Float): Boolean {
        if (data.dead) return false

        val centerX = data.x + data.size / 2f
        val centerY = data.y + data.size / 2f

        val dx = touchX - centerX
        val dy = touchY - centerY

        return dx * dx + dy * dy <= rHitbox * rHitbox
    }

    companion object {
        const val TILT_ACCEL = 0.05f
        const val MAX_TILT_SPEED = 3f
        const val HIT_THRESHOLD = 0.8f
    }
}