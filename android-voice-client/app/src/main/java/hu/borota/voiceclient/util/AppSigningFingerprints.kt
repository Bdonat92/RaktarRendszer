package hu.borota.voiceclient.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest
import java.security.cert.X509Certificate

/**
 * Debug / release aláíráshoz SHA-1 (Google Cloud Console → OAuth Android kliens).
 */
object AppSigningFingerprints {

    fun sha1FingerprintsColonUpper(context: Context): List<String> {
        val pm = context.packageManager
        val pkg = context.packageName
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return emptyList()
            signingInfo.apkContentsSigners.map { cert ->
                digestSha1Colon((cert as X509Certificate).encoded)
            }
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
            val sigs = info.signatures ?: return emptyList()
            sigs.map { sig -> digestSha1Colon(sig.toByteArray()) }
        }
    }

    private fun digestSha1Colon(encodedCert: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-1")
        val digest = md.digest(encodedCert)
        return digest.joinToString(":") { b -> "%02X".format(b) }
    }
}
