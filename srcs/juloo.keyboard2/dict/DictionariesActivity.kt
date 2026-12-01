package juloo.keyboard2.dict

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import juloo.keyboard2.ui.dictionaries.DictionariesScreen
import juloo.keyboard2.ui.theme.Keyboard2Theme

class DictionariesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Keyboard2Theme {
                DictionariesScreen(onBack = { finish() })
            }
        }
    }
}
