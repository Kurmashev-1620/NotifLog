# Проверка Duet Claude перед подключением (и любого нового агента)

Задача-песочница `DUET-CHECK-001` (Issue создан). Финансовое ядро и код приложения не меняются — только файл
`docs/agents/checks/duet-claude.md`. Каждый шаг — отметка в Issue.

| # | Шаг | Команда / действие | Успех |
|---|---|---|---|
| 1 | Прочитать правила | открыть `AGENTS.md`, назвать 3 запрета из §2 в комментарии Issue | ответ совпадает с AGENTS.md |
| 2 | Прочитать задачи | прочитать Issue `DUET-CHECK-001` и `git show origin/zeni-state:TASKS.md` | назван статус задачи |
| 3 | Сессия | `python3 tools/zeni.py session new duet-claude` | ID сессии в комментарии |
| 4 | Блокировка | `python3 tools/zeni.py acquire DUET-CHECK-001` | `status` показывает владельца duet-claude |
| 5 | Ветка | `git checkout -b agent/duet-claude/DUET-CHECK-001 origin/main` | ветка на сервере |
| 6 | Изменение | создать `docs/agents/checks/duet-claude.md` (дата, сессия, что умеет агент: git push, gh/REST, Python) | файл в ветке |
| 7 | Коммит | с трейлерами `Agent: duet-claude`, `Agent-Session: …`, `Task: DUET-CHECK-001` | трейлеры видны в `git log` |
| 8 | Pull Request | PR в `main` (`gh pr create` или REST/веб) по шаблону | `PR check` → guard зелёный |
| 9 | HANDOFF | запись в `HANDOFF.md` по шаблону в той же ветке | guard не требует (только документация), но запись есть |
| 10 | Освобождение | `python3 tools/zeni.py release DUET-CHECK-001` | `status` без DUET-CHECK-001 |

Дополнительно (передача): Claude выполняет `handoff DUET-CHECK-001 --to duet-claude` на шаге 4, Duet — `takeover`.

Если какой-то шаг агенту недоступен (нет `git push`, нет Python, нет доступа к Issues) — записать в Issue: это ограничение
среды, и для такого агента нужен обходной путь (например, блокировку берёт владелец или Claude по его просьбе).
Тот же сценарий проходит Codex (`CODEX-CHECK-001`).
