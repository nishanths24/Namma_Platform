package com.example.nammaplatform

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Check if the user already logged in before!
        val sharedPreferences = getSharedPreferences("NammaAppPrefs", Context.MODE_PRIVATE)
        if (sharedPreferences.contains("USER_PROFILE_JSON")) {
            // Data exists! Skip the login screen completely.
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_login)

        val etName = findViewById<EditText>(R.id.etName)
        val etNumber = findViewById<EditText>(R.id.etNumber)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnLogin.setOnClickListener {
            val name = etName.text.toString().trim()
            val number = etNumber.text.toString().trim()

            if (name.isEmpty() || number.length != 10) {
                Toast.makeText(this, "Please enter a valid Name and 10-digit Number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Create the JSON Object
            val userProfileJson = JSONObject()
            userProfileJson.put("name", name)
            userProfileJson.put("number", number)

            // 3. Save the JSON string locally on the device
            sharedPreferences.edit()
                .putString("USER_PROFILE_JSON", userProfileJson.toString())
                .apply()

            // 4. Move to the Main Dashboard
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
}