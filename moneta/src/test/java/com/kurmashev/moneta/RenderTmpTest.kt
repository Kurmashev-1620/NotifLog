package com.kurmashev.moneta

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.ui.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w393dp-h873dp-xhdpi")
class RenderTmpTest {
    @get:Rule val compose = createComposeRule()
    private fun shot(theme: String, scale: Float) {
        Appearance.themeId = theme; Appearance.fontScale = scale
        var v: android.view.View? = null
        compose.setContent { v = androidx.compose.ui.platform.LocalView.current; MonetaTheme { Column(Modifier.testTag("x").fillMaxWidth().background(C.Bg)) {
            ZeniTop("Бюджеты на месяц", onBack = {})
            ZeniTop("CAPITAL/KZT", "остатки + доходы − расходы, по курсу дня", {}) { Text("₸ KZT", color = C.Text, fontSize = 13.sp) }
            ZeniTop("Очень длинное название магазина в чеке", onBack = {}) { IconButton({}) { Icon(Icons.Filled.DeleteOutline, null, tint = C.Expense) } }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ZMainButton({}, Modifier.fillMaxWidth()) { Icon(Icons.Filled.Login, null); Spacer(Modifier.width(8.dp)); Text("Войти через Google", fontSize = 16.sp) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZMainButton({}, Modifier.weight(1f)) { Icon(Icons.Filled.Sync, null); Spacer(Modifier.width(6.dp)); Text("Синхронизировать") }
                    ZSoftButton({}, Modifier.weight(1f)) { Icon(Icons.Filled.TableChart, null, tint = C.Mint); Spacer(Modifier.width(6.dp)); Text("Таблица", color = C.Text) } }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZSoftButton({}, Modifier.weight(1f)) { Text("Отмена") }
                    ZMainButton({}, Modifier.weight(1f), container = Color(0xFFE5484D), onContainer = Color.White) { Text("Удалить", fontSize = 16.sp) } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZSoftButton({}) { Text("Отклонить", color = C.Dim) }
                    ZSoftButton({}, Modifier.weight(1f)) { Text("Позже", color = C.Text) }
                    ZMainButton({}, Modifier.weight(1f), enabled = false) { Text("Сохранить") } }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Card).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZPickButton({}, Modifier.weight(1f), arrow = false) { Icon(Icons.Filled.CalendarMonth, null, tint = C.Mint); Spacer(Modifier.width(6.dp)); Text("31 декабря", color = C.Text, maxLines = 1) }
                        ZPickButton({}, Modifier.weight(1f)) { Text("Kaspi Gold · ₸", color = C.Text, maxLines = 1) } }
                    ZPickButton({}, Modifier.fillMaxWidth()) { Text("Категория: Продукты", color = C.Text) }
                    ZPickButton({}) { Text("Валюта: KZT ₸", color = C.Text) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZMainButton({}, compact = true) { Text("Оплачено — записать") }
                        ZSoftButton({}, compact = true) { Text("Пропустить", color = C.Text) } } }
                ZSoftButton({}, Modifier.fillMaxWidth()) { Text("Это отдельная операция — на проверку") }
                ZeniButton("Прежняя главная", Modifier.fillMaxWidth()) {}
                ZeniSecondaryButton("Прежняя вторая", Modifier.fillMaxWidth()) {}
            } } } }
        compose.waitForIdle(); val vv = v!!; val b = Bitmap.createBitmap(vv.width, vv.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { vv.draw(android.graphics.Canvas(b)) }
        val o = java.io.ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.PNG, 100, o)
        java.util.Base64.getEncoder().encodeToString(o.toByteArray()).chunked(4000).forEachIndexed { i, s -> println("IMG|$theme$scale|$i|$s|") }
        Appearance.themeId = "zeni"; Appearance.fontScale = 1f
    }
    @Test fun dark() = shot("zeni", 1f)
    @Test fun light() = shot("arctic", 1f)
    @Test fun big() = shot("zeni", 1.3f)
}
