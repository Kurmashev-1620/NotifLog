package com.kurmashev.moneta.data

import com.kurmashev.moneta.MonetaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/*
 * Данные в памяти, общие для всех экранов. Раньше каждая вкладка при открытии заново читала
 * из базы все операции и пересчитывала балансы — отсюда подтормаживание при переключении.
 * Теперь база читается один раз, а экраны берут готовое; тяжёлый пересчёт — в фоне.
 */
object Store {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val dao get() = MonetaApp.dao

    val ops: StateFlow<List<OperationEntity>> by lazy { dao.allOperations().stateIn(scope, SharingStarted.Eagerly, emptyList()) }
    val accounts: StateFlow<List<AccountEntity>> by lazy { dao.accounts().stateIn(scope, SharingStarted.Eagerly, emptyList()) }
    val categories: StateFlow<List<CategoryEntity>> by lazy { dao.categories().stateIn(scope, SharingStarted.Eagerly, emptyList()) }
    val transfers: StateFlow<List<TransferEntity>> by lazy { dao.transfers().stateIn(scope, SharingStarted.Eagerly, emptyList()) }
    val rates: StateFlow<List<RateEntity>> by lazy { dao.latestRates().stateIn(scope, SharingStarted.Eagerly, emptyList()) }
    val recurring: StateFlow<List<RecurringEntity>> by lazy { dao.recurring().stateIn(scope, SharingStarted.Eagerly, emptyList()) }
    val budgets: StateFlow<List<BudgetEntity>> by lazy { dao.budgets().stateIn(scope, SharingStarted.Eagerly, emptyList()) }
    val trips: StateFlow<List<TripEntity>> by lazy { dao.trips().stateIn(scope, SharingStarted.Eagerly, emptyList()) }
    /** Удалённые счета — чтобы старые переводы показывали имя, а не «?» */
    val deletedAccounts: StateFlow<List<AccountEntity>> by lazy { dao.deletedAccounts().stateIn(scope, SharingStarted.Eagerly, emptyList()) }

    /** Баланс каждого счёта в его валюте */
    val balances: StateFlow<Map<String, Double>> by lazy {
        combine(accounts, ops, transfers) { a, o, t -> balances(a, o, t) }.stateIn(scope, SharingStarted.Eagerly, emptyMap())
    }

    /** Прогрев при запуске приложения — к первому экрану данные уже в памяти */
    fun warmUp() {
        ops; accounts; categories; transfers; rates; trips; balances; budgets; recurring
        BudgetWatcher.start(scope)
        com.kurmashev.moneta.widget.MonetaWidget.watch(scope)
    }
}
