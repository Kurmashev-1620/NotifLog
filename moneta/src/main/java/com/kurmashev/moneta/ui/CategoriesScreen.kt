package com.kurmashev.moneta.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.launch

/** Редактор категорий: добавить, изменить, подкатегории, удалить с переносом операций */
@Composable
fun CategoriesScreen(initialType: String = OpType.EXPENSE, onBack: () -> Unit) {
    val dao = MonetaApp.dao
    val cats by Store.categories.collectAsState()
    val usage by remember { dao.usageAll() }.collectAsState(emptyList())
    val counts = usage.associate { it.id to it.n }
    var type by remember { mutableStateOf(initialType) }
    // null — диалог закрыт; Edit(cat = null) — новая категория
    var edit by remember { mutableStateOf<EditReq?>(null) }

    val typeCats = cats.filter { it.type == type }
    val roots = typeCats.filter { it.parentId == null || typeCats.none { p -> p.id == it.parentId } }
        .sortedWith(compareBy<CategoryEntity> { it.sort }.thenBy { it.name })

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(C.Header).statusBarsPadding().padding(bottom = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                    Text("Категории", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(12.dp)).background(C.Card)) {
                    TypeChip("Расходы", type == OpType.EXPENSE) { type = OpType.EXPENSE }
                    TypeChip("Доходы", type == OpType.INCOME) { type = OpType.INCOME }
                }
            }
            Text("В окне добавления частые категории сами встают первыми",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            // Теги из старого приложения можно один раз превратить в подкатегории
            val ctx = LocalContext.current
            val scope = rememberCoroutineScope()
            var tagged by remember { mutableIntStateOf(0) }
            LaunchedEffect(usage) { tagged = TagsToSubs.pending(dao) }
            if (tagged > 0) Row(
                Modifier.padding(horizontal = 12.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(C.CardHi).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("У $tagged операций из импорта есть теги. Сделать из тегов подкатегории?",
                    color = C.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                TextButton({
                    scope.launch {
                        val n = TagsToSubs.run(dao); tagged = 0
                        Toast.makeText(ctx, "Готово: перенесено операций — $n", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Сделать", color = C.Gold) }
            }
            LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = Z.fabSafe)) {
                roots.forEach { r ->
                    val kids = typeCats.filter { it.parentId == r.id }.sortedWith(compareBy<CategoryEntity> { it.sort }.thenBy { it.name })
                    item(key = r.id) {
                        CatLine(r, counts[r.id] ?: 0, 40, Modifier.padding(top = 6.dp), onAddSub = { edit = EditReq(null, r.id) }) {
                            edit = EditReq(r, r.parentId)
                        }
                    }
                    items(kids, key = { it.id }) { k ->
                        CatLine(k, counts[k.id] ?: 0, 30, Modifier.padding(start = 36.dp, top = 3.dp), onAddSub = null) {
                            edit = EditReq(k, k.parentId)
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { edit = EditReq(null, null) }, containerColor = C.Gold, contentColor = C.OnAccent, shape = RoundedCornerShape(18.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(Z.gutter).size(Z.fab)
        ) { Icon(Icons.Filled.Add, "Новая категория") }
    }

    edit?.let { e -> CategoryDialog(e.cat, type, e.parentId, cats, counts) { edit = null } }
}

private data class EditReq(val cat: CategoryEntity?, val parentId: String?)

@Composable
private fun CatLine(c: CategoryEntity, count: Int, size: Int, modifier: Modifier, onAddSub: (() -> Unit)?, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CatIcon(c.icon, c.color, size)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(c.name, color = C.Text, fontSize = if (size > 32) 16.sp else 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (count == 0) "нет операций" else "операций: $count", color = C.Dim, fontSize = 12.sp)
        }
        if (onAddSub != null) TextButton(onAddSub) { Text("+ подкатегория", color = C.Mint, fontSize = 12.sp) }
    }
}

@Composable
fun CategoryDialog(
    cat: CategoryEntity?, type: String, presetParent: String?, cats: List<CategoryEntity>, counts: Map<String, Int>,
    onSaved: (CategoryEntity) -> Unit = {}, onClose: () -> Unit
) {
    val ctx = LocalContext.current
    val dao = MonetaApp.dao
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(cat?.name ?: "") }
    var iconKey by remember { mutableStateOf(cat?.icon ?: "other") }
    var color by remember { mutableLongStateOf(cat?.color ?: PALETTE[cats.size % PALETTE.size]) }
    var parentId by remember { mutableStateOf(presetParent) }
    var parentMenu by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var studio by remember { mutableStateOf(false) }
    // Подкатегории можно задать сразу при создании категории
    val newSubs = remember { mutableStateListOf<String>() }
    var subText by remember { mutableStateOf("") }

    val hasKids = cat != null && cats.any { it.parentId == cat.id }
    val parents = cats.filter { it.type == type && it.parentId == null && it.id != cat?.id }
        .sortedWith(compareBy<CategoryEntity> { it.sort }.thenBy { it.name })
    val parent = parents.firstOrNull { it.id == parentId }

    AlertDialog(
        onDismissRequest = onClose, containerColor = C.Sheet,
        title = {
            Text(when { cat != null -> "Категория"; parent != null -> "Подкатегория"; else -> "Новая категория" }, color = C.Text)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CatIcon(iconKey, color, 44)
                    Spacer(Modifier.width(10.dp))
                    BasicField(name, { name = it }, "Название", Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                // Вложенность: только один уровень, у категории с подкатегориями родителя быть не может
                if (!hasKids) Box {
                    OutlinedButton({ parentMenu = true }) {
                        Text(if (parent == null) "Верхний уровень" else "Внутри: ${parent.name}", color = C.Text, maxLines = 1)
                        Icon(Icons.Filled.ArrowDropDown, null, tint = C.Dim)
                    }
                    DropdownMenu(parentMenu, { parentMenu = false }) {
                        DropdownMenuItem(text = { Text("Верхний уровень") }, onClick = { parentId = null; parentMenu = false })
                        parents.forEach { p ->
                            DropdownMenuItem(text = { Text("Внутри: ${p.name}") }, onClick = { parentId = p.id; parentMenu = false })
                        }
                    }
                }
                // Game 2.0: пассивный доход — для достижений Кийосаки («Богатый папа», «Квадрант I», «Выход из крысиных бегов»)
                if (cat != null && type == com.kurmashev.moneta.data.OpType.INCOME) {
                    var passive by remember { mutableStateOf(cat.id in com.kurmashev.moneta.data.Progress.passiveCats(ctx, cats)) }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Пассивный доход", color = C.Text, fontSize = 14.sp)
                            Text("Проценты, кэшбэк, дивиденды, аренда — для достижений", color = C.Dim, fontSize = 11.sp)
                        }
                        Switch(passive, { v -> passive = v; com.kurmashev.moneta.data.Progress.setPassive(ctx, cat.id, v) },
                            colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
                    }
                }
                // Подкатегории (только у категории верхнего уровня)
                if (parentId == null) {
                    Spacer(Modifier.height(10.dp))
                    Text("Подкатегории", color = C.Dim, fontSize = 12.sp)
                    val existing = if (cat == null) emptyList() else cats.filter { it.parentId == cat.id }.map { it.name }
                    if (existing.isNotEmpty() || newSubs.isNotEmpty()) Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existing.forEach { Text(it, color = C.Text, fontSize = 13.sp,
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(C.CardHi).padding(horizontal = 10.dp, vertical = 6.dp)) }
                        newSubs.forEach { n -> Text("$n  ✕", color = C.OnAccent, fontSize = 13.sp,
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(C.Mint).clickable { newSubs.remove(n) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicField(subText, { subText = it }, "Например: Такси", Modifier.weight(1f))
                        IconButton({
                            val n = subText.trim()
                            if (n.isNotEmpty() && newSubs.none { it.equals(n, true) } && existing.none { it.equals(n, true) }) newSubs.add(n)
                            subText = ""
                        }) { Icon(Icons.Filled.AddCircle, "Добавить подкатегорию", tint = C.Mint) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                // ZENI Icon Studio: вся библиотека, стили, формы, градиенты и точный цвет
                ZeniSecondaryButton("Icon Studio: иконки, стили и цвета", Modifier.fillMaxWidth(), icon = Icons.Filled.Palette) { studio = true }
                Spacer(Modifier.height(10.dp))
                Text("Иконка", color = C.Dim, fontSize = 12.sp)
                LazyVerticalGrid(GridCells.Fixed(6), Modifier.height(170.dp)) {
                    gridItems(ICONS.keys.toList()) { k ->
                        Box(
                            Modifier.padding(3.dp).aspectRatio(1f).clip(CircleShape)
                                .background(if (k == com.kurmashev.moneta.data.IconLook.glyphOf(iconKey)) color.toColor() else C.CardHi)
                                .clickable { iconKey = com.kurmashev.moneta.data.IconLook.pick(iconKey, k) },
                            contentAlignment = Alignment.Center
                        ) {
                            // невыбранная иконка — цвет текста темы: белая на светло-сером круге светлых тем не видна
                            val on = k == com.kurmashev.moneta.data.IconLook.glyphOf(iconKey)
                            Icon(icon(k), null, tint = if (on) Color.White else C.Text, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Цвет", color = C.Dim, fontSize = 12.sp)
                LazyVerticalGrid(GridCells.Fixed(8), Modifier.height(80.dp)) {
                    gridItems(PALETTE) { col ->
                        Box(
                            Modifier.padding(3.dp).aspectRatio(1f).clip(CircleShape).background(col.toColor())
                                .border(2.dp, if (col == color) C.Text else Color.Transparent, CircleShape)
                                .clickable { color = col }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton({
                val n = name.trim()
                if (n.isEmpty()) { Toast.makeText(ctx, "Введите название", Toast.LENGTH_SHORT).show(); return@TextButton }
                if (cats.any { it.id != cat?.id && it.type == type && it.parentId == parentId && it.name.equals(n, true) }) {
                    Toast.makeText(ctx, "Такая категория уже есть", Toast.LENGTH_SHORT).show(); return@TextButton
                }
                scope.launch {
                    val saved = (cat ?: CategoryEntity(name = n, type = type, icon = iconKey, color = color,
                        sort = (cats.maxOfOrNull { it.sort } ?: 0) + 1))
                        .copy(name = n, icon = iconKey, color = color, parentId = if (hasKids) null else parentId,
                            updatedAt = System.currentTimeMillis())
                    dao.upsertCategory(saved)
                    // недописанная подкатегория в поле — тоже сохраняем
                    val pending = (newSubs + listOfNotNull(subText.trim().ifEmpty { null })).distinctBy { it.lowercase() }
                    if (saved.parentId == null) pending.forEachIndexed { i, sn ->
                        dao.upsertCategory(CategoryEntity(name = sn, type = type, icon = iconKey, color = color,
                            parentId = saved.id, sort = i))
                    }
                    onSaved(saved)
                    onClose()
                }
            }) { Text("Сохранить", color = C.Gold) }
        },
        dismissButton = {
            Row {
                if (cat != null) TextButton({
                    if (cats.count { it.type == type } <= 1) Toast.makeText(ctx, "Нужна хотя бы одна категория", Toast.LENGTH_SHORT).show()
                    else deleting = true
                }) { Text("Удалить", color = C.Expense) }
                TextButton(onClose) { Text("Отмена", color = C.Dim) }
            }
        }
    )

    if (studio) IconStudio(name.trim(), iconKey, color, onDismiss = { studio = false }) { k, c -> iconKey = k; color = c; studio = false }

    if (deleting && cat != null) {
        val n = counts[cat.id] ?: 0
        val targets = cats.filter { it.type == type && it.id != cat.id }
            .sortedBy { fullName(it, cats) }
        fun remove(to: CategoryEntity?) {
            scope.launch {
                if (to != null) { dao.moveOps(cat.id, to.id); dao.moveMerchantRules(cat.id, to.id) }
                dao.detachChildren(cat.id)  // подкатегории становятся обычными категориями
                dao.upsertCategory(cat.copy(deleted = true, updatedAt = System.currentTimeMillis()))
                deleting = false
                onClose()
            }
        }
        AlertDialog(
            onDismissRequest = { deleting = false }, containerColor = C.Sheet,
            title = { Text("Удалить «${cat.name}»?", color = C.Text) },
            text = {
                Column {
                    if (hasKids) Text("Её подкатегории станут обычными категориями.", color = C.Dim, fontSize = 13.sp)
                    if (n == 0) Text("Операций в категории нет.", color = C.Dim)
                    else {
                        Text("В категории $n ${plural(n)}. Куда их перенести?", color = C.Text)
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(Modifier.heightIn(max = 300.dp)) {
                            items(targets, key = { it.id }) { t ->
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { remove(t) }.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CatIcon(t.icon, t.color, 28); Spacer(Modifier.width(10.dp))
                                    Text(fullName(t, cats), color = C.Text)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { if (n == 0) TextButton({ remove(null) }) { Text("Удалить", color = C.Expense) } },
            dismissButton = { TextButton({ deleting = false }) { Text("Отмена", color = C.Dim) } }
        )
    }
}

private fun plural(n: Int) = when {
    n % 10 == 1 && n % 100 != 11 -> "операция"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "операции"
    else -> "операций"
}

private fun Long.toColor() = Color(this)
