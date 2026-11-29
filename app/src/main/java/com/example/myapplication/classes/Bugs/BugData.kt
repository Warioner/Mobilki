package com.example.myapplication.classes.Bugs

data class BugData(
    val name: String,
    val photoResId: Int,
    val screamResId: Int,
    val x: Float,
    val y: Float,
    val size: Int,
    val speed: Float,
    val points: Int,
    val dead: Boolean = false,
    val vx: Float = 0f,
    val vy: Float = 0f
)