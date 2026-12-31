package com.kalash.shopmart

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.fragment.app.ListFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.Firebase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class BillsFragment : ListFragment() {
    private data class Bill(
        val customerName: String,
        val staffName: String,
        val staffEmail: String,
        val createdAt: Long,
        val total: Double,
        val items: List<String>
    ) {
        val date: String
            get() = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(Date(createdAt))

        override fun toString() = "${money(total)}\nCustomer: $customerName\nBilled by: $staffName\n$date"
    }

    private val invoicesRef = Firebase.database.getReference("invoices")
    private var bills = listOf<Bill>()

    private val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            if (view == null) return
            bills = snapshot.children.map { bill ->
                Bill(
                    bill.child("customerName").value as? String ?: "Not recorded",
                    bill.child("staffName").value as? String ?: "Unknown",
                    bill.child("staffEmail").value as? String ?: "",
                    bill.child("createdAt").value as? Long ?: 0L,
                    (bill.child("total").value as? Number)?.toDouble() ?: 0.0,
                    bill.child("items").children.map {
                        val name = it.child("name").value as? String ?: ""
                        val price = (it.child("price").value as? Number)?.toDouble() ?: 0.0
                        val quantity = (it.child("quantity").value as? Number)?.toInt() ?: 1
                        "$name × $quantity - ${money(price * quantity)}"
                    }
                )
            }.sortedByDescending { it.createdAt }
            listAdapter = ArrayAdapter(requireContext(), R.layout.item_card, android.R.id.text1, bills)
        }

        override fun onCancelled(error: DatabaseError) {
            if (view == null) return
            listAdapter = ArrayAdapter(requireContext(), R.layout.item_card, android.R.id.text1, emptyList<Bill>())
            view?.findViewById<TextView>(android.R.id.empty)?.text = error.message
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_list, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<TextView>(R.id.textTitle).text = "Bill history"
        view.findViewById<TextView>(android.R.id.empty).text = "No bills yet"
        invoicesRef.addValueEventListener(listener)
    }

    override fun onListItemClick(l: ListView, v: View, position: Int, id: Long) {
        val bill = bills.getOrNull(position) ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Total: ${money(bill.total)}")
            .setMessage(
                "Customer: ${bill.customerName}\nBilled by: ${bill.staffName}\n${bill.staffEmail}\n${bill.date}\n\n" +
                        bill.items.joinToString("\n")
            )
            .setPositiveButton("Close", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        invoicesRef.removeEventListener(listener)
    }

    private companion object {
        fun money(value: Double) = "₹" + String.format(Locale.US, "%.2f", value)
    }
}