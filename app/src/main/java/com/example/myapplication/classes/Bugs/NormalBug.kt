package com.example.myapplication.classes.Bugs

import android.content.Context
import com.example.myapplication.classes.Bonus.TiltController
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.math.cos
import kotlin.random.Random

class NormalBug(
    context: Context,
    data: BugData
) : Bug(context, data) {

    private var t = Random.nextFloat() * 6.28f

    init {
        val angle = Random.nextDouble() * 2.0 * Math.PI
        this.data = this.data.copy(
            vx = cos(angle).toFloat(),
            vy = sin(angle).toFloat()
        )
    }

    override fun move(
        boardWidth: Int,
        boardHeight: Int,
        speedMultiplier: Float,
        activeBonuses: BooleanArray
    ) {
        if (data.dead) return
        if (boardWidth <= data.size || boardHeight <= data.size) return

        if (TiltController.enabled) {
            applyTilt()
        }

        t += 0.15f
        val s = data.speed * speedMultiplier.coerceAtLeast(0f)

        val wobble = sin(t.toDouble()).toFloat() * 0.8f
        val dx = data.vx - data.vy * wobble
        val dy = data.vy + data.vx * wobble

        data = data.copy(
            x = data.x + dx * s,
            y = data.y + dy * s
        )

        applyBoundsAndDraw(boardWidth, boardHeight)

        val heading = atan2(dy.toDouble(), dx.toDouble())
        view.rotation = Math.toDegrees(heading).toFloat() + 90f
    }
}