package com.example.security

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricAvailability {
  AVAILABLE,
  NONE_ENROLLED,
  UNAVAILABLE,
}

object BiometricLockManager {
  private const val AUTHENTICATORS_WITH_CREDENTIAL =
    Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL

  fun checkAvailability(context: Context): BiometricAvailability {
    val manager = BiometricManager.from(context)
    return when (manager.canAuthenticate(AUTHENTICATORS_WITH_CREDENTIAL)) {
      BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
      BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
      else -> {
        when (manager.canAuthenticate(Authenticators.BIOMETRIC_WEAK)) {
          BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
          BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
          else -> BiometricAvailability.UNAVAILABLE
        }
      }
    }
  }

  fun findFragmentActivity(context: Context): FragmentActivity? {
    var current: Context? = context
    while (current is ContextWrapper) {
      if (current is FragmentActivity) return current
      current = current.baseContext
    }
    return current as? FragmentActivity
  }

  fun showPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    cancelButtonText: String,
    onSuccess: () -> Unit,
    onError: (errorCode: Int, message: String) -> Unit,
    onFailedAttempt: () -> Unit = {},
  ) {
    val manager = BiometricManager.from(activity)
    val supportsDeviceCredential =
      manager.canAuthenticate(AUTHENTICATORS_WITH_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS

    val promptBuilder =
      BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setConfirmationRequired(false)

    if (supportsDeviceCredential) {
      promptBuilder.setAllowedAuthenticators(AUTHENTICATORS_WITH_CREDENTIAL)
    } else {
      promptBuilder
        .setAllowedAuthenticators(Authenticators.BIOMETRIC_WEAK)
        .setNegativeButtonText(cancelButtonText)
    }

    val promptInfo = promptBuilder.build()
    val executor = ContextCompat.getMainExecutor(activity)

    val biometricPrompt =
      BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
          override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            super.onAuthenticationSucceeded(result)
            onSuccess()
          }

          override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            super.onAuthenticationError(errorCode, errString)
            onError(errorCode, errString.toString())
          }

          override fun onAuthenticationFailed() {
            super.onAuthenticationFailed()
            onFailedAttempt()
          }
        },
      )

    biometricPrompt.authenticate(promptInfo)
  }
}
