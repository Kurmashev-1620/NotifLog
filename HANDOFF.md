# HANDOFF.md — точка продолжения и журнал сессий

Новые записи — **сверху**. Верхняя запись — где остановились и что делать дальше. Шаблон — в конце файла.

---

## 14.12.2026 — Claude: завершение очистки репозитория

**Ветка / коммит:** `main` (этот коммит). **Задача владельца:** довести очистку до конца: один `main`, один разработчик,
ничего не потерять, документация для нового чата, CI и релиз-кандидат; стабильный выпуск не публиковать.

**Проверено перед работой:** `reorg` уже влита в `main` (13.12, CI 49142509743 и RC 49142509782 — зелёные, RC номер 265).
Архив `archive/codex-zeni.bundle` и `archive/infra-001.bundle` восстанавливается: деревья совпадают с ветками бит в бит.
Полезное из `codex/zeni` в `main`: защиты уведомлений и чеков (`BankSafetyTest`); подкатегории и пополнения Codex в `main`
сделаны своим кодом (UI-010, BANK-003); его ZENI-SPEC = `docs/ZENI-TZ.md`. Код не потерян.

**Сделано:**
- Удалён код старых модулей `app/` (NotifLog) и `finapp/` («Учёт финансов»): не входили в сборку (`settings.gradle.kts` —
  только `:moneta`), CI и workflow на них не ссылались. `app/notiflog.keystore` оставлен — им подписывается ZENI.
- `docs/GITHUB-SETUP.md` — что владелец делает сам: окружение `release` с одобрением, защита `main`, отключение Codex,
  удаление веток. Ссылка на него была в `release.yml`, а файла не было.
- CLAUDE.md: как продолжить в новом чате, SECURITY-001 — критическая, Application ID не менять, чтение Actions без `gh`.
- README, ARCHITECTURE §7, BUGS SEC-001, SECURITY-001 этап 10 — под удаление старых модулей.

**Не менялось:** ключ подписи, Application ID, Room v11, код приложения.

**Ветки к удалению владельцем (все, кроме `main`):** `reorg`, `claude/project-thread-hfjw52`, `agent/claude/AGENT-001`,
`agent/claude/INFRA-001` (PR #1 — закрыть без слияния), `codex/zeni`, `docs/agents-handoff`, `docs/coordination`,
`zeni-locks`, `zeni-locks-test`, `design2`, `fix162`, `icons168`, `kn17`, `polish161`, `r167`, `rcpt165`, `rcpt166`,
`sc17x`, `sheets-professional-light`, `travel20`.

**Тесты:** CI и Release candidate на этом коммите — см. `curl -s "https://api.github.com/repos/Kurmashev-1620/NotifLog/actions/runs?branch=main&per_page=4"`.

**Не проверено:** установка релиз-кандидата и восстановление из копии на телефоне (владелец удалил ZENI 14.12 —
ставить RC 1.7.5 и восстанавливать из копии на Диске, не 1.7.1).

**Следующий шаг:** владелец ставит RC, восстанавливает данные, делает `docs/GITHUB-SETUP.md` п. 1–4 →
по «выпускай» — `Release` 1.7.5. Затем SECURITY-001 по этапам.

---

## 13.12.2026 — Claude: реорганизация репозитория (одна ветка `main`, один разработчик)

**Ветка:** `reorg` → `main`. **Задача владельца:** «один чистый репозиторий ZENI, один разработчик Claude, одна ветка main»;
перенести полезное из `codex/zeni` и `agent/claude/INFRA-001`, убрать всё про нескольких агентов, без новых функций.

**Сделано:**
- `main` = ZENI 1.7.5 (влита ветка `claude/project-thread-hfjw52`, Room v11).
- Из `codex/zeni` (без его схемы v11): кешбэк в покупке, одноразовые пароли, атомарное подтверждение из «Входящих»,
  ложные дубли, однозначная склейка перевода (RRN), удаление записи чека через чек. Тесты — `BankSafetyTest`.
  Файлы: `push/Classifier.kt`, `push/PushProcessor.kt`, `data/AppDb.kt` (новые запросы DAO, схема не менялась), `ui/AddScreen.kt`.
- Из `INFRA-001`: ZENI DEV (`Env.kt`, сборка `dev`, `moneta/src/dev`, `moneta/dev.keystore`), тестовый набор (`data/DevSeed.kt`,
  `ui/DevTools.kt`), `EnvTest`, экспорт схем Room (`moneta/schemas`), реестр `docs/decisions/DB-SCHEMAS.md`,
  `release.yml` / `release-candidate.yml` / `tools/release-checks.sh`. Инфраструктура нескольких агентов не перенесена.
- CI: `build.yml` (публиковал выпуск при push в main) заменён на `ci.yml` (тесты, миграции, схема, ZENI DEV).
  Номер выпуска и релиз-кандидата — не ниже 265 (у владельца стоит тестовая 1.7.5 с номером до 264).
- Документация: CLAUDE.md — постоянная память (правила, порядок работы); удалены AGENTS.md, TASKS.md, docs/ZENI-BRANCHES.md,
  ADR-001; реестр ТЗ перенесён из docs/ZENI-ROADMAP.md в ROADMAP.md; обновлены README, PROJECT_STATE, ARCHITECTURE (§8–9),
  FEATURES, DESIGN, BUGS, CHANGELOG, SECURITY-001.

**Тесты:** полный CI на объединённом коде (ветка `reorg`, коммит 7d09b49, run 49141824697) — зелёный: все юнит-тесты
(финансовое ядро, миграция v10→v11, уведомления, чеки, путешествия, Google Sheets, Knowledge Engine, копии), `EnvTest` DEV,
проверка миграций, сверка схем v10/v11, Application ID DEV в APK. По пути найдено и исправлено: внесение наличных делало
перевод «счёт → тот же счёт» (`Special.cash` выбирал сам счёт по иконке кошелька).

**Ветки — можно удалить все, кроме `main`** (страница Branches на GitHub; из облачной сессии удаление недоступно):
`reorg`, `claude/project-thread-hfjw52` (влита), `docs/agents-handoff`, `docs/coordination`, `agent/claude/AGENT-001` (влиты),
`codex/zeni`, `agent/claude/INFRA-001` (полезное перенесено, коммиты — в `archive/*.bundle`), `design2`, `fix162`, `icons168`,
`kn17`, `polish161`, `r167`, `rcpt165`, `rcpt166`, `sc17x`, `sheets-professional-light`, `travel20` (влиты), `zeni-locks`,
`zeni-locks-test` (служебные, кода нет). Метки git из облачной сессии создать нельзя — поэтому архив в виде bundle.

**Сборки по `main` 274ee3a:** ZENI DEV — run 49142509743 (artifact 16687993173); релиз-кандидат 1.7.5, номер 265, подпись
совпадает с выпуском — run 49142509782 (artifact 16688626609).

**Не проверено:** ZENI DEV и релиз-кандидат на телефоне; Google в DEV (нужен OAuth-клиент, ARCHITECTURE.md §9).

**Следующий шаг:** владелец проверяет ZENI DEV и релиз-кандидат → по его «выпускай» — workflow `Release` (1.7.5).
Затем — ROADMAP.md «Ближайшие шаги». Новые функции — только по задаче владельца.

---

## История до 13.12.2026 (кратко)

- 09.12 — выпуск 1.7.1 (сборка 209): Smart Classification, выбор продавца, Google Sheets Professional Light, FIN-001,
  Travel Engine 2.0, исправление года в дате чека. Уроки по таблице: перед закреплением столбцов снимать объединения;
  пустые ячейки писать `null`, а не `""` (иначе #REF! у QUERY); в формулах для ru-локали не использовать дробные числа.
- 11–13.12 — ТЗ от 11.12 в отдельной ветке (тестовые сборки 210–264), см. CHANGELOG.md и ROADMAP.md.
- Подробно по этапам — `docs/ZENI-AUDIT.md` §1–33.

---

## Шаблон записи

```
## ДД.ММ.ГГГГ — Claude: <тема>

**Ветка / коммит:** …
**Задача владельца:** …
**Сделано:** … (файлы)
**Решения:** …
**Тесты:** CI run …, что проверено на телефоне
**Не проверено:** …
**Следующий шаг:** …
```
