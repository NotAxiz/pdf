package com.example.data.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppLockManager @Inject constructor(
  @ApplicationContext private val context: Context,
) {
  private val salt = "FolioPDF_PinSalt_v1"

  fun hashPin(pin: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest("$salt:$pin".toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun verifyPin(pin: String, storedHash: String?): Boolean {
    if (storedHash.isNullOrBlank()) return false
    return hashPin(pin) == storedHash
  }

  fun biometricStatus(): Int {
    return BiometricManager.from(context)
      .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
  }

  fun isBiometricReady(): Boolean = biometricStatus() == BiometricManager.BIOMETRIC_SUCCESS

  fun promptBiometric(
    activity: FragmentActivity,
    title: String = "Unlock FolioPDF",
    subtitle: String = "Confirm your identity to access your PDF workspace",
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val executor = ContextCompat.getMainExecutor(activity)
    val callback =
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          onError(errString.toString())
        }

        override fun onAuthenticationFailed() {
          onError("Biometric not recognized. Try again or use PIN.")
        }
      }
    val prompt = BiometricPrompt(activity, executor, callback)
    val info =
      BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButtonText("Use PIN")
        .build()
    prompt.authenticate(info)
  }
}
