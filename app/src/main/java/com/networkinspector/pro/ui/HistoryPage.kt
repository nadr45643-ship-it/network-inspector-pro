package com.networkinspector.pro.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.networkinspector.pro.data.DatabaseProvider
import com.networkinspector.pro.data.RecordingSession
import kotlinx.coroutines.launch

@Composable
fun HistoryPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sessions by remember { mutableStateOf(emptyList<RecordingSession>()) }
    var measurementCount by remember { mutableStateOf(0) }

    suspend fun refresh() {
        val dao = DatabaseProvider.get(context).measurementDao()
        sessions = dao.getSessions()
        measurementCount = dao.getAll().size
    }

    LaunchedEffect(Unit) { refresh() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("سجل الخلايا والقياسات", style = MaterialTheme.typography.titleLarge)
        Text("$measurementCount قياس محفوظ محليًا")
        if (sessions.isEmpty()) Text("لا توجد جلسات مسجلة بعد.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sessions) { session ->
                var count by remember(session.id) { mutableIntStateOf(0) }
                LaunchedEffect(session.id) {
                    count = DatabaseProvider.get(context).measurementDao().getBySession(session.id).size
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(session.name, fontWeight = FontWeight.Bold)
                        Text("عدد القياسات: $count")
                        Text(if (session.endedAt == null) "الحالة: نشطة" else "الحالة: مكتملة")
                    }
                }
            }
        }
        TextButton(onClick = { scope.launch {
            DatabaseProvider.get(context).measurementDao().clear()
            refresh()
        } }) { Text("مسح سجل القياسات") }
    }
}
