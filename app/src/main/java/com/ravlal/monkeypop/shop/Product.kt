package com.ravlal.monkeypop.shop

class Product(
    val name: String,
    val price: Int
) {
    var drawableId: Int = 0
        private set
    var description: String = ""

    fun setView(drawableResId: Int) {
        drawableId = drawableResId
    }
}
