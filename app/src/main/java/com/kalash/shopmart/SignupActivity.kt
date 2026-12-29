package com.kalash.shopmart

import android.content.Intent
import android.os.Bundle
import android.os.Message
import android.util.Patterns
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.kalash.shopmart.databinding.ActivitySignupBinding
import com.google.firebase.database.database

class SignupActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySignupBinding
    private val auth= Firebase.auth
    private val users = Firebase.database.getReference("users")

    private val prefs by lazy { getSharedPreferences("shop_prefs",MODE_PRIVATE ) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        binding.buttonSignup.setOnClickListener { signup() }
        binding.textViewLoginLink.setOnClickListener { finish() }
    }
    private fun signup(){
        val name=binding.textInputEditTextName.text.toString().trim()
        val email=binding.textInputEditTextEmail.text.toString().trim()
        val password=binding.textInputEditTextPassword.text.toString()
        val emailvalid= Patterns.EMAIL_ADDRESS.matcher(email).matches()

        binding.textInputLayoutName.error=
            if(name.isEmpty()) "Enter your name" else null
        binding.textInputLayoutEmail.error=
            if(!emailvalid) "Enter a valid email" else null
        binding.textInputLayoutPassword.error=
            if(password.length<6) "Use at least 6 characters" else null
        if(name.isEmpty() || !emailvalid || password.length<6)return
        binding.buttonSignup.isEnabled=false
        auth.createUserWithEmailAndPassword(email,password)
            .addOnSuccessListener { saveProfile(it.user!!.uid,name,email) }
            .addOnFailureListener { showError(it.localizedMessage) }
    }
    private fun saveProfile(uid:String,name: String,email: String){
        users.child(uid).setValue(UserProfile(name, email))
            .addOnSuccessListener { openMain(email) }
            .addOnFailureListener { error ->
                auth.currentUser?.delete()
                showError(error.localizedMessage)
            }
    }
    private fun openMain(email:String){
        val intent= Intent(this, MainActivity::class.java)
            .putExtra("email",email)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
    }
    private fun showError(message: String?){
        binding.buttonSignup.isEnabled=true
        Toast.makeText(this,message?:"Sign up failed",Toast.LENGTH_LONG).show()
    }
}