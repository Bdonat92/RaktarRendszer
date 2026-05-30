package hu.borota.voiceclient

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class AppViewModel : ViewModel() {
    private val _selectedJob = MutableLiveData<JobItem?>(null)
    val selectedJob: LiveData<JobItem?> = _selectedJob

    fun selectJob(job: JobItem?) {
        _selectedJob.value = job
    }
}
