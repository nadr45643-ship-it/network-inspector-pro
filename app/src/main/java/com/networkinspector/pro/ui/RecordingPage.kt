package com.networkinspector.pro.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.networkinspector.pro.data.DatabaseProvider
import com.networkinspector.pro.data.MeasurementRecorder
import com.networkinspector.pro.data.RecordingSession
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecordingPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recorder = remember { MeasurementRecorder(context) }
    var sessionId by remember { mutableStateOf<Long?>(null) }
    var sessions by remember { mutableStateOf(emptyList<RecordingSession>()) }

    suspend fun refresh() { sessions = DatabaseProvider.get(context).measurementDao().getSessions() }

    LaunchedEffect(Unit) { refresh() }

    LaunchedEffect(sessionId) {
        val id = sessionId ?: return@LaunchedEffect
        while (true) {
            recorder.record(id)
            kotlinx.coroutines.delay(5000)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("تسجيل القياسات أثناء الحركة", style = MaterialTheme.typography.titleLarge)
        Text("يتم تخزين القياسات محليًا كل 5 ثوانٍ. لا يُقرأ الموقع إلا بعد موافقة المستخدم.")

        if (sessionId == null) {
            Button(onClick = { scope.launch {
                sessionId = recorder.start("جلسة ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())}")
                refresh()
            } }) { Text("بدء التسجيل") }
        } else {
            Button(onClick = { scope.launch {
                val session = sessions.firstOrNull { it.id == sessionId } ?: return@launch
                recorder.end(session)
                sessionId = null
                refresh()
            } }) { Text("إنهاء التسجيل") }
        }

        Text("الجلسات المحفوظة", style = MaterialTheme.typography.titleMedium)
        sessions.forEach { session ->
            OutlinedCard(Modifier.fillMaxWidth()) { Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) { Text(session.name); Text(if (session.endedAt == null) "نشطة" else "مكتملة") }
                TextButton(onClick = { scope.launch {
                    val file = recorder.exportCsv(session.id)
                    val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/csv"; putExtra(android.content.Intent.EXTRA_STREAM, uri); addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(android.content.Intent.createChooser(intent, "مشاركة تقرير القياس"))
                } }) { Text("CSV") }
            } }
        }
    }
}
