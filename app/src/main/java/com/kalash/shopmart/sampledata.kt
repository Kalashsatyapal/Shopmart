package com.kalash.shopmart
object SampleData {
    val customers = listOf("Asha", "Ravi", "Meena")

    val products = mutableListOf(
        Product(id = "1", name = "Sample Item 1", price = 99.0, stock = 10, lowStock = 5),
        Product(id = "2", name = "Sample Item 2", price = 249.0, stock = 3, lowStock = 5)
    )
}
