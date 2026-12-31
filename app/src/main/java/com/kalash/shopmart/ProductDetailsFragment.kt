
package com.kalash.shopmart

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.google.firebase.Firebase
import com.google.firebase.database.database
import com.kalash.shopmart.databinding.FragmentProductDetailsBinding

class ProductDetailsFragment : Fragment(R.layout.fragment_product_details) {

    private var _binding: FragmentProductDetailsBinding? = null
    private val binding get() = _binding!!

    private val productsRef = Firebase.database.getReference("products")

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        _binding = FragmentProductDetailsBinding.bind(view)

        val id = arguments?.getString("id")
        val isOwner = arguments?.getBoolean("isOwner") == true

        listOf(
            binding.editName,
            binding.editPrice,
            binding.editStock,
            binding.editLowStock
        ).forEach {
            it.isEnabled = isOwner
        }

        binding.buttonSave.isVisible = isOwner
        binding.buttonDelete.isVisible = isOwner && id != null

        binding.buttonSave.setOnClickListener {
            saveProduct(id)
        }

        binding.buttonDelete.setOnClickListener {
            DeleteProductDialog().show(
                parentFragmentManager,
                "delete"
            )
        }

        parentFragmentManager.setFragmentResultListener(
            DeleteProductDialog.KEY,
            viewLifecycleOwner
        ) { _, _ ->

            if (id != null && isOwner) {
                deleteProduct(id)
            }
        }

        if (id != null) {
            loadProduct(id)
        }
    }

    private fun loadProduct(id: String) {

        productsRef.child(id).get()
            .addOnSuccessListener { snapshot ->

                val b = _binding ?: return@addOnSuccessListener

                val product = snapshot.getValue(Product::class.java)

                if (product == null) {
                    showToast("Product not found")
                    return@addOnSuccessListener
                }

                b.editName.setText(product.name)
                b.editBarcode.setText(product.barcode)
                b.editPrice.setText(product.price.toString())
                b.editStock.setText(product.stock.toString())
                b.editLowStock.setText(product.lowStock.toString())
            }
            .addOnFailureListener {
                showToast(it.localizedMessage)
            }
    }

    private fun saveProduct(id: String?) {

        val name = binding.editName.text.toString().trim()
        val barcode=binding.editBarcode.text.toString().trim()
        val price = binding.editPrice.text.toString().toDoubleOrNull()
        val stock = binding.editStock.text.toString().toIntOrNull()
        val lowStock = binding.editLowStock.text.toString().toIntOrNull()

        binding.editName.error =
            if (name.isEmpty()) "Enter a name" else null

        binding.editPrice.error =
            if (price == null || price <= 0) "Enter a valid price" else null

        binding.editStock.error =
            if (stock == null || stock < 0) "Enter valid stock" else null

        binding.editLowStock.error =
            if (lowStock == null || lowStock < 0) "Enter a valid limit" else null

        if (
            name.isEmpty() ||
            price == null || price <= 0 ||
            stock == null || stock < 0 ||
            lowStock == null || lowStock < 0
        ) {
            return
        }

        val key = id ?: productsRef.push().key

        if (key == null) {
            showToast("Unable to generate product ID")
            return
        }

        val product = Product(
            id = key,
            name = name,
            barcode=barcode,
            price = price,
            stock = stock,
            lowStock = lowStock
        )

        binding.buttonSave.isEnabled = false

        productsRef.child(key).setValue(product)
            .addOnSuccessListener {

                showToast("Product saved successfully")
                parentFragmentManager.popBackStack()
            }
            .addOnFailureListener {

                binding.buttonSave.isEnabled = true
                showToast(it.localizedMessage)
            }
    }

    private fun deleteProduct(id: String) {

        productsRef.child(id).removeValue()
            .addOnSuccessListener {
                showToast("Product deleted successfully")
                parentFragmentManager.popBackStack()
            }
            .addOnFailureListener {
                showToast(it.localizedMessage)
            }
    }

    private fun showToast(message: String?) {

        context?.let {
            Toast.makeText(
                it,
                message ?: "Something went wrong",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {

        fun newInstance(id: String?, isOwner: Boolean) =
            ProductDetailsFragment().apply {

                arguments = bundleOf(
                    "id" to id,
                    "isOwner" to isOwner
                )
            }
    }
}
