package com.kurmashev.moneta.data

/**
 * Счёт для формы операции или перевода. Сохранённая запись закрытого счёта остаётся на нём: раньше форма молча подставляла
 * первый счёт списка, и правка комментария переносила старую операцию (вместе с суммой) на чужой счёт и в чужую валюту.
 */
object AccountPick {
    /**
     * id — счёт записи или выбранный в форме; live — действующие счета, closed — закрытые (удалённые).
     * Новая запись без выбора — первый действующий счёт; у сохранённой неизвестный счёт — null: владелец выбирает сам.
     */
    fun of(id: String, live: List<AccountEntity>, closed: List<AccountEntity>, isNew: Boolean, exclude: String? = null): AccountEntity? =
        live.firstOrNull { it.id == id && it.id != exclude }
            ?: if (isNew) live.firstOrNull { it.id != exclude } else closed.firstOrNull { it.id == id && it.id != exclude }

    fun title(a: AccountEntity?): String? = a?.let { if (it.deleted) "${it.name} (удалён)" else it.name }
}
