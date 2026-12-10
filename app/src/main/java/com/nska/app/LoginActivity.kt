package com.nska.app
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.nska.app.databinding.ActivityLoginBinding
import java.util.concurrent.Executor
class LoginActivity : AppCompatActivity() {
private lateinit var binding: ActivityLoginBinding
private lateinit var auth: FirebaseAuth
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
binding = ActivityLoginBinding.inflate(layoutInflater)
setContentView(binding.root)
auth = FirebaseAuth.getInstance()
binding.btnLogin.setOnClickListener {
val e = binding.etEmail.text.toString().trim()
val p = binding.etPassword.text.toString().trim()
if (e.isEmpty() || p.isEmpty()) { Toast.makeText(this, "Email Password Likho", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
auth.signInWithEmailAndPassword(e, p).addOnSuccessListener { startActivity(Intent(this, MainActivity::class.java)); finish() }.addOnFailureListener { Toast.makeText(this, it.message, Toast.LENGTH_SHORT).show() }
}
binding.btnCreateAccount.setOnClickListener {
val e = binding.etEmail.text.toString().trim()
val p = binding.etPassword.text.toString().trim()
if (e.isEmpty() || p.isEmpty()) { Toast.makeText
