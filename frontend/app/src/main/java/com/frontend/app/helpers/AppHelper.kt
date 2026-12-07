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

package com.frontend.app.helpers

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.frontend.app.pages.LoginActivity
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import java.io.IOException
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit
import android.widget.Toast
import android.view.Gravity
import android.graphics.Color
import android.widget.TextView
import android.view.LayoutInflater
import android.widget.ImageView
import com.frontend.app.R
import com.frontend.app.preferences.AppPreference
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import java.util.Properties
import com.google.gson.Gson
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.SimpleDateFormat
import java.util.*

class AppHelper {

    companion object {

        @JvmStatic
        fun showToast(context: Context, message: String, isError: Boolean) {
            val inflater = LayoutInflater.from(context)
            val layout = inflater.inflate(R.layout.toast_app, null)

            val textView = layout.findViewById<TextView>(R.id.toastText)
            val iconView = layout.findViewById<ImageView>(R.id.toastIcon)

            textView.text = message

            if (isError) {
                layout.setBackgroundColor(Color.parseColor("#F44336"))
                iconView.setImageResource(R.drawable.ic_error)
            } else {
                layout.setBackgroundColor(Color.parseColor("#4CAF50"))
                iconView.setImageResource(R.drawable.ic_success)
            }

            val toast = Toast(context)
            toast.duration = Toast.LENGTH_LONG
            toast.view = layout
            toast.setGravity(Gravity.BOTTOM or Gravity.FILL_HORIZONTAL, 0, 0)
            toast.setMargin(0.1f, 0.0f)
            toast.show()
        }

        private var envCache: Properties? = null

        @JvmStatic
        fun loadEnv(context: Context): Properties {
            envCache?.let { return it }
            val props = Properties()
            context.applicationContext.assets.open("env.properties").use { inputStream ->
                props.load(inputStream)
            }
            envCache = props
            return props
        }

        // One shared client (connection pool + timeouts). Logging is BASIC and the
        // token is redacted: the old BODY level printed passwords and tokens to logcat.
        private val _httpClient: OkHttpClient by lazy {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("Authorization")
            }

            OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build()
        }

        @JvmStatic
        fun getHttpClient(): OkHttpClient = _httpClient

        private fun buildUrl(context: Context, path: String): String {
            val baseUrl = (loadEnv(context).getProperty("APP_BACKEND_URL") ?: "").trim().trimEnd('/')
            return "$baseUrl/${path.trimStart('/')}"
        }

        @JvmStatic
        fun getHttpRequest(context: Context, path: String): Request {
            val builder = Request.Builder().url(buildUrl(context, path))
            val pref = AppPreference(context)
            if (pref.isLoggedIn()) {
                builder.addHeader("Authorization", "Bearer ${pref.getToken()}")
            }
            return builder.build()
        }

        @JvmStatic
        fun postHttpRequest(context: Context, path: String, body: Any): Request {
            val json = Gson().toJson(body)
            val requestBody = json.toRequestBody("application/json; charset=utf-8".toMediaType())
            val builder = Request.Builder().url(buildUrl(context, path)).post(requestBody)
            val pref = AppPreference(context)
            if (pref.isLoggedIn()) {
                builder.addHeader("Authorization", "Bearer ${pref.getToken()}")
            }
            return builder.build()
        }

        // ---- response handling ---------------------------------------------------

        private fun flattenError(element: JsonElement): String {
            return when {
                element.isJsonNull -> ""
                element.isJsonPrimitive -> element.asString
                element.isJsonArray -> element.asJsonArray.map { flattenError(it) }
                    .filter { it.isNotEmpty() }.joinToString("\n")
                // validate.js style: {"customer_name": ["Customer name is required"]}
                element.isJsonObject -> element.asJsonObject.entrySet()
                    .map { flattenError(it.value) }
                    .filter { it.isNotEmpty() }.joinToString("\n")
                else -> ""
            }
        }

        /**
         * The API answers errors as {"error": "text"}, {"error": {"field": ["text"]}}
         * or {"message": "text"}. The old ErrorResponse(error: String) crashed on the
         * second shape.
         */
        @JvmStatic
        fun errorMessage(body: String?, code: Int): String {
            try {
                if (!body.isNullOrBlank()) {
                    val root = JsonParser.parseString(body)
                    if (root.isJsonObject) {
                        val obj = root.asJsonObject
                        val element = obj.get("error") ?: obj.get("message")
                        if (element != null) {
                            val text = flattenError(element)
                            if (text.isNotEmpty()) return text
                        }
                    }
                }
            } catch (_: Exception) {
            }
            return "Request failed (HTTP $code)"
        }

        @JvmStatic
        fun progressDialog(context: Context): AlertDialog {
            val view = LayoutInflater.from(context).inflate(R.layout.dialog_progress, null)
            val dialog = AlertDialog.Builder(context)
                .setView(view)
                .setCancelable(false)
                .create()
            dialog.show()
            return dialog
        }

        /** Open the tabbed main screen on [tab] and drop everything above it in the back stack. */
        @JvmStatic
        fun openMain(context: Context, tab: String) {
            val intent = Intent(context, com.frontend.app.pages.MainAppActivity::class.java)
            intent.putExtra("tabActive", tab)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            context.startActivity(intent)
        }

        /** Expired / invalid token: forget it and go back to the login screen. */
        @JvmStatic
        fun forceLogin(context: Context) {
            AppPreference(context).clear()
            val intent = Intent(context, LoginActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            context.startActivity(intent)
            showToast(context, "Your session has expired. Please sign in again.", true)
        }

        /**
         * Runs the request and calls back on the main thread.
         *  - the body is read on the OkHttp thread (reading it on the main thread
         *    throws NetworkOnMainThreadException for anything bigger than one buffer),
         *  - nothing is called when the screen is already gone,
         *  - HTTP 401 on an authenticated request logs the user out,
         *  - malformed JSON becomes an error message instead of a crash.
         */
        @JvmStatic
        fun <T> apiCall(
            context: Context,
            request: Request,
            type: Type,
            onSuccess: (T) -> Unit,
            onError: (String) -> Unit
        ): Call {
            val main = Handler(Looper.getMainLooper())
            val authenticated = request.header("Authorization") != null

            fun alive(): Boolean {
                val activity = context as? Activity ?: return true
                return !activity.isFinishing && !activity.isDestroyed
            }

            val call = getHttpClient().newCall(request)
            call.enqueue(object : Callback {

                override fun onFailure(call: Call, e: IOException) {
                    if (call.isCanceled()) return
                    main.post {
                        if (alive()) onError("Unable to reach the server. Check your connection and APP_BACKEND_URL.")
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    val code = response.code
                    val ok = response.isSuccessful
                    val body = try {
                        response.use { it.body?.string() }
                    } catch (e: IOException) {
                        null
                    }

                    main.post {
                        if (!alive()) return@post
                        when {
                            ok -> {
                                val parsed: T? = try {
                                    Gson().fromJson<T>(body, type)
                                } catch (e: Exception) {
                                    null
                                }
                                if (parsed == null) {
                                    onError("Unexpected response from the server.")
                                } else {
                                    onSuccess(parsed)
                                }
                            }
                            code == 401 && authenticated -> forceLogin(context)
                            else -> onError(errorMessage(body, code))
                        }
                    }
                }
            })
            return call
        }

        @JvmStatic
        fun formatWithOrdinal(date: Date): String {
            val calendar = Calendar.getInstance()
            calendar.time = date
            val day = calendar.get(Calendar.DAY_OF_MONTH)
            val suffix = getDaySuffix(day)

            val dateFormat = SimpleDateFormat("MMMM d'$suffix' yyyy, h:mm:ss a", Locale.ENGLISH)
            return dateFormat.format(date)
        }

        @JvmStatic
        fun getDaySuffix(day: Int): String {
            return when {
                day in 11..13 -> "th"
                day % 10 == 1 -> "st"
                day % 10 == 2 -> "nd"
                day % 10 == 3 -> "rd"
                else -> "th"
            }
        }

    }

}