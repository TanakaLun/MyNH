package io.tl.mynhentai

import android.Manifest
import android.animation.ValueAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.doOnPreDraw
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import io.tl.mynhentai.ui.components.DownloadService
import io.tl.mynhentai.ui.navigation.MainNavGraph
import io.tl.mynhentai.ui.theme.MyNHentaiTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _: Boolean -> }

    var pendingDeepLink: String? by mutableStateOf(null)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.Theme_MyNHentai)
        enableEdgeToEdge()
        configureSplashScreen(savedInstanceState)
        handleIntent(intent)
        setContent {
            MyNHentaiTheme {
                MainNavGraph(
                    initialDeepLink = pendingDeepLink,
                    onDeepLinkConsumed = { pendingDeepLink = null }
                )
            }
        }
    }

    private fun configureSplashScreen(savedInstanceState: Bundle?) {
        if (savedInstanceState != null) {
            // Keep the platform's default dismissal on restored activities, and wait
            // for their first frame before requesting permission.
            window.decorView.doOnPreDraw {
                window.decorView.post { requestNotificationPermissionWhenResumed() }
            }
            return
        }

        // The platform calls this when the first application frame is ready. Never hold
        // the splash for network data or add a minimum display duration.
        splashScreen.setOnExitAnimationListener { splash ->
            fun finishSplash() {
                splash.remove()
                requestNotificationPermissionWhenResumed()
            }

            if (ValueAnimator.areAnimatorsEnabled()) {
                splash.animate()
                    .alpha(0f)
                    .setDuration(200L)
                    .withEndAction { finishSplash() }
                    .start()
            } else {
                finishSplash()
            }
        }
    }

    private fun requestNotificationPermissionWhenResumed() {
        lifecycleScope.launch {
            lifecycle.withResumed {
                requestNotificationPermission()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        DownloadService.restore(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_VIEW -> {
                val uri = intent.data
                if (uri != null) {
                    val host = uri.host
                    val path = uri.pathSegments
                    if (host == "nhentai.net" && path.size >= 2 && path[0] == "g") {
                        val id = path[1].toLongOrNull()
                        if (id != null) {
                            pendingDeepLink = "gallery/$id"
                        }
                    }
                }
            }
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
                val regex = Regex("""nhentai\.net/g/(\d+)""")
                val match = regex.find(text)
                if (match != null) {
                    val id = match.groupValues[1].toLongOrNull()
                    if (id != null) {
                        pendingDeepLink = "gallery/$id"
                    }
                }
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
