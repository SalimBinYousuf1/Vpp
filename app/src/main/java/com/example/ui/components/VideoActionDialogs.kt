package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.library.LibraryRepository
import com.example.library.MediaOperationIntent
import com.example.library.PlaylistInfo
import com.example.library.VideoDetailedInfo
import com.example.library.VideoItem
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.PheranThemeTokens
import kotlinx.coroutines.launch

/**
 * Shared modal sheets for acting on a VideoItem: menu, info, rename, delete, remove, add to playlist.
 */
@Composable
fun VideoItemActionHost(
    targetVideo: VideoItem?,
    playlists: List<PlaylistInfo>,
    libraryRepository: LibraryRepository,
    onDismiss: () -> Unit,
    onPlay: (VideoItem) -> Unit,
    onToast: (String) -> Unit
) {
    if (targetVideo == null) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = PheranThemeTokens.colors

    var showInfo by remember(targetVideo.id) { mutableStateOf(false) }
    var showRename by remember(targetVideo.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember(targetVideo.id) { mutableStateOf(false) }
    var showRemoveConfirm by remember(targetVideo.id) { mutableStateOf(false) }
    var showAddToPlaylist by remember(targetVideo.id) { mutableStateOf(false) }
    var pendingRenameText by remember(targetVideo.id) { mutableStateOf(targetVideo.title) }

    val deleteSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            scope.launch {
                libraryRepository.deleteVideoRecord(targetVideo.id)
                libraryRepository.mediaScanner.scanNow()
                onDismiss()
            }
        }
    }

    val renameSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            scope.launch {
                val ok = libraryRepository.fileActions.performRename(targetVideo, pendingRenameText)
                if (ok) {
                    libraryRepository.mediaScanner.scanNow()
                }
                onDismiss()
            }
        }
    }

    val folderGrantLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                libraryRepository.addSafFolder(uri)
                onDismiss()
            }
        }
    }

    when {
        showInfo -> {
            val info = remember(targetVideo.id) {
                libraryRepository.fileActions.readDetailedInfo(targetVideo)
            }
            VideoInfoSheet(
                info = info,
                onCopy = {
                    val text = buildString {
                        appendLine("${context.getString(R.string.info_file_name)}: ${info.fileName}")
                        appendLine("${context.getString(R.string.info_size)}: ${info.sizeFormatted}")
                        appendLine("${context.getString(R.string.info_resolution)}: ${info.resolution}")
                        appendLine("${context.getString(R.string.info_frame_rate)}: ${info.frameRate}")
                        appendLine("${context.getString(R.string.info_codec)}: ${info.codec}")
                        appendLine("${context.getString(R.string.info_duration)}: ${info.durationFormatted}")
                        appendLine("${context.getString(R.string.info_bitrate)}: ${info.bitrateFormatted}")
                    }
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText(info.fileName, text))
                    onToast(context.getString(R.string.info_copied))
                },
                onDismiss = { showInfo = false }
            )
        }

        showRename -> {
            RenameVideoDialog(
                initialName = pendingRenameText,
                onDismiss = { showRename = false },
                onConfirm = { newName ->
                    pendingRenameText = newName
                    showRename = false
                    scope.launch {
                        when (val op = libraryRepository.fileActions.requestRenameWritePermission(targetVideo)) {
                            is MediaOperationIntent.Completed -> {
                                val ok = libraryRepository.fileActions.performRename(targetVideo, newName)
                                if (ok) libraryRepository.mediaScanner.scanNow()
                                onDismiss()
                            }
                            is MediaOperationIntent.NeedsSystemConfirm -> {
                                renameSenderLauncher.launch(IntentSenderRequest.Builder(op.intentSender).build())
                            }
                            is MediaOperationIntent.NeedsFolderAccess -> {
                                onToast(context.getString(R.string.rename_requires_folder_grant))
                                folderGrantLauncher.launch(null)
                            }
                            is MediaOperationIntent.Failed -> {
                                onDismiss()
                            }
                        }
                    }
                }
            )
        }

        showDeleteConfirm -> {
            ConfirmSheetDialog(
                title = stringResource(R.string.delete_video_confirm_title, targetVideo.title),
                body = stringResource(R.string.delete_video_confirm_body),
                primaryLabel = stringResource(R.string.delete),
                onPrimary = {
                    showDeleteConfirm = false
                    scope.launch {
                        when (val op = libraryRepository.fileActions.requestDelete(targetVideo)) {
                            is MediaOperationIntent.Completed -> {
                                libraryRepository.deleteVideoRecord(targetVideo.id)
                                libraryRepository.mediaScanner.scanNow()
                                onDismiss()
                            }
                            is MediaOperationIntent.NeedsSystemConfirm -> {
                                deleteSenderLauncher.launch(IntentSenderRequest.Builder(op.intentSender).build())
                            }
                            else -> onDismiss()
                        }
                    }
                },
                secondaryLabel = stringResource(R.string.cancel),
                onDismiss = { showDeleteConfirm = false },
                isDanger = true
            )
        }

        showRemoveConfirm -> {
            ConfirmSheetDialog(
                title = stringResource(R.string.remove_library_confirm_title, targetVideo.title),
                body = stringResource(R.string.remove_library_confirm_body),
                primaryLabel = stringResource(R.string.remove_from_library),
                onPrimary = {
                    showRemoveConfirm = false
                    scope.launch {
                        libraryRepository.hideFromLibrary(targetVideo.id)
                        onDismiss()
                    }
                },
                secondaryLabel = stringResource(R.string.cancel),
                onDismiss = { showRemoveConfirm = false }
            )
        }

        showAddToPlaylist -> {
            AddVideoToPlaylistSheet(
                playlists = playlists,
                onCreateAndAdd = { name ->
                    scope.launch {
                        val pid = libraryRepository.createPlaylist(name)
                        libraryRepository.addVideosToPlaylist(pid, listOf(targetVideo.id))
                        showAddToPlaylist = false
                        onDismiss()
                    }
                },
                onSelectPlaylist = { playlist ->
                    scope.launch {
                        libraryRepository.addVideosToPlaylist(playlist.id, listOf(targetVideo.id))
                        showAddToPlaylist = false
                        onDismiss()
                    }
                },
                onDismiss = { showAddToPlaylist = false }
            )
        }

        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .navigationBarsPadding()
                    .padding(16.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                GlassSurface(
                    level = GlassLevel.HIGH,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    ) {
                        Text(
                            text = targetVideo.title,
                            style = PheranThemeTokens.typography.title2,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                        )
                        SettingsGroupRow(
                            title = stringResource(R.string.play),
                            leadingIcon = PheranIcons.PlayOutline,
                            onClick = {
                                onDismiss()
                                onPlay(targetVideo)
                            }
                        )
                        SettingsGroupRow(
                            title = stringResource(R.string.add_to_playlist),
                            leadingIcon = PheranIcons.Playlist,
                            onClick = { showAddToPlaylist = true }
                        )
                        SettingsGroupRow(
                            title = stringResource(R.string.video_info),
                            leadingIcon = PheranIcons.Info,
                            onClick = { showInfo = true }
                        )
                        SettingsGroupRow(
                            title = stringResource(R.string.share),
                            leadingIcon = PheranIcons.Share,
                            onClick = {
                                val intent = libraryRepository.fileActions.createShareIntent(targetVideo)
                                runCatching {
                                    context.startActivity(Intent.createChooser(intent, targetVideo.title))
                                }
                                onDismiss()
                            }
                        )
                        SettingsGroupRow(
                            title = stringResource(R.string.rename),
                            leadingIcon = PheranIcons.Pencil,
                            onClick = { showRename = true }
                        )
                        SettingsGroupRow(
                            title = stringResource(R.string.remove_from_library),
                            leadingIcon = PheranIcons.Close,
                            onClick = { showRemoveConfirm = true }
                        )
                        SettingsGroupRow(
                            title = stringResource(R.string.delete),
                            leadingIcon = PheranIcons.Trash,
                            onClick = { showDeleteConfirm = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VideoInfoSheet(
    info: VideoDetailedInfo,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassSurface(
            level = GlassLevel.HIGH,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.video_info),
                        style = PheranThemeTokens.typography.title2,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    GlassPill(
                        label = stringResource(R.string.copy),
                        selected = false,
                        onClick = onCopy,
                        testTag = "video_info_copy_button"
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                InfoRow(stringResource(R.string.info_file_name), info.fileName)
                InfoRow(stringResource(R.string.info_size), info.sizeFormatted)
                InfoRow(stringResource(R.string.info_resolution), info.resolution)
                InfoRow(stringResource(R.string.info_frame_rate), info.frameRate)
                InfoRow(stringResource(R.string.info_codec), info.codec)
                InfoRow(
                    stringResource(R.string.info_decoder),
                    stringResource(
                        if (info.isHardwareDecoder) R.string.info_decoder_hardware
                        else R.string.info_decoder_software
                    )
                )
                InfoRow(stringResource(R.string.info_duration), info.durationFormatted)
                InfoRow(stringResource(R.string.info_bitrate), info.bitrateFormatted)
                Spacer(modifier = Modifier.height(16.dp))
                GlassPrimaryButton(
                    label = stringResource(R.string.done),
                    onClick = onDismiss,
                    filledAccent = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = PheranThemeTokens.colors
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = PheranThemeTokens.typography.subhead,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            style = PheranThemeTokens.typography.subhead,
            color = colors.textPrimary
        )
    }
}

@Composable
fun RenameVideoDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = PheranThemeTokens.colors
    var text by remember { mutableStateOf(initialName) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassSurface(
            level = GlassLevel.HIGH,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.rename_video_title),
                    style = PheranThemeTokens.typography.title2,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                PheranTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = stringResource(R.string.rename_video_hint),
                    placeholder = stringResource(R.string.rename_video_hint),
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "rename_video_input"
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassPrimaryButton(
                        label = stringResource(R.string.cancel),
                        onClick = onDismiss,
                        filledAccent = false,
                        modifier = Modifier.weight(1f)
                    )
                    GlassPrimaryButton(
                        label = stringResource(R.string.save),
                        onClick = { if (text.isNotBlank()) onConfirm(text) },
                        enabled = text.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun AddVideoToPlaylistSheet(
    playlists: List<PlaylistInfo>,
    onCreateAndAdd: (String) -> Unit,
    onSelectPlaylist: (PlaylistInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    var newName by remember { mutableStateOf("") }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassSurface(
            level = GlassLevel.HIGH,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 460.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.add_to_playlist),
                    style = PheranThemeTokens.typography.title2,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PheranTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = stringResource(R.string.new_playlist),
                        placeholder = stringResource(R.string.playlist_name_hint),
                        modifier = Modifier.weight(1f),
                        testTag = "add_to_playlist_name_input"
                    )
                    GlassPill(
                        label = stringResource(R.string.create),
                        selected = newName.isNotBlank(),
                        onClick = { if (newName.isNotBlank()) onCreateAndAdd(newName) }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(playlists, key = { it.id }) { pl ->
                        SettingsGroupRow(
                            title = pl.name,
                            subtitle = pluralStringResource(R.plurals.video_count, pl.videoCount, pl.videoCount),
                            leadingIcon = PheranIcons.Playlist,
                            onClick = { onSelectPlaylist(pl) }
                        )
                    }
                }
            }
        }
    }
}

fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }
}
