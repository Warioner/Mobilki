package com.example.myapplication.classes.Bugs

import android.content.Context
import com.example.myapplication.classes.Bonus.TiltController
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class HardBug(
    context: Context,
    data: BugData
) : Bug(context, data) {

    private enum class State { WALK, PAUSE, DASH }

    private var state = State.WALK
    private var stateFramesLeft = randomDuration(State.WALK)
    private var angle = Random.nextDouble() * 2.0 * Math.PI

    init {
        updateVelocity()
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
        } else {
            updateState()
            if (state == State.WALK) {
                angle += Random.nextDouble(-0.15, 0.15)
                updateVelocity()
            }
        }

        val stateSpeed = when (state) {
            State.WALK -> 1f
            State.PAUSE -> 0.5f
            State.DASH -> 2.5f
        }
        val effectiveSpeed = data.speed * speedMultiplier.coerceAtLeast(0f) * stateSpeed

        data = data.copy(
            x = data.x + data.vx * effectiveSpeed,
            y = data.y + data.vy * effectiveSpeed
        )

        applyBoundsAndDraw(boardWidth, boardHeight)

        if (data.vx != 0f || data.vy != 0f) {
            angle = atan2(data.vy.toDouble(), data.vx.toDouble())
        }
        view.rotation = Math.toDegrees(angle).toFloat() + 90f
    }

    private fun updateState() {
        if (--stateFramesLeft > 0) return

        state = when (state) {
            State.WALK -> if (Random.nextFloat() < 0.5f) State.PAUSE else State.DASH
            State.PAUSE -> State.DASH
            State.DASH -> State.WALK
        }
        if (state == State.DASH) {
            angle = Random.nextDouble() * 2.0 * Math.PI
            updateVelocity()
        }
        stateFramesLeft = randomDuration(state)
    }

    private fun randomDuration(s: State): Int = when (s) {
        State.WALK -> Random.nextInt(40, 100)
        State.PAUSE -> Random.nextInt(15, 40)
        State.DASH -> Random.nextInt(10, 25)
    }

    private fun updateVelocity() {
        data = data.copy(
            vx = cos(angle).toFloat(),
            vy = sin(angle).toFloat()
        )
    }
}