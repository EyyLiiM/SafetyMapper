package com.example.safetymapper

import android.os.Bundle
import android.util.Patterns
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var etFullName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText

    private lateinit var btnRegister: AppCompatButton
    private lateinit var btnBack: TextView
    private lateinit var txtLogin: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()

        etFullName = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)

        btnRegister = findViewById(R.id.btnRegister)
        btnBack = findViewById(R.id.btnBack)
        txtLogin = findViewById(R.id.txtLogin)

        btnBack.setOnClickListener {
            finish()
        }

        txtLogin.setOnClickListener {
            finish()
        }

        btnRegister.setOnClickListener {
            registerUser()
        }
    }

    private fun registerUser() {

        val fullName = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        // Validate full name

        if (fullName.isEmpty()) {
            etFullName.error = "Please enter your name"
            etFullName.requestFocus()
            return
        }

        // Validate email

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Please enter a valid email"
            etEmail.requestFocus()
            return
        }

        // Validate password

        if (password.length < 8) {
            etPassword.error = "Minimum 8 characters required"
            etPassword.requestFocus()
            return
        }

        // Confirm password

        if (password != confirmPassword) {
            etConfirmPassword.error = "Passwords do not match"
            etConfirmPassword.requestFocus()
            return
        }

        setLoading(true)

        // Create Firebase account

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->

                if (task.isSuccessful) {

                    val user = auth.currentUser

                    if (user == null) {
                        setLoading(false)
                        showMessage("Unable to retrieve account")
                        return@addOnCompleteListener
                    }

                    val profileUpdates =
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(fullName)
                            .build()

                    user.updateProfile(profileUpdates)
                        .addOnCompleteListener { profileTask ->

                            if (!profileTask.isSuccessful) {
                                showMessage("Account created, but name could not be saved")
                            }

                            user.sendEmailVerification()
                                .addOnCompleteListener { verificationTask ->

                                    auth.signOut()
                                    setLoading(false)

                                    if (verificationTask.isSuccessful) {

                                        showMessage(
                                            "Account created. Please verify your email."
                                        )

                                    } else {

                                        showMessage(
                                            "Account created, but verification email failed to send."
                                        )
                                    }

                                    finish()
                                }
                        }

                } else {

                    setLoading(false)

                    showMessage(
                        task.exception?.localizedMessage
                            ?: "Registration failed"
                    )
                }
            }
    }

    private fun setLoading(isLoading: Boolean) {

        btnRegister.isEnabled = !isLoading
        btnBack.isEnabled = !isLoading
        txtLogin.isEnabled = !isLoading

        etFullName.isEnabled = !isLoading
        etEmail.isEnabled = !isLoading
        etPassword.isEnabled = !isLoading
        etConfirmPassword.isEnabled = !isLoading

        btnRegister.text = if (isLoading) {
            "Creating Account..."
        } else {
            "Create Account"
        }
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
