package com.example.arapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.ar.core.ArCoreApk
import com.google.ar.core.exceptions.UnavailableException
import io.github.sceneview.ar.ArSceneView
import io.github.sceneview.ar.node.ArModelNode

class MainActivity : AppCompatActivity() {
    private lateinit var sceneView: ArSceneView
    private var installRequested = false
    private var permissionRequested = false
    private var arCoreInstalled = false

    companion object {
        private const val CAMERA_PERMISSION_CODE = 100
        private const val TAG = "MainActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        try {
            window.statusBarColor = Color.TRANSPARENT
            window.navigationBarColor = Color.TRANSPARENT

            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

            sceneView = findViewById(R.id.sceneView)

            // Request camera permission with improved handling
            requestCameraPermissionExplicitly()

        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "Error initializing AR", e)
            Toast.makeText(this, "Error initializing AR: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun requestCameraPermissionExplicitly() {
        Log.d(TAG, "Checking camera permission...")

        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                // Permission already granted
                Log.d(TAG, "Camera permission already granted")
                checkArCoreAndSetup()
            }

            ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.CAMERA
            ) -> {
                // Show explanation dialog before requesting permission
                Log.d(TAG, "Showing permission rationale dialog")
                showPermissionRationaleDialog()
            }

            else -> {
                // Request permission directly
                Log.d(TAG, "Requesting camera permission")
                permissionRequested = true
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.CAMERA),
                    CAMERA_PERMISSION_CODE
                )
            }
        }
    }

    private fun showPermissionRationaleDialog() {
        AlertDialog.Builder(this)
            .setTitle("Camera Permission Required")
            .setMessage("This app needs camera access to provide AR functionality. Please grant the permission to continue.")
            .setPositiveButton("Grant Permission") { _, _ ->
                permissionRequested = true
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.CAMERA),
                    CAMERA_PERMISSION_CODE
                )
            }
            .setNegativeButton("Cancel") { _, _ ->
                Toast.makeText(this, "Camera permission is required for AR", Toast.LENGTH_SHORT).show()
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun showSettingsDialog() {
        AlertDialog.Builder(this)
            .setTitle("Permission Required")
            .setMessage("Camera permission is required for AR functionality. Please enable it in app settings.")
            .setPositiveButton("Open Settings") { _, _ ->
                val intent = Intent().apply {
                    action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    data = Uri.fromParts("package", packageName, null)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Exit App") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun checkArCoreAndSetup() {
        Log.d(TAG, "Checking ARCore availability...")

        // Check if AR is supported on this device
        val availability = ArCoreApk.getInstance().checkAvailability(application)
        if (!availability.isSupported) {
            Toast.makeText(this, "ARCore is not supported on this device", Toast.LENGTH_LONG).show()
            Log.e(TAG, "ARCore not supported")
            finish()
            return
        }

        Log.d(TAG, "ARCore is supported, setting up AR scene...")

        // Setup AR tap listener
        sceneView.onTapAr = { hitResult, _ ->
            try {
                Log.d(TAG, "AR tap detected, placing model...")

                // Create and place 3D model
                val modelNode = ArModelNode().apply {
                    loadModelGlbAsync(
                        glbFileLocation = "models/bike.glb", // Place in assets/models/
                        scaleToUnits = 1f,
                        onError = { error ->
                            runOnUiThread {
                                Log.e(TAG, "Error loading model", error)
                                Toast.makeText(
                                    this@MainActivity,
                                    "Error loading model: ${error.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
                        Log.d(TAG, "Model loaded successfully")
                    }
                }

                // Create anchor first, then assign to node
                val anchor = hitResult.createAnchor()
                modelNode.anchor = anchor

                // Add to scene after anchor is set
                sceneView.addChild(modelNode)
                Log.d(TAG, "Model placed in AR scene")

            } catch (e: Exception) {
                e.printStackTrace()
                Log.e(TAG, "Error placing model", e)
                Toast.makeText(
                    this, "Error placing model: ${e.message}", Toast.LENGTH_SHORT
                ).show()
            }
        }

        try {
            Log.d(TAG, "Requesting ARCore installation...")

            when (ArCoreApk.getInstance().requestInstall(this, !installRequested)) {
                ArCoreApk.InstallStatus.INSTALL_REQUESTED -> {
                    Log.d(TAG, "ARCore installation requested")
                    installRequested = true
                    return
                }
                ArCoreApk.InstallStatus.INSTALLED -> {
                    Log.d(TAG, "ARCore is installed")
                    arCoreInstalled = true
                    // Success: Safe to create the AR session.
                }
            }

            // Start AR if everything is ready
            if (arCoreInstalled && isCameraPermissionGranted()) {
                Log.d(TAG, "Starting AR session...")
                startArSession()
            }

        } catch (e: UnavailableException) {
            Log.e(TAG, "AR unavailable", e)
            Toast.makeText(this, "AR is unavailable: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "Error creating AR session", e)
            Toast.makeText(this, "AR session could not be created: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun startArSession() {
        try {
            Log.d(TAG, "AR session started successfully")
            sceneView.onResume(this)
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "Error starting AR session", e)
            Toast.makeText(this, "Error starting AR session: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun isCameraPermissionGranted(): Boolean {
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        Log.d(TAG, "Camera permission granted: $granted")
        return granted
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume called")

        // Only resume AR if we have both permission and ARCore installed
        if (isCameraPermissionGranted() && arCoreInstalled) {
            try {
                Log.d(TAG, "Resuming AR session")
                sceneView.onResume(this)
            } catch (e: Exception) {
                e.printStackTrace()
                Log.e(TAG, "Error resuming AR", e)
                Toast.makeText(this, "Error resuming AR: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            Log.d(TAG, "Not resuming AR - permission: ${isCameraPermissionGranted()}, arCore: $arCoreInstalled")
        }
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "onPause called")

        try {
            // Only pause if AR session was actually started
            if (::sceneView.isInitialized) {
                sceneView.onPause(this)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "Error pausing AR", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy called")

        try {
            // Only destroy if AR session was actually started
            if (::sceneView.isInitialized) {
                sceneView.onDestroy(this)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "Error destroying AR", e)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        Log.d(TAG, "onRequestPermissionsResult - requestCode: $requestCode")

        when (requestCode) {
            CAMERA_PERMISSION_CODE -> {
                permissionRequested = false

                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Permission granted
                    Log.d(TAG, "Camera permission granted by user")
                    Toast.makeText(this, "Camera permission granted!", Toast.LENGTH_SHORT).show()
                    checkArCoreAndSetup()
                } else {
                    // Permission denied
                    Log.d(TAG, "Camera permission denied by user")

                    if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)) {
                        // User denied but didn't check "Don't ask again"
                        Log.d(TAG, "Should show rationale - permission temporarily denied")
                        Toast.makeText(
                            this,
                            "Camera permission is required for AR functionality. Please try again.",
                            Toast.LENGTH_LONG
                        ).show()

                        // Show rationale dialog again
                        showPermissionRationaleDialog()
                    } else {
                        // User denied and checked "Don't ask again" - suggest settings
                        Log.d(TAG, "Permission permanently denied - suggesting settings")
                        showSettingsDialog()
                    }
                }
            }
        }
    }

    // Handle returning from settings (if needed)
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        // Check if user returned from settings and granted permission
        if (isCameraPermissionGranted()) {
            Log.d(TAG, "Permission granted from settings, setting up AR")
            checkArCoreAndSetup()
        }
    }
}