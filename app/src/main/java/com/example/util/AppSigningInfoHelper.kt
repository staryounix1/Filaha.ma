package com.example.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

data class AppSigningSnapshot(
    val packageName: String,
    val sha1Fingerprint: String,
)

/**
 * Reads the installed APK's public package name and signing certificate SHA-1 fingerprint
 * so users can verify Google Cloud OAuth Android client matching directly on-device.
 */
object AppSigningInfoHelper {

    fun getCurrentSigningSnapshot(context: Context): AppSigningSnapshot {
        val pkg = context.packageName
        val sha1 = try {
            val pm = context.packageManager
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes != null) {
                MessageDigest.getInstance("SHA-1")
                    .digest(certBytes)
                    .joinToString(":") { "%02X".format(it) }
            } else {
                "غير متوفر"
            }
        } catch (_: Exception) {
            "غير متوفر"
        }
        return AppSigningSnapshot(packageName = pkg, sha1Fingerprint = sha1)
    }
}
