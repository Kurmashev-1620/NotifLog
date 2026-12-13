# Настройка GitHub для ZENI — с телефона

Для владельца. Всё делается в браузере телефона. Приложение GitHub Mobile настроек репозитория не показывает.
Репозиторий личный, публичный, тариф Free: всё ниже доступно бесплатно. Исключение — Merge Queue (шаг 7).

**Подготовка.** Откройте в Chrome `https://github.com/Kurmashev-1620/NotifLog`, затем меню ⋮ → **«Версия для ПК»**.
В мобильной вёрстке GitHub часть настроек спрятана. Ниже «Settings» — это вкладка репозитория (⚙ Settings в верхнем ряду вкладок).

**Порядок важен:** сначала влейте PR #1 (шаг 0), иначе проверок, которые нужно сделать обязательными, ещё нет.

---

## 0. Влить PR #1
- Путь: `https://github.com/Kurmashev-1620/NotifLog/pull/1` → внизу **Merge pull request** → **Confirm merge**.
- Назначение: в `main` появятся новые проверки, блокировки и раздельный выпуск. Старый `build.yml` удаляется этим же
  объединением, поэтому объединение **ничего не публикует**.
- Проверка `review` у PR #1 красная. Так задумано: скрипт отзыва берётся из `main`, а в `main` его ещё нет.
  Объединению это не мешает, пока шаги 1–2 не выполнены.

## 1. Защита `main`
Путь: **Settings → Rules → Rulesets → New ruleset → New branch ruleset**.

| Поле | Значение | Зачем |
|---|---|---|
| Ruleset Name | `main` | — |
| Enforcement status | **Active** | правило действует |
| Bypass list | **пусто** | никто, даже ваш токен, которым пользуются агенты, не обойдёт правила |
| Target branches → Add target | **Include default branch** | правило для `main` |
| Restrict deletions | ✅ | `main` нельзя удалить |
| Require a pull request before merging | ✅, Required approvals: **0** | **запрет прямого push**: изменения в `main` только через PR. Одобрений 0, потому что все агенты работают через одну учётную запись (автор не может одобрить свой PR); независимый отзыв проверяет `agent-review` |
| Require status checks to pass | ✅ | **обязательные проверки CI** |
| → Require branches to be up to date before merging | ✅ | PR проверяется на коде после последнего объединения |
| → Add checks | `guard`, `tests` | см. «Ввод agent-review» ниже |
| Block force pushes | ✅ | **запрет force push**: историю `main` нельзя переписать |

Нажмите **Create**.

## 2. Защита `integration`
Сначала нужна сама ветка `integration` (задача #7). До неё шаг 2 пропустите.
Путь тот же: **New branch ruleset**. Ruleset Name `integration`, Target → **Include by pattern** → `integration`.
Остальные значения — как в шаге 1. Через «актуальную ветку» работает очередь: после каждого объединения следующий PR
перепроверяется заново.

## 3. Защита служебных веток
Путь: **New branch ruleset**. Name `zeni-service`, Target → Include by pattern → `zeni-*`.
Отметить только **Restrict deletions** и **Block force pushes**. PR и проверки **не** включать: в эти ветки пишут скрипты.
Зачем: реестр блокировок (`zeni-locks`) и сводку задач (`zeni-state`) нельзя случайно удалить или затереть.
Скрипты пишут туда только «вперёд», без force push, поэтому правило им не мешает.

## 4. Разрешения GitHub Actions
Путь: **Settings → Actions → General**.

| Раздел | Значение | Зачем |
|---|---|---|
| Actions permissions | Allow all actions and reusable workflows (оставить) | — |
| Fork pull request workflows from outside collaborators | **Require approval for all outside collaborators** | чужие PR не запускают проверки без вас |
| Workflow permissions | **Read repository contents and packages permissions** | по умолчанию токен Actions только читает; каждому workflow нужные права выданы в нём самом |
| Allow GitHub Actions to create and approve pull requests | **снять** | Actions не может сам одобрять PR |

**Save**.

## 5. Окружение `release` (управляемый выпуск)
Путь: **Settings → Environments → New environment** → Name `release` → **Configure environment**.

| Поле | Значение | Зачем |
|---|---|---|
| Required reviewers | ✅, добавить `Kurmashev-1620` | выпуск ждёт вашего нажатия «Approve» |
| Prevent self-review | **не** отмечать | запускаете и подтверждаете вы сами |
| Wait timer | 0 | — |
| Deployment branches and tags | **Selected branches and tags** → Add → `main` | выпуск только из `main` |

**Save protection rules.** Затем так же создайте окружение `release-candidate` без reviewers, с ветками `integration` и `main`.
Туда по SECURITY-001 переедут секреты подписи.

Как выпускать: **Actions → Release → Run workflow** (ветка `main`) → введите versionName → **Run**.
Потом откройте запуск → **Review deployments** → отметьте `release` → **Approve and deploy**.
Push в `main` сам ничего не публикует. Два выпуска одновременно не пойдут.

## 6. ZENI_BOT_TOKEN (для очереди объединения)
Зачем: действия встроенного токена Actions не запускают другие проверки (правило GitHub). С этим токеном очередь
обновляет PR от `integration`, и проверка на объединённом коде запускается сама.

Создание (значение токена **никуда не копируйте**, кроме поля секрета):
1. Путь: аватар → **Settings → Developer settings → Personal access tokens → Fine-grained tokens → Generate new token**.
2. Token name `ZENI merge train`. **Expiration: 30 days** (продлевать вручную).
3. Repository access: **Only select repositories** → `NotifLog`.
4. Permissions → Repository permissions (остальное — No access):

| Разрешение | Уровень | Зачем |
|---|---|---|
| Contents | Read and write | обновить ветку PR от `integration` и объединить PR |
| Pull requests | Read and write | читать и объединять PR |
| Issues | Read and write | снять метку `queue:ready` и написать комментарий |
| Commit statuses | Read-only | читать статус `agent-review` |
| Checks | Read-only | читать результаты `guard` и `tests` |
| Metadata | Read-only (выставится само) | — |

5. **Generate token**. Не закрывая страницу, откройте в новой вкладке `https://github.com/Kurmashev-1620/NotifLog/settings/secrets/actions`
   → **New repository secret** → Name `ZENI_BOT_TOKEN` → Secret: вставьте токен → **Add secret**. Закройте страницу с токеном.
6. Через 30 дней GitHub напишет на почту. Тогда **Regenerate token** и обновите секрет тем же путём.

Без токена очередь всё равно работает: после обновления PR перепроверка начнётся при следующем push агента.

## 7. Merge Queue — недоступна
Встроенная очередь GitHub есть только у репозиториев организаций. Замена — workflow **Merge train**: метка `queue:ready`
на готовом PR, дальше всё автоматически, по одному PR.

## 8. GitHub Projects (доска)
1. Путь: аватар → **Your projects → New project** → шаблон **Board** → Project name `ZENI Development Center` → **Create**.
2. ⋯ (справа вверху) → **Settings → Custom fields → New field**:
   - `Agent`, Single select: `claude`, `codex`, `duet-claude`;
   - `Priority`, Single select: `P0`…`P3`.
   - Поле **Status**: Edit → значения Backlog, Ready, Claimed, In Progress, Blocked, Review, Testing, Approved, Merged, Released.
3. ⋯ → **Workflows → Auto-add to project** → Edit → репозиторий `NotifLog`, фильтр `is:issue label:zeni-task` → **Save and turn on**.
4. Репозиторий → вкладка **Projects → Link a project** → выбрать доску.

Доска — только представление. Источник статуса — метка `status:*` в Issue: из неё собирается `TASKS.md`.

## Ввод `agent-review` (независимый отзыв) — безопасный порядок
Проверка `agent-review` требует отзыва **другого** агента. Пока подключён только Claude, сделать её обязательной сразу
значит заблокировать все PR. Поэтому вводим её в три этапа и не отключаем потом:
1. **Сейчас** (шаги 1–2): обязательны `guard` и `tests`. `agent-review` уже работает и видна в каждом PR, но не блокирует.
   В это время отзыв может дать владелец комментарием:
   ```
   ZENI-REVIEW
   agent: owner
   head: <первые 7+ символов последнего коммита PR>
   verdict: approve
   ```
2. **После задачи #11** (Codex прошёл проверку подключения и может писать отзывы): Settings → Rules → Rulesets → `main` и
   `integration` → Require status checks → Add checks → **`agent-review`** → Save. С этого момента без отзыва другого
   агента или владельца PR не объединить.
3. Финансовые компоненты и база дополнительно требуют метку `owner:approved` от вас.

Ограничение: все агенты работают через вашу учётную запись и ваш токен. Отзыв и блокировки — это координация и журнал,
а не защита от агента, который намеренно нарушит правила. Полную защиту дадут отдельные учётные записи или GitHub App (позже).

## После перехода в приватный репозиторий (SECURITY-001)
На тарифе Free у приватного репозитория rulesets, защита веток и подтверждение окружений **не действуют**,
а у Actions лимит 2000 мин/мес. Решить до перехода: GitHub Pro или выпуск через публичный `ZENI-Releases` (план SECURITY-001).
