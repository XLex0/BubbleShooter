package com.maldonado.pablo.bubbleshooter.auth

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.maldonado.pablo.bubbleshooter.HomeActivity
import com.maldonado.pablo.bubbleshooter.R

class Register : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    // Vistas
    private lateinit var etEmail: EditText
    private lateinit var etPass: EditText
    private lateinit var etConfirm: EditText
    private lateinit var btnRegister: Button
    private lateinit var btnGoogle: Button
    private lateinit var tvBackLogin: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)

        auth = Firebase.auth

        initViews()
        setupGoogleClient()

        // Registro con Email/Password
        btnRegister.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val pass = etPass.text.toString().trim()
            val confirm = etConfirm.text.toString().trim()

            if (validateForm(email, pass, confirm)) {
                signUpNewUser(email, pass)
            }
        }

        // Registro con Google
        btnGoogle.setOnClickListener {
            val signInIntent = googleSignInClient.signInIntent
            googleSignInLauncher.launch(signInIntent)
        }

        // Volver al Login
        tvBackLogin.setOnClickListener {
            finish() // Regresa a la actividad anterior en la pila (Login)
        }
    }

    private fun initViews() {
        etEmail = findViewById(R.id.etRegisterEmail)
        etPass = findViewById(R.id.etRegisterPassword)
        etConfirm = findViewById(R.id.etConfirmPassword)
        btnRegister = findViewById(R.id.btnRegisterSubmit)
        btnGoogle = findViewById(R.id.btnGoogleRegister)
        tvBackLogin = findViewById(R.id.tvBackToLogin)
    }

    private fun setupGoogleClient() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)
    }

    private fun signUpNewUser(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, getString(R.string.login_welcome), Toast.LENGTH_LONG).show()
                    goToHomeActivity()
                } else {
                    val error = task.exception?.message ?: "Error en el registro"
                    Toast.makeText(this, error, Toast.LENGTH_LONG).show()
                }
            }
    }

    // --- LÓGICA DE GOOGLE (Reutilizada) ---
    private val googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)!!
            firebaseAuthWithGoogle(account.idToken!!)
        } catch (e: ApiException) {
            Log.e("Register", "Google sign in failed", e)
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).addOnCompleteListener(this) { task ->
            if (task.isSuccessful) goToHomeActivity()
        }
    }

    private fun validateForm(email: String, pass: String, confirm: String): Boolean {
        if (email.isEmpty()) {
            etEmail.error = getString(R.string.error_email_required)
            return false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Email no válido"
            return false
        }

        if (pass.isEmpty()) {
            etPass.error = getString(R.string.error_password_required)
            return false
        } else if (pass.length < 6) {
            etPass.error = getString(R.string.error_password_min)
            return false
        }

        if (confirm != pass) {
            etConfirm.error = getString(R.string.error_passwords_dont_match)
            return false
        }

        return true
    }

    private fun goToHomeActivity() {
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}