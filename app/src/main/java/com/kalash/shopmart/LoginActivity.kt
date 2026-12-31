package com.kalash.shopmart

import androidx.core.content.edit
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.database
import com.kalash.shopmart.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private val auth= Firebase.auth
    private val prefs by lazy { getSharedPreferences("shop_prefs",MODE_PRIVATE ) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding= ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        if(savedInstanceState == null){
            binding.textInputEditTextEmail.setText(prefs.getString("last_email",""))
        }
        if(auth.currentUser !=null) checkAccess()
        binding.buttonLogin.setOnClickListener { login() }
        binding.textViewForgotPassword.setOnClickListener { resetPassword() }
        binding.textViewLoginLink.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }
    private fun validEmail():String?{
        val email=binding.textInputEditTextEmail.text.toString().trim()
        val valid= Patterns.EMAIL_ADDRESS.matcher(email).matches()
        binding.textInputLayoutEmail.error=if(valid)null else "Enter a valid email"
        return if (valid)email else null
    }
    private fun login(){
        val email=validEmail()
        val password=binding.textInputEditTextPassword.text.toString()
        binding.textInputLayoutPassword.error =
            if(password.isEmpty())"Enter your password" else null
        if(email==null||password.isEmpty())return

        binding.buttonLogin.isEnabled=false
        auth.signInWithEmailAndPassword(email,password)
            .addOnSuccessListener {
                prefs.edit { putString("last_email", email) }
                checkAccess()
            }
            .addOnFailureListener {
                binding.buttonLogin.isEnabled=true
                toast(it.localizedMessage ?: "Login failed")
            }
    }
    private fun checkAccess(){
        val user=auth.currentUser ?: return
        binding.buttonLogin.isEnabled=false
        val ref=Firebase.database.getReference("users").child(user.uid)
        ref.get()
            .addOnSuccessListener {
                when{
                    !it.exists() -> sendRequest()
                    it.child("active").value==true -> openMain()
                    else -> stop("Waiting for owner approval")
                }
            }
            .addOnFailureListener {
                binding.buttonLogin.isEnabled=true
                toast(it.localizedMessage ?: "Could not check access")
            }
    }
    private fun sendRequest(){
        val user=auth.currentUser ?: return
        val email=user.email.orEmpty()
        Firebase.database.getReference("users").child(user.uid)
            .setValue(UserProfile(email.substringBefore('@'),email))
            .addOnSuccessListener { stop("Request sent. Waiting for owner approval") }
            .addOnFailureListener { stop(it.localizedMessage ?: "Could not send request") }
    }
    private fun stop(message:String){
        auth.signOut()
        binding.buttonLogin.isEnabled=true
        toast(message)
    }
    private fun resetPassword(){
        val email = validEmail() ?:return
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener { Toast.makeText(this,"If the account exists, a reset email was sent",
                Toast.LENGTH_SHORT).show()  }
            .addOnFailureListener { Toast.makeText(this,it.localizedMessage ?:"Could not send email ",
                Toast.LENGTH_SHORT).show() }
    }
    private fun openMain(){
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtra("email",auth.currentUser?.email)
        )
        finish()
    }
    private fun toast(message:String)=Toast.makeText(this,message,Toast.LENGTH_LONG).show()
}