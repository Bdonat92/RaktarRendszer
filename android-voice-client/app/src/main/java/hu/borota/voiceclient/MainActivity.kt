package hu.borota.voiceclient

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupWithNavController
import hu.borota.voiceclient.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var appBarConfiguration: AppBarConfiguration
    private val topLevelDestinations = setOf(
        R.id.nav_dashboard,
        R.id.jobs_nav_graph,
        R.id.nav_voice,
        R.id.nav_review,
        R.id.nav_settings
    )
    val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val ss = SessionStore(this)
        if (ss.deviceId.isBlank()) {
            ss.deviceId = android.provider.Settings.Secure.getString(contentResolver, android.provider.Settings.Secure.ANDROID_ID)
                ?.takeIf { it.isNotBlank() } ?: "android-unknown"
        }

        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
        if (navHost == null) {
            android.util.Log.e("MainActivity", "NavHostFragment is null!")
            return
        }
        navController = navHost.navController

        appBarConfiguration = AppBarConfiguration(topLevelDestinations)
        binding.topToolbar.setupWithNavController(navController, appBarConfiguration)
        binding.bottomNavigation.setupWithNavController(navController)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.topToolbar.subtitle = when (destination.id) {
                R.id.nav_dashboard -> getString(R.string.title_dashboard)
                R.id.jobsListFragment -> getString(R.string.title_jobs)
                R.id.jobDetailFragment -> getString(R.string.title_job_detail)
                R.id.nav_inventory -> getString(R.string.title_inventory)
                R.id.nav_voice -> getString(R.string.title_voice)
                R.id.nav_review -> getString(R.string.title_review)
                R.id.nav_settings -> getString(R.string.title_settings)
                else -> null
            }
        }
    }


    override fun onSupportNavigateUp(): Boolean =
        navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
}

