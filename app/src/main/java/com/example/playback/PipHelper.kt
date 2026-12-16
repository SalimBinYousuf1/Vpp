package com.example.playback

import android.app.Activity
import android.app.AppOpsManager
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.util.Rational

object PipHelper {

    fun isPipSupported(context: Context): Boolean {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            return false
        }
        return hasPipPermission(context)
    }

    @Suppress("DEPRECATION")
    private fun hasPipPermission(context: Context): Boolean {
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return true
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED || mode == AppOpsManager.MODE_DEFAULT
        }.getOrDefault(true)
    }

    fun buildParams(
        width: Int,
        height: Int,
        autoEnter: Boolean
    ): PictureInPictureParams {
        val aspectRatio = if (width > 0 && height > 0) {
            val ratio = width.toFloat() / height.toFloat()
            when {
                ratio > 2.39f -> Rational(239, 100)
                ratio < 0.4184f -> Rational(100, 239)
                else -> Rational(width, height)
            }
        } else {
            Rational(16, 9)
        }

        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(aspectRatio)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnter)
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    fun enterPip(activity: Activity, width: Int, height: Int): Boolean {
        if (activity.isFinishing || activity.isDestroyed || activity.isInPictureInPictureMode) return false
        if (!isPipSupported(activity)) return false
        return try {
            activity.enterPictureInPictureMode(buildParams(width, height, autoEnter = false))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun updateAutoEnterPip(activity: Activity, shouldAutoEnter: Boolean, width: Int, height: Int) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (!isPipSupported(activity)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                activity.setPictureInPictureParams(buildParams(width, height, autoEnter = shouldAutoEnter))
            }
        }
    }
}
