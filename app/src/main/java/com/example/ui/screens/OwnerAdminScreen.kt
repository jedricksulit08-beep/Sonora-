package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.SonoraOwnerUpdate
import com.example.data.model.SonoraTrack
import com.example.ui.components.formatDuration
import com.example.ui.theme.SonoraAmber
import com.example.ui.theme.SonoraBorderSubtle
import com.example.ui.theme.SonoraEmerald
import com.example.ui.theme.SonoraEmeraldDeep
import com.example.ui.theme.SonoraError
import com.example.ui.theme.SonoraObsidian
import com.example.ui.theme.SonoraSurface
import com.example.ui.theme.SonoraTextMuted
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTextSecondary

@Composable
fun OwnerAdminScreen(
    isOwnerAdmin: Boolean,
    catalogTracks: List<SonoraTrack>,
    ownerUpdates: List<SonoraOwnerUpdate>,
    onBack: () -> Unit,
    onSaveTrack: (
        trackId: String?,
        title: String,
        artist: String,
        album: String,
        genre: String,
        durationSeconds: Long,
        artworkUrl: String,
        audioUrl: String,
        lyrics: String,
        featured: Boolean,
        visibility: String
    ) -> Unit,
    onDeleteTrack: (String) -> Unit,
    onSaveUpdate: (
        updateId: String?,
        title: String,
        message: String,
        versionTag: String,
        category: String,
        pinned: Boolean,
        visibility: String
    ) -> Unit,
    onDeleteUpdate: (String) -> Unit,
    bottomContentPadding: Dp
) {
    BackHandler(onBack = onBack)

    if (!isOwnerAdmin) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SonoraObsidian)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Owner Authorization Required",
                style = MaterialTheme.typography.headlineSmall,
                color = SonoraError
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Only the verified Sonora owner account can access Admin Studio.",
                style = MaterialTheme.typography.bodyMedium,
                color = SonoraTextSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onBack) { Text("Back") }
        }
        return
    }

    var activeTab by remember { mutableStateOf("Updates") }
    var editingTrack by remember { mutableStateOf<SonoraTrack?>(null) }
    var showTrackDialog by remember { mutableStateOf(false) }
    var editingUpdate by remember { mutableStateOf<SonoraOwnerUpdate?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    if (showTrackDialog) {
        AdminTrackDialog(
            initialTrack = editingTrack,
            onDismiss = { showTrackDialog = false },
            onSave = { title, artist, album, genre, durationSec, art, audio, lyrics, featured, vis ->
                showTrackDialog = false
                onSaveTrack(
                    editingTrack?.id,
                    title,
                    artist,
                    album,
                    genre,
                    durationSec,
                    art,
                    audio,
                    lyrics,
                    featured,
                    vis
                )
            }
        )
    }

    if (showUpdateDialog) {
        AdminUpdateDialog(
            initialUpdate = editingUpdate,
            onDismiss = { showUpdateDialog = false },
            onSave = { title, msg, ver, cat, pinned, vis ->
                showUpdateDialog = false
                onSaveUpdate(editingUpdate?.id, title, msg, ver, cat, pinned, vis)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraObsidian)
            .testTag("owner_admin_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = SonoraTextPrimary
                    )
                }
                Column {
                    Text(
                        text = "Owner Admin Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SonoraAmber
                    )
                    Text(
                        text = "Owner-only controls",
                        style = MaterialTheme.typography.labelMedium,
                        color = SonoraTextSecondary
                    )
                }
            }

            Button(
                onClick = {
                    if (activeTab == "Updates") {
                        editingUpdate = null
                        showUpdateDialog = true
                    } else {
                        editingTrack = null
                        showTrackDialog = true
                    }
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SonoraEmerald,
                    contentColor = SonoraObsidian
                ),
                modifier = Modifier.testTag("admin_add_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (activeTab == "Updates") "Post Update" else "Add Song")
            }
        }

        // Stats Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                label = "Owner Updates",
                value = "${ownerUpdates.size}",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Catalog Drops",
                value = "${catalogTracks.size}",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = activeTab == "Updates",
                onClick = { activeTab = "Updates" },
                label = { Text("Owner Updates") },
                leadingIcon = { Icon(Icons.Filled.Campaign, contentDescription = null) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SonoraEmeraldDeep,
                    selectedLabelColor = SonoraEmerald,
                    containerColor = SonoraSurface,
                    labelColor = SonoraTextSecondary
                ),
                border = null
            )
            FilterChip(
                selected = activeTab == "Catalog",
                onClick = { activeTab = "Catalog" },
                label = { Text("Catalog Songs") },
                leadingIcon = { Icon(Icons.Filled.LibraryMusic, contentDescription = null) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SonoraEmeraldDeep,
                    selectedLabelColor = SonoraEmerald,
                    containerColor = SonoraSurface,
                    labelColor = SonoraTextSecondary
                ),
                border = null
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeTab == "Updates") {
                if (ownerUpdates.isEmpty()) {
                    item {
                        Text(
                            text = "Tap \"Post Update\" to publish an announcement or release note to all Sonora listeners.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonoraTextMuted,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(ownerUpdates, key = { it.id }) { update ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SonoraSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${update.versionTag} • ${update.visibility.uppercase()}${if (update.pinned) " • PINNED" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SonoraEmerald
                                    )
                                    Row {
                                        IconButton(onClick = {
                                            editingUpdate = update
                                            showUpdateDialog = true
                                        }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit update", tint = SonoraTextSecondary)
                                        }
                                        IconButton(onClick = { onDeleteUpdate(update.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete update", tint = SonoraError)
                                        }
                                    }
                                }
                                Text(
                                    text = update.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SonoraTextPrimary
                                )
                                Text(
                                    text = update.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SonoraTextSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                if (catalogTracks.isEmpty()) {
                    item {
                        Text(
                            text = "Tap \"Add Song\" to publish custom full-length tracks to Sonora's global catalog.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonoraTextMuted,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(catalogTracks, key = { it.id }) { track ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SonoraSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${track.genre} • ${track.visibility.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SonoraEmerald
                                    )
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SonoraTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${track.artist} • ${formatDuration(track.durationMs)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SonoraTextSecondary
                                    )
                                }
                                IconButton(onClick = {
                                    editingTrack = track
                                    showTrackDialog = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit song", tint = SonoraTextSecondary)
                                }
                                IconButton(onClick = { onDeleteTrack(track.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete song", tint = SonoraError)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(bottomContentPadding)) }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SonoraSurface,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = value, style = MaterialTheme.typography.headlineMedium, color = SonoraEmerald)
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = SonoraTextSecondary)
        }
    }
}

@Composable
private fun AdminUpdateDialog(
    initialUpdate: SonoraOwnerUpdate?,
    onDismiss: () -> Unit,
    onSave: (title: String, message: String, versionTag: String, category: String, pinned: Boolean, visibility: String) -> Unit
) {
    var title by remember { mutableStateOf(initialUpdate?.title ?: "") }
    var message by remember { mutableStateOf(initialUpdate?.message ?: "") }
    var versionTag by remember { mutableStateOf(initialUpdate?.versionTag ?: "v1.1.0") }
    var category by remember { mutableStateOf(initialUpdate?.category ?: "release") }
    var pinned by remember { mutableStateOf(initialUpdate?.pinned ?: true) }
    var isPublic by remember { mutableStateOf(initialUpdate?.visibility != "draft") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SonoraSurface,
        title = {
            Text(
                if (initialUpdate == null) "Publish Owner Update" else "Edit Owner Update",
                color = SonoraTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SonoraEmerald,
                    unfocusedBorderColor = SonoraBorderSubtle,
                    focusedTextColor = SonoraTextPrimary,
                    unfocusedTextColor = SonoraTextPrimary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Headline") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = versionTag,
                    onValueChange = { if (it.length <= 24) versionTag = it },
                    label = { Text("Version / Drop Tag") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 600) message = it },
                    label = { Text("Update message") },
                    maxLines = 4,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("release", "drop", "notice").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.replaceFirstChar { it.uppercase() }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonoraEmeraldDeep,
                                selectedLabelColor = SonoraEmerald
                            ),
                            border = null
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = pinned,
                        onCheckedChange = { pinned = it },
                        colors = CheckboxDefaults.colors(checkedColor = SonoraEmerald, checkmarkColor = SonoraObsidian)
                    )
                    Text("Pin to Home screen", color = SonoraTextPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isPublic,
                        onCheckedChange = { isPublic = it },
                        colors = CheckboxDefaults.colors(checkedColor = SonoraEmerald, checkmarkColor = SonoraObsidian)
                    )
                    Text("Publish to all listeners", color = SonoraTextPrimary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        message,
                        versionTag,
                        category,
                        pinned,
                        if (isPublic) "public" else "draft"
                    )
                },
                enabled = title.trim().isNotEmpty() && message.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = SonoraEmerald, contentColor = SonoraObsidian)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SonoraTextSecondary) }
        }
    )
}

@Composable
private fun AdminTrackDialog(
    initialTrack: SonoraTrack?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        artist: String,
        album: String,
        genre: String,
        durationSeconds: Long,
        artworkUrl: String,
        audioUrl: String,
        lyrics: String,
        featured: Boolean,
        visibility: String
    ) -> Unit
) {
    var title by remember { mutableStateOf(initialTrack?.title ?: "") }
    var artist by remember { mutableStateOf(initialTrack?.artist ?: "") }
    var album by remember { mutableStateOf(initialTrack?.album ?: "Sonora Originals") }
    var genre by remember { mutableStateOf(initialTrack?.genre ?: "Lo-Fi Chill") }
    var durationSec by remember {
        mutableStateOf(((initialTrack?.durationMs ?: 180_000L) / 1000L).toString())
    }
    var audioUrl by remember { mutableStateOf(initialTrack?.audioUrl ?: "") }
    var artworkUrl by remember { mutableStateOf(initialTrack?.artworkUrl ?: "preset:midnight_lofi") }
    var lyrics by remember { mutableStateOf(initialTrack?.lyrics ?: "") }
    var featured by remember { mutableStateOf(initialTrack?.featured ?: true) }
    var isPublic by remember { mutableStateOf(initialTrack?.visibility != "hidden") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SonoraSurface,
        title = {
            Text(
                if (initialTrack == null) "Add Catalog Song" else "Edit Catalog Song",
                color = SonoraTextPrimary
            )
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(360.dp)
            ) {
                item {
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SonoraEmerald,
                        unfocusedBorderColor = SonoraBorderSubtle,
                        focusedTextColor = SonoraTextPrimary,
                        unfocusedTextColor = SonoraTextPrimary
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 140) title = it },
                        label = { Text("Song Title *") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { if (it.length <= 100) artist = it },
                        label = { Text("Artist *") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = album,
                        onValueChange = { if (it.length <= 120) album = it },
                        label = { Text("Album") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = genre,
                            onValueChange = { if (it.length <= 60) genre = it },
                            label = { Text("Genre") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = durationSec,
                            onValueChange = { durationSec = it.filter(Char::isDigit).take(4) },
                            label = { Text("Sec") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.width(88.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = audioUrl,
                        onValueChange = { if (it.length <= 800) audioUrl = it },
                        label = { Text("Full Audio URL (https://... or raw:sonora_midnight_rain) *") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = artworkUrl,
                        onValueChange = { if (it.length <= 600) artworkUrl = it },
                        label = { Text("Cover URL or preset:midnight_lofi") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = lyrics,
                        onValueChange = { if (it.length <= 4000) lyrics = it },
                        label = { Text("Lyrics / Track Notes") },
                        maxLines = 3,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = featured,
                            onCheckedChange = { featured = it },
                            colors = CheckboxDefaults.colors(checkedColor = SonoraEmerald, checkmarkColor = SonoraObsidian)
                        )
                        Text("Featured drop", color = SonoraTextPrimary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = isPublic,
                            onCheckedChange = { isPublic = it },
                            colors = CheckboxDefaults.colors(checkedColor = SonoraEmerald, checkmarkColor = SonoraObsidian)
                        )
                        Text("Visible to all users", color = SonoraTextPrimary)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        artist,
                        album,
                        genre,
                        durationSec.toLongOrNull() ?: 180L,
                        artworkUrl,
                        audioUrl,
                        lyrics,
                        featured,
                        if (isPublic) "public" else "hidden"
                    )
                },
                enabled = title.trim().isNotEmpty() && artist.trim().isNotEmpty() && audioUrl.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = SonoraEmerald, contentColor = SonoraObsidian)
            ) {
                Text("Publish", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SonoraTextSecondary) }
        }
    )
}
