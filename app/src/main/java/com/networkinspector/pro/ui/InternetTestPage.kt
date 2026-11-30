package com.networkinspector.pro.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.system.measureTimeMillis

@Composable
fun InternetTestPage() {
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اختبار الإنترنت", style = MaterialTheme.typography.titleLarge)
        Text("يقوم الاختبار باختبارات حقيقية ويحتاج اتصالًا بالإنترنت.")
        Button(enabled = !running, onClick = {
            running = true
            result = null
        }) { Text(if (running) "جارٍ الاختبار..." else "بدء الاختبار") }

        LaunchedEffect(running) {
            if (running) {
                val text = withContext(Dispatchers.IO) { runRealTest() }
                result = text
                running = false
            }
        }
        result?.let { Card(Modifier.fillMaxWidth()) { Text(it, modifier = Modifier.padding(16.dp)) } }
    }
}

private fun runRealTest(): String {
    val client = OkHttpClient.Builder().followRedirects(true).build()
    val latencies = mutableListOf<Long>()
    repeat(3) {
        val ms = measureTimeMillis {
            try {
                val response = client.newCall(Request.Builder().url("https://www.cloudflare.com/cdn-cgi/trace").build()).execute()
                response.use { it.body?.bytes() }
            } catch (_: Exception) { }
        }
        latencies += ms
    }
    val successful = latencies.count { it > 0 }
    val avg = latencies.average().toInt()
    val jitter = if (latencies.size > 1) latencies.zipWithNext { a, b -> kotlin.math.abs(a - b) }.average().toInt() else 0
    return "زمن الاستجابة المتوسط: ${avg} ms\nالتذبذب: ${jitter} ms\nمحاولات ناجحة: $successful من 3\nقد يفشل الاختبار بسلامة على شبكات تستخدم حظرًا أو إعادة توجيه DNS."
}
