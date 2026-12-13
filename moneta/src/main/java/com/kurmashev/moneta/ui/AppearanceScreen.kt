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
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(C.Header)
                .statusBarsPadding().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Внешний вид", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Preview()

            Section("Иконка приложения")
            val iconId by AppIcons.current.collectAsState()
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).pressable(onClick = onAppIcon).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(iconId, 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(AppIcons.variant(iconId).title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text("6 вариантов · ZENI Signature Icons", color = C.Dim, fontSize = 12.sp)
                }
                Text("Изменить", color = C.Gold, fontSize = 14.sp)
            }

            Section("Тема")
            val options = THEMES.map { it.id to it } + listOf("system" to null)
            options.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (id, p) ->
                        ThemeCard(p, id == Appearance.themeId, Modifier.weight(1f)) {
                            set { Appearance.themeId = id; if (id == "exchange") { Appearance.coloredAmounts = true; Appearance.chart = "bar" } }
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
    val dark = THEMES[0]; val light = THEMES.first { it.id == "light" }
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).border(2.dp, if (selected) C.Gold else C.CardHi, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(11.dp))) {
            if (p != null) Mini(p, Modifier.fillMaxSize())
            else Row(Modifier.fillMaxSize()) { Mini(light, Modifier.weight(1f).fillMaxHeight()); Mini(dark, Modifier.weight(1f).fillMaxHeight()) }
            if (selected) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).clip(CircleShape).background(C.Gold),
                contentAlignment = Alignment.Center) { Icon(Icons.Filled.Check, null, tint = C.OnAccent, modifier = Modifier.size(14.dp)) }
        }
        Spacer(Modifier.height(6.dp))
        Text(p?.name ?: "Как в системе", color = C.Text, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun Mini(p: Palette, modifier: Modifier) {
    Column(modifier.background(Color(p.bg))) {
        Box(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)).background(Color(p.header)))
        Spacer(Modifier.height(6.dp))
        Box(Modifier.padding(horizontal = 6.dp).fillMaxWidth().height(16.dp).clip(RoundedCornerShape(5.dp)).background(Color(p.card)))
        Spacer(Modifier.height(4.dp))
        Box(Modifier.padding(horizontal = 6.dp).fillMaxWidth(0.7f).height(16.dp).clip(RoundedCornerShape(5.dp)).background(Color(p.card)))
        Spacer(Modifier.weight(1f))
        Box(Modifier.align(Alignment.End).padding(6.dp).size(14.dp).clip(CircleShape).background(Color(p.accent)))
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
