# CI/CD ZENI (INFRA-001)

| Workflow | Когда | Что | Минуты |
|---|---|---|---|
| **PR check** (`guard`, `tests`) | каждый PR | guard: владелец, Task/Module/Schema Lock, область файлов, секреты, HANDOFF (~1 мин, без Gradle). tests — только если изменён код приложения: все юнит-тесты (финансовые инварианты и миграции не сокращаются) + сборка DEV + сверка схем Room | ~1 / ~8 |
| **Agent review** | PR, комментарии | статус `agent-review` по отзыву ZENI-REVIEW другого агента | <1 |
| **Merge train** | метка `queue:ready`, завершение проверок, push в integration, раз в 2 ч | последовательное объединение в integration | <1 |
| **DEV APK** | вручную (любая ветка) и push в integration с изменением кода | ZENI DEV (`.dev`, отладочная подпись), артефакт `ZENI-DEV-<ветка>-<коммит>-db<N>` | ~6 |
| **Release candidate** | вручную | релизная подпись, проверка подписи и версии БД, только артефакт — для проверки обновления поверх ZENI | ~8 |
| **Release** | вручную, только main, подтверждение владельца (окружение `release`) | Release Lock, тесты, проверки, публикация | ~8 |
| **ZENI state** | изменения Issues, раз в сутки | `TASKS.md`, `CI-USAGE.md` в ветке `zeni-state` | <1 |
| **Infra selftest** | вручную, PR с изменением `tools/zeni*` | сценарии AGENT-015 на тестовом реестре | ~2 |

Push в рабочие ветки CI не запускает (раньше — каждый push: тесты + подписанный APK ≈ 7 мин). Push в `main` ничего не публикует.
Документация: только guard (~1 мин). Кеш Gradle — `gradle/actions/setup-gradle` (пишет кеш только main/integration).

## Concurrency — проверено по документации GitHub
В группе concurrency одновременно — один выполняющийся и **один ожидающий** запуск; новый запрос **отменяет ожидающий**
(независимо от `cancel-in-progress`). Поэтому:
- блокировки вообще не идут через workflow — их берут сами агенты (git compare-and-swap), запросы не теряются;
- Merge train, Agent review, ZENI state — идемпотентны: каждый запуск пересчитывает всё заново, отменённый ожидающий ничего не теряет;
- Release: `cancel-in-progress: false` — идущий выпуск не прерывается; второй одновременный запрос будет ждать, третий отменит
  второй (виден как «Cancelled» — запустить заново). Дополнительно Release Lock в реестре.

## Расход
`python3 tools/zeni.py ci-usage --days 7` или `git show origin/zeni-state:CI-USAGE.md`. Было (10–13.12): ≈ 120 мин/день.
