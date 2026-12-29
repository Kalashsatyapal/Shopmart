package com.kalash.shopmart

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.fragment.app.Fragment

class ProductsFragment : Fragment(R.layout.fragment_products) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val list = view.findViewById<ListView>(R.id.listProducts)
        list.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_list_item_1, SampleData.products
        )
        list.setOnItemClickListener { _, _, position, _ ->
            val id = SampleData.products[position].id
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ProductDetailFragment.newInstance(id))
                .addToBackStack(null)
                .commit()
        }
    }
}