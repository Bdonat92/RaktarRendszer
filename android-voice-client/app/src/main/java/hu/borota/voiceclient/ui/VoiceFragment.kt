package hu.borota.voiceclient.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import hu.borota.voiceclient.AppViewModel
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.databinding.FragmentVoiceBinding
import hu.borota.voiceclient.voice.VoiceConversationHelper

class VoiceFragment : Fragment() {
    private var _binding: FragmentVoiceBinding? = null
    private val binding get() = _binding!!

    private val appViewModel: AppViewModel by activityViewModels()
    private lateinit var sessionStore: SessionStore
    private lateinit var voiceHelper: VoiceConversationHelper

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            voiceHelper.handleSpeechResult(result.data)
        }
    }

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceHelper.continueSpeechAfterPermission()
        } else {
            binding.voiceStatusLabel.text = "Állapot: mikrofon engedély szükséges a beszédhez."
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVoiceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sessionStore = SessionStore(requireContext())
        voiceHelper = VoiceConversationHelper(
            fragment = this,
            sessionStore = sessionStore,
            views = VoiceConversationHelper.VoiceConversationViews(
                movementSpinner = binding.conversationMovementSpinner,
                newConversationBtn = binding.newConversationBtn,
                conversationSpeechBtn = binding.conversationSpeechBtn,
                conversationConfirmBtn = binding.conversationConfirmBtn,
                conversationNoBtn = binding.conversationNoBtn,
                conversationRetryBtn = binding.conversationRetryBtn,
                conversationCancelBtn = binding.conversationCancelBtn,
                conversationManualInput = binding.conversationManualInput,
                conversationManualSendBtn = binding.conversationManualSendBtn,
                conversationHistoryContainer = binding.conversationHistoryContainer,
                conversationStateLabel = binding.conversationStateLabel,
                conversationRecognizedLabel = binding.conversationRecognizedLabel,
                conversationJobContextLabel = binding.conversationJobContextLabel,
                conversationQuickActions = binding.conversationQuickActions,
                voiceResultLabel = binding.voiceResultLabel,
                voiceRootScroll = binding.voiceRootScroll
            ),
            speechLauncher = speechLauncher,
            requestMicPermission = {
                micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
            },
            onStatus = { msg -> binding.voiceStatusLabel.text = msg },
            onVoiceItemCreated = { }
        )

        appViewModel.selectedJob.observe(viewLifecycleOwner) { job ->
            voiceHelper.bindJob(job)
        }

        voiceHelper.onViewCreated()
    }

    override fun onResume() {
        super.onResume()
        if (::voiceHelper.isInitialized) {
            voiceHelper.onResume()
        }
    }

    override fun onDestroyView() {
        if (::voiceHelper.isInitialized) {
            voiceHelper.onDestroyView()
        }
        _binding = null
        super.onDestroyView()
    }
}
