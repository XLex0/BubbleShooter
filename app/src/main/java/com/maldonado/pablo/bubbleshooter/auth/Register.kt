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
import com.maldonado.pablo.bubbleshooter.Prefs
import com.maldonado.pablo.bubbleshooter.R

class Register : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private val prefs by lazy { Prefs(this) }

    private lateinit var etEmail: EditText
    private lateinit var etPass: EditText
    private lateinit var etConfirm: EditText
    private lateinit var btnRegister: Button
    private lateinit var btnGoogle: Button
    private lateinit var tvBackLogin: TextView

    private val googleSignInLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java) ?: return@registerForActivityResult
                val token = account.idToken
                if (token.isNullOrBlank()) return@registerForActivityResult
                firebaseAuthWithGoogle(token)
            } catch (e: ApiException) {
                Log.e("Register", "Google sign in failed", e)
                Toast.makeText(this, getString(R.string.error_google_auth), Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)

        auth = Firebase.auth

        initViews()
        setupGoogleClient()

        btnRegister.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val pass = etPass.text.toString()
            val confirm = etConfirm.text.toString()

            if (validateForm(email, pass, confirm)) {
                signUpNewUser(email, pass)
            }
        }

        btnGoogle.setOnClickListener {
            googleSignInLauncher.launch(googleSignInClient.signInIntent)
        }

        tvBackLogin.setOnClickListener {
            finish()
        }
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
                    val u = auth.currentUser
                    prefs.isLoggedIn = true
                    prefs.userId = u?.uid ?: ""

                    Toast.makeText(this, getString(R.string.login_welcome), Toast.LENGTH_LONG).show()
                    goToHomeActivity()
                } else {
                    val error = task.exception?.message ?: "Error en el registro"
                    Toast.makeText(this, error, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                val u = auth.currentUser
                prefs.isLoggedIn = true
                prefs.userId = u?.uid ?: ""
                goToHomeActivity()
            } else {
                Toast.makeText(this, "Error Google/Firebase", Toast.LENGTH_SHORT).show()
            }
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

    private fun initViews() {
        etEmail = findViewById(R.id.etRegisterEmail)
        etPass = findViewById(R.id.etRegisterPassword)
        etConfirm = findViewById(R.id.etConfirmPassword)
        btnRegister = findViewById(R.id.btnRegisterSubmit)
        btnGoogle = findViewById(R.id.btnGoogleRegister)
        tvBackLogin = findViewById(R.id.tvBackToLogin)
    }
}
