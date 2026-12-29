package com.kalash.shopmart

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.content.edit
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.kalash.shopmart.databinding.FragmentHomeBinding

class HomeFragment : Fragment(R.layout.fragment_home) {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentHomeBinding.bind(view)
        binding.textViewEmail.text = "Signed in as ${arguments?.getString("email")}"

        binding.buttonLogout.setOnClickListener {
            Firebase.auth.signOut()
            requireContext().getSharedPreferences("shop_prefs", Context.MODE_PRIVATE)
                .edit { clear() }
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            requireActivity().finish()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(email: String) = HomeFragment().apply {
            arguments = bundleOf("email" to email)
        }
    }
}