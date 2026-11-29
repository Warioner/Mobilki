package com.example.myapplication.classes.Bugs

import android.content.Context
import com.example.myapplication.classes.Bonus.TiltController
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class EasyBug(
    context: Context,
    data: BugData
) : Bug(context, data) {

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

        val effectiveSpeed = data.speed * speedMultiplier.coerceAtLeast(0f)

        data = data.copy(
            x = data.x + data.vx * effectiveSpeed,
            y = data.y + data.vy * effectiveSpeed
        )

        applyBoundsAndDraw(boardWidth, boardHeight)
        updateRotation()
    }

    private fun updateRotation() {
        val angle = atan2(data.vy.toDouble(), data.vx.toDouble())
        view.rotation = Math.toDegrees(angle).toFloat() + 90f
    }
}