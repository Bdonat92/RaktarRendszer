package hu.borota.voiceclient.ui

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.documentfile.provider.DocumentFile
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.api.ApiException
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.BuildConfig
import hu.borota.voiceclient.DriveTreePickerIntents
import hu.borota.voiceclient.R
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.databinding.FragmentSettingsBinding
import hu.borota.voiceclient.drive.GoogleDriveSession
import hu.borota.voiceclient.util.AppSigningFingerprints

class SettingsFragment : Fragment() {
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionStore: SessionStore

    private val openTreeLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            if (result.resultCode == Activity.RESULT_CANCELED) {
                Snackbar.make(binding.root, R.string.drive_tree_cancelled, Snackbar.LENGTH_SHORT).show()
            }
            return@registerForActivityResult
        }
        val uri = result.data?.data
        if (uri == null) {
            Snackbar.make(binding.root, R.string.drive_tree_no_uri, Snackbar.LENGTH_LONG).show()
            return@registerForActivityResult
        }
        persistDriveTreeUri(uri)
    }

    private val googleDriveSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            if (result.resultCode == Activity.RESULT_CANCELED) {
                Snackbar.make(binding.root, getString(R.string.drive_error_cancelled), Snackbar.LENGTH_SHORT).show()
            }
            return@registerForActivityResult
        }
        val data = result.data ?: return@registerForActivityResult
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        task.addOnCompleteListener { completed ->
            if (!completed.isSuccessful) {
                handleGoogleSignInFailure(completed.exception)
                return@addOnCompleteListener
            }
            Snackbar.make(binding.root, "Google Drive (API) bekapcsolva.", Snackbar.LENGTH_SHORT).show()
            refreshDriveUi()
        }
    }

    private fun handleGoogleSignInFailure(ex: Exception?) {
        val api = ex as? ApiException
        val code = api?.statusCode
        when (code) {
            ConnectionResult.DEVELOPER_ERROR -> showGoogleDriveDeveloperErrorDialog()
            com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes.SIGN_IN_CANCELLED ->
                Snackbar.make(binding.root, getString(R.string.drive_error_cancelled), Snackbar.LENGTH_SHORT).show()
            else -> {
                val msg = ex?.message ?: "ismeretlen hiba"
                Snackbar.make(
                    binding.root,
                    getString(R.string.drive_error_generic, code ?: -1, msg),
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showGoogleDriveDeveloperErrorDialog() {
        val ctx = requireContext()
        val fps = AppSigningFingerprints.sha1FingerprintsColonUpper(ctx)
        val fpBlock = if (fps.isEmpty()) "(SHA-1 nem olvasható.)" else fps.joinToString("\n")
        val message = buildString {
            append(getString(R.string.drive_error_10_message))
            append("\n\n—\nCsomag: ")
            append(ctx.packageName)
            append("\n\nSHA-1 ujjlenyomat(ok):\n")
            append(fpBlock)
        }
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.drive_error_10_title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sessionStore = SessionStore(requireContext())
        binding.userNameInput.setText(sessionStore.userName)
        binding.settingsVersionLabel.text = "Verzió: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"

        binding.loginBtn.setOnClickListener { login() }
        binding.logoutBtn.setOnClickListener { logout() }

        binding.googleDriveSignInBtn.setOnClickListener {
            try {
                googleDriveSignInLauncher.launch(GoogleDriveSession.getClient(requireContext()).signInIntent)
            } catch (ex: Exception) {
                Snackbar.make(binding.root, "Google bejelentkezés nem indítható: ${ex.message}", Snackbar.LENGTH_LONG).show()
            }
        }
        binding.googleDriveSignOutBtn.setOnClickListener {
            GoogleDriveSession.getClient(requireContext()).signOut().addOnCompleteListener {
                Snackbar.make(binding.root, "Google Drive kijelentkezve.", Snackbar.LENGTH_SHORT).show()
                refreshDriveUi()
            }
        }

        binding.selectDriveTreeBtn.setOnClickListener {
            val ctx = requireContext()
            val options = arrayOf(
                getString(R.string.drive_picker_option_pick),
                getString(R.string.drive_picker_option_handler_list),
                getString(R.string.drive_picker_option_oem),
                getString(R.string.drive_picker_option_install_files)
            )
            MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.drive_picker_dialog_title)
                .setItems(options) { _, which ->
                    try {
                        when (which) {
                            0 -> {
                                val direct = DriveTreePickerIntents.createExplicitPickActivityIntent(ctx)
                                if (direct != null) {
                                    openTreeLauncher.launch(direct)
                                } else {
                                    showTreeHandlerPicker(ctx)
                                }
                            }
                            1 -> showTreeHandlerPicker(ctx)
                            2 -> openTreeLauncher.launch(DriveTreePickerIntents.createDefaultTreeIntent())
                            3 -> {
                                val market = DriveTreePickerIntents.createGoogleFilesPlayIntent()
                                try {
                                    startActivity(market)
                                } catch (_: Exception) {
                                    startActivity(DriveTreePickerIntents.createGoogleFilesPlayWebIntent())
                                }
                            }
                        }
                    } catch (ex: Exception) {
                        Snackbar.make(binding.root, "Nem nyitható a mappaválasztó: ${ex.message}", Snackbar.LENGTH_LONG)
                            .show()
                    }
                }
                .show()
        }
        binding.clearDriveTreeBtn.setOnClickListener {
            releaseDriveTreePermissionIfHeld()
            sessionStore.clearDriveAccessTreeUri()
            refreshDriveUi()
            Snackbar.make(binding.root, R.string.drive_saf_cleared, Snackbar.LENGTH_SHORT).show()
        }
        refreshSessionUi()
        refreshDriveUi()
    }

    private fun showTreeHandlerPicker(ctx: Context) {
        val handlers = DriveTreePickerIntents.listTreeHandlers(ctx)
        if (handlers.isEmpty()) {
            Snackbar.make(binding.root, getString(R.string.drive_picker_no_handlers), Snackbar.LENGTH_LONG).show()
            return
        }
        val labels = handlers.map { h ->
            val base = h.label.toString().trim()
            if (base.isNotEmpty()) base else "${h.packageName}\n${h.className}"
        }.toTypedArray()
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.drive_picker_handlers_title)
            .setItems(labels) { _, which ->
                try {
                    val handler = handlers[which]
                    openTreeLauncher.launch(DriveTreePickerIntents.createOpenTreeIntent(handler))
                } catch (ex: Exception) {
                    Snackbar.make(binding.root, ex.message ?: "Hiba", Snackbar.LENGTH_LONG).show()
                }
            }
            .show()
    }

    private fun refreshSessionUi() {
        val loggedIn = sessionStore.token.isNotBlank()
        binding.sessionStatusLabel.text = if (loggedIn) {
            "Munkamenet: aktív · ${sessionStore.userName}"
        } else {
            "Munkamenet: nincs bejelentkezve"
        }
        binding.logoutBtn.isEnabled = loggedIn
        binding.loginBtn.isEnabled = true
    }

    private fun persistDriveTreeUri(uri: Uri?) {
        if (uri == null) return
        try {
            requireContext().contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            sessionStore.driveAccessTreeUri = uri.toString()
            refreshDriveUi()
            Snackbar.make(binding.root, "Drive hozzáférés mentve.", Snackbar.LENGTH_SHORT).show()
        } catch (ex: SecurityException) {
            Snackbar.make(binding.root, "Drive jogosultság nem menthető.", Snackbar.LENGTH_LONG).show()
        }
    }

    private fun refreshDriveUi() {
        val ctx = requireContext()
        val email = GoogleDriveSession.signedInEmail(ctx)
        val treeUri = sessionStore.driveAccessTreeUri
        val safName = treeUri.takeIf { it.isNotBlank() }?.let { uriStr ->
            try {
                DocumentFile.fromTreeUri(ctx, Uri.parse(uriStr))?.name
            } catch (_: Exception) {
                null
            }
        }
        binding.driveAccessStatusLabel.text = when {
            email != null && !safName.isNullOrBlank() ->
                getString(R.string.drive_access_status_google_saf_named, email, "SAF gyökér: $safName")
            email != null -> getString(R.string.drive_access_status_google, email)
            !safName.isNullOrBlank() -> getString(R.string.drive_access_status_ok) + "\nSAF gyökér: $safName"
            treeUri.isNotBlank() -> getString(R.string.drive_access_status_ok)
            else -> getString(R.string.drive_access_status_none)
        }
    }

    private fun login() {
        val name = binding.userNameInput.text?.toString()?.trim().orEmpty()
        if (name.isBlank()) {
            Snackbar.make(binding.root, "Add meg az alkalmazott nevét.", Snackbar.LENGTH_SHORT).show()
            return
        }
        sessionStore.userName = name
        Thread {
            try {
                val api = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { null }
                api.healthCheck()
                val session = api.login(name, sessionStore.deviceId.ifBlank {
                    android.provider.Settings.Secure.getString(
                        requireContext().contentResolver,
                        android.provider.Settings.Secure.ANDROID_ID
                    ) ?: "android-unknown"
                })
                sessionStore.token = session.token
                sessionStore.userId = session.userId
                sessionStore.deviceId = session.deviceId
                requireActivity().runOnUiThread {
                    refreshSessionUi()
                    Snackbar.make(binding.root, "Sikeres belépés.", Snackbar.LENGTH_SHORT).show()
                    (requireActivity() as AppCompatActivity)
                        .findViewById<MaterialToolbar>(R.id.topToolbar)?.title = getString(R.string.app_name)
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    Snackbar.make(binding.root, "Belépés sikertelen: ${e.message}", Snackbar.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun logout() {
        sessionStore.clearSession()
        refreshSessionUi()
        Snackbar.make(binding.root, "Kijelentkezve.", Snackbar.LENGTH_SHORT).show()
    }

    private fun releaseDriveTreePermissionIfHeld() {
        val uriString = sessionStore.driveAccessTreeUri
        if (uriString.isBlank()) return
        try {
            val uri = android.net.Uri.parse(uriString)
            requireContext().contentResolver.releasePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) { }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
