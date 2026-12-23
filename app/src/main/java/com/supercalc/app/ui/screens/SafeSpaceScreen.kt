package com.supercalc.app.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.core.model.AppPreferences
import com.supercalc.app.data.local.VaultEntryEntity
import com.supercalc.app.ui.VaultSessionState
import com.supercalc.app.ui.components.GlassCard
import com.supercalc.app.ui.components.PillSegmentRow
import com.supercalc.app.ui.components.PrimaryActionButton
import com.supercalc.app.ui.components.StatusBadge
import com.supercalc.app.ui.components.UltraDialog
import com.supercalc.app.ui.components.UltraEmptyState
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun SafeSpaceScreen(
    prefs: AppPreferences,
    vaultState: VaultSessionState,
    entries: List<VaultEntryEntity>,
    onSetup: (String) -> Unit,
    onClearRecoveryBanner: () -> Unit,
    onUnlockCredential: (String) -> Unit,
    onUnlockRecovery: (String) -> Unit,
    onRequestBiometric: () -> Unit,
    onLock: () -> Unit,
    onSaveNote: (VaultEntryEntity?, String, String, String) -> Unit,
    onSaveBlob: (String, String, ByteArray, String, String) -> Unit,
    onDecryptTitle: suspend (VaultEntryEntity) -> String,
    onDecryptBlob: suspend (VaultEntryEntity) -> ByteArray?,
    onTogglePin: (VaultEntryEntity) -> Unit,
    onDelete: (VaultEntryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSecurityInfo by remember { mutableStateOf(false) }

    if (!vaultState.isConfigured) {
        var cred by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var mismatch by remember { mutableStateOf(false) }
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.operatorKey.copy(alpha = 0.16f)),
            ) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = colors.operatorKey, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(strings.setupPinPassword, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(strings.recoveryCodeWarning, style = MaterialTheme.typography.bodySmall, color = colors.warning)
                Spacer(Modifier.height(12.dp))
                UltraTextField(
                    value = cred,
                    onValueChange = { cred = it; mismatch = false },
                    label = strings.enterPinPassword,
                    visualTransformation = PasswordVisualTransformation(),
                )
                Spacer(Modifier.height(10.dp))
                UltraTextField(
                    value = confirm,
                    onValueChange = { confirm = it; mismatch = false },
                    label = strings.confirmPinPassword,
                    visualTransformation = PasswordVisualTransformation(),
                )
                if (mismatch) {
                    Spacer(Modifier.height(6.dp))
                    Text("Credentials must match (min 4 chars).", color = colors.negative, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(14.dp))
                PrimaryActionButton(strings.save, Modifier.fillMaxWidth()) {
                    if (cred.length >= 4 && cred == confirm) onSetup(cred) else mismatch = true
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showSecurityInfo = true },
                ) {
                    Text(strings.securityModelTitle, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                }
            }
        }
    } else if (!vaultState.isUnlocked) {
        var input by remember { mutableStateOf("") }
        var recoveryMode by remember { mutableStateOf(false) }
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(colors.operatorKey.copy(alpha = 0.16f)),
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.operatorKey, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(strings.safeSpace, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            Spacer(Modifier.height(16.dp))
            GlassCard {
                UltraTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = if (recoveryMode) strings.recoveryCodeLabel else strings.enterPinPassword,
                    visualTransformation = if (recoveryMode) VisualTransformation.None else PasswordVisualTransformation(),
                )
                if (vaultState.lockoutSeconds > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text("${strings.lockedOutMsg} ${vaultState.lockoutSeconds}s", color = colors.negative, style = MaterialTheme.typography.bodySmall)
                } else vaultState.authError?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = colors.negative, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(14.dp))
                PrimaryActionButton(strings.unlockVault, Modifier.fillMaxWidth(), enabled = vaultState.lockoutSeconds <= 0) {
                    if (recoveryMode) onUnlockRecovery(input) else onUnlockCredential(input)
                }
                if (prefs.vaultBiometricsEnabled && !recoveryMode) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceHighlight)
                            .clickable(onClick = onRequestBiometric),
                    ) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null, tint = colors.operatorKey, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.unlockBiometric, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { recoveryMode = !recoveryMode; input = "" }
                            .padding(horizontal = 8.dp),
                    ) {
                        Text(if (recoveryMode) strings.enterPinPassword else strings.useRecoveryCode, style = MaterialTheme.typography.labelSmall, color = colors.operatorKey)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSecurityInfo = true }
                            .padding(horizontal = 8.dp),
                    ) {
                        Text("Security", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
            }
        }
    } else {
        var tab by remember { mutableIntStateOf(0) }
        var noteSearch by remember { mutableStateOf("") }
        var editingNote by remember { mutableStateOf<Pair<VaultEntryEntity?, String>?>(null) }
        var previewPhoto by remember { mutableStateOf<Pair<String, ByteArray>?>(null) }
        var previewDoc by remember { mutableStateOf<Pair<String, String>?>(null) }

        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                    if (bytes != null && bytes.isNotEmpty()) {
                        onSaveBlob("PHOTO", "Photo ${System.currentTimeMillis() % 10000}", bytes, "image/jpeg", "Default")
                    }
                }
            }
        }

        val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                    if (bytes != null && bytes.isNotEmpty()) {
                        val mime = context.contentResolver.getType(uri) ?: "text/plain"
                        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Document"
                        onSaveBlob("DOC", name, bytes, mime, "Files")
                    }
                }
            }
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            vaultState.recoveryCodeJustCreated?.let { code ->
                GlassCard(borderColor = colors.warning) {
                    Text(strings.recoveryCodeTitle, style = MaterialTheme.typography.titleSmall, color = colors.warning)
                    Spacer(Modifier.height(4.dp))
                    Text(code, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(strings.recoveryCodeWarning, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    PrimaryActionButton(strings.close, Modifier.fillMaxWidth(), onClick = onClearRecoveryBanner)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                StatusBadge("AES-256-GCM · FLAG_SECURE", colors.positive, Icons.Outlined.Shield)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .clickable { showSecurityInfo = true }
                            .padding(horizontal = 12.dp),
                    ) {
                        Text("Info", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(colors.operatorKey.copy(alpha = 0.16f))
                            .clickable(onClick = onLock)
                            .padding(horizontal = 14.dp),
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = strings.lockVault, tint = colors.operatorKey, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.lockVault, style = MaterialTheme.typography.labelMedium, color = colors.operatorKey)
                    }
                }
            }

            PillSegmentRow(
                items = listOf(strings.privateNotes, strings.privatePhotos, strings.privateDocs),
                selectedIndex = tab,
                onSelect = { tab = it },
            )

            when (tab) {
                0 -> {
                    UltraTextField(noteSearch, { noteSearch = it }, placeholder = strings.searchHistory, leadingIcon = Icons.Outlined.Search)
                    PrimaryActionButton(strings.newNote, Modifier.fillMaxWidth(), Icons.Outlined.Add) {
                        editingNote = null to ""
                    }
                    val notes = entries.filter { it.entryType == "NOTE" }
                    if (notes.isEmpty()) {
                        GlassCard { UltraEmptyState(Icons.Outlined.NoteAlt, strings.emptyVaultNotes) }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(notes, key = { it.id }) { e ->
                                var title by remember(e.id, e.encryptedTitle) { mutableStateOf("...") }
                                LaunchedEffect(e.id, e.encryptedTitle) { title = onDecryptTitle(e) }
                                if (noteSearch.isBlank() || title.contains(noteSearch, true)) {
                                    GlassCard(
                                        padding = 16.dp,
                                        modifier = Modifier.clickable {
                                            scope.launch {
                                                val body = onDecryptBlob(e)?.toString(Charsets.UTF_8) ?: ""
                                                editingNote = e to body
                                            }
                                        },
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            Icon(Icons.Outlined.NoteAlt, contentDescription = null, tint = colors.operatorKey)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                                Text(e.folderOrAlbum, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                            }
                                            IconButton(onClick = { onTogglePin(e) }) {
                                                Icon(Icons.Outlined.PushPin, contentDescription = strings.pinTool, tint = if (e.isPinned) colors.operatorKey else colors.textTertiary, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { onDelete(e) }) {
                                                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = colors.negative, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    PrimaryActionButton(strings.importPhoto, Modifier.fillMaxWidth(), Icons.Outlined.Image) {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    val photos = entries.filter { it.entryType == "PHOTO" }
                    if (photos.isEmpty()) {
                        GlassCard { UltraEmptyState(Icons.Outlined.Image, strings.emptyVaultPhotos) }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(photos, key = { it.id }) { e ->
                                var title by remember(e.id) { mutableStateOf("Encrypted Photo") }
                                LaunchedEffect(e.id) { title = onDecryptTitle(e) }
                                GlassCard(
                                    padding = 16.dp,
                                    modifier = Modifier.clickable {
                                        scope.launch {
                                            val bytes = onDecryptBlob(e)
                                            if (bytes != null) previewPhoto = title to bytes
                                        }
                                    },
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Outlined.Image, contentDescription = null, tint = colors.operatorKey)
                                        Spacer(Modifier.width(12.dp))
                                        Text(title, modifier = Modifier.weight(1f), color = colors.textPrimary)
                                        IconButton(onClick = { onDelete(e) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = colors.negative)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    PrimaryActionButton(strings.importDocument, Modifier.fillMaxWidth(), Icons.Outlined.Description) {
                        docPicker.launch(arrayOf("text/*", "application/pdf", "application/json"))
                    }
                    val docs = entries.filter { it.entryType == "DOC" }
                    if (docs.isEmpty()) {
                        GlassCard { UltraEmptyState(Icons.Outlined.Description, strings.emptyVaultDocs) }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(docs, key = { it.id }) { e ->
                                var title by remember(e.id) { mutableStateOf("Encrypted Document") }
                                LaunchedEffect(e.id) { title = onDecryptTitle(e) }
                                GlassCard(
                                    padding = 16.dp,
                                    modifier = Modifier.clickable {
                                        scope.launch {
                                            val bytes = onDecryptBlob(e)
                                            if (bytes != null) {
                                                val text = if (e.mimeType.startsWith("text") || e.mimeType.contains("json")) {
                                                    bytes.toString(Charsets.UTF_8).take(4000)
                                                } else "Binary encrypted file (${bytes.size} bytes)"
                                                previewDoc = title to text
                                            }
                                        }
                                    },
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Outlined.Description, contentDescription = null, tint = colors.operatorKey)
                                        Spacer(Modifier.width(12.dp))
                                        Text(title, modifier = Modifier.weight(1f), color = colors.textPrimary)
                                        IconButton(onClick = { onDelete(e) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = colors.negative)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        editingNote?.let { (existing, initialBody) ->
            var title by remember { mutableStateOf("") }
            var body by remember { mutableStateOf(initialBody) }
            var folder by remember { mutableStateOf(existing?.folderOrAlbum ?: "General") }
            LaunchedEffect(existing?.id) {
                if (existing != null) title = onDecryptTitle(existing)
            }
            UltraDialog(
                title = if (existing == null) strings.newNote else strings.privateNotes,
                onDismiss = { editingNote = null },
                dismissLabel = strings.cancel,
                confirmLabel = strings.save,
                onConfirm = {
                    onSaveNote(existing, title, body, folder)
                    editingNote = null
                },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UltraTextField(title, { title = it }, label = strings.noteTitle)
                    UltraTextField(folder, { folder = it }, label = strings.folderLabel)
                    UltraTextField(body, { body = it }, label = strings.noteBody, singleLine = false, minLines = 4, maxLines = 6)
                }
            }
        }

        previewPhoto?.let { (title, bytes) ->
            // Decode strictly in-memory so decrypted bytes NEVER hit disk image caches
            val bmp = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }
            UltraDialog(
                title = title,
                onDismiss = { previewPhoto = null },
                confirmLabel = strings.close,
                onConfirm = { previewPhoto = null },
            ) {
                if (bmp != null) {
                    Image(bitmap = bmp, contentDescription = title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(16.dp)))
                } else {
                    Text("Unable to decode image.", color = colors.textSecondary)
                }
            }
        }

        previewDoc?.let { (title, text) ->
            UltraDialog(
                title = title,
                onDismiss = { previewDoc = null },
                confirmLabel = strings.close,
                onConfirm = { previewDoc = null },
            ) {
                Text(text, modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
            }
        }
    }

    if (showSecurityInfo) {
        UltraDialog(
            title = strings.securityModelTitle,
            onDismiss = { showSecurityInfo = false },
            confirmLabel = strings.close,
            onConfirm = { showSecurityInfo = false },
        ) {
            Text(strings.securityModelBody, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}
