package com.kurmashev.moneta.data

import androidx.room.withTransaction
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.Prefs
import com.kurmashev.moneta.google.GoogleSync
import com.kurmashev.moneta.push.PushProcessor

/**
 * Смена основной валюты: все суммы «в основной валюте» пересчитываются по курсу на день операции.
 *
 * STAB-CUR-001 (GitHub #14) — смена либо выполняется целиком, либо не выполняется вовсе:
 * - Курс «старая → новая» берётся только на день операции или ближайший предыдущий день, который есть в базе.
 *   Подстановки 1:1 и курса более позднего дня нет: если хотя бы для одного дня курса нет — смена отменяется,
 *   ни операции, ни основная валюта не меняются. Курс предыдущего дня (точного на день нет) отмечается в итоге.
 *   Предыдущий день — не старше [MAX_AGE_DAYS]: курс годовой давности «историческим» не считается.
 * - Банковские уведомления на время пересчёта ждут ([PushProcessor.paused]): иначе операция, посчитанная в старой валюте,
 *   записалась бы уже после смены.
 * - Сеть — только до транзакции (скачать недостающие курсы). Пересчёт — одна транзакция Room без сети.
 * - Пока идёт пересчёт, синхронизация с таблицей и копии ждут (замок [GoogleSync.exclusive]): они не прочитают
 *   операции в новой валюте с подписью старой.
 * - Room и настройки нельзя записать одной транзакцией, поэтому перед записью операций в настройки синхронно кладётся
 *   отметка «старая>новая>метка», а пересчитанные операции получают updatedAt = метка. Новая валюта и снятие отметки —
 *   одна синхронная запись настроек. Если приложение закрылось между ними, [recover] при следующем запуске
 *   (и перед синхронизацией) по метке понимает, записались ли операции, и доводит смену или отменяет отметку.
 * - Каждая запись настроек проверяется (commit() == true). Отметка не подтверждена диском — операции не пишутся
 *   (транзакция откатывается). Операции записаны, а новая валюта не подтверждена диском — итог [Outcome.Unconfirmed]
 *   (не «готово» и не «ничего не изменено»): в памяти валюта уже новая и совпадает с операциями, на диске — старая
 *   с отметкой; синхронизация и копии стоят ([syncBlockReason]), запись повторяется при каждой синхронизации,
 *   а после перезапуска [recover] доводит смену по отметке — без повторного пересчёта.
 * - Сохраняются ID, суммы и валюты операций, связи (чек, импорт, поездка), ручные курсы (старая сумма в основной ×
 *   курс старая→новая). Удалённые записи не трогаются. Нулевая операция — сумма в основной 0, курс 1.0, как раньше.
 */
object BaseCurrency {

    sealed class Outcome {
        /** Готово. earlierDays — дни операций, где курс взят с ближайшего предыдущего дня (на сам день курса нет) */
        data class Done(val changed: Int, val earlierDays: List<String> = emptyList()) : Outcome()
        /** Отменено: операции и основная валюта не изменены */
        data class Blocked(val message: String, val missingDays: List<String> = emptyList()) : Outcome()
        /**
         * Операции пересчитаны и записаны, но новая валюта не подтверждена диском. Повторно пересчитывать нельзя:
         * смена доводится сама (при синхронизации или после перезапуска), до этого синхронизация и копии стоят
         */
        data class Unconfirmed(val changed: Int, val earlierDays: List<String> = emptyList()) : Outcome()
    }

    /** Транзакция пересчёта записалась, а новую валюту диск не подтвердил (в этом запуске приложения): какая валюта */
    @Volatile internal var unconfirmed: String? = null

    /** Отметка незавершённой смены не легла на диск — операции не пишем */
    private class JournalNotSaved : Exception()

    /**
     * При запуске приложения, до всего остального (экран ввода, уведомления, синхронизация берут валюту из настроек):
     * если есть отметка незавершённой смены — довести или отменить её. Без отметки ничего не делает и в базу не ходит
     */
    fun recoverAtStart(dao: () -> MonetaDao, prefs: Prefs) {
        if (prefs.baseChange.isEmpty()) return
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) { GoogleSync.exclusive { recover(dao(), prefs) } }
    }

    /** Почему синхронизация и копии сейчас не должны писать (null — можно) */
    fun syncBlockReason(prefs: Prefs): String? =
        if (unconfirmed != null || prefs.baseChange.isNotEmpty()) "Смена основной валюты не завершена — синхронизирую позже" else null

    /** Курс «старая → новая»: factor; rateDay — день курса (не позже дня операции) */
    internal data class DayRate(val factor: Double, val rateDay: String)

    suspend fun change(dao: MonetaDao, old: String, new: String, network: Boolean = true,
                       progress: (Int, Int) -> Unit = { _, _ -> }): Outcome {
        if (old == new) return Outcome.Done(0)
        return try {
            // 1. Недостающие курсы — заранее и вне транзакции (сеть только здесь)
            if (network) {
                val days = dao.operationsOnce().filter { needsRate(it, new) }.map { rateDayOf(it.date) }.toSortedSet().toList()
                days.forEachIndexed { i, d ->
                    progress(i, days.size)
                    // на день могут быть курсы других валют, а нужной — нет: смотрим именно на пару
                    if (resolve(dao, d, old, new)?.rateDay == d) return@forEachIndexed
                    Rates.fetch(dao, d, setOf(old, new))
                    // без этого дня смена всё равно отменится — остальные сотни дней не скачиваем
                    if (resolve(dao, d, old, new) == null) return Outcome.Blocked(missingMessage(old, new, listOf(d)), listOf(d))
                }
            }
            // 2. Пересчёт и новая валюта — под замком синхронизации
            GoogleSync.exclusive { PushProcessor.paused {
                val prefs = MonetaApp.instance.prefs
                recover(dao, prefs)
                when {
                    syncBlockReason(prefs) != null -> Outcome.Blocked("Предыдущая смена основной валюты ещё не записана " +
                        "в настройки телефона — попробуйте позже. Пересчёт не выполнен.")
                    prefs.baseCurrency != old -> Outcome.Blocked("Основная валюта уже ${prefs.baseCurrency} — пересчёт не выполнен.")
                    else -> apply(dao, prefs, old, new, progress)
                }
            } }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Blocked("Смена отменена из-за ошибки: ${e.message?.take(120) ?: e.javaClass.simpleName}. " +
                "Операции и основная валюта не изменены.")
        }
    }

    /**
     * Пересчёт одной транзакцией и запись новой валюты. Вызывать под [GoogleSync.exclusive].
     * beforeCommit — только для тестов (сбой внутри транзакции).
     */
    internal suspend fun apply(dao: MonetaDao, prefs: Prefs, old: String, new: String, progress: (Int, Int) -> Unit = { _, _ -> },
                               beforeCommit: suspend () -> Unit = {}): Outcome {
        val r = try {
            MonetaApp.instance.db.withTransaction {
                val ops = dao.operationsOnce()
                val rates = HashMap<String, DayRate?>()
                for (o in ops) if (needsRate(o, new)) rates.getOrPut(rateDayOf(o.date)) { resolve(dao, rateDayOf(o.date), old, new) }
                val missing = rates.filterValues { it == null }.keys.sorted()
                if (missing.isNotEmpty()) return@withTransaction Outcome.Blocked(missingMessage(old, new, missing), missing)

                val stamp = maxOf(System.currentTimeMillis(), (ops.maxOfOrNull { it.updatedAt } ?: 0L) + 1)
                // отметка должна быть на диске до записи операций; не подтвердилась — откат, операции не меняются.
                // Пишется и при пустой базе (число операций 0): иначе после отказа финальной записи на диске осталась бы
                // старая валюта без отметки, а первая операция, сохранённая уже в новой валюте, после перезапуска
                // оказалась бы с несовместимой валютой
                if (!prefs.startBaseChange("$old>$new>$stamp>${ops.size}")) throw JournalNotSaved()
                val earlier = sortedSetOf<String>()
                val updated = ops.mapIndexed { i, o ->
                    if (i % 200 == 0) progress(i, ops.size)
                    val dr = if (needsRate(o, new)) rates[rateDayOf(o.date)] else null
                    if (dr != null && dr.rateDay != Rates.day(o.date)) earlier += Rates.day(o.date)
                    convert(o, new, dr?.factor, stamp)
                }
                dao.upsertOperations(updated)
                beforeCommit()
                progress(ops.size, ops.size)
                Outcome.Done(updated.size, earlier.toList())
            }
        } catch (e: Exception) {
            // транзакция откатилась (или не началась): отметку снимает recover — по метке операций он видит, что записи не было
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { recover(dao, prefs) }
            if (e is JournalNotSaved) return Outcome.Blocked("Смена отменена: телефон не сохранил настройки (возможно, мало " +
                "свободной памяти). Операции и основная валюта не изменены.")
            throw e
        }
        if (r !is Outcome.Done) return r
        // операции уже записаны: валюту, которую диск не подтвердил, нельзя выдавать ни за «готово», ни за «не изменено»
        if (prefs.finishBaseChange(new)) return r
        unconfirmed = new
        return Outcome.Unconfirmed(r.changed, r.earlierDays)
    }

    /** Новая запись операции: сумма в основной × курс старая→новая; курс = сумма в основной / сумма */
    internal fun convert(o: OperationEntity, new: String, factor: Double?, stamp: Long): OperationEntity {
        val newBase = when {
            o.currency == new -> o.amount
            o.amountBase == 0.0 -> 0.0
            else -> o.amountBase * requireNotNull(factor) { "нет курса для операции ${o.id}" }
        }
        // ненулевая (в том числе отрицательная — возврат) сумма: курс согласован с суммой в основной;
        // нулевая — курс 1.0, как было до STAB-CUR-001
        val rate = if (o.amount != 0.0) newBase / o.amount else 1.0
        return o.copy(amountBase = newBase, rate = rate, updatedAt = stamp)
    }

    /** Нужен ли курс: операция не в новой валюте и сумма в основной не нулевая */
    private fun needsRate(o: OperationEntity, new: String) = o.currency != new && o.amountBase != 0.0

    /** День, на который ищем курс: день операции, но не позже сегодняшнего (как в [Rates.rate]) */
    private fun rateDayOf(ms: Long): String {
        val d = Rates.day(ms); val today = Rates.day(System.currentTimeMillis())
        return if (d > today) today else d
    }

    /** Самый старый допустимый «предыдущий» курс: выходные и праздники с запасом */
    internal const val MAX_AGE_DAYS = 7L

    private fun ageDays(from: String, to: String): Long =
        java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(from), java.time.LocalDate.parse(to))

    /** Курс from → to на день d или ближайший предыдущий день в базе. Без сети и без курсов более поздних дней */
    internal suspend fun resolve(dao: MonetaDao, d: String, from: String, to: String): DayRate? {
        if (from == to) return DayRate(1.0, d)
        val a = if (from == "USD") null else dao.rateOnOrBefore(d, from) ?: return null
        val b = if (to == "USD") null else dao.rateOnOrBefore(d, to) ?: return null
        if (listOfNotNull(a, b).any { ageDays(it.date, d) > MAX_AGE_DAYS }) return null
        val pa = a?.perUsd ?: 1.0; val pb = b?.perUsd ?: 1.0
        if (!(pa > 0 && pb > 0) || pa.isInfinite() || pb.isInfinite()) return null
        val f = Rates.cross(pa, pb)
        if (!(f > 0) || f.isInfinite()) return null
        return DayRate(f, listOfNotNull(a?.date, b?.date).minOrNull() ?: d)
    }

    /**
     * Незавершённая смена (приложение закрылось между записью операций и записью новой валюты):
     * операции с меткой есть — транзакция записалась, ставим новую валюту; нет — операции не менялись, снимаем отметку.
     * Отметка «старая>новая>метка>число»: при числе операций 0 пересчитывать было нечего — смена доводится всегда
     * (операции, записанные после неё, уже посчитаны в новой валюте).
     */
    suspend fun recover(dao: MonetaDao, prefs: Prefs) {
        // в этом запуске операции записаны, а валюта на диске не подтверждена: в памяти процесса — верная
        // (если её с тех пор сменило восстановление из копии — тоже её), поэтому повторяем запись того, что в памяти
        if (unconfirmed != null) { if (prefs.finishBaseChange(prefs.baseCurrency)) unconfirmed = null; return }
        val j = prefs.baseChange
        if (j.isEmpty()) return
        val p = j.split('>')
        val stamp = p.getOrNull(2)?.toLongOrNull()
        val count = p.getOrNull(3)?.toIntOrNull()
        if (p.size !in 3..4 || stamp == null || (p.size == 4 && count == null)) { prefs.clearBaseChange(); return }
        val committed = count == 0 || dao.operationsOnce().any { it.updatedAt == stamp }
        if (committed && prefs.baseCurrency == p[0]) { if (!prefs.finishBaseChange(p[1])) unconfirmed = p[1] }
        // операции не записывались: снять отметку. Не подтвердилась — не страшно: на диске останется отметка без
        // операций с меткой, и при следующем запуске она снова будет снята
        else prefs.clearBaseChange()
    }

    private fun missingMessage(old: String, new: String, days: List<String>): String {
        val first = days.first().split('-').reversed().joinToString(".")
        return "Смена отменена: нет курса $old → $new на $first" + (if (days.size > 1) " и ещё ${days.size - 1} дн." else "") + ". " +
            "Проверьте интернет и попробуйте снова. Если интернет есть, курса на этот день нет у источника. " +
            "Операции и основная валюта не изменены."
    }

    /** Текст для владельца после смены */
    fun message(r: Outcome, new: String): String = when (r) {
        is Outcome.Blocked -> r.message
        is Outcome.Unconfirmed -> "Операции пересчитаны в $new (${r.changed}), но телефон не подтвердил запись настроек. " +
            "Синхронизация с таблицей приостановлена; смена завершится сама при следующей синхронизации или запуске " +
            "приложения. Повторно менять валюту не нужно."
        is Outcome.Done -> "Основная валюта — $new. Пересчитано операций: ${r.changed}." +
            if (r.earlierDays.isEmpty()) "" else " Для ${r.earlierDays.size} дн. курса на сам день нет — взят курс ближайшего предыдущего дня."
    }
}
