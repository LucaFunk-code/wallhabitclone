package com.example.wallhabitclone

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.wallhabitclone.ui.theme.WallhabitcloneTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WallhabitcloneTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PermissionsScreen()
                }
            }
        }
    }
}

@Composable
fun PermissionsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Permission status
    var usageGranted by remember { mutableStateOf(hasUsageAccess(context)) }
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    // Toggles (stored)
    val reelsEnabled by SettingsStore.reelsGuardEnabledFlow(context).collectAsState(initial = true)
    val dmOnlyEnabled by SettingsStore.dmOnlyReelsEnabledFlow(context).collectAsState(initial = false)

    LaunchedEffect(Unit) {
        usageGranted = hasUsageAccess(context)
        overlayGranted = Settings.canDrawOverlays(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Setup", style = MaterialTheme.typography.headlineMedium)
        Text("Activate permissions and configure your Instagram Reels rules.")

        PermissionRow(
            title = "Usage Access",
            granted = usageGranted,
            onOpenSettings = {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        )

        PermissionRow(
            title = "Overlay Permission",
            granted = overlayGranted,
            onOpenSettings = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                context.startActivity(intent)
            }
        )

        // Toggle 1: Master switch
        Card {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reels Guard", style = MaterialTheme.typography.titleMedium)
                    Text(if (reelsEnabled) "Enabled" else "Disabled")
                }
                Switch(
                    checked = reelsEnabled,
                    onCheckedChange = { checked ->
                        scope.launch {
                            SettingsStore.setReelsGuardEnabled(context, checked)
                        }
                    }
                )
            }
        }

        // Toggle 2: DM-only mode (only meaningful if Reels Guard is ON)
        Card {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("DM-only Reels", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (dmOnlyEnabled)
                            "Only allow Reels opened from DMs"
                        else
                            "Allow Reels from anywhere (if not blocked by guard)"
                    )
                }
                Switch(
                    checked = dmOnlyEnabled,
                    enabled = reelsEnabled,
                    onCheckedChange = { checked ->
                        scope.launch {
                            SettingsStore.setDmOnlyReelsEnabled(context, checked)
                        }
                    }
                )
            }
        }

        Button(
            onClick = {
                usageGranted = hasUsageAccess(context)
                overlayGranted = Settings.canDrawOverlays(context)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Refresh status")
        }

        val ready = usageGranted && overlayGranted
        Text(
            if (ready) "✅ Ready" else "❌ Not ready yet",
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    onOpenSettings: () -> Unit
) {
    Card {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(if (granted) "Granted" else "Not granted")
            }
            FilledTonalButton(onClick = onOpenSettings) {
                Text("Open")
            }
        }
    }
}

private fun hasUsageAccess(context: Context): Boolean {
    return try {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        mode == android.app.AppOpsManager.MODE_ALLOWED
    } catch (e: Exception) {
        false
    }
}