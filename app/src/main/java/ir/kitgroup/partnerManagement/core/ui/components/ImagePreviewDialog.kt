package ir.kitgroup.partnerManagement.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.network.model.AttachmentFileDto
import ir.kitgroup.partnerManagement.core.ui.util.AttachmentFileType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePreviewDialog(
    imageUrl: String,
    attachment: AttachmentFileDto,
    isEditMode: Boolean = false,
    allowedTypes: List<AttachmentFileType> = emptyList(),
    onDismiss: () -> Unit,
    onConfirmEdit: ((selectedFileType: Int, description: String) -> Unit)? = null
) {
    val context = LocalContext.current

    // وضعیت سوییچ بین حالت نمایش عادی و فرم ویرایش داخل دیالوگ
    var isEditing by remember(isEditMode) { mutableStateOf(isEditMode) }

    // مقادیر اولیه فرم ویرایش
    val initialType = remember(allowedTypes, attachment.fileType) {
        allowedTypes.firstOrNull { it.id == attachment.fileType }
            ?: AttachmentFileType.fromId(attachment.fileType)
            ?: allowedTypes.firstOrNull()
    }
    var selectedType by remember(initialType) { mutableStateOf(initialType) }
    var description by remember(attachment.description) { mutableStateOf(attachment.description.orEmpty()) }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    val currentTypeEnum = AttachmentFileType.fromId(attachment.fileType)
    val displayTitle = currentTypeEnum?.titleRes?.let { stringResource(it) }
        ?: stringResource(R.string.attachment_type_other)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // هدر دیالوگ: عنوان + دکمه مداد ویرایش + دکمه بستن
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEditing) stringResource(R.string.label_edit_organization) else displayTitle,
                            style = typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (!attachment.name.isNullOrBlank()) {
                            Text(
                                text = attachment.name,
                                style = typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // آیکون مداد: فقط اگر در حالت ویرایش سازمان باشیم و فرم ادیت هنوز باز نشده باشد
                        if (isEditMode && onConfirmEdit != null && !isEditing) {
                            IconButton(onClick = { isEditing = true }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.label_edit_organization),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.label_cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // تصویر بزرگ
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isEditing) 180.dp else 300.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = attachment.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                // بخش پایین: فرم ادیت یا متن توضیحات
                if (isEditing) {
                    // --- حالت ویرایش ---
                    if (allowedTypes.isNotEmpty()) {
                        ExposedDropdownMenuBox(
                            expanded = isDropdownExpanded,
                            onExpandedChange = { isDropdownExpanded = !isDropdownExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = selectedType?.titleRes?.let { stringResource(it) }.orEmpty(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.label_cooperation_model)) }, // یا لیبل مناسب نوع فایل
                                trailingIcon = {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = isDropdownExpanded,
                                onDismissRequest = { isDropdownExpanded = false }
                            ) {
                                allowedTypes.forEach { type ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(type.titleRes)) },
                                        onClick = {
                                            selectedType = type
                                            isDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(stringResource(R.string.label_description)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(10.dp)
                    )

                    // دکمه‌های تأیید و انصراف
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                description = attachment.description.orEmpty()
                                selectedType = initialType
                                isEditing = false
                                onDismiss()
                            }
                        ) {
                            Text(stringResource(R.string.label_cancel))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                selectedType?.let { type ->
                                    onConfirmEdit?.invoke(type.id, description.trim())
                                }
                                onDismiss()
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(stringResource(R.string.label_confirm))
                        }
                    }
                } else {
                    // --- حالت فقط پیش‌نمایش ---
                    if (!attachment.description.isNullOrBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.label_description) + ":",
                                style = typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = attachment.description,
                                style = typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
