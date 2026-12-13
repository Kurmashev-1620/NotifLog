#!/usr/bin/env python3
"""
zeni — координация ИИ-агентов ZENI (Task / Module / Schema / Release Lock, проверка области изменений, реестр задач).

Только стандартная библиотека Python 3.8+ и git. Работает у любого агента, который может делать `git push`.

Реестр блокировок — служебная ветка `zeni-locks`. Каждое изменение — новый коммит, дерево которого содержит
только `locks.json` (в нём нет `.github/`, поэтому коммиты реестра не запускают CI). Запись идёт через
`git push --force-with-lease=<ветка>:<прочитанный SHA>`: сервер принимает обновление, только если ветка всё ещё
указывает на прочитанный коммит (compare-and-swap). Задача, её модули и номер версии БД пишутся ОДНИМ коммитом —
либо всё, либо ничего. История ветки — журнал изменений (`zeni.py journal`).

Агент и сессия: переменные ZENI_AGENT и ZENI_SESSION или файл .git/zeni-session (`zeni.py session new <agent>`).

Подробно: docs/agents/LOCKS.md
"""
import argparse, datetime as dt, fnmatch, json, os, random, re, string, subprocess, sys, time, urllib.request

ROOT = subprocess.run(["git", "rev-parse", "--show-toplevel"], capture_output=True, text=True).stdout.strip() or "."
CFG = os.path.join(ROOT, ".zeni")
REMOTE = os.environ.get("ZENI_REMOTE", "origin")
EMPTY = {"version": 1, "locks": {}}
REG_REF = f"refs/zeni/registry-{os.getpid()}"  # своя ссылка у каждого процесса — параллельные запуски не мешают друг другу
AGENT_ID = re.compile(r"^(claude|codex|duet-claude)$")
TASK_ID = re.compile(r"^[A-Z][A-Z0-9]*(-[A-Z0-9]+)*-\d{3}[A-Z]?$|^[A-Z][A-Z0-9-]*[A-Z0-9]$")


def die(msg, code=1):
    print(f"ОШИБКА: {msg}", file=sys.stderr)
    sys.exit(code)


def git(*args, check=True, input=None):
    r = subprocess.run(["git", *args], capture_output=True, text=True, input=input, cwd=ROOT)
    if check and r.returncode != 0:
        die(f"git {' '.join(args)}: {r.stderr.strip()}")
    return r


def load_json(name):
    with open(os.path.join(CFG, name), encoding="utf-8") as f:
        return json.load(f)


def agents_cfg():
    return load_json("agents.json")


def registry_branch():
    return os.environ.get("ZENI_REGISTRY", agents_cfg().get("registry_branch", "zeni-locks"))


def now():
    return dt.datetime.now(dt.timezone.utc).replace(microsecond=0)


def iso(t):
    return t.strftime("%Y-%m-%dT%H:%M:%SZ")


def parse_iso(s):
    return dt.datetime.strptime(s, "%Y-%m-%dT%H:%M:%SZ").replace(tzinfo=dt.timezone.utc)


# ---------------------------------------------------------------- сессия

def session_file():
    return os.path.join(git("rev-parse", "--git-dir").stdout.strip(), "zeni-session")


def identity(required=True):
    agent, session = os.environ.get("ZENI_AGENT"), os.environ.get("ZENI_SESSION")
    if not (agent and session):
        p = session_file()
        if not os.path.isabs(p):
            p = os.path.join(ROOT, p)
        if os.path.exists(p):
            d = json.load(open(p))
            agent, session = agent or d["agent"], session or d["session"]
    if required and not (agent and session):
        die("не задан агент/сессия: `python3 tools/zeni.py session new <claude|codex|duet-claude>` "
            "или переменные ZENI_AGENT и ZENI_SESSION")
    if agent and not AGENT_ID.match(agent):
        die(f"неизвестный агент {agent!r} (допустимо: claude, codex, duet-claude)")
    return agent, session


def cmd_session(a):
    if a.action == "new":
        if not AGENT_ID.match(a.agent or ""):
            die("укажите агента: claude | codex | duet-claude")
        sid = f"{a.agent}-{now().strftime('%Y%m%d')}-" + "".join(random.choices(string.ascii_lowercase + string.digits, k=4))
        p = session_file()
        p = p if os.path.isabs(p) else os.path.join(ROOT, p)
        json.dump({"agent": a.agent, "session": sid}, open(p, "w"))
        print(sid)
        print(f"Трейлеры коммитов:\nAgent: {a.agent}\nAgent-Session: {sid}", file=sys.stderr)
    else:
        agent, session = identity()
        print(f"{agent} {session}")


# ---------------------------------------------------------------- реестр

def fetch_registry():
    """(sha | None, state). Всегда читает свежее состояние с сервера."""
    br = registry_branch()
    r = git("fetch", "--quiet", REMOTE, f"+refs/heads/{br}:{REG_REF}", check=False)
    if r.returncode != 0:
        if "couldn't find remote ref" in r.stderr or "not our ref" in r.stderr:
            return None, json.loads(json.dumps(EMPTY))
        die(f"не удалось прочитать реестр {br}: {r.stderr.strip()}")
    sha = git("rev-parse", REG_REF).stdout.strip()
    raw = git("show", f"{sha}:locks.json", check=False)
    if raw.returncode != 0:  # ветка есть, реестра ещё нет — начинаем с пустого, сохраняя историю
        return sha, json.loads(json.dumps(EMPTY))
    return sha, json.loads(raw.stdout)


def write_registry(old_sha, state, message):
    """compare-and-swap: True — записано, False — реестр изменил кто-то другой."""
    blob = git("hash-object", "-w", "--stdin", input=json.dumps(state, ensure_ascii=False, indent=2, sort_keys=True) + "\n").stdout.strip()
    tree = git("mktree", input=f"100644 blob {blob}\tlocks.json\n").stdout.strip()
    args = ["commit-tree", tree] + (["-p", old_sha] if old_sha else [])
    env_msg = message + "\n"
    new = git(*args, input=env_msg).stdout.strip()
    br = registry_branch()
    lease = f"--force-with-lease=refs/heads/{br}:{old_sha or ''}"
    r = git("push", "--porcelain", REMOTE, f"{new}:refs/heads/{br}", lease, check=False)
    out = r.stdout + r.stderr
    if r.returncode == 0:
        return True
    if "stale info" in out or "rejected" in out or "fetch first" in out or "failed to update ref" in out \
            or "cannot lock ref" in out or "remote rejected" in out:
        return False
    die(f"запись реестра не удалась: {out.strip()}")


def mutate(fn, message, retries=8):
    """Прочитать → изменить → CAS. При гонке — перечитать и повторить проверку заново."""
    for attempt in range(retries):
        sha, state = fetch_registry()
        before = json.dumps(state, sort_keys=True)
        result = fn(state)  # может вызвать die() — тогда ничего не пишется
        if json.dumps(state, sort_keys=True) == before:
            return result
        if write_registry(sha, state, message):
            return result
        time.sleep(0.5 + random.random() * 1.5 * (attempt + 1))
    die("реестр постоянно меняется — повторите позже")


def expired(lock, t=None):
    return parse_iso(lock["expires"]) <= (t or now())


def ttl():
    return dt.timedelta(hours=float(os.environ.get("ZENI_TTL_HOURS", agents_cfg().get("lock_ttl_hours", 24))))


def holder(lock):
    return f"{lock['agent']} / {lock['session']}"


# ---------------------------------------------------------------- команды блокировок

def cmd_acquire(a):
    agent, session = identity()
    task = a.task
    mods = sorted(set(filter(None, (a.modules or "").split(","))))
    known = load_json("modules.json")["modules"]
    for m in mods:
        if m not in known:
            die(f"неизвестный компонент {m!r}; список: {', '.join(known)}")
    branch = a.branch or f"agent/{agent}/{task}"
    db = a.db

    def fn(state):
        L, t = state["locks"], now()
        keys = [f"task:{task}"] + [f"module:{m}" for m in mods] + ([f"db:{db}"] if db else [])
        busy = []
        for k in keys:
            cur = L.get(k)
            if cur and not (cur["agent"] == agent and cur["session"] == session and cur.get("task", task) == task):
                state_note = " (СРОК ИСТЁК — нужна проверка и takeover, автоматически не передаётся)" if expired(cur, t) else ""
                busy.append(f"{k} занят: {holder(cur)}, задача {cur.get('task', task)}{state_note}")
        if busy:
            die("захват отклонён целиком, ничего не записано:\n  " + "\n  ".join(busy), 2)
        rec = {"agent": agent, "session": session, "task": task, "acquired": iso(t), "expires": iso(t + ttl())}
        L[f"task:{task}"] = dict(rec, kind="task", branch=branch, base=a.base or "", modules=mods, db=db or "", state="active")
        for m in mods:
            L[f"module:{m}"] = dict(rec, kind="module")
        if db:
            L[f"db:{db}"] = dict(rec, kind="db")
        return keys

    keys = mutate(fn, f"acquire {task} by {agent}/{session}: {', '.join(['task'] + mods + ([db] if db else []))}")
    print(f"Захвачено: {', '.join(keys)}. Ветка: {branch}. Срок: {ttl()}; продлевайте `renew {task}`.")


def own_task(state, task, agent, session, allow_other_session=False):
    lk = state["locks"].get(f"task:{task}")
    if not lk:
        die(f"задача {task} не заблокирована")
    if lk["agent"] != agent or (lk["session"] != session and not allow_other_session):
        die(f"задача {task} принадлежит {holder(lk)} — чужую блокировку менять нельзя", 3)
    return lk


def related(state, task):
    return [k for k, v in state["locks"].items() if v.get("task") == task]


def cmd_renew(a):
    agent, session = identity()

    def fn(state):
        own_task(state, a.task, agent, session)
        exp = iso(now() + ttl())
        for k in related(state, a.task):
            state["locks"][k]["expires"] = exp
            state["locks"][k]["renewed"] = iso(now())
        return exp

    print(f"Продлено до {mutate(fn, f'renew {a.task} by {agent}/{session}')}")


def cmd_release(a):
    agent, session = identity()

    def fn(state):
        own_task(state, a.task, agent, session)
        ks = related(state, a.task)
        for k in ks:
            del state["locks"][k]
        return ks

    print("Освобождено: " + ", ".join(mutate(fn, f"release {a.task} by {agent}/{session}")))


def cmd_extend(a):
    """Расширение области: добавить модуль к своей задаче (тоже атомарно)."""
    agent, session = identity()
    known = load_json("modules.json")["modules"]
    if a.module not in known:
        die(f"неизвестный компонент {a.module!r}")

    def fn(state):
        lk = own_task(state, a.task, agent, session)
        cur = state["locks"].get(f"module:{a.module}")
        if cur and cur.get("task") != a.task:
            die(f"module:{a.module} занят: {holder(cur)}, задача {cur.get('task')}", 2)
        state["locks"][f"module:{a.module}"] = {"agent": agent, "session": session, "task": a.task, "kind": "module",
                                               "acquired": iso(now()), "expires": lk["expires"]}
        lk["modules"] = sorted(set(lk["modules"]) | {a.module})

    mutate(fn, f"extend {a.task} by {agent}/{session}: +{a.module}")
    print(f"Компонент {a.module} добавлен к {a.task}. Отметьте расширение области в Issue задачи.")


def cmd_handoff(a):
    """Передача: блокировка остаётся у текущей сессии со статусом handoff → to. Новый агент делает takeover."""
    agent, session = identity()
    if not AGENT_ID.match(a.to):
        die("укажите агента-получателя: claude | codex | duet-claude")

    def fn(state):
        lk = own_task(state, a.task, agent, session)
        head = remote_head(lk["branch"])
        if not head:
            die(f"ветки {lk['branch']} нет на сервере — сначала запушьте работу")
        if not handoff_present(lk["branch"], a.task):
            die(f"в ветке {lk['branch']} нет записи HANDOFF.md по {a.task} — сначала допишите HANDOFF и запушьте")
        lk.update(state="handoff", handoff_to=a.to, handoff_at=iso(now()), handoff_head=head)

    mutate(fn, f"handoff {a.task} by {agent}/{session} -> {a.to}")
    print(f"{a.task} готова к передаче агенту {a.to}. Он выполняет: takeover {a.task}")


def remote_head(branch):
    r = git("ls-remote", REMOTE, f"refs/heads/{branch}", check=False)
    return r.stdout.split()[0] if r.stdout.strip() else None


def handoff_present(branch, task):
    git("fetch", "--quiet", REMOTE, f"+refs/heads/{branch}:refs/zeni/handoff-check", check=False)
    r = git("show", "refs/zeni/handoff-check:HANDOFF.md", check=False)
    return r.returncode == 0 and task in r.stdout


def cmd_takeover(a):
    agent, session = identity()

    def fn(state):
        lk = state["locks"].get(f"task:{a.task}")
        if not lk:
            die(f"задача {a.task} не заблокирована — используйте acquire")
        if lk["agent"] == agent and lk["session"] == session:
            die("задача уже ваша")
        reason = None
        if lk.get("state") == "handoff" and lk.get("handoff_to") == agent:
            head = remote_head(lk["branch"])
            if head != lk.get("handoff_head"):
                die(f"после передачи в ветке {lk['branch']} появились новые коммиты ({(head or '-')[:7]} ≠ "
                    f"{lk.get('handoff_head', '')[:7]}) — уточните у предыдущего агента")
            reason = f"передача от {holder(lk)}"
        elif expired(lk):
            # Аварийно завершённая сессия: не передаём автоматически — нужен HANDOFF и явное решение владельца
            if not a.owner_approved:
                head = remote_head(lk["branch"])
                die(f"срок блокировки истёк ({lk['expires']}), но передача не подтверждена.\n"
                    f"  ветка {lk['branch']}: {'последний коммит ' + head[:7] if head else 'нет на сервере'}; "
                    f"HANDOFF по задаче: {'есть' if head and handoff_present(lk['branch'], a.task) else 'НЕТ'}.\n"
                    f"  Проверьте незавершённые изменения ветки и повторите с --owner-approved \"<кто и почему разрешил>\".", 4)
            reason = f"истёк срок у {holder(lk)}; разрешил: {a.owner_approved}"
        else:
            die(f"задача {a.task} занята {holder(lk)} до {lk['expires']}", 2)
        exp = iso(now() + ttl())
        for k in related(state, a.task):
            v = state["locks"][k]
            v.update(agent=agent, session=session, expires=exp, previous=f"{lk['agent']}/{lk['session']}")
        for f in ("state", "handoff_to", "handoff_at", "handoff_head"):
            lk.pop(f, None)
        lk["state"] = "active"
        return reason

    reason = mutate(fn, f"takeover {a.task} by {agent}/{session}")
    print(f"{a.task} теперь ваша ({reason}). Продолжайте ту же ветку, не начинайте заново.")


def cmd_status(a):
    sha, state = fetch_registry()
    L, t = state["locks"], now()
    if a.json:
        print(json.dumps({"sha": sha, **state}, ensure_ascii=False, indent=2))
        return
    if not L:
        print("Блокировок нет.")
        return
    for k in sorted(L):
        v = L[k]
        if a.task and v.get("task") != a.task:
            continue
        flag = "ИСТЁК" if expired(v, t) else "активна"
        extra = f" → передаётся {v['handoff_to']}" if v.get("state") == "handoff" else ""
        print(f"{k:28} {holder(v):34} задача {v.get('task', '-'):14} до {v['expires']} [{flag}]{extra}")


def cmd_journal(a):
    fetch_registry()
    print(git("log", f"-{a.n}", "--format=%cI  %s", REG_REF, check=False).stdout or "Журнал пуст.")


def cmd_release_lock(a):
    """Release Lock: один выпуск одновременно."""
    agent, session = identity(required=False)
    agent, session = agent or os.environ.get("GITHUB_ACTOR", "ci"), session or f"run-{os.environ.get('GITHUB_RUN_ID', 'local')}"

    def fn(state):
        cur = state["locks"].get("release")
        if a.action == "acquire":
            if cur and not expired(cur):
                die(f"выпуск уже идёт: {holder(cur)} до {cur['expires']}", 2)
            state["locks"]["release"] = {"agent": agent, "session": session, "task": "release", "kind": "release",
                                         "acquired": iso(now()), "expires": iso(now() + dt.timedelta(hours=2)), "ref": a.ref or ""}
        else:
            if cur and cur["session"] == session:
                del state["locks"]["release"]

    mutate(fn, f"release-lock {a.action} by {agent}/{session}")
    print(f"release lock: {a.action} ok")


# ---------------------------------------------------------------- проверка PR (CI)

def modules_cfg(ref=None):
    """Карта компонентов. В проверке PR — из базовой ветки: PR не может сам себе расширить разрешённую область,
    переписав .zeni/modules.json (изменение карты вступает в силу только после объединения)."""
    m = None
    if ref:
        r = git("show", f"{ref}:.zeni/modules.json", check=False)
        if r.returncode == 0:
            m = json.loads(r.stdout)
    if m is None:
        m = load_json("modules.json")
    src = m["src"]
    for v in m["modules"].values():
        v["paths"] = [p.replace("{src}", src) for p in v["paths"]]
    return m


def match(path, pat):
    if pat.endswith("/**"):
        return path.startswith(pat[:-2])
    return fnmatch.fnmatchcase(path, pat) and (("/" in pat) or ("/" not in path))


def module_of(path, cfg):
    for name, v in cfg["modules"].items():
        if any(match(path, p) for p in v["paths"]):
            return name
    return None


def db_version(ref):
    r = git("show", f"{ref}:moneta/src/main/java/com/kurmashev/moneta/data/AppDb.kt", check=False)
    m = re.search(r"\bversion\s*=\s*(\d+)", r.stdout or "")
    return (int(m.group(1)) if m else None), (r.stdout or "")


def approved_db_versions(ref):
    r = git("show", f"{ref}:docs/decisions/DB-SCHEMAS.md", check=False)
    return {int(v) for v in re.findall(r"^\|\s*v(\d+)\s*\|.*\|\s*утвержден[ао]?\b", r.stdout or "", re.M | re.I)}


def cmd_guard(a):
    """Проверка PR: владелец и блокировки, разрешённые файлы, версия БД. Выход 0 — можно объединять."""
    base, head = a.base, a.head
    cfg = modules_cfg(base)
    errors, notes = [], []
    files = [f for f in git("diff", "--name-only", f"{base}...{head}").stdout.split() if f]
    branch = a.branch
    m = re.match(r"^agent/(claude|codex|duet-claude)/([A-Z][A-Z0-9-]*)$", branch or "")
    code = [f for f in files if not any(match(f, p) for p in cfg["always_allowed"])]
    gen = [f for f in files if f in cfg.get("generated", [])]
    if gen:
        errors.append(f"генерируемые файлы правятся только автоматически: {', '.join(gen)}")
    print(f"Изменено файлов: {len(files)}, вне документации: {len(code)}")

    if not m:
        if code:
            errors.append(f"ветка {branch!r} не в формате agent/<агент>/<ID задачи> — изменения кода только из ветки задачи")
        else:
            notes.append("только документация — проверка блокировок не требуется")
    else:
        agent, task = m.group(1), m.group(2)
        _, state = fetch_registry()
        lk = state["locks"].get(f"task:{task}")
        if not lk:
            errors.append(f"задача {task} не заблокирована (zeni.py acquire)")
        else:
            if lk["agent"] != agent:
                errors.append(f"задача {task} заблокирована агентом {lk['agent']}, а ветка — агента {agent}")
            if expired(lk):
                errors.append(f"блокировка {task} истекла {lk['expires']} — продлите (renew) или оформите передачу")
            if lk.get("branch") and lk["branch"] != branch:
                errors.append(f"блокировка {task} выдана на ветку {lk['branch']}, PR из {branch}")
            held = set(lk.get("modules", []))
            touched = {}
            for f in code:
                mod = module_of(f, cfg)
                if mod is None:
                    errors.append(f"{f}: файл не отнесён ни к одному компоненту (.zeni/modules.json)")
                else:
                    touched.setdefault(mod, []).append(f)
            for mod, fs in touched.items():
                if mod not in held:
                    errors.append(f"компонент {mod} не входит в область задачи {task}: {', '.join(fs[:5])}"
                                  f"{' …' if len(fs) > 5 else ''} — расширьте область (zeni.py extend) после согласования")
                for dep in cfg["modules"][mod].get("also_check", []):
                    other = state["locks"].get(f"module:{dep}")
                    if other and other.get("task") != task and not expired(other):
                        errors.append(f"{mod} зависит от {dep}, который сейчас меняет задача {other['task']} ({holder(other)})")
            # трейлеры коммитов
            for c in git("rev-list", f"{base}..{head}").stdout.split():
                msg = git("log", "-1", "--format=%B", c).stdout
                ag = re.search(r"^Agent:\s*(\S+)", msg, re.M)
                tk = re.search(r"^Task:\s*(\S+)", msg, re.M)
                if not ag or not tk:
                    notes.append(f"{c[:7]}: нет трейлеров Agent/Task")
                elif ag.group(1) != agent or tk.group(1) != task:
                    errors.append(f"{c[:7]}: трейлеры Agent={ag.group(1)} Task={tk.group(1)} не совпадают с веткой")
            notes.append(f"владелец: {holder(lk) if lk else '-'}; компоненты: {', '.join(sorted(touched)) or '—'}")

    # Schema Lock
    bv, _ = db_version(base)
    hv, src = db_version(head)
    if hv is not None and bv is not None:
        if hv < bv:
            errors.append(f"версия БД уменьшилась: v{bv} → v{hv}")
        if hv > bv:
            if hv not in approved_db_versions(head):
                errors.append(f"v{hv} нет среди утверждённых в docs/decisions/DB-SCHEMAS.md")
            if f"MIGRATION_{hv - 1}_{hv}" not in src:
                errors.append(f"нет миграции MIGRATION_{hv - 1}_{hv}")
            if m:
                _, state = fetch_registry()
                dl = state["locks"].get(f"db:v{hv}")
                if not dl or dl.get("task") != m.group(2):
                    errors.append(f"номер v{hv} не забронирован этой задачей (acquire --db v{hv})")
        for v in range(2, (hv or 0) + 1):
            if f"MIGRATION_{v - 1}_{v}" not in src:
                errors.append(f"нет миграции MIGRATION_{v - 1}_{v}")
        if re.search(r"fallbackToDestructiveMigration", src):
            errors.append("fallbackToDestructiveMigration запрещён")
    for f in files:
        mm = re.match(r"^moneta/schemas/.+/(\d+)\.json$", f)
        if mm and int(mm.group(1)) <= (bv or 0) and git("cat-file", "-e", f"{base}:{f}", check=False).returncode == 0:
            errors.append(f"{f}: схема уже утверждённой версии v{mm.group(1)} изменена — нужна новая версия")

    for n in notes:
        print("·", n)
    if errors:
        print("\nПРОВЕРКА НЕ ПРОЙДЕНА:")
        for e in errors:
            print("✗", e)
        sys.exit(1)
    print("✓ проверка пройдена")


def cmd_changes(a):
    """Классификация изменений для экономии CI: печатает code=true|false."""
    cfg = modules_cfg()
    files = [f for f in git("diff", "--name-only", f"{a.base}...{a.head}").stdout.split() if f]
    code = any(not any(match(f, p) for p in cfg["always_allowed"]) for f in files)
    app = any(f.startswith("moneta/") or f.endswith(".gradle.kts") or f.startswith("gradle") for f in files)
    out = f"code={'true' if code else 'false'}\napp={'true' if app else 'false'}\n"
    print(out, end="")
    if os.environ.get("GITHUB_OUTPUT"):
        open(os.environ["GITHUB_OUTPUT"], "a").write(out)


# ---------------------------------------------------------------- GitHub REST (Issues, CI usage)

def gh_api(path, method="GET", data=None):
    token = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
    repo = os.environ.get("GITHUB_REPOSITORY", "Kurmashev-1620/NotifLog")
    url = path if path.startswith("http") else f"https://api.github.com/repos/{repo}/{path}"
    req = urllib.request.Request(url, method=method, data=json.dumps(data).encode() if data else None,
                                 headers={"Accept": "application/vnd.github+json", **({"Authorization": f"Bearer {token}"} if token else {})})
    with urllib.request.urlopen(req) as r:
        return json.loads(r.read() or b"null")


def issues(state="open"):
    out, page = [], 1
    while True:
        chunk = gh_api(f"issues?state={state}&labels=zeni-task&per_page=100&page={page}")
        out += [i for i in chunk if "pull_request" not in i]
        if len(chunk) < 100:
            return out
        page += 1


def field(body, name):
    m = re.search(rf"^###\s*{re.escape(name)}\s*\n+(.+?)(?=\n###|\Z)", body or "", re.S | re.M)
    v = (m.group(1) if m else "").split("\n---")[0].strip()  # подпись, которую добавляют некоторые агенты, — не часть поля
    return "" if v in ("_No response_", "None") else v.replace("\n", " ")


def label(i, prefix):
    return ", ".join(l["name"][len(prefix):] for l in i["labels"] if l["name"].startswith(prefix)) or "—"


def cmd_tasks(a):
    """TASKS.md — краткое представление открытых Issues с меткой zeni-task. Руками не редактируется."""
    rows = []
    for i in sorted(issues(), key=lambda i: (label(i, "priority:"), i["number"])):
        tid = (re.match(r"^\[([A-Z0-9-]+)\]", i["title"]) or [None, f"#{i['number']}"])[1]
        title = re.sub(r"^\[[^]]+\]\s*", "", i["title"])
        rows.append(f"| {tid} | [#{i['number']}]({i['html_url']}) {title} | "
                    f"{label(i, 'priority:')} | {label(i, 'status:')} | {label(i, 'agent:')} | "
                    f"{field(i['body'], 'Рабочая сессия') or '—'} | {field(i['body'], 'Ветка') or '—'} | "
                    f"{label(i, 'module:')} | {field(i['body'], 'Зависимости') or '—'} | {field(i['body'], 'Версия базы данных') or '—'} | "
                    f"{field(i['body'], 'Результаты тестов') or '—'} |")
    text = ("# TASKS.md — реестр задач (генерируется автоматически)\n\n"
            "**Не редактировать.** Источник — GitHub Issues с меткой `zeni-task`; файл пересобирает workflow `ZENI state` "
            "(`python3 tools/zeni.py tasks`). Блокировки — `python3 tools/zeni.py status` (ветка `zeni-locks`). Правила — AGENTS.md.\n\n"
            f"Обновлено: {iso(now())}\n\n"
            "| ID | Задача | Приоритет | Статус | Агент | Сессия | Ветка | Компоненты | Зависимости | БД | Тесты |\n"
            "|---|---|---|---|---|---|---|---|---|---|---|\n" + "\n".join(rows) + "\n")
    if a.write:
        open(os.path.join(ROOT, "TASKS.md"), "w", encoding="utf-8").write(text)
    else:
        print(text)


def cmd_ci_usage(a):
    since = (now() - dt.timedelta(days=a.days)).strftime("%Y-%m-%d")
    runs, page = [], 1
    while page <= 10:
        chunk = gh_api(f"actions/runs?per_page=100&page={page}&created=>={since}")["workflow_runs"]
        runs += chunk
        if len(chunk) < 100:
            break
        page += 1
    by = {}
    for r in runs:
        if not r.get("run_started_at") or r["status"] != "completed":
            continue
        mins = max(0, (parse_iso(r["updated_at"]) - parse_iso(r["run_started_at"])).total_seconds() / 60)
        k = r["name"]
        n, s = by.get(k, (0, 0.0))
        by[k] = (n + 1, s + mins)
    total = sum(s for _, s in by.values())
    print(f"## Расход CI за {a.days} дн. (с {since})\n")
    print("| Workflow | Запусков | Минут (≈) |\n|---|---|---|")
    for k, (n, s) in sorted(by.items(), key=lambda x: -x[1][1]):
        print(f"| {k} | {n} | {s:.0f} |")
    print(f"| **Всего** | {sum(n for n, _ in by.values())} | **{total:.0f}** |")
    print(f"\nВ пересчёте на 30 дней: ≈ {total / a.days * 30:.0f} мин (лимит приватного репозитория на бесплатном тарифе — 2000).")
    print("Минуты — по длительности запусков (оценка; точный счёт — в настройках оплаты GitHub).")


# ---------------------------------------------------------------- независимый отзыв (AGENT-008)

REVIEW = re.compile(r"ZENI-REVIEW\s*\n(?P<body>(?:\s*[a-z]+\s*:.*\n?)+)", re.I)


def parse_review(text):
    m = REVIEW.search(text or "")
    if not m:
        return None
    d = {}
    for line in m.group("body").splitlines():
        if ":" in line:
            k, v = line.split(":", 1)
            d[k.strip().lower()] = v.strip()
    return d


def set_status(sha, state, desc, context="agent-review"):
    gh_api(f"statuses/{sha}", "POST", {"state": state, "description": desc[:139], "context": context})


def cmd_review_check(a):
    """Статус agent-review у PR: нужен отзыв ZENI-REVIEW другого агента на текущий коммит (+ метка owner:approved для
    компонентов, требующих решения владельца). Только документация — отзыв не требуется."""
    pr = gh_api(f"pulls/{a.pr}")
    sha, branch, base = pr["head"]["sha"], pr["head"]["ref"], pr["base"]["ref"]
    m = re.match(r"^agent/(claude|codex|duet-claude)/([A-Z][A-Z0-9-]*)$", branch)
    files = [f["filename"] for f in gh_api(f"pulls/{a.pr}/files?per_page=300")]
    cfg = modules_cfg()
    code = [f for f in files if not any(match(f, p) for p in cfg["always_allowed"])]
    if not code:
        set_status(sha, "success", "только документация — отзыв не требуется")
        print("docs only"); return
    if not m:
        set_status(sha, "failure", "код не из ветки agent/<агент>/<задача>")
        return
    author = m.group(1)
    need_owner = any(cfg["modules"].get(module_of(f, cfg) or "", {}).get("owner_approval") for f in code)
    ok, why = None, "нет отзыва ZENI-REVIEW другого агента на текущий коммит"
    for c in gh_api(f"issues/{a.pr}/comments?per_page=100"):
        r = parse_review(c["body"])
        if not r:
            continue
        if r.get("agent") == author:
            why = f"отзыв автора ({author}) не считается"; continue
        if not (AGENT_ID.match(r.get("agent", "")) or r.get("agent") == "owner"):  # владелец тоже может дать отзыв
            continue
        if not sha.startswith(r.get("head", "-")[:7]) or len(r.get("head", "")) < 7:
            why = f"отзыв {r.get('agent')} относится к старому коммиту"; continue
        if r.get("verdict", "").lower() != "approve":
            ok, why = False, f"{r.get('agent')}: требуются изменения"; continue
        ok, why = True, f"одобрено: {r.get('agent')} ({r.get('session', '-')})"
    labels = {l["name"] for l in pr["labels"]}
    if ok and need_owner and "owner:approved" not in labels:
        ok, why = False, "компонент требует решения владельца — нужна метка owner:approved"
    set_status(sha, "success" if ok else ("failure" if ok is False else "pending"), why)
    print(why)


# ---------------------------------------------------------------- очередь интеграции (AGENT-010)

def checks_state(sha, required=("guard", "tests", "agent-review")):
    runs = {r["name"]: r for r in gh_api(f"commits/{sha}/check-runs?per_page=100")["check_runs"]}
    sts = {s["context"]: s for s in gh_api(f"commits/{sha}/status")["statuses"]}
    state = "success"
    for name in required:
        if name in runs:
            r = runs[name]
            if r["status"] != "completed":
                state = "pending" if state == "success" else state
            elif r["conclusion"] not in ("success", "skipped", "neutral"):
                return "failure", name
        elif name in sts:
            st = sts[name]["state"]
            if st in ("failure", "error"):
                return "failure", name
            if st == "pending":
                state = "pending" if state == "success" else state
        else:
            state = "pending" if state == "success" else state
    return state, ""


def cmd_train(a):
    """Одна итерация очереди: берёт первый PR с меткой queue:ready в базу integration (или --base), обновляет его от базы,
    дожидается зелёных проверок на объединённом коде и объединяет. Идемпотентна: каждый запуск заново просматривает всю
    очередь, поэтому отменённый GitHub ожидающий запуск ничего не теряет."""
    prs = [p for p in gh_api(f"pulls?state=open&base={a.base}&per_page=100")
           if any(l["name"] == "queue:ready" for l in p["labels"])]
    if not prs:
        print("Очередь пуста"); return
    pr = gh_api(f"pulls/{sorted(prs, key=lambda p: p['number'])[0]['number']}")
    n, sha = pr["number"], pr["head"]["sha"]
    print(f"Первый в очереди: #{n} {pr['title']}")
    if pr.get("mergeable_state") == "dirty" or pr.get("mergeable") is False:
        gh_api(f"issues/{n}/labels/queue:ready", "DELETE")
        gh_api(f"issues/{n}/comments", "POST", {"body": "Очередь: конфликт с базой — разрешите конфликт и верните метку `queue:ready`."})
        print("конфликт — снят с очереди"); return
    if pr.get("mergeable_state") == "behind":
        gh_api(f"pulls/{n}/update-branch", "PUT", {"expected_head_sha": sha})
        print("обновлён от базы — ждём проверки объединённого кода"); return
    state, failed = checks_state(sha)
    if state == "pending":
        print("проверки идут — ждём"); return
    if state == "failure":
        gh_api(f"issues/{n}/labels/queue:ready", "DELETE")
        gh_api(f"issues/{n}/comments", "POST", {"body": f"Очередь: проверка `{failed}` не пройдена — PR снят с очереди."})
        print(f"{failed} — снят с очереди"); return
    # блокировка задачи могла быть потеряна после проверок (истекла, передана) — объединять нельзя
    bm = re.match(r"^agent/(claude|codex|duet-claude)/([A-Z][A-Z0-9-]*)$", pr["head"]["ref"])
    if bm:
        _, st = fetch_registry()
        lk = st["locks"].get(f"task:{bm.group(2)}")
        if not lk or lk["agent"] != bm.group(1) or expired(lk) or lk.get("state") == "handoff":
            gh_api(f"issues/{n}/labels/queue:ready", "DELETE")
            gh_api(f"issues/{n}/comments", "POST", {"body": f"Очередь: блокировка задачи {bm.group(2)} отсутствует, истекла или передаётся — PR снят с очереди. Продлите или оформите передачу и верните `queue:ready`."})
            print("нет действующей блокировки — снят с очереди"); return
    gh_api(f"pulls/{n}/merge", "PUT", {"sha": sha, "merge_method": "merge"})
    gh_api(f"issues/{n}/labels/queue:ready", "DELETE")
    print(f"#{n} объединён; следующие PR станут «устаревшими» и будут перепроверены на новом коде")


# ---------------------------------------------------------------- состояние (TASKS.md, расход CI) в ветке zeni-state

def cmd_state(a):
    import io, contextlib
    buf = io.StringIO()
    with contextlib.redirect_stdout(buf):
        cmd_tasks(argparse.Namespace(write=False))
    tasks = buf.getvalue()
    buf = io.StringIO()
    with contextlib.redirect_stdout(buf):
        cmd_ci_usage(argparse.Namespace(days=7))
    usage = "# Расход GitHub Actions (генерируется автоматически)\n\n" + buf.getvalue()
    entries = ""
    for name, text in (("TASKS.md", tasks), ("CI-USAGE.md", usage)):
        blob = git("hash-object", "-w", "--stdin", input=text).stdout.strip()
        entries += f"100644 blob {blob}\t{name}\n"
    tree = git("mktree", input=entries).stdout.strip()
    prev = git("ls-remote", REMOTE, "refs/heads/zeni-state").stdout.split()
    if prev:
        git("fetch", "--quiet", REMOTE, "refs/heads/zeni-state")
    commit = git("commit-tree", tree, *(["-p", prev[0]] if prev else []), input=f"state {iso(now())}\n").stdout.strip()
    # без force: новая версия — потомок прежней, поэтому для служебных веток можно запретить force push и удаление
    git("push", REMOTE, f"{commit}:refs/heads/zeni-state")
    print("zeni-state обновлена")


# ---------------------------------------------------------------- main

def main():
    p = argparse.ArgumentParser(prog="zeni", description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    s = p.add_subparsers(dest="cmd", required=True)
    x = s.add_parser("session", help="new <agent> — новая рабочая сессия; show — текущая")
    x.add_argument("action", choices=["new", "show"]); x.add_argument("agent", nargs="?")
    x.set_defaults(f=cmd_session)
    x = s.add_parser("acquire", help="атомарно захватить задачу, её компоненты и (опц.) номер версии БД")
    x.add_argument("task"); x.add_argument("--modules", default=""); x.add_argument("--branch"); x.add_argument("--base")
    x.add_argument("--db", help="бронь номера версии Room, например v12 (только после утверждения владельцем)")
    x.set_defaults(f=cmd_acquire)
    for name, f, h in (("renew", cmd_renew, "продлить свою блокировку"), ("release", cmd_release, "освободить свою блокировку")):
        x = s.add_parser(name, help=h); x.add_argument("task"); x.set_defaults(f=f)
    x = s.add_parser("extend", help="добавить компонент к своей задаче"); x.add_argument("task"); x.add_argument("module"); x.set_defaults(f=cmd_extend)
    x = s.add_parser("handoff", help="подготовить передачу задачи другому агенту"); x.add_argument("task"); x.add_argument("--to", required=True); x.set_defaults(f=cmd_handoff)
    x = s.add_parser("takeover", help="принять задачу (после handoff или с разрешения владельца)"); x.add_argument("task")
    x.add_argument("--owner-approved", help="для просроченной блокировки без передачи: кто и почему разрешил"); x.set_defaults(f=cmd_takeover)
    x = s.add_parser("status", help="блокировки"); x.add_argument("task", nargs="?"); x.add_argument("--json", action="store_true"); x.set_defaults(f=cmd_status)
    x = s.add_parser("journal", help="журнал изменений блокировок"); x.add_argument("-n", type=int, default=30); x.set_defaults(f=cmd_journal)
    x = s.add_parser("release-lock", help="Release Lock (для workflow выпуска)"); x.add_argument("action", choices=["acquire", "free"]); x.add_argument("--ref"); x.set_defaults(f=cmd_release_lock)
    x = s.add_parser("guard", help="проверка PR (CI)"); x.add_argument("--base", required=True); x.add_argument("--head", required=True)
    x.add_argument("--branch", required=True); x.set_defaults(f=cmd_guard)
    x = s.add_parser("changes", help="что изменено: code/app (для пропуска лишних задач CI)"); x.add_argument("--base", required=True); x.add_argument("--head", required=True); x.set_defaults(f=cmd_changes)
    x = s.add_parser("tasks", help="собрать TASKS.md из Issues"); x.add_argument("--write", action="store_true"); x.set_defaults(f=cmd_tasks)
    x = s.add_parser("ci-usage", help="отчёт о расходе CI"); x.add_argument("--days", type=int, default=7); x.set_defaults(f=cmd_ci_usage)
    x = s.add_parser("review-check", help="статус agent-review для PR (CI)"); x.add_argument("--pr", required=True); x.set_defaults(f=cmd_review_check)
    x = s.add_parser("train", help="одна итерация очереди интеграции (CI)"); x.add_argument("--base", default="integration"); x.set_defaults(f=cmd_train)
    x = s.add_parser("state", help="обновить TASKS.md и CI-USAGE.md в ветке zeni-state (CI)"); x.set_defaults(f=cmd_state)
    a = p.parse_args()
    try:
        a.f(a)
    finally:
        git("update-ref", "-d", REG_REF, check=False)


if __name__ == "__main__":
    main()
