package com.networkinspector.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.networkinspector.pro.ui.NetworkInspectorApp
import com.networkinspector.pro.ui.theme.NetworkInspectorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            // رفض الأذونات لا يمنع عرض بيانات الراديو العامة المتاحة من النظام.
            // الموقع يقرأ فقط عند بدء تسجيل جلسة والضغط على زر التسجيل.
        }.launch(arrayOf(
            android.Manifest.permission.READ_PHONE_STATE,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ))

        setContent {
            NetworkInspectorTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        NetworkInspectorApp()
                    }
                }
            }
        }
    }
}
