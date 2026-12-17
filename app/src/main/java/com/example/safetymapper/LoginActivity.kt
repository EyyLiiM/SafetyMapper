package com.example.safetymapper

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var txtStatus: TextView
    private lateinit var txtRegister: TextView
    private lateinit var txtForgotPassword: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        txtStatus = findViewById(R.id.txtStatus)
        txtRegister = findViewById(R.id.txtRegister)
        txtForgotPassword = findViewById(R.id.txtForgotPassword)

        // Login Button

        btnLogin.setOnClickListener {
            loginUser()
        }

        // Register Account

        txtRegister.setOnClickListener {

            val intent = Intent(
                this,
                RegisterActivity::class.java
            )

            startActivity(intent)
        }

        // Forgot Password

        txtForgotPassword.setOnClickListener {
            resetPassword()
        }

        // Check existing login session

        checkUserSession()
    }

    // Automatic Login Session

    private fun checkUserSession() {

        val user = auth.currentUser ?: return

        setLoading(true)

        user.reload().addOnCompleteListener(this) { task ->

            if (task.isSuccessful &&
                auth.currentUser?.isEmailVerified == true
            ) {

                openDashboard()

            } else {

                auth.signOut()
                setLoading(false)

                txtStatus.text =
                    "Status: Please sign in again"
            }
        }
    }

    // Firebase Login

    private fun loginUser() {

        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        // Validate Email

        if (email.isEmpty()) {

            etEmail.error = "Please enter your email"
            etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            etEmail.error = "Invalid email address"
            etEmail.requestFocus()
            return
        }

        // Validate Password

        if (password.isEmpty()) {

            etPassword.error = "Please enter your password"
            etPassword.requestFocus()
            return
        }

        setLoading(true)

        txtStatus.text = "Status: Signing in..."

        // Firebase Authentication

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->

                if (task.isSuccessful) {

                    val user = auth.currentUser

                    if (user == null) {

                        auth.signOut()
                        setLoading(false)

                        txtStatus.text =
                            "Status: Account unavailable"

                        return@addOnCompleteListener
                    }

                    // Check Email Verification

                    if (user.isEmailVerified) {

                        txtStatus.text =
                            "Status: Login successful"

                        showMessage(
                            "Welcome to SafetyMapper"
                        )

                        openDashboard()

                    } else {

                        txtStatus.text =
                            "Status: Email not verified"

                        showVerificationDialog()
                    }

                } else {

                    auth.signOut()
                    setLoading(false)

                    txtStatus.text =
                        "Status: Login failed"

                    showMessage(
                        "Unable to sign in. Check your credentials or internet connection."
                    )
                }
            }
    }

    // Email Verification Dialog

    private fun showVerificationDialog() {

        AlertDialog.Builder(this)

            .setTitle("Email Verification Required")

            .setMessage(
                "Please verify your email before signing in.\n\n" +
                        "Check your inbox or spam folder."
            )

            .setPositiveButton("Resend Email") { _, _ ->

                resendVerificationEmail()
            }

            .setNegativeButton("Close") { _, _ ->

                auth.signOut()
                setLoading(false)
            }

            .setCancelable(false)

            .show()
    }

    // Resend Verification Email

    private fun resendVerificationEmail() {

        val user = auth.currentUser

        if (user == null) {

            setLoading(false)
            return
        }

        user.sendEmailVerification()
            .addOnCompleteListener(this) { task ->

                if (task.isSuccessful) {

                    showMessage(
                        "Verification email sent. Check your inbox."
                    )

                    txtStatus.text =
                        "Status: Verification email sent"

                } else {

                    showMessage(
                        "Unable to send verification email. Please try again later."
                    )
                }

                auth.signOut()
                setLoading(false)
            }
    }

    // Forgot Password

    private fun resetPassword() {

        val email = etEmail.text.toString().trim()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            etEmail.error = "Enter your valid email address"
            etEmail.requestFocus()
            return
        }

        AlertDialog.Builder(this)

            .setTitle("Reset Password")

            .setMessage(
                "Send a password reset link to:\n\n$email"
            )

            .setPositiveButton("Send") { _, _ ->

                setLoading(true)

                auth.sendPasswordResetEmail(email)
                    .addOnCompleteListener(this) { task ->

                        setLoading(false)

                        if (task.isSuccessful) {

                            txtStatus.text =
                                "Status: Password reset requested"

                            showMessage(
                                "If an account exists, check your email for a reset link."
                            )

                        } else {

                            showMessage(
                                "Unable to process password reset. Please try again."
                            )
                        }
                    }
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    // Open Main Dashboard

    private fun openDashboard() {

        val intent = Intent(
            this,
            MainActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        finish()
    }

    // Loading State

    private fun setLoading(isLoading: Boolean) {

        btnLogin.isEnabled = !isLoading
        txtRegister.isEnabled = !isLoading
        txtForgotPassword.isEnabled = !isLoading

        etEmail.isEnabled = !isLoading
        etPassword.isEnabled = !isLoading

        btnLogin.text = if (isLoading) {

            "Please wait..."

        } else {

            "Login"
        }
    }

    // Toast Message

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
