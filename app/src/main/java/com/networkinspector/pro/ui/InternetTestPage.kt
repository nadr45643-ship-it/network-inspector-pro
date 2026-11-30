package com.networkinspector.pro.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.system.measureTimeMillis

@Composable
fun InternetTestPage() {
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اختبار الإنترنت", style = MaterialTheme.typography.titleLarge)
        Text("اختبار حقيقي عبر شبكة الإنترنت؛ يعمل فقط عند توفر اتصال فعلي.")
        Button(enabled = !running, onClick = { running = true; result = null }) {
            Text(if (running) "جارٍ الاختبار..." else "بدء الاختبار")
        }

        LaunchedEffect(running) {
            if (running) {
                result = withContext(Dispatchers.IO) { runRealTest() }
                running = false
            }
        }
        result?.let { Card(Modifier.fillMaxWidth()) { Text(it, Modifier.padding(16.dp)) } }
    }
}

private fun runRealTest(): String {
    val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    val pingTimes = mutableListOf<Long>()
    var dnsTime: Long? = null
    repeat(4) {
        val elapsed = measureTimeMillis {
            try {
                client.newCall(Request.Builder().url("https://www.cloudflare.com/cdn-cgi/trace").build()).execute().use { it.body?.bytes() }
            } catch (_: Exception) { }
        }
        pingTimes += elapsed
    }

    var downloadKbps: Long? = null
    try {
        val elapsed = measureTimeMillis {
            client.newCall(Request.Builder().url("https://speed.cloudflare.com/__down?bytes=1000000").build()).execute().use { it.body?.bytes() }
        }
        downloadKbps = if (elapsed > 0) 8000L * 1000L / elapsed else null
    } catch (_: Exception) { }

    var uploadKbps: Long? = null
    try {
        val payload = ByteArray(128 * 1024) { 65 }
        val elapsed = measureTimeMillis {
            val body = payload.toRequestBody("application/octet-stream".toMediaType())
            client.newCall(Request.Builder().url("https://speed.cloudflare.com/__up").post(body).build()).execute().use { it.close() }
        }
        uploadKbps = if (elapsed > 0) 1024L * 1024L / elapsed else null
    } catch (_: Exception) { }

    val samples = pingTimes.filter { it > 0 }
    val avgPing = if (samples.isEmpty()) null else samples.average().toLong()
    val jitter = if (samples.size > 1) samples.zipWithNext { a, b -> abs(a - b) }.average().toLong() else 0
    val loss = ((4 - pingTimes.count { it in 1..10000 }) * 25).coerceIn(0, 100)

    return buildString {
        appendLine("متوسط Ping: ${avgPing?.let { "$it ms" } ?: "غير متاح"}")
        appendLine("Jitter: $jitter ms")
        appendLine("فقدان الحزم المقدر: $loss٪")
        appendLine("تنزيل: ${downloadKbps?.let { "$it Kbps" } ?: "غير متاح"}")
        appendLine("رفع: ${uploadKbps?.let { "$it Kbps" } ?: "غير متاح"}")
        if (dnsTime != null) appendLine("DNS: $dnsTime ms")
        append("يعتمد فقدان الحزم على استجابة اختبارات HTTP ولا يعادل مقياس ICMP احترافيًا.")
    }
}
