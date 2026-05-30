package hu.borota.voiceclient.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.JobPhotoItem
import hu.borota.voiceclient.JobPhotoViewerActivity
import hu.borota.voiceclient.R
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.databinding.FragmentJobPhotosBinding
import hu.borota.voiceclient.databinding.ItemJobPhotoBinding
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executors

class JobPhotosFragment : Fragment() {
    private var _binding: FragmentJobPhotosBinding? = null
    private val binding get() = _binding!!
    private val jobId: Int by lazy { requireArguments().getInt("jobId") }
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var sessionStore: SessionStore
    private lateinit var adapter: JobPhotoGridAdapter
    private var cameraUri: Uri? = null

    private val pickGallery = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { promptCaptionAndUpload(it) }
    }

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) cameraUri?.let { promptCaptionAndUpload(it) }
    }

    private val requestPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) pendingAction?.invoke()
        else Toast.makeText(requireContext(), R.string.job_photos_permission_denied, Toast.LENGTH_LONG).show()
        pendingAction = null
    }

    private var pendingAction: (() -> Unit)? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentJobPhotosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sessionStore = SessionStore(requireContext())
        adapter = JobPhotoGridAdapter(sessionStore) { photo ->
            startActivity(
                JobPhotoViewerActivity.intent(requireContext(), jobId, photo.id, photo.caption)
            )
        }
        binding.photosRecycler.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.photosRecycler.adapter = adapter
        binding.photosAddFab.setOnClickListener { showAddMenu() }
        loadPhotos()
    }

    override fun onResume() {
        super.onResume()
        loadPhotos()
    }

    private fun api(): ApiClient = ApiClient(AppConfig.PUBLIC_API_BASE_URL) {
        sessionStore.token.ifBlank { null }
    }

    private fun showAddMenu() {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.job_photos_add)
            .setItems(arrayOf(getString(R.string.job_photos_camera), getString(R.string.job_photos_gallery))) { _, which ->
                when (which) {
                    0 -> runWithMediaPermissions { launchCamera() }
                    1 -> runWithMediaPermissions { pickGallery.launch("image/*") }
                }
            }
            .show()
    }

    private fun runWithMediaPermissions(action: () -> Unit) {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.CAMERA)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_MEDIA_IMAGES)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed.add(Manifest.permission.READ_MEDIA_IMAGES)
            }
        } else if (Build.VERSION.SDK_INT <= 32) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
        if (needed.isEmpty()) {
            action()
        } else {
            pendingAction = action
            requestPermissions.launch(needed.toTypedArray())
        }
    }

    private fun launchCamera() {
        val dir = File(requireContext().cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            file
        )
        cameraUri = uri
        takePicture.launch(uri)
    }

    private fun promptCaptionAndUpload(uri: Uri) {
        val input = EditText(requireContext()).apply {
            hint = getString(R.string.job_photos_caption_hint)
            minLines = 2
        }
        val pad = (16 * resources.displayMetrics.density).toInt()
        input.setPadding(pad, pad, pad, pad)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.job_photos_caption_dialog_title)
            .setView(input)
            .setPositiveButton(R.string.job_photos_upload_confirm) { _, _ ->
                uploadFromUri(uri, input.text?.toString().orEmpty().trim())
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun uploadFromUri(uri: Uri, caption: String) {
        binding.photosStatusText.text = getString(R.string.job_photos_uploading)
        executor.execute {
            try {
                val bytes = compressImage(uri) ?: throw IllegalStateException("Kép olvasása sikertelen")
                api().uploadJobPhoto(jobId, bytes, caption)
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), R.string.job_photos_upload_ok, Toast.LENGTH_SHORT).show()
                    loadPhotos()
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    binding.photosStatusText.text = getString(R.string.job_photos_upload_error, e.message ?: "")
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.job_photos_upload_error, e.message ?: ""),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun compressImage(uri: Uri): ByteArray? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        requireContext().contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
        var sample = 1
        while (opts.outWidth / sample > 1920 || opts.outHeight / sample > 1920) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = requireContext().contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        if (!bitmap.isRecycled) bitmap.recycle()
        return out.toByteArray()
    }

    private fun loadPhotos() {
        binding.photosStatusText.text = getString(R.string.job_photos_loading)
        executor.execute {
            try {
                val items = api().getJobPhotos(jobId)
                requireActivity().runOnUiThread { render(items) }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    binding.photosStatusText.text = getString(R.string.job_photos_load_error)
                    binding.photosEmptyText.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun render(items: List<JobPhotoItem>) {
        adapter.submit(jobId, items)
        binding.photosEmptyText.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        binding.photosStatusText.text = getString(R.string.job_photos_count, items.size)
    }

    override fun onDestroyView() {
        executor.shutdownNow()
        _binding = null
        super.onDestroyView()
    }

    private class JobPhotoGridAdapter(
        private val sessionStore: SessionStore,
        private val onOpen: (JobPhotoItem) -> Unit
    ) : RecyclerView.Adapter<JobPhotoGridAdapter.Holder>() {
        private val executor = Executors.newFixedThreadPool(2)
        private var jobId = 0
        private var items: List<JobPhotoItem> = emptyList()

        fun submit(jobId: Int, list: List<JobPhotoItem>) {
            this.jobId = jobId
            items = list
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemJobPhotoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return Holder(binding)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            holder.bind(items[position], jobId, sessionStore, executor, onOpen)
        }

        class Holder(private val binding: ItemJobPhotoBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(
                item: JobPhotoItem,
                jobId: Int,
                session: SessionStore,
                executor: java.util.concurrent.ExecutorService,
                onOpen: (JobPhotoItem) -> Unit
            ) {
                binding.photoCaption.text = item.caption.ifBlank { binding.root.context.getString(R.string.job_photos_no_caption) }
                binding.photoThumb.setImageDrawable(null)
                binding.photoThumb.tag = item.id
                executor.execute {
                    try {
                        val api = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { session.token.ifBlank { null } }
                        val bytes = api.downloadJobPhotoImage(jobId, item.id)
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@execute
                        binding.photoThumb.post {
                            if (binding.photoThumb.tag == item.id) {
                                binding.photoThumb.setImageBitmap(bmp)
                            }
                        }
                    } catch (_: Exception) { }
                }
                binding.root.setOnClickListener { onOpen(item) }
            }
        }
    }
}
