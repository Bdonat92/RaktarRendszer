package hu.borota.voiceclient.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.CandidateItem
import hu.borota.voiceclient.JobItem
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.VoiceConversationState
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Hangos párbeszéd állapotgép (korábbi MainActivity logikája), Fragmenthez kötve.
 */
class VoiceConversationHelper(
    private val fragment: Fragment,
    private val sessionStore: SessionStore,
    private val views: VoiceConversationViews,
    private val speechLauncher: ActivityResultLauncher<Intent>,
    private val requestMicPermission: () -> Unit,
    private val onStatus: (String) -> Unit,
    private val onVoiceItemCreated: () -> Unit
) {
    data class VoiceConversationViews(
        val movementSpinner: Spinner,
        val newConversationBtn: View,
        val conversationSpeechBtn: View,
        val conversationConfirmBtn: View,
        val conversationNoBtn: View,
        val conversationRetryBtn: View,
        val conversationCancelBtn: View,
        val conversationManualInput: android.widget.EditText,
        val conversationManualSendBtn: View,
        val conversationHistoryContainer: LinearLayout,
        val conversationStateLabel: TextView,
        val conversationRecognizedLabel: TextView,
        val conversationJobContextLabel: TextView,
        val conversationQuickActions: LinearLayout,
        val voiceResultLabel: TextView,
        val voiceRootScroll: ScrollView
    )

    private val executor = Executors.newSingleThreadExecutor()
    private var conversationId: Int? = null
    private var conversationStatus: String = ""
    private var conversationPendingField: String = ""
    private var conversationReadyForConfirmation = false
    private var conversationSpeechAlternatives: List<String> = emptyList()
    private var conversationSpeechConfidence: Float? = null
    private var lastAssistantBubbleText: String = ""
    private var activeChoiceCandidates: List<CandidateItem> = emptyList()
    private var activeChoiceField: String = ""
    private var lastChoiceDialogSignature: String = ""
    private var pendingAutoListenUtteranceId: String? = null

    private var latestConversationState: VoiceConversationState? = null

    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false

    private var selectedJob: JobItem? = null

    fun bindJob(job: JobItem?) {
        selectedJob = job
        refreshJobContext()
    }

    fun onViewCreated() {
        initTextToSpeech(fragment.requireContext())
        views.movementSpinner.adapter = ArrayAdapter(
            fragment.requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Automatikus", "KI", "VISSZA")
        )
        views.newConversationBtn.setOnClickListener {
            ensureConversation(startListening = false, manualText = null, clearFirst = true)
        }
        views.conversationSpeechBtn.setOnClickListener {
            ensureConversation(startListening = true, manualText = null, clearFirst = false)
        }
        views.conversationConfirmBtn.setOnClickListener {
            if (conversationPendingField == "add_more") {
                sendConversationText("igen", emptyList(), null)
            } else {
                confirmConversation()
            }
        }
        views.conversationNoBtn.setOnClickListener { sendConversationText("nem", emptyList(), null) }
        views.conversationRetryBtn.setOnClickListener { ensureMicPermissionAndStartSpeech() }
        views.conversationCancelBtn.setOnClickListener { cancelConversation() }
        views.conversationManualSendBtn.setOnClickListener { sendManualConversationInput() }
        refreshControls()
        refreshJobContext()
    }

    fun onDestroyView() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        executor.shutdownNow()
    }

    fun onResume() {
        refreshControls()
    }

    fun handleSpeechResult(data: Intent?) {
        val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        if (matches.isNullOrEmpty()) {
            updateStatus("Nem hallottam szöveget — próbáld újra, vagy írj be választ.")
            return
        }
        conversationSpeechAlternatives = matches
        conversationSpeechConfidence = data.getFloatArrayExtra(RecognizerIntent.EXTRA_CONFIDENCE_SCORES)?.firstOrNull()
        val spokenText = matches.first()
        val confText = conversationSpeechConfidence?.let { " (${(it * 100).toInt()}%)" } ?: ""
        updateStatus("Beszéd felismerve$confText")
        if (conversationId == null || isConversationTerminal()) {
            ensureConversation(startListening = false, manualText = spokenText, clearFirst = false)
        } else {
            appendConversationBubble(false, spokenText)
            sendConversationText(spokenText, conversationSpeechAlternatives, conversationSpeechConfidence)
        }
    }

    private fun initTextToSpeech(ctx: Context) {
        textToSpeech = TextToSpeech(ctx) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (!ttsReady) return@TextToSpeech
            val preferred = textToSpeech?.setLanguage(Locale("hu", "HU"))
            if (preferred == TextToSpeech.LANG_MISSING_DATA || preferred == TextToSpeech.LANG_NOT_SUPPORTED) {
                textToSpeech?.language = Locale.getDefault()
            }
            textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    if (utteranceId != null && utteranceId == pendingAutoListenUtteranceId) {
                        pendingAutoListenUtteranceId = null
                        fragment.requireActivity().runOnUiThread { maybeAutoListenAfterAssistant() }
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId != null && utteranceId == pendingAutoListenUtteranceId) {
                        pendingAutoListenUtteranceId = null
                        fragment.requireActivity().runOnUiThread { maybeAutoListenAfterAssistant() }
                    }
                }
            })
        }
    }

    private fun apiClient(): ApiClient =
        ApiClient(AppConfig.PUBLIC_API_BASE_URL) { sessionStore.token.ifBlank { null } }

    private fun hasSession(): Boolean = sessionStore.token.isNotBlank()

    private fun updateStatus(message: String) {
        fragment.requireActivity().runOnUiThread {
            onStatus(message)
        }
    }

    private fun ensureConversation(
        startListening: Boolean,
        manualText: String?,
        clearFirst: Boolean,
        speechAlternatives: List<String> = emptyList(),
        speechConfidence: Float? = null
    ) {
        if (!ensureSession()) return
        if (clearFirst) {
            resetConversationUi(clearHistory = true)
        }
        val currentId = conversationId
        if (currentId != null && !isConversationTerminal()) {
            if (manualText != null) {
                appendConversationBubble(false, manualText)
                sendConversationText(manualText, speechAlternatives, speechConfidence)
            } else if (startListening) {
                ensureMicPermissionAndStartSpeech()
            }
            return
        }

        runApi("Hangos párbeszéd indítása") {
            val state = apiClient().startVoiceConversation(
                movementType = selectedMovementType(),
                selectedJobId = selectedJob?.id,
                projectHint = selectedJob?.name.orEmpty(),
                deviceId = sessionStore.deviceId
            )
            fragment.requireActivity().runOnUiThread {
                resetConversationUi(clearHistory = true)
                applyConversationState(state, clearHistory = true)
                if (manualText != null) {
                    appendConversationBubble(false, manualText)
                    sendConversationText(manualText, speechAlternatives, speechConfidence)
                } else if (startListening) {
                    ensureMicPermissionAndStartSpeech()
                }
            }
        }
    }

    private fun sendManualConversationInput() {
        val text = views.conversationManualInput.text.toString().trim()
        if (text.isBlank()) {
            updateStatus("Nincs elküldhető válasz.")
            return
        }
        views.conversationManualInput.setText("")
        ensureConversation(startListening = false, manualText = text, clearFirst = false)
    }

    private fun sendConversationText(
        rawText: String,
        alternatives: List<String>,
        confidence: Float?,
        explicitChoiceType: String? = null,
        explicitChoiceId: Int? = null,
        explicitChoiceLabel: String? = null
    ) {
        val currentConversationId = conversationId ?: return
        if (!ensureSession()) return
        runApi("Hangos válasz feldolgozása") {
            val state = apiClient().sendVoiceConversationTurn(
                conversationId = currentConversationId,
                rawText = rawText,
                deviceId = sessionStore.deviceId,
                speechAlternatives = alternatives,
                speechConfidence = confidence,
                explicitChoiceType = explicitChoiceType,
                explicitChoiceId = explicitChoiceId,
                explicitChoiceLabel = explicitChoiceLabel
            )
            fragment.requireActivity().runOnUiThread {
                applyConversationState(state, clearHistory = false)
                if (state.createdVoiceItemId != null) {
                    onVoiceItemCreated()
                }
            }
        }
    }

    private fun confirmConversation() {
        val currentConversationId = conversationId ?: run {
            updateStatus("Nincs aktív beszélgetés.")
            return
        }
        runApi("Mozgás rögzítése") {
            val state = apiClient().confirmVoiceConversation(currentConversationId)
            fragment.requireActivity().runOnUiThread {
                applyConversationState(state, clearHistory = false)
                onVoiceItemCreated()
            }
        }
    }

    private fun cancelConversation() {
        val currentConversationId = conversationId ?: run {
            resetConversationUi(clearHistory = true)
            return
        }
        runApi("Hangos párbeszéd megszakítása") {
            val state = apiClient().cancelVoiceConversation(currentConversationId)
            fragment.requireActivity().runOnUiThread {
                applyConversationState(state, clearHistory = false)
            }
        }
    }

    private fun applyConversationState(state: VoiceConversationState, clearHistory: Boolean) {
        if (clearHistory) {
            views.conversationHistoryContainer.removeAllViews()
            lastAssistantBubbleText = ""
        }
        conversationStatus = state.status
        conversationPendingField = state.pendingField
        conversationReadyForConfirmation = state.readyForConfirmation
        conversationId = if (state.status == "CONFIRMED" || state.status == "CANCELLED") null else state.conversationId
        latestConversationState = state

        views.voiceResultLabel.text = state.assistantText.ifBlank { "Még nincs feldolgozott kérés." }
        views.conversationStateLabel.text = when (state.status) {
            "READY" -> "Állapot: megerősítésre kész"
            "CONFIRMED" -> "Állapot: sikeresen rögzítve"
            "CANCELLED" -> "Állapot: megszakítva"
            else -> if (state.pendingField == "add_more") "Állapot: további tétel?" else "Állapot: adatgyűjtés"
        }
        updateActiveChoiceState(state)
        views.conversationRecognizedLabel.text = formatConversationRecognized(state)
        refreshControls()
        refreshJobContext()

        val assistantText = state.assistantText.trim()
        if (assistantText.isNotBlank() && assistantText != lastAssistantBubbleText) {
            appendConversationBubble(true, assistantText)
            lastAssistantBubbleText = assistantText
            speakAssistantText(assistantText)
        }

        when (state.status) {
            "CONFIRMED" -> updateStatus("A hangos anyagmozgatás rögzítve.")
            "CANCELLED" -> updateStatus("A hangos anyagmozgatás megszakítva.")
            else -> updateStatus("AI kérdez vagy pontosít.")
        }

        showChoicePopupIfNeeded()
        refreshQuickActions(state)
    }

    private fun formatConversationRecognized(state: VoiceConversationState): String {
        val lines = mutableListOf<String>()
        if (state.recognized.movementType.isNotBlank()) {
            lines += "Mozgás: ${state.recognized.movementType}"
        }
        if (state.recognized.productName.isNotBlank()) {
            lines += "Termék: ${state.recognized.productName}"
        } else if (state.productChoices.isNotEmpty()) {
            lines += "Termék jelöltek: ${state.productChoices.joinToString(", ") { it.title }}"
        }
        if (state.recognized.qty != null) {
            lines += "Mennyiség: ${formatQty(state.recognized.qty)} ${state.recognized.unit.ifBlank { "-" }}"
        }
        if (state.recognized.jobName.isNotBlank()) {
            lines += "Projekt: ${state.recognized.jobName}"
        } else if (state.jobChoices.isNotEmpty()) {
            lines += "Projekt jelöltek: ${state.jobChoices.joinToString(", ") { it.title }}"
        }
        if (state.missingFields.isNotEmpty()) {
            lines += "Hiányzó mezők: ${state.missingFields.joinToString(", ")}"
        }
        if (state.createdVoiceItemId != null) {
            lines += "AI tétel ID: ${state.createdVoiceItemId}"
        }
        return if (lines.isEmpty()) "Még nincs felismert adat." else lines.joinToString("\n")
    }

    private fun refreshJobContext() {
        views.conversationJobContextLabel.text = selectedJob?.let {
            "Aktuális munka: ${it.name}"
        } ?: "Aktuális munka: nincs kiválasztva"
    }

    private fun refreshControls() {
        val activeConversation = conversationId != null && !isConversationTerminal()
        val yesNoMode = conversationPendingField == "add_more"
        views.conversationConfirmBtn.isEnabled =
            hasSession() && (conversationReadyForConfirmation || (activeConversation && yesNoMode))
        views.conversationNoBtn.isEnabled = hasSession() && activeConversation
        views.conversationRetryBtn.isEnabled = hasSession() && activeConversation
        views.conversationCancelBtn.isEnabled = hasSession() && activeConversation
        (views.conversationConfirmBtn as TextView).text =
            if (yesNoMode) "Igen" else "Igen / rögzítés"
        (views.conversationSpeechBtn as TextView).text = when {
            !hasSession() -> "Jelentkezz be a használathoz"
            !activeConversation -> "Indítás és beszéd"
            yesNoMode || conversationReadyForConfirmation -> "Mondd: igen vagy nem"
            else -> "Válaszolj"
        }
    }

    private fun resetConversationUi(clearHistory: Boolean) {
        conversationId = null
        conversationStatus = ""
        conversationPendingField = ""
        conversationReadyForConfirmation = false
        conversationSpeechAlternatives = emptyList()
        conversationSpeechConfidence = null
        lastAssistantBubbleText = ""
        activeChoiceCandidates = emptyList()
        activeChoiceField = ""
        lastChoiceDialogSignature = ""
        views.voiceResultLabel.text = "Még nincs feldolgozott kérés."
        views.conversationRecognizedLabel.text = "Még nincs aktív hangos párbeszéd."
        views.conversationStateLabel.text = "Állapot: még nincs aktív hangos párbeszéd"
        views.conversationManualInput.setText("")
        latestConversationState = null
        if (clearHistory) {
            views.conversationHistoryContainer.removeAllViews()
        }
        views.conversationQuickActions.removeAllViews()
        views.conversationQuickActions.visibility = View.GONE
        refreshControls()
    }

    private fun selectedMovementType(): String? {
        return when (views.movementSpinner.selectedItem?.toString().orEmpty()) {
            "KI", "VISSZA" -> views.movementSpinner.selectedItem.toString()
            else -> null
        }
    }

    private fun isConversationTerminal(): Boolean =
        conversationStatus == "CONFIRMED" || conversationStatus == "CANCELLED"

    private fun appendConversationBubble(isAssistant: Boolean, text: String) {
        val ctx = fragment.requireContext()
        val card = MaterialCardView(ctx).apply {
            radius = 18f
            cardElevation = 2f
            useCompatPadding = true
            setCardBackgroundColor(if (isAssistant) 0xFFFFFFFF.toInt() else 0xFFE5EEFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                (fragment.resources.displayMetrics.widthPixels * 0.85f).toInt(),
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = if (isAssistant) Gravity.START else Gravity.END
                bottomMargin = 10.dp(ctx)
            }
        }
        val bubble = TextView(ctx).apply {
            this.text = text
            setPadding(16.dp(ctx), 14.dp(ctx), 16.dp(ctx), 14.dp(ctx))
            setTextColor(0xFF162033.toInt())
        }
        card.addView(bubble)
        views.conversationHistoryContainer.addView(card)
        views.voiceRootScroll.post { views.voiceRootScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun speakAssistantText(text: String) {
        if (text.isBlank()) return
        val shouldAutoListen = shouldAutoListenAfterAssistant()
        if (!ttsReady) {
            if (shouldAutoListen) maybeAutoListenAfterAssistant()
            return
        }
        val utteranceId = "voice-conversation-${System.currentTimeMillis()}"
        pendingAutoListenUtteranceId = if (shouldAutoListen) utteranceId else null
        textToSpeech?.speak(speechFriendlyAssistantText(text), TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun speechFriendlyAssistantText(text: String): String =
        text.replace(Regex("\\bdb\\b", RegexOption.IGNORE_CASE), "darab")

    private fun shouldAutoListenAfterAssistant(): Boolean {
        val st = latestConversationState
        val blockAutoForUnitButtons = st != null && st.pendingField == "unit" && st.allowedUnits.isNotEmpty()
        return hasSession() &&
            fragment.isResumed &&
            fragment.isVisible &&
            activeChoiceCandidates.isEmpty() &&
            conversationId != null &&
            !isConversationTerminal() &&
            !blockAutoForUnitButtons
    }

    private fun maybeAutoListenAfterAssistant() {
        if (!shouldAutoListenAfterAssistant()) return
        ensureMicPermissionAndStartSpeech()
    }

    private fun ensureSession(): Boolean {
        if (hasSession()) return true
        updateStatus("Előbb jelentkezz be.")
        return false
    }

    private fun runApi(actionLabel: String, task: () -> Unit) {
        updateStatus("$actionLabel...")
        executor.execute {
            try {
                task()
            } catch (ex: Exception) {
                updateStatus("$actionLabel sikertelen: ${friendlyErrorMessage(ex)}")
            }
        }
    }

    private fun friendlyErrorMessage(ex: Exception): String {
        val raw = ex.message.orEmpty()
        return when {
            raw.contains("Connection refused", ignoreCase = true) ||
                raw.contains("failed to connect", ignoreCase = true) ->
                "nem érhető el a borotakft.hu háttérszerver."
            raw.contains("UnknownHost", ignoreCase = true) ||
                raw.contains("No address associated", ignoreCase = true) ->
                "a publikus API domainje nem található."
            raw.contains("401") || raw.contains("Ervenytelen", ignoreCase = true) ->
                "hitelesítési hiba. Jelentkezz be újra."
            raw.contains("404") ->
                "a publikus mobil API végpont nem található."
            else -> raw.ifBlank { "ismeretlen hiba" }
        }
    }

    private fun ensureMicPermissionAndStartSpeech() {
        pendingAutoListenUtteranceId = null
        textToSpeech?.stop()
        val ctx = fragment.requireContext()
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startSpeech()
        } else {
            requestMicPermission()
        }
    }

    fun continueSpeechAfterPermission() {
        if (ContextCompat.checkSelfPermission(fragment.requireContext(), Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startSpeech()
        }
    }

    private fun startSpeech() {
        val prompt = when {
            conversationReadyForConfirmation -> "Mondd, hogy igen vagy nem"
            conversationId == null -> "Mondd el az anyagmozgatást"
            else -> "Válaszolj a kérdésre"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("hu", "HU"))
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        }
        speechLauncher.launch(intent)
    }

    private fun updateActiveChoiceState(state: VoiceConversationState) {
        val nextField = when (state.pendingField) {
            "termek_id" -> "product"
            "munka_id" -> "job"
            else -> when {
                state.productChoices.isNotEmpty() && state.jobChoices.isEmpty() -> "product"
                state.jobChoices.isNotEmpty() && state.productChoices.isEmpty() -> "job"
                else -> ""
            }
        }
        val nextChoices = when (nextField) {
            "product" -> state.productChoices
            "job" -> state.jobChoices
            else -> emptyList()
        }
        activeChoiceCandidates = nextChoices
        activeChoiceField = nextField
        if (nextChoices.isEmpty()) {
            lastChoiceDialogSignature = ""
        }
    }

    private fun showChoicePopupIfNeeded() {
        if (!fragment.isResumed || !fragment.isVisible || activeChoiceCandidates.isEmpty() || conversationId == null || isConversationTerminal()) {
            return
        }
        val signature = buildChoiceDialogSignature(activeChoiceCandidates, activeChoiceField)
        if (signature == lastChoiceDialogSignature) return
        lastChoiceDialogSignature = signature
        val title = if (activeChoiceField == "product") "Válassz terméket" else "Válassz projektet"
        val labels = activeChoiceCandidates.mapIndexed { index, item ->
            "${index + 1}. ${item.title}\n${item.subtitle}"
        }.toTypedArray()
        AlertDialog.Builder(fragment.requireContext())
            .setTitle(title)
            .setItems(labels) { _, which ->
                val chosen = activeChoiceCandidates.getOrNull(which) ?: return@setItems
                appendConversationBubble(false, chosen.title)
                sendConversationText(
                    rawText = "",
                    alternatives = emptyList(),
                    confidence = null,
                    explicitChoiceType = activeChoiceField,
                    explicitChoiceId = chosen.id,
                    explicitChoiceLabel = chosen.title
                )
                lastChoiceDialogSignature = ""
            }
            .setNegativeButton("Mégsem") { _, _ -> handleChoicePopupCancel() }
            .show()
    }

    private fun handleChoicePopupCancel() {
        val retryPrompt = when (activeChoiceField) {
            "product" -> "Rendben, mondd újra a termék nevét."
            "job" -> "Rendben, mondd újra a projekt nevét."
            else -> "Rendben, mondd újra."
        }
        activeChoiceCandidates = emptyList()
        activeChoiceField = ""
        lastChoiceDialogSignature = ""
        appendConversationBubble(true, retryPrompt)
        lastAssistantBubbleText = retryPrompt
        views.voiceResultLabel.text = retryPrompt
        updateStatus("Mondd újra a választott adatot.")
        speakAssistantText(retryPrompt)
        latestConversationState?.let { refreshQuickActions(it) }
    }

    private fun refreshQuickActions(state: VoiceConversationState) {
        if (!fragment.isAdded) return
        val row = views.conversationQuickActions
        row.removeAllViews()
        if (conversationId == null || isConversationTerminal()) {
            row.visibility = View.GONE
            return
        }
        val pending = state.pendingField.ifBlank { conversationPendingField }
        val ctx = fragment.requireContext()
        var any = false
        if (pending == "unit" && state.allowedUnits.isNotEmpty()) {
            any = true
            for (u in state.allowedUnits) {
                val btn = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
                btn.text = u
                btn.setOnClickListener {
                    sendConversationText(u, emptyList(), null)
                }
                row.addView(
                    btn,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = 8.dp(ctx) }
                )
            }
        }
        if (pending == "termek_id") {
            any = true
            val btn = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            btn.text = "Termék keresése…"
            btn.setOnClickListener { openProductSearchDialog() }
            row.addView(
                btn,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
        row.visibility = if (any) View.VISIBLE else View.GONE
    }

    private fun openProductSearchDialog() {
        val ctx = fragment.requireContext()
        val input = android.widget.EditText(ctx).apply {
            hint = "Termék név részlet"
        }
        AlertDialog.Builder(ctx)
            .setTitle("Termék keresése")
            .setView(input)
            .setPositiveButton("Keresés") { _, _ ->
                val q = input.text?.toString()?.trim().orEmpty()
                if (q.isBlank()) {
                    updateStatus("Adj meg keresőt.")
                    return@setPositiveButton
                }
                runApi("Termék keresés") {
                    val list = apiClient().searchProducts(q)
                    fragment.requireActivity().runOnUiThread {
                        if (list.isEmpty()) {
                            updateStatus("Nincs találat: $q")
                            return@runOnUiThread
                        }
                        val labels = list.map { "${it.title}\n${it.subtitle}" }.toTypedArray()
                        AlertDialog.Builder(ctx)
                            .setTitle("Válassz terméket")
                            .setItems(labels) { _, which ->
                                val chosen = list[which]
                                appendConversationBubble(false, chosen.title)
                                sendConversationText(
                                    rawText = chosen.title,
                                    alternatives = listOf(chosen.title),
                                    confidence = null,
                                    explicitChoiceType = "product",
                                    explicitChoiceId = chosen.id,
                                    explicitChoiceLabel = chosen.title
                                )
                            }
                            .setNegativeButton("Mégsem", null)
                            .show()
                    }
                }
            }
            .setNegativeButton("Mégsem", null)
            .show()
    }

    private fun buildChoiceDialogSignature(candidates: List<CandidateItem>, field: String): String =
        buildString {
            append(field)
            candidates.forEach {
                append('|')
                append(it.id)
                append(':')
                append(it.title)
            }
        }

    private fun formatQty(value: Double): String =
        if (value == value.toInt().toDouble()) value.toInt().toString()
        else String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')

    private fun Int.dp(ctx: Context): Int = (this * ctx.resources.displayMetrics.density).toInt()
}
