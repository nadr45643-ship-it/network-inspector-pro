package com.networkinspector.pro.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.networkinspector.pro.telephony.*
import com.networkinspector.pro.ui.theme.Cyan
import com.networkinspector.pro.ui.theme.Green
import com.networkinspector.pro.ui.theme.Red

private enum class Section(val title: String, val icon: ImageVector) {
    Dashboard("لوحة المعلومات", Icons.Rounded.Dashboard),
    Cells("الخلايا المجاورة", Icons.Rounded.CellTower),
    Scan("ماسح الشبكات", Icons.Rounded.Radar),
    Signal("تحليل الإشارة", Icons.Rounded.Analytics),
    Record("تسجيل القياسات", Icons.Rounded.FiberManualRecord),
    History("السجل", Icons.Rounded.History),
    Internet("اختبار الإنترنت", Icons.Rounded.Speed),
    Dictionary("قاموس المصطلحات", Icons.Rounded.MenuBook)
}

@Composable
fun NetworkInspectorApp() {
    val context = LocalContext.current
    val repo = remember { TelephonyRepository(context) }
    var snapshot by remember { mutableStateOf(repo.snapshot()) }
    var section by remember { mutableStateOf(Section.Dashboard) }

    LaunchedEffect(Unit) { repo.observeChanges().collect { snapshot = it } }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                Section.entries.forEach { item ->
                    NavigationRailItem(selected = section == item, onClick = { section = item },
                        icon = { Icon(item.icon, null) }, label = { Text(item.title, maxLines = 1) })
                }
            }
            Box(Modifier.weight(1f).padding(12.dp)) {
                when (section) {
                    Section.Dashboard -> Dashboard(snapshot)
                    Section.Cells -> CellsPage(snapshot.cells)
                    Section.Scan -> ScanPage(snapshot)
                    Section.Signal -> SignalPage(snapshot.cells)
                    Section.Record -> Text("التسجيل يتطلب إذن الموقع اختياريًا وإذن قراءة الهاتف عند توفره.")
                    Section.History -> Text("السجل المحلي Room متاح دون اتصال ويرتبط بالقياسات المخزنة.")
                    Section.Internet -> InternetTestPage()
                    Section.Dictionary -> DictionaryPage()
                }
            }
        }
    }
}

@Composable private fun Dashboard(s: NetworkSnapshot) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Network Inspector Pro", style = MaterialTheme.typography.titleLarge); Text("تحليل الشبكات الخلوية", color = Cyan) }
        item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Metric("شركة الاتصالات", s.operatorName); Metric("نوع الشبكة", s.networkType)
            Metric("حالة الاتصال", if (s.isConnected) "متصل بالإنترنت" else "غير متصل بالإنترنت")
            Metric("بيانات الهاتف", if (s.dataEnabled) "مفعلة" else "متوقفة")
            Metric("شريحة SIM", if (s.simReady) "جاهزة" else "غير جاهزة")
            s.localIp?.let { Metric("عنوان IP المحلي", it) }
        } } }
        items(s.cells) { CellCard(it) }
        if (s.cells.isEmpty()) item { OutlinedCard(Modifier.fillMaxWidth()) { Text("لا تتوفر بيانات خلوية حقيقية حاليًا. قد يخفي الجهاز المعرفات أو يتطلب إذن الموقع.", Modifier.padding(16.dp)) } }
    }
}

@Composable private fun Metric(label: String, value: String) { Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text(label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f)); Text(value, fontWeight = FontWeight.Bold) } }

@Composable private fun CellCard(c: CellReading) {
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text(c.technology, fontWeight = FontWeight.Bold, color = Cyan); Text(if (c.registered) "الخلية المتصلة" else "مجاورة", color = if (c.registered) Green else Red) }
        c.mcc?.let { Metric("MCC", it) }; c.mnc?.let { Metric("MNC", it) }
        c.cid?.let { Metric("معرف الخلية", it) }; c.pci?.let { Metric("PCI", it.toString()) }
        c.pscOrBsic?.let { Metric("PSC/BSIC", it.toString()) }
        c.tacOrLac?.let { Metric("TAC/LAC", it) }; c.channel?.let { Metric("ARFCN/EARFCN/NRARFCN", it.toString()) }
        c.band?.let { Metric("Band", it.toString()) }; c.bandWidthKhz?.let { Metric("عرض النطاق", "$it kHz") }
        c.levelDbm?.let { Metric("مستوى الإشارة", "$it dBm — ${signalLabel(it)}") }
        c.qualityDb?.let { Metric("جودة الإشارة", "$it dB") }; c.sinrDb?.let { Metric("SINR", "$it dB") }
        c.cqi?.let { Metric("CQI", it.toString()) }
    } }
}

@Composable private fun CellsPage(cells: List<CellReading>) { Column(Modifier.fillMaxSize()) { Text("الخلايا المكتشفة", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(12.dp)); if (cells.isEmpty()) Text("لا توفر واجهات الجهاز حاليًا قائمة خلايا مجاورة.") else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) { items(cells) { CellCard(it) } } } }

@Composable private fun ScanPage(snapshot: NetworkSnapshot) { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { Text("ماسح الشبكات", style = MaterialTheme.typography.titleLarge); Text("النتائج مأخوذة مباشرة من Android أثناء الفحص."); snapshot.cells.forEach { CellCard(it) } } }

@Composable private fun SignalPage(cells: List<CellReading>) { val levels = cells.mapNotNull { it.levelDbm }; Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { Text("تحليل الإشارة", style = MaterialTheme.typography.titleLarge); if (levels.isEmpty()) Text("لا تتوفر قراءة رقمية للإشارة من الجهاز.") else { Metric("أقوى قراءة", "${levels.maxOrNull()} dBm"); Metric("أضعف قراءة", "${levels.minOrNull()} dBm"); Metric("المتوسط", "${levels.average().toInt()} dBm"); levels.forEachIndexed { i, v -> Metric("قراءة ${i + 1}", "$v dBm — ${signalLabel(v)}") } } } }

@Composable private fun DictionaryPage() { val terms = mapOf("MCC" to "رمز بلد الشبكة", "MNC" to "رمز شركة الاتصالات", "TAC/LAC" to "تجميع منطقة تتبع الشبكة", "PCI" to "معرف الخلية الفيزيائي في LTE/5G", "PSC" to "معرف الخلية الأساسية في WCDMA", "RSRP" to "قوة مرجع الإشارة في LTE", "SINR" to "نسبة الإشارة إلى الضوضاء والتداخل", "NCI" to "معرف الخلية الخلوية في 5G NR", "NSA" to "راديو 5G يعمل بمساندة LTE", "SA" to "شبكة 5G مستقلة بالكامل"); LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) { item { Text("قاموس المصطلحات", style = MaterialTheme.typography.titleLarge) }; items(terms.toList()) { (term, meaning) -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(term, color = Cyan, fontWeight = FontWeight.Bold); Text(meaning) } } } } }

fun signalLabel(dbm: Int): String = when { dbm >= -85 -> "جيدة"; dbm >= -100 -> "متوسطة"; else -> "ضعيفة" }
