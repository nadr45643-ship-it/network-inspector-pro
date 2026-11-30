package com.networkinspector.pro.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Cyan = Color(0xFF00D4FF)
val Green = Color(0xFF65D67A)
val Amber = Color(0xFFFFC857)
val Red = Color(0xFFFF5D73)
val Dark = Color(0xFF08111F)
val Card = Color(0xFF102136)

private val darkScheme = darkColorScheme(
    primary = Cyan,
    secondary = Green,
    tertiary = Amber,
    background = Dark,
    surface = Card,
    onSurface = Color(0xFFF1F6FC)
)

private val Cairo = FontFamily.SansSerif // يمكن استبدالها بخط Cairo المضمّن كـ font asset

@Composable
fun NetworkInspectorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkScheme,
        typography = Typography(
            bodyLarge = TextStyle(Cairo, 16.sp),
            bodyMedium = TextStyle(Cairo, 14.sp),
            titleLarge = TextStyle(Cairo, 22.sp, FontWeight.Bold),
            titleMedium = TextStyle(Cairo, 17.sp, FontWeight.Bold)
        ),
        shapes = Shapes(extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp)),
        content = content
    )
}
