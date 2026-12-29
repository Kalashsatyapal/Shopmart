package com.kalash.shopmart

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment

class ProductDetailFragment : Fragment(R.layout.fragment_product_details) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val id = arguments?.getString("id")
        val product = SampleData.products.find { it.id == id }
        view.findViewById<TextView>(R.id.textViewDetail).text =
            product?.toString() ?: "Product not found"

        view.findViewById<Button>(R.id.buttonDelete).setOnClickListener {
            DeleteProductDialog().show(parentFragmentManager, "delete")
        }

        parentFragmentManager.setFragmentResultListener(
            DeleteProductDialog.KEY, viewLifecycleOwner
        ) { _, _ ->
            SampleData.products.removeAll { it.id == id }
            parentFragmentManager.popBackStack()
        }
    }

    companion object {
        fun newInstance(id: String) = ProductDetailFragment().apply {
            arguments = bundleOf("id" to id)
        }
    }
}