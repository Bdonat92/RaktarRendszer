package hu.borota.voiceclient.drive

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope

/**
 * Google Drive **olvasási** jog (felhő).
 *
 * **Fontos:** a Google Cloud Console-ban hozz létre **OAuth 2.0 → Android** klienst:
 * csomagnév = `hu.borota.voiceclient`, SHA-1 = a debug/release aláíró ujjlenyomat (lásd Beállítások hibaüzenet 10-nél).
 *
 * Nem kérünk `id token`-t (web kliens), így elkerülhető a hibás Web Client ID miatti **10 (DEVELOPER_ERROR)**.
 */
object GoogleDriveSession {

    const val DRIVE_READONLY_SCOPE = "https://www.googleapis.com/auth/drive.readonly"
    private const val OAUTH_SCOPE_PARAM = "oauth2:$DRIVE_READONLY_SCOPE"

    fun signInOptions(): GoogleSignInOptions =
        GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DRIVE_READONLY_SCOPE))
            .build()

    fun getClient(context: Context): GoogleSignInClient =
        GoogleSignIn.getClient(context.applicationContext, signInOptions())

    fun isSignedIn(context: Context): Boolean =
        GoogleSignIn.getLastSignedInAccount(context.applicationContext) != null

    fun signedInEmail(context: Context): String? =
        GoogleSignIn.getLastSignedInAccount(context.applicationContext)?.email

    fun oauthScopeParam(): String = OAUTH_SCOPE_PARAM
}
