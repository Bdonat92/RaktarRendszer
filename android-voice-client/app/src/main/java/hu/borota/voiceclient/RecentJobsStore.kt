package hu.borota.voiceclient

import android.content.Context

/** Utolsó 3 megnyitott munka (legutóbbi elöl). */
class RecentJobsStore(context: Context) {
    private val prefs = context.getSharedPreferences("borota_voice_client", Context.MODE_PRIVATE)

    fun getRecentJobIds(): List<Int> =
        prefs.getString(KEY, "").orEmpty()
            .split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it > 0 }
            .take(MAX)

    fun recordOpened(jobId: Int) {
        if (jobId <= 0) return
        val updated = (listOf(jobId) + getRecentJobIds().filter { it != jobId }).take(MAX)
        prefs.edit().putString(KEY, updated.joinToString(",")).apply()
    }

    fun pickRecentJobs(allJobs: List<JobItem>): List<JobItem> {
        val byId = allJobs.associateBy { it.id }
        return getRecentJobIds().mapNotNull { byId[it] }
    }

    companion object {
        private const val KEY = "recent_job_ids"
        private const val MAX = 3
    }
}
