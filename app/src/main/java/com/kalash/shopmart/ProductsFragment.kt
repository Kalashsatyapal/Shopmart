package com.kalash.shopmart
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import com.kalash.shopmart.databinding.FragmentProductsBinding
import com.kalash.shopmart.ProductDetailsFragment

class ProductsFragment : Fragment(R.layout.fragment_products) {
    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!
    private val productsRef = Firebase.database.getReference("products")
    private val usersRef = Firebase.database.getReference("users")
    private val products = mutableListOf<ProductEntry>()
    private val filteredProducts = mutableListOf<ProductEntry>()
    private lateinit var adapter: ArrayAdapter<String>
    private var isOwner = false
    private data class ProductEntry(
        val id: String,
        val product: Product
    )
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProductsBinding.bind(view)
        adapter = ArrayAdapter(
            requireContext(),
            R.layout.item_card, android.R.id.text1,
            mutableListOf()
        )
        binding.listProducts.adapter = adapter
        binding.textEmpty.isVisible = false
        binding.listProducts.setOnItemClickListener { _, _, position, _ ->
            val selected =
                filteredProducts.getOrNull(position) ?: return@setOnItemClickListener
            openProduct(selected.id)
        }
        binding.buttonAdd.setOnClickListener {
            if (isOwner) {
                openProduct(null)
            }
        }
        binding.editSearch.doAfterTextChanged {
            filterProducts(it?.toString().orEmpty())
        }
        loadUserProfile()
    }
    private fun loadUserProfile() {
        val uid = Firebase.auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(
                requireContext(),
                "Please login again",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        usersRef.child(uid).get()
            .addOnSuccessListener { snapshot ->
                if (_binding == null) return@addOnSuccessListener
                val role = snapshot.child("role")
                    .getValue(String::class.java)
                isOwner = role.equals("owner", ignoreCase = true)
                binding.buttonAdd.isVisible = isOwner
                loadProducts()
            }
            .addOnFailureListener {
                if (_binding == null) return@addOnFailureListener
                isOwner = false
                binding.buttonAdd.isVisible = false
                Toast.makeText(
                    requireContext(),
                    "Unable to load user profile",
                    Toast.LENGTH_SHORT
                ).show()

                loadProducts()
            }
    }
    private val productsListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            if (_binding == null) return
            products.clear()
            for (child in snapshot.children) {
                val product = child.getValue(Product::class.java) ?: continue
                products.add(ProductEntry(child.key ?: product.id, product))
            }
            filterProducts(binding.editSearch.text.toString())
        }
        override fun onCancelled(error: DatabaseError) {
            Toast.makeText(context, error.message, Toast.LENGTH_LONG).show()
        }
    }
    private fun loadProducts() {
        productsRef.addValueEventListener(productsListener)
    }
    private fun filterProducts(query: String) {
        filteredProducts.clear()
        filteredProducts.addAll(
            products.filter {
                it.product.name.contains(query.trim(), ignoreCase = true)
            }
        )
        val displayList = filteredProducts.map {
            val product = it.product
            "${product.name}\n" +
                    "Price: ₹${product.price}\n" +
                    "Stock: ${product.stock}\n" +
                    "Low Stock Limit: ${product.lowStock}"
        }
        adapter.clear()
        adapter.addAll(displayList)
        adapter.notifyDataSetChanged()

        binding.textEmpty.isVisible = filteredProducts.isEmpty()
        binding.listProducts.isVisible = filteredProducts.isNotEmpty()
    }
    private fun openProduct(id: String?) {

        val fragment = ProductDetailsFragment.newInstance(
            id = id,
            isOwner = isOwner
        )

        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack("product_details")
            .commit()
    }
    override fun onDestroyView() {
        super.onDestroyView()
        productsRef.removeEventListener(productsListener)
        _binding = null
    }
}