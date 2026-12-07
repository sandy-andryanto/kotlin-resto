/**
 * This file is part of the Sandy Andryanto Sandy Resto Application.
 *
 * @author Sandy Andryanto <sandy.andryanto.official@gmail.com>
 * @copyright 2025
 *
 * For the full copyright and license information,
 * please view the LICENSE.md file that was distributed
 * with this source code.
 */

package com.frontend.app.pages

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Patterns
import android.view.LayoutInflater
import com.frontend.app.R
import com.frontend.app.helpers.AppHelper
import com.frontend.app.preferences.AppPreference
import com.frontend.app.requests.LoginRequest
import com.frontend.app.response.ErrorResponse
import com.frontend.app.response.LoginResponse
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.gson.Gson
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import java.io.IOException


class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        supportActionBar?.hide()
        setContentView(R.layout.activity_login)

        val imageView = findViewById<ImageView>(R.id.imageFromUrl)
        Glide.with(this)
            .load("https://5an9y4lf0n50.github.io/demo-images/demo-resto/burger.png")
            .into(imageView)

        val btnLoginClicked = findViewById<Button>(R.id.btnLogin)
        val emailLayout = findViewById<TextInputLayout>(R.id.emailEditTextLayout)
        val passwordLayout = findViewById<TextInputLayout>(R.id.passwordEditTextLayout)
        val emailInput = findViewById<TextInputEditText>(R.id.emailEditText)
        val passwordInput = findViewById<TextInputEditText>(R.id.passwordEditText)

        btnLoginClicked.setOnClickListener {

            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()

            var isValid = true

            // Validate email
            if (email.isEmpty()) {
                emailLayout.error = "Email is required"
                isValid = false
            } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailLayout.error = "Invalid email format"
                isValid = false
            } else {
                emailLayout.error = null
            }

            if (password.isEmpty()) {
                passwordLayout.error = "Password is required"
                isValid = false
            } else if (password.length < 6) {
                passwordLayout.error = "Password must be at least 6 characters"
                isValid = false
            } else {
                passwordLayout.error = null
            }

            if (isValid) {
                doSubmit(this@LoginActivity, email, password)
            }

        }

        val btnForgotClicked = findViewById<Button>(R.id.btnForgotPassword)
        btnForgotClicked.setOnClickListener {
            val intent = Intent(this, ForgotPasswordActivity::class.java)
            startActivity(intent)
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun doSubmit(context: Context, email: String, password: String) {
        val dialog = AppHelper.progressDialog(this)
        val request = AppHelper.postHttpRequest(context, "api/auth/login", LoginRequest(email, password))

        AppHelper.apiCall<LoginResponse>(
            context, request, LoginResponse::class.java,
            onSuccess = { login ->
                dialog.dismiss()
                if (login.token.isNullOrEmpty()) {
                    findViewById<TextInputLayout>(R.id.emailEditTextLayout).error =
                        "Login failed: the server did not return a token."
                } else {
                    AppPreference(context).saveToken(login.token!!)
                    AppHelper.openMain(context, "home")
                }
            },
            onError = { message ->
                dialog.dismiss()
                findViewById<TextInputLayout>(R.id.emailEditTextLayout).error = message
            }
        )
    }

}