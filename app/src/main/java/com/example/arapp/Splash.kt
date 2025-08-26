package com.example.arapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class Splash : AppCompatActivity() {

    companion object {
        private const val CAMERA_PERMISSION_CODE = 100
    }

    private lateinit var btnRequestPermission: Button
    private lateinit var tvPermissionMessage: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        btnRequestPermission = findViewById(R.id.btnRequestPermission)
        tvPermissionMessage = findViewById(R.id.tvPermissionMessage)

        // Check if permission is already granted
        if (isCameraPermissionGranted()) {
            moveToMainActivity()
            return
        }

        setupUI()
    }

    private fun setupUI() {
        btnRequestPermission.setOnClickListener {
            requestCameraPermission()
        }

        // Optional: Show rationale if permission was denied before
        if (ActivityCompat.shouldShowRequestPermissionRationale(
                this, Manifest.permission.CAMERA
            )
        ) {
            tvPermissionMessage.text = getString(R.string.permission_rationale_message)
        }
    }

    private fun isCameraPermissionGranted(): Boolean {
        return ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestCameraPermission() {
        ActivityCompat.requestPermissions(
            this, arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION_CODE
        )
    }

    private fun moveToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted
                moveToMainActivity()
            } else {
                // Permission denied
                if (!ActivityCompat.shouldShowRequestPermissionRationale(
                        this, Manifest.permission.CAMERA
                    )
                ) {
                    // User selected "Don't ask again"
                    tvPermissionMessage.text = getString(R.string.permission_denied_forever_message)
                    btnRequestPermission.isEnabled = false
                } else {
                    // User denied but can ask again
                    tvPermissionMessage.text = getString(R.string.permission_denied_message)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Check again in case user granted permission through settings
        if (isCameraPermissionGranted()) {
            moveToMainActivity()
        }
    }
}