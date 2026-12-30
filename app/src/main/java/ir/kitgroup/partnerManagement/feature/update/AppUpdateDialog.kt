package ir.kitgroup.partnerManagement.feature.update

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.theme.IranSans

@Composable
fun AppUpdateDialog(
    state: AppUpdateState,
    onContinue: () -> Unit
) {
    if (!state.shouldShow) return

    val context = LocalContext.current
    val forced = state.type == UpdateType.FORCED

    Dialog(
        onDismissRequest = {
            if (!forced) {
                onContinue()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !forced,
            dismissOnClickOutside = !forced
        )
    ) {
        AlertDialog(
            onDismissRequest = {
                if (!forced) {
                    onContinue()
                }
            },

            title = {
                Text(
                    text = if (forced) {
                        stringResource(R.string.update_forced_title)
                    } else {
                        stringResource(R.string.update_optional_title)
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = IranSans,
                        fontWeight = FontWeight.Bold
                    )
                )
            },

            text = {
                Text(
                    text = stringResource(
                        R.string.update_message,
                        state.newVersion
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = IranSans
                    )
                )
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        val url = state.updateLink.trim()

                        if (url.isNotEmpty()) {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(url)
                            ).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }

                            context.startActivity(intent)
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.update_button),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = IranSans,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            },

            dismissButton = if (!forced) {
                {
                    TextButton(
                        onClick = onContinue
                    ) {
                        Text(
                            text = stringResource(R.string.update_continue),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = IranSans
                            )
                        )
                    }
                }
            } else {
                null
            }
        )
    }
}
