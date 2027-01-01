package com.appblocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.core.view.WindowCompat
import com.appblocker.data.BlockedAppsStore
import com.appblocker.model.AppEntry
import com.appblocker.ui.MainScreen
import com.appblocker.ui.MonthlyReportScreen
import com.appblocker.ui.theme.AppBlockerTheme
import com.appblocker.util.AccessibilityUtils
import com.appblocker.util.AppRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class AppRoute {
    HOME,
    MONTHLY_REPORT
}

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
                val monthlyStats by BlockedAppsStore.monthlyStats.collectAsState()
                val isServiceEnabled by accessibilityEnabledState
                var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
                var isLoading by remember { mutableStateOf(true) }
                var currentRoute by remember { mutableStateOf(AppRoute.HOME) }
                var backProgress by remember { mutableFloatStateOf(0f) }
                var reportNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

                LaunchedEffect(Unit) {
                    val loaded = withContext(Dispatchers.IO) {
                        AppRepository.loadLaunchableApps(this@MainActivity)
                    }
                    apps = loaded
                    isLoading = false
                }

                LaunchedEffect(currentRoute) {
                    if (currentRoute == AppRoute.MONTHLY_REPORT) {
                        reportNowMillis = System.currentTimeMillis()
                        BlockedAppsStore.refreshMonthlyStats(reportNowMillis)
                    }
                }

                // Predictive back gesture for returning from Monthly Report to Home.
                // When on Home (with no dialog/keyboard/search active), no BackHandler is enabled,
                // allowing Android's system predictive back-to-home exit gesture.
                PredictiveBackHandler(enabled = currentRoute == AppRoute.MONTHLY_REPORT) { progress ->
                    try {
                        progress.collect { backEvent ->
                            backProgress = backEvent.progress
                        }
                        backProgress = 0f
                        currentRoute = AppRoute.HOME
                    } catch (_: CancellationException) {
                        backProgress = 0f
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (currentRoute) {
                        AppRoute.HOME -> {
                            MainScreen(
                                apps = apps,
                                isLoadingApps = isLoading,
                                blockedApps = blockedApps,
                                isAccessibilityEnabled = isServiceEnabled,
                                onOpenAccessibilitySettings = {
                                    AccessibilityUtils.openAccessibilitySettings(this@MainActivity)
                                },
                                onOpenMonthlyReport = {
                                    reportNowMillis = System.currentTimeMillis()
                                    BlockedAppsStore.refreshMonthlyStats(reportNowMillis)
                                    currentRoute = AppRoute.MONTHLY_REPORT
                                },
                                onBlockApp = { pkg -> BlockedAppsStore.block(pkg) },
                                onUnblockApp = { pkg -> BlockedAppsStore.unblock(pkg) }
                            )
                        }
                        AppRoute.MONTHLY_REPORT -> {
                            val totalSaved = BlockedAppsStore.getEffectiveSavedMillis(reportNowMillis)
                            MonthlyReportScreen(
                                stats = monthlyStats,
                                totalSavedMillis = totalSaved,
                                activeBlockedCount = blockedApps.size,
                                onBack = { currentRoute = AppRoute.HOME },
                                modifier = Modifier.graphicsLayer {
                                    val scale = 1f - (0.06f * backProgress)
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = backProgress * 48f
                                    alpha = 1f - (0.15f * backProgress)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        accessibilityEnabledState.value = AccessibilityUtils.isServiceEnabled(this)
        BlockedAppsStore.refreshMonthlyStats()
    }
}
