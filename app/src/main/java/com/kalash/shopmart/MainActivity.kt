package com.kalash.shopmart

import android.content.Intent
import android.os.Bundle
import androidx.core.content.edit
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.kalash.shopmart.databinding.ActivityMainBinding
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, 0)
            insets
        }
        val email = intent.getStringExtra("email").orEmpty()

        binding.bottomNav.setOnItemSelectedListener {
            if (it.itemId == R.id.nav_sign_out) {
                signOut()
                return@setOnItemSelectedListener false
            }
            val fragment = when (it.itemId) {
                R.id.nav_products -> ProductsFragment()
                R.id.nav_billing -> BillingFragment()
                R.id.nav_customers -> CustomersFragment()
                else -> HomeFragment.newInstance(email)
            }
            show(fragment)
            true
        }
        if (savedInstanceState == null) show(HomeFragment.newInstance(email))
    }

    private fun signOut() {
        Firebase.auth.signOut()
        getSharedPreferences("shop_prefs", MODE_PRIVATE).edit { clear() }
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}