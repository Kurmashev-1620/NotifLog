package com.kurmashev.moneta.knowledge

import androidx.room.withTransaction
import com.kurmashev.moneta.data.AppDb

/** Точка входа в Knowledge Engine (1.7). Интерфейса в 1.7 нет: центр знаний — 1.8, распознавание — 1.7.x. */
object Knowledge {
    fun repo(db: AppDb) = KnowledgeRepo(db.kn()) { block -> db.withTransaction { block() } }

    /** При запуске: встроенное товарное дерево (только отсутствующие узлы). Демонстрационных товаров и продавцов нет. */
    suspend fun onStart(db: AppDb) { Taxonomy.ensureSeed(db.kn()) }
}
