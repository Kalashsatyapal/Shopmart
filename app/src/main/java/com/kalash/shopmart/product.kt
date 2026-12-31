package com.kalash.shopmart

data class Product(
    val id: String = "",
    val name: String = "",
    val barcode:String="",
    val price: Double = 0.0,
    val stock: Int = 0,
    val lowStock: Int = 5
) {
    override fun toString() =
        "$name - ₹$price | Stock: $stock"
}