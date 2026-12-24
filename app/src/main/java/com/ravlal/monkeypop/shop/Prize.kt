package com.ravlal.monkeypop.shop

class Prize(
    val name: String,
    val num: Int
) {
    var drawableResId: Int = 0
        private set

    fun setView(drawableId: Int) {
        drawableResId = drawableId
    }
}
