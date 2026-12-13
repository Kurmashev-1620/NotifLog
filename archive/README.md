# Архив незавершённых веток (13.12.2026)

Перед удалением веток их уникальные коммиты сохранены здесь в виде git bundle. Нужные части уже перенесены в `main`;
эти файлы — только на случай, если понадобится посмотреть исходную работу. В сборку не входят.

| Файл | Ветка, последний коммит | Что перенесено в main | Что не перенесено |
|---|---|---|---|
| `codex-zeni.bundle` | `codex/zeni`, `406f40a` (5 коммитов Codex) | защиты уведомлений и чеков (`BankSafetyTest`) | альтернативная схема Room v11, документы Codex |
| `infra-001.bundle` | `agent/claude/INFRA-001`, `3fb1007` | ZENI DEV, тестовый набор, экспорт схем Room, управляемый выпуск | координация нескольких агентов (блокировки, очередь, отзывы) |

Посмотреть:
```bash
git fetch archive/codex-zeni.bundle "refs/remotes/origin/codex/zeni:refs/archive/codex-zeni"
git log --oneline main..refs/archive/codex-zeni
git fetch archive/infra-001.bundle "refs/remotes/origin/agent/claude/INFRA-001:refs/archive/infra-001"
```
