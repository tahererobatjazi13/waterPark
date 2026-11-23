package ir.kitgroup.partnerManagement.feature.tracking

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.kitgroup.partnerManagement.core.ui.components.CustomHeader

/** صفحه انتخاب تاریخ و ساعت برای یک ویزیتور مشخص */
@Composable
fun VisitorRouteScreen(
    visitorName: String,
    onBack: () -> Unit,
    onShowRoute: (from: Long, to: Long) -> Unit
) {
  /*  var date by remember {
        mutableStateOf(PersianDate().let { JalaliDate(year = it.shYear, month = it.shMonth, day = it.shDay) })
    }*/
    var showDate by remember { mutableStateOf(false) }
 //   val hours = remember { (0..23).map { "%02d:00".format(it) } }
    var fromH by remember { mutableStateOf("08:00") }
    var toH by remember { mutableStateOf("17:00") }

   /* if (showDate) {
        DatePickerDialog(
            onDismiss = { showDate = false },
            onDateSelected = { date = it; showDate = false }
        )
    }*/

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            CustomHeader(title = "زمان رهگیری", showBackButton = true, onBackClick = onBack)
            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ویزیتور: $visitorName", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { showDate = true }, modifier = Modifier.fillMaxWidth()) {
                   // Text("%04d/%02d/%02d".format(date.year, date.month, date.day))
                }
            /*    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelectorField(fromH, "از ساعت", items = hours,
                        onItemSelected = { fromH = it }, modifier = Modifier.weight(1f))
                    DropdownSelectorField(toH, "تا ساعت", items = hours + "23:59",
                        onItemSelected = { toH = it }, modifier = Modifier.weight(1f))
                }*/
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                  /*  val g = PersianDate().initJalaliDate(date.year, date.month, date.day).toDate()
                    val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(g)
                    val f = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                    val from = f.parse("$day $fromH")!!.time
                    val to = f.parse("$day $toH")!!.time + if (toH == "23:59") 59_999 else 0
                    onShowRoute(from, to)*/
                }) { Text("نمایش مسیر") }
            }
        }
    }
}
