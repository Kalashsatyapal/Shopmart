package com.kalash.shopmart

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.Firebase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import java.util.Calendar
import java.util.Locale

class AdminFragment : Fragment(R.layout.fragment_admin) {
    private val invoicesRef = Firebase.database.getReference("invoices")
    private val productsRef = Firebase.database.getReference("products")

    private val salesListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            val dayStart = startOfToday()
            val todayStart = dayStart.timeInMillis

            // Week starts on Monday
            val week = dayStart.clone() as Calendar
            week.add(Calendar.DAY_OF_MONTH, -((week.get(Calendar.DAY_OF_WEEK) + 5) % 7))

            val month = dayStart.clone() as Calendar
            month.set(Calendar.DAY_OF_MONTH, 1)

            var today = 0.0
            var thisWeek = 0.0
            var thisMonth = 0.0
            snapshot.children.forEach {
                val time = it.child("createdAt").value as? Long ?: return@forEach
                val total = (it.child("total").value as? Number)?.toDouble() ?: return@forEach
                if (time >= todayStart) today += total
                if (time >= week.timeInMillis) thisWeek += total
                if (time >= month.timeInMillis) thisMonth += total
            }
            setText(R.id.textToday, money(today))
            setText(R.id.textWeek, money(thisWeek))
            setText(R.id.textMonth, money(thisMonth))
        }

        override fun onCancelled(error: DatabaseError) = showError(error.message)
    }

    private val productsListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            setText(R.id.textProductCount, snapshot.childrenCount.toString())
        }

        override fun onCancelled(error: DatabaseError) = showError(error.message)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<Button>(R.id.buttonProducts).setOnClickListener {
            requireActivity()
                .findViewById<BottomNavigationView>(R.id.bottomNav)
                .selectedItemId = R.id.nav_products
        }
        view.findViewById<Button>(R.id.buttonStaff).setOnClickListener { open(StaffFragment()) }
        view.findViewById<Button>(R.id.buttonReports).setOnClickListener { open(BillsFragment()) }
        invoicesRef.addValueEventListener(salesListener)
        productsRef.addValueEventListener(productsListener)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        invoicesRef.removeEventListener(salesListener)
        productsRef.removeEventListener(productsListener)
    }

    private fun open(fragment: Fragment) {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    private fun startOfToday() = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun money(value: Double) = "₹" + String.format(Locale.US, "%.2f", value)

    private fun setText(id: Int, text: String) {
        view?.findViewById<TextView>(id)?.text = text
    }

    private fun showError(message: String) {
        context?.let { Toast.makeText(it, message, Toast.LENGTH_LONG).show() }
    }
}
