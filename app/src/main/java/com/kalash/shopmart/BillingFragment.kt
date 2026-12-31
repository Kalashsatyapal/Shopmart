package com.kalash.shopmart

import android.os.Bundle
import android.view.View
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import com.kalash.shopmart.databinding.FragmentBillingBinding
import java.math.BigDecimal

class BillingFragment : Fragment(R.layout.fragment_billing) {

    private data class Item(val id: String, val name: String, val price: BigDecimal, val stock: Int)

    private var _binding: FragmentBillingBinding? = null
    private val binding get() = _binding!!

    private val productsRef = Firebase.database.getReference("products")
    private var items = listOf<Item>()
    private val cart = linkedMapOf<String, Int>() // product ID to quantity
    private lateinit var adapter: ArrayAdapter<String>
    private var billShown = false

    private val invoicesRef = Firebase.database.getReference("invoices")
    private val connectedRef = Firebase.database.getReference(".info/connected")
    private var connected = false
    private var saving = false
    private var staffName: String? = null

    private val connectedListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            connected = snapshot.value == true
        }

        override fun onCancelled(error: DatabaseError) {}
    }

    private val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            items = snapshot.children.mapNotNull {
                val name = it.child("name").value as? String ?: return@mapNotNull null
                val price = it.child("price").value?.toString()?.toBigDecimalOrNull()
                    ?: return@mapNotNull null
                val stock = (it.child("stock").value as? Number)?.toInt() ?: 0
                Item(it.key.orEmpty(), name, price, stock)
            }
            showProducts()
            if (billShown) showBill()
        }

        override fun onCancelled(error: DatabaseError) {
            Toast.makeText(context, error.message, Toast.LENGTH_LONG).show()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentBillingBinding.bind(view)
        savedInstanceState?.let {
            val ids = it.getStringArrayList("ids").orEmpty()
            val quantities = it.getIntArray("quantities") ?: IntArray(0)
            ids.zip(quantities.toList()).forEach { (id, quantity) -> cart[id] = quantity }
            billShown = it.getBoolean("billShown")
        }

        adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_list_item_multiple_choice, mutableListOf<String>()
        )
        binding.listProducts.adapter = adapter
        binding.listProducts.setOnItemClickListener { _, _, position, _ ->
            val item = items[position]
            binding.listProducts.setItemChecked(position, item.id in cart)
            askQuantity(item)
        }
        binding.buttonAddToBill.setOnClickListener {
            billShown = true
            showBill()
        }
        binding.buttonSaveBill.setOnClickListener { saveBill() }
        binding.editCustomer.doAfterTextChanged {
            binding.layoutCustomer.error = null
            if (billShown) showBill()
        }
        loadStaffName()
        connectedRef.addValueEventListener(connectedListener)
        productsRef.addValueEventListener(listener)
    }

    private fun loadStaffName() {
        val user = Firebase.auth.currentUser ?: return
        Firebase.database.getReference("users").child(user.uid).child("name").get()
            .addOnSuccessListener {
                staffName = (it.value as? String).orEmpty().ifBlank { user.email.orEmpty() }
                if (billShown) showBill()
            }
            .addOnFailureListener { toast("Could not load your name. Open Billing again") }
    }

    private fun showProducts() {
        val list = _binding?.listProducts ?: return
        adapter.clear()
        adapter.addAll(items.map { item ->
            "${item.name} - ${money(item.price)}\nStock: ${item.stock}" +
                    (cart[item.id]?.let { " | In bill: $it" } ?: "")
        })
        items.forEachIndexed { i, item -> list.setItemChecked(i, item.id in cart) }
    }

    private fun askQuantity(item: Item) {
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText((cart[item.id] ?: 1).toString())
            selectAll()
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Quantity of ${item.name}")
            .setMessage("In stock: ${item.stock}")
            .setView(input)
            .setPositiveButton("Set") { _, _ ->
                val quantity = input.text.toString().toIntOrNull()
                if (quantity == null || quantity < 1 || quantity > item.stock) {
                    toast("Enter a quantity from 1 to the stock available")
                } else {
                    cart[item.id] = quantity
                    refresh()
                }
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Remove") { _, _ ->
                cart.remove(item.id)
                refresh()
            }
            .show()
    }

    private fun refresh() {
        showProducts()
        if (billShown) showBill()
    }

    private fun money(value: BigDecimal) = "₹${value.setScale(2, java.math.RoundingMode.HALF_UP)}"

    private fun totalOf(selected: List<Item>) = selected.fold(BigDecimal.ZERO) { sum, item ->
        sum + item.price * BigDecimal(cart.getValue(item.id))
    }

    private fun showBill() {
        val b = _binding ?: return
        val selected = items.filter { it.id in cart }
        b.buttonSaveBill.isEnabled = selected.isNotEmpty() && !saving && staffName != null
        b.textBill.text = if (selected.isEmpty()) {
            "Add at least one product"
        } else {
            val lines = selected.joinToString("\n") {
                val quantity = cart.getValue(it.id)
                "${it.name} × $quantity - ${money(it.price * BigDecimal(quantity))}"
            }
            "Customer: ${b.editCustomer.text.toString().trim()}\n" +
                    "Billed by: ${staffName ?: "loading..."}\n\n" +
                    "$lines\n\nTotal: ${money(totalOf(selected))}"
        }
    }

    private fun saveBill() {
        val user = Firebase.auth.currentUser ?: return
        val name = staffName ?: return
        val selected = items.filter { it.id in cart }
        if (selected.isEmpty() || saving) return
        val short = selected.firstOrNull { cart.getValue(it.id) > it.stock }
        if (short != null) {
            toast("Only ${short.stock} left of ${short.name}")
            return
        }
        val customer = _binding?.editCustomer?.text.toString().trim()
        if (customer.isEmpty()) {
            _binding?.layoutCustomer?.error = "Enter the customer name"
            return
        }
        if (!connected) {
            toast("No internet. Bill not saved")
            return
        }

        val bill = mapOf(
            "customerName" to customer,
            "staffUid" to user.uid,
            "staffName" to name,
            "staffEmail" to user.email.orEmpty(),
            "createdAt" to ServerValue.TIMESTAMP,
            "total" to totalOf(selected).toDouble(),
            "items" to selected.map {
                mapOf(
                    "productId" to it.id,
                    "name" to it.name,
                    "price" to it.price.toDouble(),
                    "quantity" to cart.getValue(it.id)
                )
            }
        )

        val billId = invoicesRef.push().key ?: return
        // One atomic write: the bill and every stock change succeed or fail together
        val updates = hashMapOf<String, Any>("invoices/$billId" to bill)
        selected.forEach {
            updates["products/${it.id}/stock"] = ServerValue.increment(-cart.getValue(it.id).toLong())
        }

        saving = true
        showBill()
        Firebase.database.reference.updateChildren(updates)
            .addOnSuccessListener {
                saving = false
                cart.clear()
                billShown = false
                _binding?.let {
                    it.editCustomer.text?.clear()
                    it.textBill.text = ""
                    it.buttonSaveBill.isEnabled = false
                    showProducts()
                }
                toast("Bill saved")
            }
            .addOnFailureListener {
                saving = false
                if (_binding != null) showBill()
                toast("Bill not saved: ${it.localizedMessage}")
            }
    }

    private fun toast(message: String) {
        context?.let { Toast.makeText(it, message, Toast.LENGTH_LONG).show() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList("ids", ArrayList(cart.keys))
        outState.putIntArray("quantities", cart.values.toIntArray())
        outState.putBoolean("billShown", billShown)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        productsRef.removeEventListener(listener)
        connectedRef.removeEventListener(connectedListener)
        _binding = null
    }
}