# Настройка GitHub для ZENI — пошаговая инструкция для владельца

Делается в браузере на github.com под вашей учётной записью. Сессии Claude эти настройки недоступны.
Репозиторий: личный (`Kurmashev-1620/NotifLog`), публичный, тариф Free — доступность указана для этого случая.
**Важно:** при переводе репозитория в приватный (SECURITY-001) на тарифе Free перестают действовать rulesets,
защита веток и подтверждение окружений — до перехода решите, нужен ли GitHub Pro (платный) или другой вариант (см. конец).

## 0. Сначала: влить ветку инфраструктуры
Перед шагами 1–3 должна быть влита ветка `agent/claude/INFRA-001` (иначе обязательных проверок ещё нет) и создана ветка `integration`.

## 1. Rulesets для `main` (запрет прямого push и force push) — доступно ✓
Settings → Rules → Rulesets → **New ruleset → New branch ruleset**
1. Ruleset name: `main`. Enforcement status: **Active**.
2. Bypass list: **оставить пустым** (иначе агент с вашим токеном сможет обойти правила).
3. Target branches → Add target → **Include default branch**.
4. Отметить:
   - **Restrict deletions**
   - **Require a pull request before merging** → Required approvals: **0** (автор не может одобрить свой PR, а все агенты — одна
     учётная запись; независимость обеспечивает проверка `agent-review`)
   - **Require status checks to pass** → **Require branches to be up to date before merging** → Add checks:
     `guard`, `tests`, `agent-review` (появятся в списке после первого PR с новой проверкой)
   - **Block force pushes**
5. Create.

## 2. Ruleset для `integration` — доступно ✓
То же, что шаг 1, но Ruleset name `integration`, Target branches → Add target → Include by pattern → `integration`.
«Require branches to be up to date» обязательно — это и есть последовательная очередь (каждый PR перепроверяется на коде
после предыдущего объединения).

Не добавлять в rulesets служебные ветки `zeni-locks`, `zeni-locks-test`, `zeni-state` — в них пишут скрипты.

## 3. Branch Protection (классическая) — доступно ✓, но не нужна
Rulesets из шагов 1–2 её заменяют. Если когда-то включали — Settings → Branches → удалить старые правила, чтобы не конфликтовали.

## 4. Merge Queue — ✗ недоступна (только для репозиториев организаций)
Замена (бесплатно, уже в репозитории): workflow **Merge train**. Поставьте на готовый PR метку `queue:ready` — он будет
обновлён от `integration`, перепроверен и объединён; PR объединяются строго по одному.

## 5. Ограничение прав GitHub Actions — доступно ✓
Settings → Actions → General:
1. Actions permissions: **Allow all actions and reusable workflows** (оставить) .
2. Workflow permissions: **Read repository contents and packages permissions**. Галочку «Allow GitHub Actions to create and
   approve pull requests» — **снять**. (Workflow сами запрашивают нужные права.)
3. Fork pull request workflows: «Require approval for all external contributors».

## 6. Подтверждение стабильного выпуска — доступно ✓ (публичный репозиторий)
Settings → Environments → **New environment** → `release` → Configure:
1. **Required reviewers** → добавить себя (`Kurmashev-1620`). Prevent self-review — не отмечать (вы и запускаете, и подтверждаете).
2. Deployment branches and tags → **Selected branches** → Add rule → `main`.
3. Save.

Создайте так же окружение `release-candidate` (без reviewers, только ветки `integration`, `main`) — туда позже переедут
секреты подписи (SECURITY-001).

Выпуск: Actions → **Release** → Run workflow (ветка `main`) → ввести versionName → GitHub попросит подтверждение → Approve.
Обычный push в `main` больше ничего не публикует.

## 7. Токен для очереди интеграции — бесплатно, рекомендуется
Изменения, сделанные встроенным токеном Actions, не запускают другие проверки (правило GitHub): без своего токена очередь
обновит PR, но перепроверка начнётся только при следующем push агента.
1. Аватар → Settings → Developer settings → Personal access tokens → **Fine-grained tokens** → Generate new token.
2. Name `ZENI merge train`, Expiration 90 дней, Repository access → Only select repositories → `NotifLog`.
3. Permissions → Repository: **Contents: Read and write**, **Pull requests: Read and write**, **Commit statuses: Read**,
   **Checks: Read**, **Issues: Read and write**. Generate.
4. Репозиторий → Settings → Secrets and variables → Actions → New repository secret → Name `ZENI_BOT_TOKEN`, вставить токен.
Через 90 дней — продлить.

## 8. GitHub Projects (доска) — доступно ✓
1. Профиль → Projects → **New project** → шаблон **Board** → название `ZENI Development Center`.
2. В доске: ⋯ → Settings → Custom fields: добавить поле `Agent` (Single select: claude, codex, duet-claude), `Priority` (P0–P3).
   Поле Status: значения Backlog, Ready, Claimed, In Progress, Blocked, Review, Testing, Approved, Merged, Released.
3. ⋯ → Workflows → **Auto-add to project** → репозиторий `NotifLog`, фильтр `is:issue label:zeni-task` → Save and turn on.
4. Репозиторий → Projects → Link a project → выбрать доску.
Доска — представление. Источник статуса — метки `status:*` в Issue (их читает `TASKS.md`); статус на доске двигайте
вместе с меткой или пользуйтесь только метками.

## 9. Метки и задачи
Метки (`zeni-task`, `status:*`, `agent:*`, `priority:*`, `module:*`, `queue:ready`, `owner:approved`, `handoff:approved`)
и Issues текущих задач уже созданы. Новую задачу: Issues → New issue → «Задача ZENI».
Ваше решение по финансовым изменениям и БД — метка `owner:approved` на PR.

## 10. Что делать после перехода в приватный репозиторий (SECURITY-001)
На Free для приватного репозитория: rulesets/защита веток и подтверждение окружений не действуют; Actions — 2000 мин/мес.
Варианты: (а) GitHub Pro для учётной записи — всё из шагов 1–6 продолжит работать; (б) остаться на Free — защита держится на
проверках CI и Release Lock без принудительного запрета push (агенты обязаны соблюдать AGENTS.md); (в) перенести репозиторий
в бесплатную организацию — появится Merge Queue только для публичных репозиториев организаций, для приватных — тоже платно.
Решение — вместе с SECURITY-001.
