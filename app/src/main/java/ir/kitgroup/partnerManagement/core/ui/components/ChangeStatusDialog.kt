package ir.kitgroup.partnerManagement.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.kitgroup.partnerManagement.R

@Composable
fun <T : Any> ChangeStatusDialog(
    title: String,
    initialStatus: T,
    entries: List<T>,
    itemTitle: (T) -> String,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (T) -> Unit
) {
    val initialIndex = remember(initialStatus, entries) {
        val index = entries.indexOfFirst { it == initialStatus }
        if (index >= 0) index else 0
    }

    var selectedIndex by rememberSaveable { mutableIntStateOf(initialIndex) }

    val statusTitles = remember(entries, itemTitle) {
        entries.map { itemTitle(it) }
    }
    val currentTitle = statusTitles.getOrElse(selectedIndex) { "" }

    Dialog(
        onDismissRequest = {
            if (!isSubmitting) onDismiss()
        }
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = title,
                        style = typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    DropdownSelectorField(
                        modifier = Modifier.fillMaxWidth(),
                        value = currentTitle,
                        label = stringResource(R.string.label_status),
                        placeholder = "",
                        items = statusTitles,
                        isRequired = true,
                        onItemSelected = { selectedTitle ->
                            val index = statusTitles.indexOf(selectedTitle)
                            if (index >= 0) {
                                selectedIndex = index
                            }
                        }
                    )

                    if (isSubmitting) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomButton(
                            text = stringResource(R.string.label_registration),
                            enabled = !isSubmitting,
                            onClick = {
                                if (selectedIndex in entries.indices) {
                                    onConfirm(entries[selectedIndex])
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        CustomOutlinedButton(
                            text = stringResource(R.string.label_cancel),
                            enabled = !isSubmitting,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
