package com.supercalc.app

import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.supercalc.app.core.model.ToolDestination
import com.supercalc.app.ui.SuperCalcViewModel
import com.supercalc.app.ui.screens.SuperCalcApp

class MainActivity : FragmentActivity() {

    private val viewModel: SuperCalcViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestHighestRefreshRate()

        // Deep-link from home-screen quick-launch widget
        intent?.getStringExtra("launch_route")?.let { route ->
            ToolDestination.entries.firstOrNull { it.route == route && it != ToolDestination.SAFE_SPACE }?.let {
                viewModel.navigateTo(it, addToStack = false)
            }
        }

        setContent {
            SuperCalcApp(
                viewModel = viewModel,
                onRequestBiometric = { onSuccess -> launchBiometricPrompt(onSuccess) },
                onSecureScreenChanged = { isSecure ->
                    if (isSecure) {
                        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                },
            )
        }
    }

    override fun onStop() {
        super.onStop()
        // Auto-lock Safe Space whenever app leaves foreground
        if (viewModel.cryptoManager.isUnlocked) {
            viewModel.lockVault()
        }
    }

    /** Opt into up to 120 Hz display refresh mode when hardware supports it. */
    private fun requestHighestRefreshRate() {
        try {
            val dm = getSystemService(DisplayManager::class.java)
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val bestMode = display.supportedModes.maxByOrNull { it.refreshRate }
                if (bestMode != null && bestMode.refreshRate >= 90f) {
                    val attrs = window.attributes
                    attrs.preferredDisplayModeId = bestMode.modeId
                    window.attributes = attrs
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun launchBiometricPrompt(onSuccess: () -> Unit) {
        val manager = BiometricManager.from(this)
        val canAuth = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            viewModel.showToast("Biometrics unavailable on this device")
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Safe Space")
            .setSubtitle("Authenticate to decrypt vault content")
            .setNegativeButtonText("Use PIN / Password")
            .build()
        prompt.authenticate(info)
    }
}
