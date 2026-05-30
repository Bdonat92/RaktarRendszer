package hu.borota.voiceclient.ui

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.CandidateItem
import hu.borota.voiceclient.R
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.VoiceQueueItem
import hu.borota.voiceclient.databinding.FragmentReviewBinding
import java.util.concurrent.Executors

class ReviewFragment : Fragment() {
    private var _binding: FragmentReviewBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionStore: SessionStore
    private val executor = Executors.newSingleThreadExecutor()

    private var reviewItems: List<VoiceQueueItem> = emptyList()
    private var selectedReviewItem: VoiceQueueItem? = null
    private var selectedReviewProduct: CandidateItem? = null
    private var selectedReviewJob: CandidateItem? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentReviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sessionStore = SessionStore(requireContext())
        binding.reviewRefreshBtn.setOnClickListener { loadPending() }
        binding.reviewChooseProductBtn.setOnClickListener { chooseProduct() }
        binding.reviewChooseJobBtn.setOnClickListener { chooseJob() }
        binding.reviewApproveBtn.setOnClickListener { approve() }
        binding.reviewRejectBtn.setOnClickListener { reject() }
        if (sessionStore.token.isNotBlank()) loadPending()
    }

    private fun api(): ApiClient = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { sessionStore.token.ifBlank { null } }

    private fun loadPending() {
        if (sessionStore.token.isBlank()) return
        executor.execute {
            try {
                val list = api().getPendingVoiceItems()
                requireActivity().runOnUiThread {
                    reviewItems = list
                    renderList(list)
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    Snackbar.make(binding.root, "Lista hiba: ${e.message}", Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun renderList(items: List<VoiceQueueItem>) {
        binding.reviewListContainer.removeAllViews()
        if (items.isEmpty()) {
            binding.reviewListContainer.addView(TextView(requireContext()).apply {
                text = "Nincs függő tétel."
                setTextColor(requireContext().getColor(R.color.on_surface_variant))
            })
            return
        }
        val pad = (12 * resources.displayMetrics.density).toInt()
        items.forEach { item ->
            val card = MaterialCardView(requireContext()).apply {
                radius = 18f
                cardElevation = 2f
                useCompatPadding = true
                setOnClickListener { select(item) }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = pad }
            }
            val box = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(pad + 6, pad + 6, pad + 6, pad + 6)
            }
            box.addView(TextView(requireContext()).apply {
                text = item.rawText
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(requireContext().getColor(R.color.on_surface))
            })
            box.addView(TextView(requireContext()).apply {
                text = "${item.movementType} · ${item.qty} ${item.unit}"
                textSize = 13f
                setTextColor(requireContext().getColor(R.color.on_surface_variant))
            })
            card.addView(box)
            binding.reviewListContainer.addView(card)
        }
    }

    private fun select(item: VoiceQueueItem) {
        selectedReviewItem = item
        selectedReviewProduct = item.matchedProductId?.let { CandidateItem(it, item.matchedProductName, "") }
        selectedReviewJob = item.matchedJobId?.let { CandidateItem(it, item.matchedJobName, "") }
        binding.reviewSelectedTitleLabel.text = "Tétel #${item.id}"
        binding.reviewSelectedRawLabel.text = item.rawText
        binding.reviewProductSearchInput.setText(item.extractedProductPhrase.ifBlank { item.matchedProductName })
        binding.reviewJobSearchInput.setText(item.extractedProjectPhrase.ifBlank { item.matchedJobName })
        binding.reviewProductResultLabel.text = "Termék: ${selectedReviewProduct?.title ?: "—"}"
        binding.reviewJobResultLabel.text = "Munka: ${selectedReviewJob?.title ?: "—"}"
        binding.reviewQtyInput.setText(item.qty.toString())
        binding.reviewUnitInput.setText(item.unit)
        binding.reviewNoteInput.setText("")
    }

    private fun chooseProduct() {
        val q = binding.reviewProductSearchInput.text?.toString()?.trim()
            .orEmpty()
            .ifBlank { selectedReviewItem?.extractedProductPhrase.orEmpty() }
        if (q.isBlank()) {
            Snackbar.make(binding.root, "Adj meg termék keresőt.", Snackbar.LENGTH_SHORT).show()
            return
        }
        executor.execute {
            try {
                val c = api().searchProducts(q)
                requireActivity().runOnUiThread { showPick("Termék", c) { selectedReviewProduct = it; binding.reviewProductResultLabel.text = "Termék: ${it.title}" } }
            } catch (e: Exception) {
                requireActivity().runOnUiThread { Snackbar.make(binding.root, "${e.message}", Snackbar.LENGTH_LONG).show() }
            }
        }
    }

    private fun chooseJob() {
        val q = binding.reviewJobSearchInput.text?.toString()?.trim()
            .orEmpty()
            .ifBlank { selectedReviewItem?.extractedProjectPhrase.orEmpty() }
        if (q.isBlank()) {
            Snackbar.make(binding.root, "Adj meg munka keresőt.", Snackbar.LENGTH_SHORT).show()
            return
        }
        executor.execute {
            try {
                val c = api().searchJobs(q)
                requireActivity().runOnUiThread { showPick("Munka", c) { selectedReviewJob = it; binding.reviewJobResultLabel.text = "Munka: ${it.title}" } }
            } catch (e: Exception) {
                requireActivity().runOnUiThread { Snackbar.make(binding.root, "${e.message}", Snackbar.LENGTH_LONG).show() }
            }
        }
    }

    private fun showPick(title: String, candidates: List<CandidateItem>, onPick: (CandidateItem) -> Unit) {
        if (candidates.isEmpty()) {
            Snackbar.make(binding.root, "Nincs találat.", Snackbar.LENGTH_SHORT).show()
            return
        }
        val labels = candidates.map { "${it.title}\n${it.subtitle}" }.toTypedArray()
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setItems(labels) { _, which -> onPick(candidates[which]) }
            .show()
    }

    private fun approve() {
        val item = selectedReviewItem ?: run {
            Snackbar.make(binding.root, "Válassz tételt.", Snackbar.LENGTH_SHORT).show()
            return
        }
        val product = selectedReviewProduct ?: run {
            Snackbar.make(binding.root, "Válassz terméket.", Snackbar.LENGTH_SHORT).show()
            return
        }
        val job = selectedReviewJob ?: run {
            Snackbar.make(binding.root, "Válassz munkát.", Snackbar.LENGTH_SHORT).show()
            return
        }
        val qty = binding.reviewQtyInput.text?.toString()?.trim()?.toDoubleOrNull()
        if (qty == null || qty <= 0) {
            Snackbar.make(binding.root, "Érvényes mennyiség kell.", Snackbar.LENGTH_SHORT).show()
            return
        }
        val unit = binding.reviewUnitInput.text?.toString()?.trim().orEmpty()
        if (unit.isBlank()) {
            Snackbar.make(binding.root, "Egység megadása kötelező.", Snackbar.LENGTH_SHORT).show()
            return
        }
        executor.execute {
            try {
                val ok = api().approveVoiceItem(
                    itemId = item.id,
                    reviewProductId = product.id,
                    reviewJobId = job.id,
                    reviewQty = qty,
                    reviewUnit = unit,
                    note = binding.reviewNoteInput.text?.toString()?.trim().orEmpty()
                )
                requireActivity().runOnUiThread {
                    Snackbar.make(binding.root, if (ok) "Elfogadva." else "Sikertelen.", Snackbar.LENGTH_SHORT).show()
                    if (ok) loadPending()
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread { Snackbar.make(binding.root, "${e.message}", Snackbar.LENGTH_LONG).show() }
            }
        }
    }

    private fun reject() {
        val item = selectedReviewItem ?: run {
            Snackbar.make(binding.root, "Válassz tételt.", Snackbar.LENGTH_SHORT).show()
            return
        }
        executor.execute {
            try {
                val ok = api().rejectVoiceItem(item.id, binding.reviewNoteInput.text?.toString()?.trim().orEmpty())
                requireActivity().runOnUiThread {
                    Snackbar.make(binding.root, if (ok) "Elutasítva." else "Sikertelen.", Snackbar.LENGTH_SHORT).show()
                    if (ok) loadPending()
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread { Snackbar.make(binding.root, "${e.message}", Snackbar.LENGTH_LONG).show() }
            }
        }
    }

    override fun onDestroyView() {
        executor.shutdownNow()
        _binding = null
        super.onDestroyView()
    }
}
