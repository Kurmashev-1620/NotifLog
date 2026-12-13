# Работа агента с задачами и блокировками

Скрипт: `python3 tools/zeni.py` (Python 3.8+, git; `gh` не нужен). Реестр блокировок — ветка `zeni-locks`
(служебная, не менять вручную). Задачи — GitHub Issues с меткой `zeni-task`; сводка — `git show origin/zeni-state:TASKS.md`.

## Начало сессии
```bash
git fetch origin
python3 tools/zeni.py session new claude          # claude | codex | duet-claude → печатает ID сессии
python3 tools/zeni.py status                      # все блокировки
git show origin/zeni-state:TASKS.md               # задачи (или Issues с меткой zeni-task)
```
В каждом коммите — трейлеры:
```
Agent: claude
Agent-Session: claude-20261214-k7f2
Task: BANK-003
```

## Взять задачу
```bash
python3 tools/zeni.py acquire BANK-003 --modules bank-engine,tests [--db v12]
git checkout -b agent/claude/BANK-003 origin/integration
```
Задача, все её компоненты и номер версии БД записываются **одним** compare-and-swap: либо всё, либо ничего.
Если что-то занято — отказ целиком с указанием, кем. Метки Issue блокировкой не являются.
Затем: в Issue — метки `status:claimed`→`status:in-progress`, `agent:claude`; поле «Рабочая сессия».

| Действие | Команда |
|---|---|
| продлить (срок 24 ч, продлевать каждые ≤ 12 ч работы) | `renew BANK-003` |
| добавить компонент (после согласования в Issue) | `extend BANK-003 database` |
| освободить | `release BANK-003` (только своя сессия) |
| журнал | `journal -n 50` |

## Передача (лимиты кончаются, сессия завершается)
1. Закоммитить и запушить всю работу в ветку задачи.
2. Дописать запись в `HANDOFF.md` по шаблону (ID, ветка, последний коммит, сделано, осталось, файлы, решения, проблемы, тесты,
   следующие действия), запушить.
3. `python3 tools/zeni.py handoff BANK-003 --to codex` — проверяет, что ветка на сервере и HANDOFF есть.
4. Новый агент: `python3 tools/zeni.py takeover BANK-003` → продолжает **ту же ветку**, не начинает заново.
   Если после передачи в ветке появились коммиты — takeover откажет.

## Аварийно завершённая сессия
Блокировка с истёкшим сроком **не передаётся сама**. `takeover` покажет последний коммит ветки и наличие HANDOFF и откажет.
После проверки незавершённых изменений и решения владельца: `takeover BANK-003 --owner-approved "Адиль, 14.12: сессия Claude упала"`
(записывается в журнал). Та же агент-модель в новой сессии — тот же путь.

## PR
PR из `agent/<агент>/<ID>` в `integration`. CI (`PR check`) проверяет владельца, блокировки, разрешённые файлы, схему БД,
секреты, HANDOFF, тесты на объединённом коде. Другой агент пишет отзыв `ZENI-REVIEW` (шаблон PR). Когда всё зелёное —
метка `queue:ready`, дальше очередь объединит сама. После объединения — `release BANK-003`.

## Переход на отдельные учётные записи / GitHub App
В `.zeni/agents.json` заполнить `github_login` агентов. Реестр, команды и проверки не меняются; добавляется сверка автора push.
