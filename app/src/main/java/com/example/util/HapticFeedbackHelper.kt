package com.example.util

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

object HapticFeedbackHelper {
  fun resolveConfirmConstant(sdkInt: Int = Build.VERSION.SDK_INT): Int =
    if (sdkInt >= Build.VERSION_CODES.R) {
      HapticFeedbackConstants.CONFIRM
    } else {
      HapticFeedbackConstants.CONTEXT_CLICK
    }

  fun resolveRejectConstant(sdkInt: Int = Build.VERSION.SDK_INT): Int =
    if (sdkInt >= Build.VERSION_CODES.R) {
      HapticFeedbackConstants.REJECT
    } else {
      HapticFeedbackConstants.LONG_PRESS
    }

  fun performAction(view: View) {
    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
  }

  fun performConfirm(view: View) {
    view.performHapticFeedback(resolveConfirmConstant())
  }

  fun performReject(view: View) {
    view.performHapticFeedback(resolveRejectConstant())
  }

  fun performTick(view: View) {
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
  }
}
