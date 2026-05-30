package hu.borota.voiceclient

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import hu.borota.voiceclient.databinding.ActivityJobPhotoViewerBinding
import java.util.concurrent.Executors

class JobPhotoViewerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityJobPhotoViewerBinding
    private lateinit var sessionStore: SessionStore
    private val executor = Executors.newSingleThreadExecutor()

    private val jobId: Int by lazy { intent.getIntExtra(EXTRA_JOB_ID, 0) }
    private val photoId: Int by lazy { intent.getIntExtra(EXTRA_PHOTO_ID, 0) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityJobPhotoViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        sessionStore = SessionStore(this)

        binding.photoViewerToolbar.setNavigationOnClickListener { finish() }
        binding.photoCaptionInput.setText(intent.getStringExtra(EXTRA_CAPTION).orEmpty())

        binding.photoSaveCaptionBtn.setOnClickListener { saveCaption() }
        loadImage()
    }

    private fun api(): ApiClient = ApiClient(AppConfig.PUBLIC_API_BASE_URL) {
        sessionStore.token.ifBlank { null }
    }

    private fun loadImage() {
        binding.photoViewerImage.visibility = View.INVISIBLE
        executor.execute {
            try {
                val bytes = api().downloadJobPhotoImage(jobId, photoId)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                runOnUiThread {
                    binding.photoViewerImage.setImageBitmap(bmp)
                    binding.photoViewerImage.visibility = View.VISIBLE
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, R.string.job_photos_load_error, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun saveCaption() {
        val caption = binding.photoCaptionInput.text?.toString().orEmpty()
        binding.photoSaveCaptionBtn.isEnabled = false
        executor.execute {
            try {
                api().updateJobPhotoCaption(jobId, photoId, caption)
                runOnUiThread {
                    Toast.makeText(this, R.string.job_photos_save_ok, Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                    finish()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.photoSaveCaptionBtn.isEnabled = true
                    Toast.makeText(this, R.string.job_photos_save_error, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_JOB_ID = "job_id"
        private const val EXTRA_PHOTO_ID = "photo_id"
        private const val EXTRA_CAPTION = "caption"

        fun intent(context: Context, jobId: Int, photoId: Int, caption: String): Intent =
            Intent(context, JobPhotoViewerActivity::class.java)
                .putExtra(EXTRA_JOB_ID, jobId)
                .putExtra(EXTRA_PHOTO_ID, photoId)
                .putExtra(EXTRA_CAPTION, caption)
    }
}
