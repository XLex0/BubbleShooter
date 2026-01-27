package com.maldonado.pablo.bubbleshooter.auth

import android.content.Intent
import android.os.Bundle
import android.util.Log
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
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.maldonado.pablo.bubbleshooter.HomeActivity
import com.maldonado.pablo.bubbleshooter.Prefs
import com.maldonado.pablo.bubbleshooter.R

class Login : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private val prefs by lazy { Prefs(this) }

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var btnGoogle: Button
    private lateinit var tvRegister: TextView

    private val googleSignInLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java) ?: run {
                    Toast.makeText(this, getString(R.string.error_google_auth), Toast.LENGTH_SHORT).show()
                    return@registerForActivityResult
                }
                val token = account.idToken
                if (token.isNullOrBlank()) {
                    Toast.makeText(this, "No se pudo obtener token de Google", Toast.LENGTH_SHORT).show()
                    return@registerForActivityResult
                }
                firebaseAuthWithGoogle(token)
            } catch (e: ApiException) {
                Log.w("BubbleLogin", "Google sign in failed", e)
                Toast.makeText(this, getString(R.string.error_google_auth), Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        auth = Firebase.auth
        initViews()

        // Configurar Google Sign-In
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        btnLogin.setOnClickListener {
            if (validateRequiredData()) {
                autenticarUsuario(etEmail.text.toString().trim(), etPassword.text.toString())
            }
        }

        btnGoogle.setOnClickListener {
            googleSignInLauncher.launch(googleSignInClient.signInIntent)
        }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, Register::class.java))
        }
    }

    override fun onStart() {
        super.onStart()

        // ✅ Fuente real: Firebase
        val user = auth.currentUser
        if (user != null) {
            // ✅ sincroniza Prefs
            prefs.isLoggedIn = true
            prefs.userId = user.uid
            goToHomeActivity()
        } else {
            prefs.isLoggedIn = false
            prefs.userId = ""
        }
    }

    private fun autenticarUsuario(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val u = auth.currentUser
                    prefs.isLoggedIn = true
                    prefs.userId = u?.uid ?: ""

                    Toast.makeText(this, getString(R.string.login_welcome), Toast.LENGTH_SHORT).show()
                    goToHomeActivity()
                } else {
                    handleAuthError(task.exception as? Exception)
                }
            }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val u = auth.currentUser
                    prefs.isLoggedIn = true
                    prefs.userId = u?.uid ?: ""
                    goToHomeActivity()
                } else {
                    handleAuthError(task.exception as? Exception)
                }
            }
    }

    private fun goToHomeActivity() {
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun handleAuthError(exception: Exception?) {
        val message = when (exception) {
            is FirebaseAuthInvalidUserException -> getString(R.string.error_user_not_found)
            is FirebaseAuthInvalidCredentialsException -> getString(R.string.error_wrong_credentials)
            is FirebaseNetworkException -> getString(R.string.error_network)
            else -> "Error: ${exception?.message ?: "desconocido"}"
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun validateRequiredData(): Boolean {
        val email = etEmail.text.toString().trim()
        val pass = etPassword.text.toString()

        if (email.isEmpty()) {
            etEmail.error = getString(R.string.error_email_required)
            return false
        }
        if (pass.isEmpty()) {
            etPassword.error = getString(R.string.error_password_required)
            return false
        }
        return true
    }

    private fun initViews() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        btnGoogle = findViewById(R.id.btnGoogleLogin)
        tvRegister = findViewById(R.id.tvRegister)
    }
}
