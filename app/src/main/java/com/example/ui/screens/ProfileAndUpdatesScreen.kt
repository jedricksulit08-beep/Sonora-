package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.EqualizerPreset
import com.example.data.model.SonoraOwnerUpdate
import com.example.ui.theme.SonoraAmber
import com.example.ui.theme.SonoraBorderSubtle
import com.example.ui.theme.SonoraEmerald
import com.example.ui.theme.SonoraEmeraldDeep
import com.example.ui.theme.SonoraIndigo
import com.example.ui.theme.SonoraObsidian
import com.example.ui.theme.SonoraSurface
import com.example.ui.theme.SonoraSurfaceElevated
import com.example.ui.theme.SonoraTextMuted
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileAndUpdatesScreen(
    userDisplayName: String,
    userEmail: String?,
    isSignedIn: Boolean,
    isOwnerAdmin: Boolean,
    offlineModeEnabled: Boolean,
    highQualityStream: Boolean,
    equalizerPreset: EqualizerPreset,
    sleepTimerMinutes: Int?,
    offlineStorageBytes: Long,
    downloadedCount: Int,
    ownerUpdates: List<SonoraOwnerUpdate>,
    onBack: () -> Unit,
    onToggleOfflineMode: (Boolean) -> Unit,
    onToggleHighQuality: (Boolean) -> Unit,
    onSelectEqualizer: (EqualizerPreset) -> Unit,
    onSelectSleepTimer: (Int?) -> Unit,
    onOpenAdminStudio: () -> Unit,
    onSignOutOrSignIn: () -> Unit,
    bottomContentPadding: Dp
) {
    BackHandler(onBack = onBack)

    val mbUsed = String.format(Locale.US, "%.1f MB", offlineStorageBytes / (1024f * 1024f))
    val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraObsidian)
            .testTag("profile_settings_screen"),
        contentPadding = PaddingValues(bottom = bottomContentPadding + 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = SonoraTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Settings & Owner Updates",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SonoraTextPrimary
                )
            }
        }

        // User Profile Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SonoraSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(SonoraEmeraldDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userDisplayName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = SonoraEmerald
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = SonoraTextPrimary
                            )
                            Text(
                                text = userEmail ?: "Local Offline Sanctuary",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SonoraTextSecondary
                            )
                            if (isOwnerAdmin) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "VERIFIED OWNER ADMIN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SonoraAmber
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isOwnerAdmin) {
                        Button(
                            onClick = onOpenAdminStudio,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SonoraAmber,
                                contentColor = SonoraObsidian
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_admin_studio_button")
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Owner Admin Studio", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    OutlinedButton(
                        onClick = onSignOutOrSignIn,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SonoraBorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SonoraTextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_action_button")
                    ) {
                        Icon(
                            imageVector = if (isSignedIn) Icons.AutoMirrored.Filled.Logout else Icons.Filled.Login,
                            contentDescription = null,
                            tint = SonoraEmerald
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isSignedIn) "Sign out" else "Sign in with Google")
                    }
                }
            }
        }

        // Playback & Offline Preferences
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SonoraSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Playback & Offline",
                        style = MaterialTheme.typography.titleLarge,
                        color = SonoraTextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = SonoraEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Offline Mode", style = MaterialTheme.typography.titleMedium, color = SonoraTextPrimary)
                                Text(
                                    "$downloadedCount downloaded + 5 bundled • $mbUsed used",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SonoraTextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = offlineModeEnabled,
                            onCheckedChange = onToggleOfflineMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SonoraObsidian,
                                checkedTrackColor = SonoraEmerald
                            ),
                            modifier = Modifier.testTag("offline_mode_switch")
                        )
                    }

                    HorizontalDivider(
                        color = SonoraBorderSubtle,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("High-Bitrate Streaming", style = MaterialTheme.typography.titleMedium, color = SonoraTextPrimary)
                            Text(
                                "Stream full-length studio masters when online",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SonoraTextSecondary
                            )
                        }
                        Switch(
                            checked = highQualityStream,
                            onCheckedChange = onToggleHighQuality,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SonoraObsidian,
                                checkedTrackColor = SonoraEmerald
                            )
                        )
                    }
                }
            }
        }

        // Sleep Timer
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SonoraSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = SonoraIndigo)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Sleep Timer",
                            style = MaterialTheme.typography.titleLarge,
                            color = SonoraTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(null to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
                            val active = sleepTimerMinutes == mins
                            Surface(
                                onClick = { onSelectSleepTimer(mins) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) SonoraEmeraldDeep else SonoraSurfaceElevated,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) SonoraEmerald else SonoraTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sound Profile / Equalizer Presets
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SonoraSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Equalizer, contentDescription = null, tint = SonoraEmerald)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Relaxing Sound Profile",
                            style = MaterialTheme.typography.titleLarge,
                            color = SonoraTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    EqualizerPreset.entries.forEach { preset ->
                        val selected = preset == equalizerPreset
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) SonoraSurfaceElevated else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { onSelectEqualizer(preset) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) SonoraEmerald else SonoraTextPrimary
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SonoraTextSecondary
                                )
                            }
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = SonoraEmerald)
                            }
                        }
                    }
                }
            }
        }

        // Owner Updates Feed
        item {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Campaign, contentDescription = null, tint = SonoraEmerald)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Owner Updates & Release Notes",
                    style = MaterialTheme.typography.titleLarge,
                    color = SonoraTextPrimary
                )
            }
        }

        if (ownerUpdates.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SonoraSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "No owner updates published yet. Check back soon for new Sonora drops.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SonoraTextMuted,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(ownerUpdates, key = { it.id }) { update ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SonoraSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${update.category.uppercase()} • ${update.versionTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SonoraEmerald
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (update.pinned) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = "Pinned",
                                        tint = SonoraAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = dateFormat.format(Date(update.updatedAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SonoraTextMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = update.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = SonoraTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = update.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonoraTextSecondary
                        )
                    }
                }
            }
        }
    }
}
