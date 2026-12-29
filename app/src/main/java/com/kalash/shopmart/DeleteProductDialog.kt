package com.kalash.shopmart

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class DeleteProductDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete product?")
            .setMessage("This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                parentFragmentManager.setFragmentResult(KEY, Bundle())
            }
            .setNegativeButton("Cancel", null)
            .create()

    companion object {
        const val KEY = "delete_product"
    }
}