package juloo.keyboard2

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import juloo.keyboard2.dict.DictionariesActivity
import juloo.keyboard2.ui.launcher.LauncherScreen
import juloo.keyboard2.ui.theme.Keyboard2Theme

class LauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Keyboard2Theme {
                LauncherScreen(
                    onOpenSettings = {
                        startActivity(
                            Intent(this, SettingsActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    onEnableKeyboard = {
                        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                    onSelectKeyboard = {
                        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                            .showInputMethodPicker()
                    },
                    onDictionaries = {
                        startActivity(Intent(this, DictionariesActivity::class.java))
                    },
                )
            }
        }
    }
}
