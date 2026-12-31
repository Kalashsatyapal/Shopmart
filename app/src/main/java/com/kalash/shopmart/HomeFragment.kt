package com.kalash.shopmart

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import com.kalash.shopmart.databinding.FragmentHomeBinding
import java.util.Calendar
import java.util.Locale

class HomeFragment : Fragment(R.layout.fragment_home) {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private var myBillsQuery: Query? = null

    private val billsListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            val b = _binding ?: return
            val todayStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val today = snapshot.children.filter {
                (it.child("createdAt").value as? Long ?: 0L) >= todayStart
            }
            val sales = today.sumOf { (it.child("total").value as? Number)?.toDouble() ?: 0.0 }
            b.textSales.text = "₹" + String.format(Locale.US, "%.2f", sales)
            b.textMyBills.text = "${snapshot.childrenCount} (${today.size} today)"
        }

        override fun onCancelled(error: DatabaseError) = showError(error.message)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentHomeBinding.bind(view)
        binding.textViewEmail.text = "Signed in as ${arguments?.getString("email")}"

        binding.buttonNewBill.setOnClickListener {
            requireActivity().findViewById<BottomNavigationView>(R.id.bottomNav)
                .selectedItemId = R.id.nav_billing
        }
        binding.buttonAdmin.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, AdminFragment())
                .addToBackStack(null)
                .commit()
        }
        showAdminForOwner()
        loadFigures()
    }

    private fun loadFigures() {
        val uid = Firebase.auth.currentUser?.uid ?: return
        myBillsQuery = Firebase.database.getReference("invoices")
            .orderByChild("staffUid").equalTo(uid)
            .also { it.addValueEventListener(billsListener) }
    }

    private fun showError(message: String) {
        context?.let { Toast.makeText(it, message, Toast.LENGTH_LONG).show() }
    }

    private fun showAdminForOwner() {
        val uid = Firebase.auth.currentUser?.uid ?: return
        Firebase.database.getReference("users").child(uid).child("role").get()
            .addOnSuccessListener {
                _binding?.buttonAdmin?.isVisible = it.value == "owner"
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        myBillsQuery?.removeEventListener(billsListener)
        _binding = null
    }

    companion object {
        fun newInstance(email: String) = HomeFragment().apply {
            arguments = bundleOf("email" to email)
        }
    }
}