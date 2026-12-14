package ir.kitgroup.partnerManagement.feature.attendance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.entity.AttendanceEntity
import ir.kitgroup.partnerManagement.core.ui.components.BouncingDotsIndicator
import ir.kitgroup.partnerManagement.core.ui.util.AttendanceType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceBottomSheet(
    records: List<AttendanceEntity>,
    isRecording: Boolean,
    onDismiss: () -> Unit,
    onRegisterClick: () -> Unit,
    onShowHistoryClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lastRecord = records.maxByOrNull { it.timestamp }

    val nextIsOut = lastRecord?.attendanceType == AttendanceType.ENTRY.value
    val actionColor = if (nextIsOut) Color(0xFFC62828) else Color(0xFF2E7D32)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // عنوان
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = stringResource(R.string.label_attendance_card_title),
                    style = typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider()

            // آخرین وضعیت
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = if (lastRecord == null) {
                            stringResource(R.string.desc_attendance_none)
                        } else {
                            val typeStr = stringResource(
                                if (lastRecord.attendanceType == AttendanceType.ENTRY.value)
                                    R.string.label_attendance_type_in
                                else
                                    R.string.label_attendance_type_out
                            )
                            val timeStr = lastRecord.time.ifBlank {
                                SimpleDateFormat("HH:mm", Locale.getDefault())
                                    .format(Date(lastRecord.timestamp))
                            }
                            stringResource(
                                R.string.desc_attendance_last,
                                typeStr,
                                timeStr,
                                records.size.toString()
                            )
                        },
                        style = typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = if (nextIsOut) "نوبت بعدی: ثبت خروج" else "نوبت بعدی: ثبت ورود",
                        style = typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = actionColor.copy(alpha = 0.12f)
                ) {
                    Icon(
                        imageVector = if (nextIsOut) Icons.Default.Logout else Icons.Default.Login,
                        contentDescription = null,
                        tint = actionColor,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(24.dp)
                    )
                }
            }

            // ثبت ورود یا خروج
            Button(
                onClick = onRegisterClick,
                enabled = !isRecording,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = actionColor)
            ) {
                if (isRecording) {

                    BouncingDotsIndicator(color = MaterialTheme.colorScheme.primary)

                } else {
                    Icon(
                        imageVector = if (nextIsOut) Icons.Default.Logout else Icons.Default.Login,
                        contentDescription = null
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = stringResource(
                            if (nextIsOut)
                                R.string.label_attendance_register_out
                            else
                                R.string.label_attendance_register_in
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // سوابق
            OutlinedButton(
                onClick = onShowHistoryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null
                )

                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.label_attendance_history))
            }
        }
    }
}
