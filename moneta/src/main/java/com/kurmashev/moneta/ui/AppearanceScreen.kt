package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** «Ещё» → «Внешний вид»: тема и варианты оформления, всё видно сразу на примере */
@Composable
fun AppearanceScreen(onAppIcon: () -> Unit = {}, onBack: () -> Unit) {
    fun set(block: () -> Unit) { block(); Appearance.save() }
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop("Внешний вид", onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp)) {
            Preview()

            Section("Иконка приложения")
            val iconId by AppIcons.current.collectAsState()
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).pressable(onClick = onAppIcon).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(iconId, 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(AppIcons.variant(iconId).title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text("${AppIcons.ALL.size} вариантов", color = C.Dim, fontSize = 12.sp)
                }
                Text("Изменить", color = C.Gold, fontSize = 14.sp)
            }

            Section("Тема")
            val options = THEMES.map { it.id to it } + listOf("system" to null)
            options.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (id, p) ->
                        ThemeCard(p, id == Appearance.themeId, Modifier.weight(1f)) {
                            set { Appearance.themeId = id }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(10.dp))
            }

            Section("Суммы")
            Segmented(listOf("Цветные: + зелёные, − красные" to true, "Обычные" to false), Appearance.coloredAmounts) { set { Appearance.coloredAmounts = it } }
            Section("Шапка экранов")
            Segmented(listOf("Цветная" to false, "Минимальная" to true), Appearance.flatHeader) { set { Appearance.flatHeader = it } }
            BackdropSection()

            Section("Картинка в шапке")
            if (Backdrop.active) Text("Пока включён фон приложения, отдельная картинка в шапке не показывается",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
            Text(if (C.isLight) "Для светлых тем — свой набор; тёмные темы помнят свой выбор" else "Для тёмных тем; у светлых тем — свой набор",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
            (if (C.isLight) HeaderArt.LIGHT else HeaderArt.ALL).chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { a ->
                        val sel = if (C.isLight) a.id == Appearance.headerArtLight else a.id == Appearance.headerArt
                        HeaderArtCard(a, sel, Modifier.weight(1f)) { set { if (C.isLight) Appearance.headerArtLight = a.id else Appearance.headerArt = a.id } }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(10.dp))
            }
            Section("Прицел сканера чеков")
            ScanFramePicker(Appearance.scanFrame) { set { Appearance.scanFrame = it } }
            Spacer(Modifier.height(10.dp))
            Segmented(listOf("Снимать самому" to true, "Только по кнопке" to false), Appearance.scanAuto) { set { Appearance.scanAuto = it } }
            Spacer(Modifier.height(8.dp))
            Segmented(listOf("Камера ZENI" to true, "Сканер Google" to false), Appearance.scanOwn) { set { Appearance.scanOwn = it } }
            Text("Прицелы работают в камере ZENI. У сканера Google своя синяя рамка, её изменить нельзя.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Section("Иконки")
            IconStyleSettings { Appearance.save() }
            Section("Цвета категорий")
            Segmented(listOf("Спокойные" to true, "Как есть" to false), Appearance.calmColors) { set { Appearance.calmColors = it } }
            Section("Диаграмма на главной")
            Segmented(listOf("Кольцо" to "donut", "Полоса" to "bar"), Appearance.chart) { set { Appearance.chart = it } }
            Section("Подписи у вкладок внизу")
            Segmented(listOf("Показывать" to true, "Только значки" to false), Appearance.navLabels) { set { Appearance.navLabels = it } }
            Section("Размер текста")
            Segmented(listOf("A−" to 0.9f, "A" to 1f, "A+" to 1.12f, "A++" to 1.25f), Appearance.fontScale) { set { Appearance.fontScale = it } }
            Section("Шрифт")
            Segmented(listOf("Manrope" to true, "Системный" to false), Appearance.brandFont) { set { Appearance.brandFont = it } }
            Section("После записи операции")
            Segmented(listOf("Плашка с анимацией" to true, "Без анимации" to false), Appearance.saveAnim) { set { Appearance.saveAnim = it } }
            Section("Виброотклик")
            Segmented(listOf("Включён" to true, "Выключен" to false), Appearance.haptics) { set { Appearance.haptics = it } }
            Section("Звук при записи")
            Segmented(listOf("Выключен" to false, "Короткий сигнал" to true), Appearance.sounds) { set { Appearance.sounds = it }; if (it) SaveSound.play() }
            Text("Если в системе включено «Удалить анимации», карточка появляется без движения. Сигнал звучит по громкости мультимедиа.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Section("Мой прогресс: уровни и достижения")
            Segmented(listOf("Включён" to true, "Выключен" to false), Appearance.game) { set { Appearance.game = it } }
            Text("Опыт начисляется за аккуратный учёт: записи, чеки, сверки и обзоры. Траты на него не влияют. " +
                "Выключите, если не нужно, — данные учёта от этого не меняются.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(24.dp))
            Text("Настройки сохраняются сразу и действуют на всех экранах.", color = C.Dim, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(title, color = C.Dim, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
}

@Composable
private fun <T> Segmented(options: List<Pair<String, T>>, selected: T, onPick: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(4.dp)) {
        options.forEach { (label, v) ->
            val sel = v == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (sel) C.Gold else Color.Transparent)
                    .clickable { onPick(v) }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) { Text(label, color = if (sel) C.OnAccent else C.Text, fontSize = 14.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal) }
        }
    }
}

/** Миниатюра темы: фон, шапка, карточка и акцент */
@Composable
private fun ThemeCard(p: Palette?, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val dark = THEMES[0]; val light = THEMES.first { it.id == LIGHT_THEME }
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        // карточка-образец, как в концепции владельца: «Баланс», сумма, список и кнопка «+» в цветах темы
        Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(18.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) C.Gold else C.CardHi, RoundedCornerShape(18.dp))) {
            if (p != null) Mini(p, Modifier.fillMaxSize())
            else Row(Modifier.fillMaxSize()) { Mini(light, Modifier.weight(1f).fillMaxHeight(), short = true); Mini(dark, Modifier.weight(1f).fillMaxHeight(), short = true) }
            if (selected) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp).clip(CircleShape).background(C.Gold),
                contentAlignment = Alignment.Center) { Icon(Icons.Filled.Check, null, tint = C.OnAccent, modifier = Modifier.size(14.dp)) }
        }
        Spacer(Modifier.height(6.dp))
        Text(p?.name ?: "Как в системе", color = C.Text, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun Mini(p: Palette, modifier: Modifier, short: Boolean = false) {
    Column(modifier.background(Color(p.bg)).padding(8.dp)) {
        Text("Баланс", color = Color(p.dim), fontSize = 10.sp, maxLines = 1)
        Text(if (short) "56 ₸" else "56 073 ₸", color = Color(p.text), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(p.card)).padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(1f, 0.65f, 0.8f).forEach { w ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color(p.accent)))
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.fillMaxWidth(w).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(p.dim).copy(alpha = 0.35f)))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.align(Alignment.End).size(20.dp).clip(CircleShape).background(Color(p.accent)), contentAlignment = Alignment.Center) {
            Text("+", color = Color(p.onAccent), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** «Фон приложения» (Adaptive Background Engine): свой выбор для каждой темы, просмотр, интенсивность, выключение */
@Composable
private fun BackdropSection() {
    Section("Фон приложения")
    val theme = Appearance.palette
    val sets = Backdrop.setsFor(theme.id)
    if (sets.isEmpty()) {
        Text("Для темы «${theme.name}» фоны появятся позже — сейчас оригинальное оформление.", color = C.Dim, fontSize = 13.sp)
        return
    }
    val cfg = Backdrop.cfg(theme.id)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).clickable { Backdrop.update(theme.id) { it.copy(on = !it.on) } }
        .padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Показывать фон", color = C.Text, fontSize = 15.sp)
            Text("Тема «${theme.name}» · выбор запоминается для каждой темы", color = C.Dim, fontSize = 12.sp)
        }
        androidx.compose.material3.Switch(cfg.on, { v -> Backdrop.update(theme.id) { it.copy(on = v) } },
            colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = C.Gold, checkedThumbColor = C.OnAccent))
    }
    Spacer(Modifier.height(10.dp))
    val all: List<Backdrop.Bg?> = listOf<Backdrop.Bg?>(null) + sets
    all.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { b ->
                val sel = if (b == null) !cfg.on || cfg.id == Backdrop.NONE else cfg.on && cfg.id == b.id
                Column(Modifier.weight(1f).clickable {
                    Backdrop.update(theme.id) { if (b == null) it.copy(on = false) else it.copy(id = b.id, on = true, intensity = it.intensity.coerceAtLeast(10)) }
                }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().aspectRatio(9f / 16f).clip(RoundedCornerShape(12.dp)).background(Color(theme.bg))
                        .border(if (sel) 2.dp else 1.dp, if (sel) C.Gold else C.CardHi, RoundedCornerShape(12.dp))) {
                        if (b != null) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(b.thumb), b.title,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                            alpha = if (sel) Backdrop.alpha().coerceAtLeast(0.15f) else 1f)
                        else Text("Без фона", color = C.Dim, fontSize = 11.sp, modifier = Modifier.align(Alignment.Center))
                        if (sel) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp).clip(CircleShape).background(C.Gold),
                            contentAlignment = Alignment.Center) { Icon(Icons.Filled.Check, null, tint = C.OnAccent, modifier = Modifier.size(12.dp)) }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(b?.title ?: "Оригинал", color = C.Text, fontSize = 12.sp, maxLines = 1)
                }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(8.dp))
    }
    // интенсивность: 0 % — фон не виден (как выключен), 100 % — как на картинке
    var v by remember(theme.id) { mutableStateOf(cfg.intensity.toFloat()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Интенсивность", color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text("${v.toInt()} %", color = C.Dim, fontSize = 14.sp)
    }
    androidx.compose.material3.Slider(v, { v = it }, valueRange = 0f..100f, enabled = cfg.on,
        onValueChangeFinished = { Backdrop.update(theme.id) { it.copy(intensity = v.toInt()) } },
        colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = C.Gold, activeTrackColor = C.Gold))
}

@Composable
private fun HeaderArtCard(a: HeaderArt.Art, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        val res = HeaderArt.preview(a)
        Box(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(14.dp)).background(C.Bg)
            .border(if (selected) 2.dp else 1.dp, if (selected) C.Gold else C.CardHi, RoundedCornerShape(14.dp))) {
            if (res != null) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(res), a.title,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Text("—", color = Color.Gray, fontSize = 20.sp, modifier = Modifier.align(Alignment.Center))
            if (selected) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp).clip(CircleShape).background(C.Gold),
                contentAlignment = Alignment.Center) { Icon(Icons.Filled.Check, null, tint = C.OnAccent, modifier = Modifier.size(12.dp)) }
        }
        Spacer(Modifier.height(5.dp))
        Text(a.title, color = C.Text, fontSize = 12.sp, maxLines = 1)
    }
}

/** Живой пример: как будут выглядеть строки категорий */
@Composable
private fun Preview() {
    val sample = listOf(Triple("Продукты", "cart", 0xFFF2B655), Triple("Кафе", "restaurant", 0xFFE8774A), Triple("Транспорт", "taxi", 0xFFD96BB5))
    val sums = listOf(27995.0, 18906.0, 9172.0)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Card).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Пример", color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(34.dp).clip(CircleShape).background(C.Gold), contentAlignment = Alignment.Center) {
                Text("+", color = C.OnAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text("56 073 ₸", color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        sample.forEachIndexed { i, (n, ic, col) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                CatIcon(ic, col, 38)
                Spacer(Modifier.width(12.dp))
                Text(n, color = C.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text("${Math.round(sums[i] / 560.73)}%", color = C.Dim, fontSize = 13.sp)
                Spacer(Modifier.width(10.dp))
                Text(com.kurmashev.moneta.data.money(sums[i], "KZT"), color = if (i == 0) C.Expense else C.Text, fontSize = 15.sp)
            }
        }
    }
}
