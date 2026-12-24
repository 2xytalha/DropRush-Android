package com.talhaates.droprush

import android.app.Application
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.AndroidViewModel
import com.talhaates.droprush.data.GameManager
import com.talhaates.droprush.ui.screens.DropRushAppRoot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Retains GameManager across configuration changes (orientation, foldable resize,
 * multi-window) so an active gameplay round or physics simulation is never torn down.
 */
class DropRushViewModel(application: Application) : AndroidViewModel(application) {
    val manager: GameManager = GameManager(application)

    private val _deepLink = MutableStateFlow<String?>(null)
    val deepLink: StateFlow<String?> = _deepLink.asStateFlow()

    fun offerDeepLink(uriString: String?) {
        if (!uriString.isNullOrBlank()) {
            _deepLink.value = uriString
        }
    }

    fun clearDeepLink() {
        _deepLink.value = null
    }

    override fun onCleared() {
        super.onCleared()
        manager.dispose()
    }
}

class MainActivity : ComponentActivity() {
    private val viewModel: DropRushViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        viewModel.manager.attachActivity(this)
        viewModel.offerDeepLink(intent?.dataString)

        setContent {
            val pendingLink by viewModel.deepLink.collectAsState()
            DropRushAppRoot(
                manager = viewModel.manager,
                incomingDeepLink = pendingLink,
                onDeepLinkConsumed = { viewModel.clearDeepLink() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.offerDeepLink(intent.dataString)
    }

    override fun onResume() {
        super.onResume()
        viewModel.manager.attachActivity(this)
    }

    override fun onDestroy() {
        if (isFinishing) {
            viewModel.manager.attachActivity(null)
        }
        super.onDestroy()
    }
}
