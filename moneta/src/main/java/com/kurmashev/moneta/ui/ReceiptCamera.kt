package com.kurmashev.moneta.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.kurmashev.moneta.scan.Quad
import com.kurmashev.moneta.scan.ReceiptFinder
import com.kurmashev.moneta.scan.ReceiptShot
import com.kurmashev.moneta.scan.ReceiptTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import kotlin.math.exp
import kotlin.math.sin

/** Снимок на проверке: весь кадр и вырезанный чек (null — не нашли) */
private class Shot(val full: Bitmap, val crop: Bitmap?, val cut: Boolean)

/**
 * Камера чеков ZENI: прицел сам находит чек и едет за ним, затем снимок — автоматически или кнопкой.
 * Перед сохранением снимок всегда показывается: можно переснять или взять весь кадр. Дальше — обычный путь чека (ReceiptQueue.add).
 */
@Composable
fun ReceiptCamera(onShot: (Uri) -> Unit, onGallery: () -> Unit, onGoogle: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var allowed by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var refused by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it; refused = !it }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { ReceiptShot.clean(ctx) }; if (!allowed) ask.launch(Manifest.permission.CAMERA) }
    // камера рассчитана на вертикальный экран
    DisposableEffect(Unit) {
        val a = ctx as? Activity; val was = a?.requestedOrientation
        a?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose { if (was != null) a.requestedOrientation = was }
    }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()) {
            var shot by remember { mutableStateOf<Shot?>(null) }
            val s = shot
            when {
                s != null -> Review(s, onRetry = { shot = null }, onShot = onShot)
                allowed -> Live(onShot = { shot = it }, onGallery = onGallery, onGoogle = onGoogle, onClose = onClose)
                else -> Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.PhotoCamera, null, tint = C.Gold, modifier = Modifier.size(48.dp))
                    Text("Чтобы снимать чеки, разрешите ZENI доступ к камере", color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 16.dp))
                    ZMainButton({
                        if (refused) ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        else ask.launch(Manifest.permission.CAMERA)
                        if (refused) onClose()
                    }, Modifier.fillMaxWidth()) { Text(if (refused) "Открыть настройки" else "Разрешить") }
                    Spacer(Modifier.height(10.dp))
                    ZSoftButton(onGoogle, Modifier.fillMaxWidth()) { Text("Сканер Google") }
                    TextButton(onClose) { Text("Закрыть", color = Color.White) }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Live(onShot: (Shot) -> Unit, onGallery: () -> Unit, onGoogle: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current; val owner = LocalLifecycleOwner.current; val view = LocalView.current
    val scope = rememberCoroutineScope()
    val still = remember { SaveFeedback.motionOff(ctx) }
    var target by remember { mutableStateOf<Quad?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var torch by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    val worker = remember { Executors.newSingleThreadExecutor() }
    val preview = remember { PreviewView(ctx).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE; scaleType = PreviewView.ScaleType.FILL_CENTER } }
    // у показа, поиска и снимка одни и те же пропорции 4:3 — рамка на экране точно совпадает со снимком
    val capture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).setResolutionSelector(ratio(android.util.Size(3264, 2448))).build()
    }

    DisposableEffect(owner) {
        var provider: ProcessCameraProvider? = null; var closed = false
        view.keepScreenOn = true
        val future = ProcessCameraProvider.getInstance(ctx)
        future.addListener({
            if (!closed) try {
                val tracker = ReceiptTracker()
                val look = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setResolutionSelector(ratio(android.util.Size(640, 480))).build()
                look.setAnalyzer(worker) { im ->
                    val q = try { ReceiptFinder.find(ReceiptShot.frame(im)) } catch (_: Exception) { null } finally { im.close() }
                    tracker.update(q, SystemClock.elapsedRealtime())
                    val t = tracker.target; val p = tracker.progress
                    view.post { target = t; progress = p }
                }
                val show = Preview.Builder().setResolutionSelector(ratio(null)).build().also { it.setSurfaceProvider(preview.surfaceProvider) }
                val pr = future.get(); provider = pr
                pr.unbindAll()
                camera = pr.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, show, look, capture)
            } catch (e: Exception) { error = "Камера не открылась. Попробуйте сканер Google или фото из галереи." }
        }, ContextCompat.getMainExecutor(ctx))
        onDispose { closed = true; view.keepScreenOn = false; provider?.unbindAll(); worker.shutdown() }
    }

    fun shoot() {
        if (busy || camera == null) return
        busy = true; Haptic.tick(view)
        capture.takePicture(ContextCompat.getMainExecutor(ctx), object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val live = target
                scope.launch {
                    try {
                        val s = withContext(Dispatchers.Default) {
                            val full = image.use { ReceiptShot.decode(it) }
                            val q = ReceiptFinder.find(ReceiptShot.frame(full)) ?: live
                            Shot(full, ReceiptShot.crop(full, q), q?.cut == true)
                        }
                        onShot(s)
                    } catch (e: Throwable) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        error = "Снимок не получился, попробуйте ещё раз"; busy = false
                    }
                }
            }
            override fun onError(e: ImageCaptureException) { error = "Снимок не получился, попробуйте ещё раз"; busy = false }
        })
    }
    val ready = progress >= 1f
    LaunchedEffect(ready, Appearance.scanAuto) { if (ready && Appearance.scanAuto && error.isEmpty()) shoot() }

    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClose) { Icon(Icons.Filled.Close, "Закрыть", tint = Color.White) }
        Text(Appearance.scanFrame.title, color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        if (camera?.cameraInfo?.hasFlashUnit() == true) IconButton({ torch = !torch; camera?.cameraControl?.enableTorch(torch) }) {
            Icon(if (torch) Icons.Filled.FlashOn else Icons.Filled.FlashOff, if (torch) "Выключить фонарик" else "Включить фонарик", tint = if (torch) C.Gold else Color.White)
        } else Spacer(Modifier.width(48.dp))
    }
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.aspectRatio(3f / 4f).clip(RoundedCornerShape(16.dp))) {
            AndroidView({ preview }, Modifier.fillMaxSize())
            Hud({ target }, { progress }, still, Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures { p -> camera?.cameraControl?.startFocusAndMetering(FocusMeteringAction.Builder(preview.meteringPointFactory.createPoint(p.x, p.y)).build()) }
            })
            val text = when {
                error.isNotEmpty() -> error
                busy -> "Снимаю…"
                target == null -> "Ищу чек…"
                target?.cut == true -> "Отодвиньте телефон: чек не помещается"
                !Appearance.scanAuto -> "Чек найден, нажмите кнопку"
                else -> "Чек найден, держите ровно"
            }
            Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.TopCenter).padding(12.dp).clip(RoundedCornerShape(18.dp)).background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        Side(Icons.Filled.Image, "Галерея", onGallery)
        Box(Modifier.size(78.dp).clip(CircleShape).clickable(enabled = !busy, role = Role.Button) { error = ""; shoot() }
            .semantics { contentDescription = "Снять чек" }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                val w = 4.dp.toPx(); val c = if (ready || busy) Color(0xFF2ECC71) else C.Gold
                drawCircle(Color.White.copy(alpha = 0.35f), style = Stroke(w))
                if (Appearance.scanAuto || busy) drawArc(c, -90f, 360f * if (busy) 1f else progress, false, style = Stroke(w))
                drawCircle(if (busy) c else Color.White, radius = size.minDimension / 2 - w * 2)
            }
        }
        Side(Icons.Filled.CenterFocusStrong, "Прицел") { Appearance.scanFrame = Appearance.scanFrame.next; Appearance.save(); Haptic.tick(view) }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        TextButton({ Appearance.scanAuto = !Appearance.scanAuto; Appearance.save() }) { Text(if (Appearance.scanAuto) "Снимает сам" else "По кнопке", color = C.Gold) }
        TextButton(onGoogle) { Text("Сканер Google", color = Color.White) }
    }
}

private fun ratio(size: android.util.Size?) = ResolutionSelector.Builder()
    .setAspectRatioStrategy(AspectRatioStrategy(AspectRatio.RATIO_4_3, AspectRatioStrategy.FALLBACK_RULE_AUTO))
    .apply { if (size != null) setResolutionStrategy(ResolutionStrategy(size, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)) }.build()

/** Прицел поверх камеры. Положение читается только при рисовании — экран целиком не пересобирается */
@Composable
internal fun Hud(target: () -> Quad?, progress: () -> Float, still: Boolean, modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf(Quad.IDLE) }
    var time by remember { mutableFloatStateOf(2.9f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { now ->
            val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.1f); last = now
            if (!still) time += dt
            val t = target()
            val goal = t?.grow(1.04f) ?: if (still) Quad.IDLE else Quad.IDLE.grow(1f + 0.04f * sin(time * 4))
            val next = if (still) goal else shown.mix(goal, 1 - exp(-dt * 11))
            if (next != shown) shown = next
        }
    }
    Canvas(modifier) {
        drawScanFrame(Appearance.scanFrame, shown.p.map { Offset(it.x * size.width, it.y * size.height) }, time, found = target() != null, done = progress() >= 1f)
    }
}

@Composable
private fun Side(icon: ImageVector, label: String, onClick: () -> Unit) =
    Column(Modifier.width(76.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(48.dp).border(1.5.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Color.White) }
        Text(label, color = Color.White, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
    }

/** Проверка снимка до сохранения */
@Composable
private fun ColumnScope.Review(s: Shot, onRetry: () -> Unit, onShot: (Uri) -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var whole by remember(s) { mutableStateOf(s.crop == null) }
    var saving by remember(s) { mutableStateOf(false) }
    var error by remember(s) { mutableStateOf("") }
    androidx.activity.compose.BackHandler { onRetry() }
    val bmp = if (whole) s.full else s.crop ?: s.full
    Text("Весь чек виден?", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp))
    Text(when {
        error.isNotEmpty() -> error
        s.cut -> "Чек заходит за край кадра: часть строк могла не попасть"
        s.crop == null -> "Границы чека не найдены, взят весь кадр"
        else -> "Проверьте, что видны все товары и итог"
    }, color = if (s.cut || error.isNotEmpty()) Color(0xFFFFB84D) else Color(0xFFB8B8B8), fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
    Image(remember(bmp) { bmp.asImageBitmap() }, "Снимок чека", contentScale = ContentScale.Fit, modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp))
    if (s.crop != null) TextButton({ whole = !whole }, Modifier.align(Alignment.CenterHorizontally)) { Text(if (whole) "Только чек" else "Взять весь кадр", color = C.Gold) }
    ZButtonRow(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
        ZSoftButton(onRetry, enabled = !saving) { Text("Переснять") }
        ZMainButton({
            saving = true
            scope.launch {
                try { onShot(withContext(Dispatchers.IO) { ReceiptShot.save(ctx, bmp) }) }
                catch (e: java.io.IOException) { saving = false; error = "Не удалось сохранить снимок: проверьте свободное место" }
            }
        }, enabled = !saving) { Text(if (saving) "Сохраняю…" else "Использовать") }
    }
}
