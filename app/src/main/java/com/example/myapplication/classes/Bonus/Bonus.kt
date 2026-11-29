package com.example.myapplication.classes.Bonus

import android.content.Context
import android.widget.FrameLayout
import android.widget.ImageView

class Bonus(
    context: Context,
    var data: BonusData,
    val setActive: (Int) -> Unit
) {

    val view: ImageView = ImageView(context)

    init {
        view.setImageResource(data.imageRes)
        view.scaleType = ImageView.ScaleType.FIT_CENTER
        view.layoutParams = FrameLayout.LayoutParams(data.size, data.size)
        view.translationX = data.x
        view.translationY = data.y
    }

    fun activate() {
        setActive(data.duration)
    }
}