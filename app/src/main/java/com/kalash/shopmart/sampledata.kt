package com.kalash.shopmart

data class Product(val id: String,val name:String,val price:Double) {
    override fun toString()="$name - ₹$price"
}
object SampleData{
    val products=mutableListOf(
        Product("p1","Rice 1kg",60.00),
        Product("p2","Suger 1kg",45.00),
        Product("p3","Tea 250g",120.00),
        Product("4", "Soap", 35.0)
    )
    val customers=listOf("Asha","Ravi","Meena")
}