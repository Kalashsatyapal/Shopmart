package com.kalash.shopmart

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.fragment.app.ListFragment
import com.google.firebase.Firebase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class CustomersFragment : ListFragment() {

    private val invoicesRef = Firebase.database.getReference("invoices")

    private val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            if (view == null) return
            val customers = snapshot.children
                .groupBy { clean(it).lowercase() }
                .filterKeys { it.isNotEmpty() }
                .values
                .map { bills ->
                    val latest = bills.maxBy { time(it) }
                    val total = bills.sumOf { (it.child("total").value as? Number)?.toDouble() ?: 0.0 }
                    time(latest) to "${clean(latest)}\n" +
                            "${bills.size} ${if (bills.size == 1) "bill" else "bills"} | " +
                            "₹${String.format(Locale.US, "%.2f", total)}\n" +
                            "Last visit: ${DateFormat.getDateInstance().format(Date(time(latest)))}"
                }
                .sortedByDescending { it.first }
                .map { it.second }
            listAdapter = ArrayAdapter(requireContext(), R.layout.item_card, android.R.id.text1, customers)
        }

        override fun onCancelled(error: DatabaseError) {
            if (view == null) return
            listAdapter = ArrayAdapter(requireContext(), R.layout.item_card, android.R.id.text1, emptyList<String>())
            view?.findViewById<TextView>(android.R.id.empty)?.text = error.message
        }
    }

    private fun clean(bill: DataSnapshot) =
        (bill.child("customerName").value as? String).orEmpty().trim().replace(Regex("\\s+"), " ")

    private fun time(bill: DataSnapshot) = bill.child("createdAt").value as? Long ?: 0L

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_list, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<TextView>(R.id.textTitle).text = "Customers"
        view.findViewById<TextView>(android.R.id.empty).text = "No customers yet"
        invoicesRef.addValueEventListener(listener)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        invoicesRef.removeEventListener(listener)
    }
}