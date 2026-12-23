package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AgeGroup
import com.example.data.AvatarPreset
import com.example.data.ChildProfile
import com.example.data.GuardianAvatarPreset
import com.example.data.DeviceType
import com.example.data.formatMinutes
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Decodes a user-selected Photo Picker URI into a small square center-cropped JPEG
 * encoded as Base64 so it stores safely inside Firestore (<= 45KB, zero permissions).
 */
fun encodeAvatarThumbnailBase64(context: Context, uri: Uri): String? {
    return try {
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null

        val side = min(raw.width, raw.height)
        val xOffset = (raw.width - side) / 2
        val yOffset = (raw.height - side) / 2
        val square = Bitmap.createBitmap(raw, xOffset, yOffset, side, side)
        val scaled = Bitmap.createScaledBitmap(square, 160, 160, true)

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
        var bytes = out.toByteArray()
        if (bytes.size > 30_000) {
            out.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, 50, out)
            bytes = out.toByteArray()
        }
        Base64.encodeToString(bytes, Base64.NO_WRAP).takeIf { it.length <= 44_000 }
    } catch (_: Exception) {
        null
    }
}

fun decodeAvatarBitmap(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ChildAvatar(
    photoBase64: String,
    preset: AvatarPreset,
    size: Dp = 44.dp,
    selected: Boolean = false,
    contentDescription: String = "Child avatar"
) {
    val bitmap = remember(photoBase64) { decodeAvatarBitmap(photoBase64) }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (selected) 2.5.dp else 1.dp

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = preset.symbol,
                fontSize = (size.value * 0.44f).sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditChildDialog(
    existingChild: ChildProfile? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        ageGroup: AgeGroup,
        deviceType: DeviceType,
        totalDailyLimitMinutes: Int,
        avatarPreset: AvatarPreset,
        avatarPhotoBase64: String
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(existingChild?.name ?: "") }
    var ageGroup by remember { mutableStateOf(existingChild?.parsedAgeGroup ?: AgeGroup.AGES_6_9) }
    var deviceType by remember { mutableStateOf(existingChild?.parsedDeviceType ?: DeviceType.TABLET) }
    var dailyLimit by remember { mutableIntStateOf(existingChild?.totalDailyLimitMinutes?.toInt() ?: 90) }
    var avatarPreset by remember { mutableStateOf(existingChild?.parsedAvatarPreset ?: AvatarPreset.SPROUT) }
    var photoBase64 by remember { mutableStateOf(existingChild?.avatarPhotoBase64 ?: "") }
    var photoError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeAvatarThumbnailBase64(context, uri)
            if (encoded != null) {
                photoBase64 = encoded
                photoError = null
            } else {
                photoError = "Could not load photo. Try a smaller image or preset icon."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingChild == null) "Add Kid Profile" else "Edit Kid Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Avatar preview & zero-permission photo picker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChildAvatar(
                        photoBase64 = photoBase64,
                        preset = avatarPreset,
                        size = 64.dp,
                        selected = true,
                        contentDescription = "Selected avatar preview"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("pick_child_photo_button")
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (photoBase64.isEmpty()) "Choose Photo" else "Change Photo")
                        }
                        if (photoBase64.isNotEmpty()) {
                            TextButton(onClick = { photoBase64 = "" }) {
                                Text("Use preset icon instead")
                            }
                        }
                    }
                }
                if (photoError != null) {
                    Text(
                        text = photoError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text("Or pick a preset avatar", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvatarPreset.entries.forEach { preset ->
                        Box(
                            modifier = Modifier.clickable {
                                avatarPreset = preset
                                photoBase64 = ""
                            }
                        ) {
                            ChildAvatar(
                                photoBase64 = "",
                                preset = preset,
                                size = 40.dp,
                                selected = photoBase64.isEmpty() && avatarPreset == preset,
                                contentDescription = preset.label
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    label = { Text("Child's name or nickname") },
                    placeholder = { Text("e.g., Maya") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("child_name_input")
                )

                Text("Age band", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AgeGroup.entries.forEach { group ->
                        FilterChip(
                            selected = ageGroup == group,
                            onClick = {
                                ageGroup = group
                                dailyLimit = group.recommendedDailyMinutes
                            },
                            label = { Text(group.shortLabel) }
                        )
                    }
                }

                Text("Primary device", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DeviceType.entries.forEach { dev ->
                        FilterChip(
                            selected = deviceType == dev,
                            onClick = { deviceType = dev },
                            label = { Text(dev.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Daily target", style = MaterialTheme.typography.labelLarge)
                    Text(formatMinutes(dailyLimit), color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = dailyLimit.toFloat(),
                    onValueChange = { dailyLimit = (it.toInt() / 15) * 15 },
                    valueRange = 30f..360f
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        ageGroup,
                        deviceType,
                        dailyLimit,
                        avatarPreset,
                        photoBase64
                    )
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_child_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun GuardianAvatar(
    photoBase64: String,
    preset: GuardianAvatarPreset,
    size: Dp = 40.dp,
    selected: Boolean = false,
    contentDescription: String = "Guardian avatar",
    modifier: Modifier = Modifier
) {
    val bitmap = remember(photoBase64) { decodeAvatarBitmap(photoBase64) }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (selected) 2.5.dp else 1.2.dp

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f))
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = preset.symbol,
                fontSize = (size.value * 0.44f).sp
            )
        }
    }
}

@Composable
fun GuardianAvatarModal(
    guardianName: String,
    guardianEmail: String,
    currentPhotoBase64: String,
    currentPreset: GuardianAvatarPreset,
    onDismiss: () -> Unit,
    onSave: (preset: GuardianAvatarPreset, photoBase64: String) -> Unit
) {
    val context = LocalContext.current
    var preset by remember(currentPreset) { mutableStateOf(currentPreset) }
    var photoBase64 by remember(currentPhotoBase64) { mutableStateOf(currentPhotoBase64) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeAvatarThumbnailBase64(context, uri)
            if (encoded != null) {
                photoBase64 = encoded
                photoError = null
            } else {
                photoError = "Could not load photo. Try another image or preset icon."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(guardianName.ifBlank { "Guardian Profile" })
                if (guardianEmail.isNotBlank()) {
                    Text(
                        text = guardianEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GuardianAvatar(
                    photoBase64 = photoBase64,
                    preset = preset,
                    size = 132.dp,
                    selected = true,
                    contentDescription = "Enlarged guardian avatar"
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("guardian_change_photo_button")
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (photoBase64.isEmpty()) "Upload Photo" else "Change Photo")
                    }
                    if (photoBase64.isNotEmpty()) {
                        TextButton(
                            onClick = { photoBase64 = "" },
                            modifier = Modifier.testTag("guardian_remove_photo_button")
                        ) {
                            Text("Remove Photo")
                        }
                    }
                }

                if (photoError != null) {
                    Text(
                        text = photoError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Or pick a calm guardian emblem",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        GuardianAvatarPreset.entries.forEach { option ->
                            Box(
                                modifier = Modifier
                                    .clickable {
                                        preset = option
                                        photoBase64 = ""
                                    }
                                    .testTag("guardian_preset_${option.name.lowercase()}")
                            ) {
                                GuardianAvatar(
                                    photoBase64 = "",
                                    preset = option,
                                    size = 40.dp,
                                    selected = photoBase64.isEmpty() && preset == option,
                                    contentDescription = option.label
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Synced privately to your Soraia account. Uses Android's zero-permission Photo Picker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(preset, photoBase64) },
                modifier = Modifier.testTag("guardian_save_avatar_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

