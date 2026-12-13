# GITHUB-SETUP.md — настройки GitHub, которые делает владелец

Эти настройки нельзя выполнить из облачной сессии Claude (нет прав администратора репозитория). Делаются один раз
в веб-версии GitHub. Отмечать выполненное здесь же.

## 1. Окружение выпуска (обязательно до первого выпуска через `release.yml`)

Settings → Environments → New environment → `release` → Required reviewers: Kurmashev-1620.
Тогда workflow `Release` ждёт нажатия «Approve» владельцем, даже если его запустили случайно.

- [ ] сделано

## 2. Защита ветки `main` (SECURITY-001, этап 1)

Settings → Branches → Add branch ruleset → цель `main`:
- Restrict deletions — включить;
- Block force pushes — включить;
- Require status checks to pass → `CI` (после того как он хоть раз прошёл в `main`).

- [ ] сделано

## 3. Доступ сторонних ИИ-агентов

Разработку ZENI ведёт только Claude (CLAUDE.md).
- **Codex (ChatGPT)**: github.com → Settings (профиля) → Applications → Installed GitHub Apps → приложение ChatGPT / Codex →
  Configure → Repository access → «Only select repositories» без `NotifLog`. Доступ к другим репозиториям сохраняется.
- **Claude Duet** работает через то же приложение Claude, что и основной Claude, — отдельно на GitHub его не отключить.
  Не подключать `NotifLog` в Duet; защита `main` (п. 2) не даст переписать историю.

- [ ] Codex отключён от NotifLog

## 4. Удаление старых веток

Code → Branches → удалить все ветки, кроме `main` (список — верхняя запись HANDOFF.md). Уникальные коммиты незавершённых
веток сохранены в `archive/*.bundle` (archive/README.md). Из облачной сессии ветки удалить нельзя.

- [ ] сделано
