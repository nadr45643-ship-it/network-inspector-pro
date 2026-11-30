package com.networkinspector.pro.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun NetworkSelectionPage() {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اختيار الشبكة", style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تعتمد قائمة الشبكات واختيارها على واجهات Android، ودعم المصنع، وحساب شركة الاتصالات.")
                Text("لا يمكن لهذا التطبيق ادعاء تغيير الشبكة أو ضمان نجاحه إذا منع النظام الواجهة المباشرة.")
                Button(onClick = {
                    val intents = listOf(
                        Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS),
                        Intent(Settings.ACTION_WIRELESS_SETTINGS)
                    )
                    for (intent in intents) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        if (intent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(intent)
                            break
                        }
                    }
                }) { Text("فتح إعدادات اختيار الشبكة") }
            }
        }
    }
}
