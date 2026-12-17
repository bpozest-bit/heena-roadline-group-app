package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.localization.LocalStrings
import com.example.localization.localizedLabel
import com.example.model.AttachmentCategory
import com.example.model.TripAttachment
import com.example.util.ContactsHelper
import com.example.util.IndianCurrencyAndWords
import kotlinx.coroutines.launch

@Composable
fun AttachmentSection(
    attachments: List<TripAttachment>,
    canAdd: Boolean,
    canDelete: Boolean,
    onAddAttachment: (category: AttachmentCategory, caption: String, amountPaise: Long, imageBase64: String) -> Unit,
    onDeleteAttachment: (String) -> Unit = {},
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var showAddDialog by remember { mutableStateOf(false) }
    var previewItem by remember { mutableStateOf<TripAttachment?>(null) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.Receipt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${strings.attachPhotoTitle} (${attachments.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (canAdd) {
                AssistChip(
                    onClick = { showAddDialog = true },
                    label = { Text("+ ${strings.takePhotoCamera} / ${strings.chooseFromGallery}") },
                    modifier = Modifier.testTag("add_attachment_chip")
                )
            }
        }

        if (attachments.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(attachments, key = { it.id.ifBlank { it.hashCode().toString() } }) { att ->
                    AttachmentThumbnailCard(
                        attachment = att,
                        onClick = { previewItem = att }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddAttachmentDialog(
            onDismiss = { showAddDialog = false },
            onSave = { cat, cap, amtPaise, base64 ->
                showAddDialog = false
                onAddAttachment(cat, cap, amtPaise, base64)
            },
            onError = onError
        )
    }

    previewItem?.let { item ->
        AttachmentPreviewDialog(
            attachment = item,
            canDelete = canDelete,
            onDelete = {
                previewItem = null
                if (item.id.isNotBlank()) onDeleteAttachment(item.id)
            },
            onDismiss = { previewItem = null }
        )
    }
}

@Composable
private fun AttachmentThumbnailCard(
    attachment: TripAttachment,
    onClick: () -> Unit
) {
    val strings = LocalStrings.current
    val bitmap = remember(attachment.imageBase64) {
        ContactsHelper.decodeBase64ToBitmap(attachment.imageBase64)
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .width(116.dp)
            .clickable(onClick = onClick)
            .testTag("attachment_thumb_${attachment.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = attachment.categoryEnum().localizedLabel(strings),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.Receipt, contentDescription = null)
                }
                Surface(
                    color = Color(0xB30F172A),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                ) {
                    Text(
                        text = attachment.categoryEnum().localizedLabel(strings),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)) {
                if (attachment.amountPaise > 0L) {
                    Text(
                        text = IndianCurrencyAndWords.formatRupees(attachment.amountPaise),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
                Text(
                    text = attachment.caption.ifBlank { attachment.uploadedByRole },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddAttachmentDialog(
    defaultCategory: AttachmentCategory = AttachmentCategory.POD,
    titleOverride: String? = null,
    onDismiss: () -> Unit,
    onSave: (category: AttachmentCategory, caption: String, amountPaise: Long, imageBase64: String) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current

    var selectedCategory by remember { mutableStateOf(defaultCategory) }
    var caption by remember { mutableStateOf("") }
    var expenseRs by remember { mutableStateOf("") }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var encodedBase64 by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    val handleSelectedUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            isProcessing = true
            scope.launch {
                val b64 = ContactsHelper.encodeImageUriToCompactBase64(context, uri)
                isProcessing = false
                if (b64 != null) {
                    encodedBase64 = b64
                } else {
                    onError("Could not read selected image.")
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            handleSelectedUri(pendingCaptureUri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = ContactsHelper.createCameraCaptureUri(context)
            pendingCaptureUri = uri
            cameraLauncher.launch(uri)
        } else {
            onError("Camera permission is needed to take a photo. You can still pick from Gallery.")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        handleSelectedUri(uri)
    }

    val previewBmp = remember(encodedBase64) {
        encodedBase64?.let { ContactsHelper.decodeBase64ToBitmap(it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = titleOverride ?: strings.attachPhotoTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AttachmentCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.localizedLabel(strings)) },
                            modifier = Modifier.testTag("cat_${cat.name}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                val uri = ContactsHelper.createCameraCaptureUri(context)
                                pendingCaptureUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        enabled = !isProcessing,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("camera_capture_button")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.takePhotoCamera)
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessing,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gallery_pick_button")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.chooseFromGallery)
                    }
                }

                if (previewBmp != null) {
                    Image(
                        bitmap = previewBmp.asImageBitmap(),
                        contentDescription = strings.attachPhotoTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                if (selectedCategory in listOf(
                        AttachmentCategory.TOLL,
                        AttachmentCategory.FUEL,
                        AttachmentCategory.PARKING
                    )
                ) {
                    OutlinedTextField(
                        value = expenseRs,
                        onValueChange = { expenseRs = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Expense Amount (Rs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Note / Receipt No. (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val b64 = encodedBase64 ?: return@Button
                    val amtPaise = IndianCurrencyAndWords.paiseFromRsPs(expenseRs, "00")
                    onSave(selectedCategory, caption.trim(), amtPaise, b64)
                },
                enabled = encodedBase64 != null && !isProcessing,
                modifier = Modifier.testTag("save_attachment_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
private fun AttachmentPreviewDialog(
    attachment: TripAttachment,
    canDelete: Boolean,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val bmp = remember(attachment.imageBase64) {
        ContactsHelper.decodeBase64ToBitmap(attachment.imageBase64)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = attachment.categoryEnum().localizedLabel(strings),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (attachment.partyName.isNotBlank()) {
                            Text(
                                text = attachment.partyName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row {
                        if (canDelete && attachment.id.isNotBlank()) {
                            IconButton(onClick = onDelete) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = strings.cancel,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                        }
                    }
                }

                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = attachment.categoryEnum().localizedLabel(strings),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.06f))
                    )
                }

                if (attachment.amountPaise > 0L || attachment.caption.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = attachment.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (attachment.amountPaise > 0L) {
                            Text(
                                text = IndianCurrencyAndWords.formatRupees(attachment.amountPaise),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
