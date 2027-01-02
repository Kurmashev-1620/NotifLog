package com.kurmashev.moneta
import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.*
import com.kurmashev.moneta.ui.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w393dp-h1000dp-xhdpi")
class RenderTmpTest {
    @get:Rule val compose = createComposeRule()
    private fun shot(name: String, c: @androidx.compose.runtime.Composable () -> Unit) {
        Appearance.saveAnim = false
        var v: android.view.View? = null
        compose.setContent { v = androidx.compose.ui.platform.LocalView.current; MonetaTheme { c() } }
        compose.waitForIdle(); val vv = v!!; val b = Bitmap.createBitmap(vv.width, vv.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { vv.draw(android.graphics.Canvas(b)) }
        val o = java.io.ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.PNG, 100, o)
        java.util.Base64.getEncoder().encodeToString(o.toByteArray()).chunked(4000).forEachIndexed { i, s -> println("IMG|$name|$i|$s|") }
    }
    @Test fun picker() = shot("picker") { Column(Modifier.fillMaxWidth().background(C.Bg).padding(16.dp)) { ScanFramePicker(ScanFrame.AIM) {} } }
    @Test fun big() = shot("big") { Column(Modifier.fillMaxWidth().background(Color.Black)) {
        ScanFrame.entries.chunked(2).forEach { r -> Row { r.forEach { f -> Canvas(Modifier.weight(1f).aspectRatio(.75f).padding(3.dp).background(Color(0xFF5A4A3E))) {
            val q = listOf(.2f to .14f, .74f to .1f, .8f to .88f, .26f to .92f).map { (x, y) -> Offset(x * size.width, y * size.height) }
            drawPath(Path().apply { moveTo(q[0].x, q[0].y); q.drop(1).forEach { lineTo(it.x, it.y) }; close() }, Color(0xFFECE9E2))
            drawScanFrame(f, q, 3.3f, true, f == ScanFrame.PIXEL) } } } } } }
}
