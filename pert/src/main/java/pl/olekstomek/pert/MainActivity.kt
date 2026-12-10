package pl.olekstomek.pert

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.net.toUri
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pl.olekstomek.pert.ui.MainScreen
import pl.olekstomek.pert.ui.theme.PertTheme

class MainActivity : ComponentActivity() {

    // An explicit factory instead of the default reflective one: nothing for R8 to break in release builds.
    private val viewModel: MainViewModel by viewModels {
        viewModelFactory { initializer { MainViewModel(createSavedStateHandle()) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PertTheme {
                MainScreen(
                    viewModel = viewModel,
                    onShare = ::shareApp,
                    onOpenGitHub = { openUrl(GITHUB_URL) },
                    onOpenMoreApps = { openUrl(MORE_APPS_URL) },
                )
            }
        }
    }

    private fun shareApp() {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, getString(R.string.share_text))
        startActivity(Intent.createChooser(send, getString(R.string.share)))
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
            // No browser installed (e.g. some kiosk or work profiles). The old code crashed here.
            Toast.makeText(this, url, Toast.LENGTH_LONG).show()
        }
    }

    private companion object {
        const val GITHUB_URL = "https://github.com/olekstomek/PERT"
        const val MORE_APPS_URL = "https://play.google.com/store/apps/developer?id=nalesnik"
    }
}
