package com.kalash.shopmart

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.ListFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.Firebase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import java.util.Calendar
import java.util.Locale

class StaffFragment : ListFragment() {
    private data class Staff(
        val uid: String, val name: String, val email: String, val active: Boolean,
        val sales: Double = 0.0, val bills: Int = 0
    )

    private val usersRef = Firebase.database.getReference("users")
    private val invoicesRef = Firebase.database.getReference("invoices")
    private var users = listOf<Staff>()
    private var todayBills = mapOf<String, List<Double>>() // staff UID to today's bill totals
    private var salesLoaded = false
    private var adapter: StaffAdapter? = null

    private val usersListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            users = snapshot.children
                .filter { it.child("role").value == "staff" }
                .map {
                    Staff(
                        it.key.orEmpty(),
                        it.child("name").value as? String ?: "",
                        it.child("email").value as? String ?: "",
                        it.child("active").value == true
                    )
                }
            render()
        }

        override fun onCancelled(error: DatabaseError) = showError(error.message)
    }

    private val invoicesListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            val todayStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            todayBills = snapshot.children
                .filter { (it.child("createdAt").value as? Long ?: 0L) >= todayStart }
                .groupBy(
                    { it.child("staffUid").value as? String ?: "" },
                    { (it.child("total").value as? Number)?.toDouble() ?: 0.0 }
                )
            salesLoaded = true
            render()
        }

        override fun onCancelled(error: DatabaseError) = showError(error.message)
    }

    // Pending requests first, then highest sales today
    private fun render() {
        val list = adapter ?: return
        list.setNotifyOnChange(false)
        list.clear()
        list.addAll(users.map {
            val totals = todayBills[it.uid].orEmpty()
            it.copy(sales = totals.sum(), bills = totals.size)
        }.sortedWith(compareBy<Staff> { it.active }.thenByDescending { it.sales }))
        list.notifyDataSetChanged()
    }

    private inner class StaffAdapter : ArrayAdapter<Staff>(requireContext(), R.layout.item_staff) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = convertView ?: layoutInflater.inflate(R.layout.item_staff, parent, false)
            val person = getItem(position)!!
            row.findViewById<TextView>(R.id.textInitial).text =
                person.name.trim().take(1).uppercase().ifEmpty { "?" }
            row.findViewById<TextView>(R.id.textName).text = person.name
            row.findViewById<TextView>(R.id.textEmail).text = person.email
            row.findViewById<TextView>(R.id.textStatus).apply {
                text = if (person.active) "Active" else "Pending / inactive"
                val color = ContextCompat.getColor(context, if (person.active) R.color.brand else R.color.danger)
                setTextColor(color)
                backgroundTintList = ColorStateList.valueOf((color and 0x00FFFFFF) or 0x1F000000)
            }
            row.findViewById<TextView>(R.id.textAmount).text =
                if (salesLoaded) "₹" + String.format(Locale.US, "%.2f", person.sales) else "—"
            row.findViewById<TextView>(R.id.textBillCount).text = when {
                !salesLoaded -> ""
                person.bills == 1 -> "1 bill"
                else -> "${person.bills} bills"
            }
            return row
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_staff, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = StaffAdapter()
        listAdapter = adapter
        usersRef.addValueEventListener(usersListener)
        invoicesRef.addValueEventListener(invoicesListener)
    }

    override fun onListItemClick(l: ListView, v: View, position: Int, id: Long) {
        val person = adapter?.getItem(position) ?: return
        val ref = usersRef.child(person.uid)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(person.name)
            .setMessage(person.email)
            .setPositiveButton(if (person.active) "Deactivate" else "Approve") { _, _ ->
                ref.child("active").setValue(!person.active)
                    .addOnFailureListener { showError(it.localizedMessage) }
            }
            .setNegativeButton("Remove") { _, _ ->
                ref.removeValue().addOnFailureListener { showError(it.localizedMessage) }
            }
            .setNeutralButton("Cancel", null)
            .show()
    }

    private fun showError(message: String?) {
        context?.let { Toast.makeText(it, message ?: "Something went wrong", Toast.LENGTH_LONG).show() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        usersRef.removeEventListener(usersListener)
        invoicesRef.removeEventListener(invoicesListener)
        adapter = null
    }
}