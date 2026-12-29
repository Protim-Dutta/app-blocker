package com.appblocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.appblocker.data.BlockedAppsStore
import com.appblocker.model.AppEntry
import com.appblocker.ui.MainScreen
import com.appblocker.ui.theme.AppBlockerTheme
import com.appblocker.util.AccessibilityUtils
import com.appblocker.util.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var accessibilityEnabledState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        BlockedAppsStore.init(this)
        accessibilityEnabledState.value = AccessibilityUtils.isServiceEnabled(this)

        setContent {
            AppBlockerTheme {
                val blockedApps by BlockedAppsStore.blockedApps.collectAsState()
                val isServiceEnabled by accessibilityEnabledState
                var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
                var isLoading by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    val loaded = withContext(Dispatchers.IO) {
                        AppRepository.loadLaunchableApps(this@MainActivity)
                    }
                    apps = loaded
                    isLoading = false
                }

                MainScreen(
                    apps = apps,
                    isLoadingApps = isLoading,
                    blockedApps = blockedApps,
                    isAccessibilityEnabled = isServiceEnabled,
                    onOpenAccessibilitySettings = {
                        AccessibilityUtils.openAccessibilitySettings(this)
                    },
                    onBlockApp = { pkg -> BlockedAppsStore.block(pkg) },
                    onUnblockApp = { pkg -> BlockedAppsStore.unblock(pkg) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        accessibilityEnabledState.value = AccessibilityUtils.isServiceEnabled(this)
    }
}
