package juloo.keyboard2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import juloo.keyboard2.ui.settings.SettingsRepository
import juloo.keyboard2.ui.settings.SettingsScreen
import juloo.keyboard2.ui.theme.Keyboard2Theme

class SettingsActivity : ComponentActivity() {
    private var repository: SettingsRepository? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Preferences live in device-protected storage, so they can usually be
        // read even during direct boot. If the storage is not available, avoid
        // crashing and leave the settings unchanged.
        val prefs = try {
            DirectBootAwarePreferences.get_shared_preferences(this)
        } catch (e: Exception) {
            finish()
            return
        }
        try {
            Config.migrate(prefs)
        } catch (e: Exception) {
            finish()
            return
        }

        enableEdgeToEdge()
        val repo = SettingsRepository(this)
        repository = repo
        val foldableDevice = FoldStateTracker.isFoldableDevice(this)
        setContent {
            Keyboard2Theme {
                SettingsScreen(repo = repo, foldableDevice = foldableDevice)
            }
        }
    }

    override fun onDestroy() {
        repository?.close()
        repository = null
        super.onDestroy()
    }
}
