package com.appblocker.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appblocker.model.AppEntry
import com.appblocker.ui.components.AppRow
import com.appblocker.ui.theme.CharcoalBg
import com.appblocker.ui.theme.EmeraldAccent
import com.appblocker.ui.theme.SurfaceBorder
import com.appblocker.ui.theme.SurfaceCard
import com.appblocker.ui.theme.TealAccent
import com.appblocker.ui.theme.TealBorder
import com.appblocker.ui.theme.TealContainer
import com.appblocker.ui.theme.TextPrimary
import com.appblocker.ui.theme.TextSecondary
import com.appblocker.ui.theme.WarningAmber
import com.appblocker.ui.theme.WarningBg
import com.appblocker.ui.theme.WarningBorder
import com.appblocker.util.GuiltMessages
import kotlinx.coroutines.delay

@Composable
fun MainScreen(
    apps: List<AppEntry>,
    isLoadingApps: Boolean,
    blockedApps: Map<String, Long>,
    isAccessibilityEnabled: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenMonthlyReport: () -> Unit,
    onBlockApp: (String) -> Unit,
    onUnblockApp: (String) -> Unit,
    initialPendingUnblockApp: AppEntry? = null
) {
    var query by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var pendingUnblockApp by remember(initialPendingUnblockApp) {
        mutableStateOf(initialPendingUnblockApp)
    }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Back button priority on Home screen:
    // 1. Close open unblock confirmation dialog
    // 2. Dismiss active keyboard / search focus
    // 3. Clear non-empty search query
    // Otherwise disabled -> Android predictive back exits smoothly from Home screen.
    val shouldInterceptBack = pendingUnblockApp != null || isSearchFocused || query.isNotEmpty()
    BackHandler(enabled = shouldInterceptBack) {
        when {
            pendingUnblockApp != null -> pendingUnblockApp = null
            isSearchFocused -> {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
            query.isNotEmpty() -> query = ""
        }
    }

    // Tick every second while at least one app is blocked so timers update live
    LaunchedEffect(blockedApps.isNotEmpty()) {
        if (blockedApps.isNotEmpty()) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val normalizedQuery = query.trim().lowercase()
    val filteredApps = remember(apps, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.label.lowercase().contains(normalizedQuery) ||
                    it.packageName.lowercase().contains(normalizedQuery)
            }
        }
    }

    val pinnedBlocked = remember(filteredApps, blockedApps) {
        filteredApps
            .filter { blockedApps.containsKey(it.packageName) }
            .sortedByDescending { blockedApps[it.packageName] ?: 0L }
    }
    val unblockedApps = remember(filteredApps, blockedApps) {
        filteredApps.filter { !blockedApps.containsKey(it.packageName) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CharcoalBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TealContainer)
                        .border(1.dp, TealBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = TealAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column {
                    Text(
                        text = "App Blocker",
                        color = TextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isAccessibilityEnabled) EmeraldAccent else WarningAmber)
                        )
                        Text(
                            text = if (isAccessibilityEnabled) "Protection active" else "Setup required",
                            color = if (isAccessibilityEnabled) EmeraldAccent else WarningAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Monthly report icon button
                IconButton(
                    onClick = onOpenMonthlyReport,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceCard)
                        .border(1.dp, SurfaceBorder, RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = "Monthly report",
                        tint = TealAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Count badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (blockedApps.isNotEmpty()) TealContainer else SurfaceCard)
                        .border(
                            1.dp,
                            if (blockedApps.isNotEmpty()) TealBorder else SurfaceBorder,
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (blockedApps.isNotEmpty()) TealAccent else TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${blockedApps.size} blocked",
                            color = if (blockedApps.isNotEmpty()) TealAccent else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Accessibility Service setup banner
        if (!isAccessibilityEnabled) {
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(WarningBg)
                    .border(1.dp, WarningBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Enable Accessibility Service",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "Turn on \"App Blocker Protection\" in Accessibility settings so blocked apps are intercepted immediately.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Button(
                    onClick = onOpenAccessibilitySettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealAccent,
                        contentColor = Color(0xFF06201D)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Open Accessibility Settings",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = {
                Text(text = "Search installed apps...", color = TextSecondary, fontSize = 14.sp)
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceCard,
                unfocusedContainerColor = SurfaceCard,
                focusedBorderColor = TealAccent,
                unfocusedBorderColor = SurfaceBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = TealAccent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isSearchFocused = it.isFocused }
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoadingApps) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = TealAccent, strokeWidth = 3.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Loading apps...", color = TextSecondary, fontSize = 14.sp)
                }
            }
        } else if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No apps match \"$query\"",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (pinnedBlocked.isNotEmpty()) {
                    item(key = "header_blocked") {
                        SectionHeader(
                            title = "BLOCKED",
                            count = pinnedBlocked.size,
                            accentColor = TealAccent
                        )
                    }
                    items(
                        items = pinnedBlocked,
                        key = { "blocked_${it.packageName}" }
                    ) { app ->
                        AppRow(
                            app = app,
                            isBlocked = true,
                            blockedSinceMillis = blockedApps[app.packageName],
                            nowMillis = nowMillis,
                            onToggle = { pendingUnblockApp = app }
                        )
                    }
                    item(key = "spacer_between_sections") {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                item(key = "header_all") {
                    SectionHeader(
                        title = "ALL APPS",
                        count = unblockedApps.size,
                        accentColor = TextSecondary
                    )
                }

                items(
                    items = unblockedApps,
                    key = { "all_${it.packageName}" }
                ) { app ->
                    AppRow(
                        app = app,
                        isBlocked = false,
                        blockedSinceMillis = null,
                        nowMillis = nowMillis,
                        onToggle = { onBlockApp(app.packageName) }
                    )
                }
            }
        }
    }

    // Guilt confirmation dialog before unblocking an app
    val appToUnblock = pendingUnblockApp
    if (appToUnblock != null) {
        val blockedSince = blockedApps[appToUnblock.packageName] ?: nowMillis
        val elapsedMillis = (nowMillis - blockedSince).coerceAtLeast(0L)

        AlertDialog(
            onDismissRequest = { pendingUnblockApp = null },
            containerColor = SurfaceCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Unblock ${appToUnblock.label}?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = GuiltMessages.unblockConfirmationMessage(elapsedMillis),
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = TextPrimary.copy(alpha = 0.9f)
                )
            },
            confirmButton = {
                Button(
                    onClick = { pendingUnblockApp = null },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealAccent,
                        contentColor = Color(0xFF06201D)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = GuiltMessages.UNBLOCK_CONFIRM_BUTTON_STAY,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onUnblockApp(appToUnblock.packageName)
                        pendingUnblockApp = null
                    }
                ) {
                    Text(
                        text = GuiltMessages.UNBLOCK_CONFIRM_BUTTON_UNBLOCK,
                        color = TextSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "($count)",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
