#!/usr/bin/env python3
"""
Самопроверка блокировок ZENI (AGENT-015) на отдельном тестовом реестре (ветка zeni-locks-test, не рабочий реестр).
Запуск: python3 tools/zeni_selftest.py   (нужен git push в origin). Выход 0 — все сценарии пройдены.
"""
import json, os, subprocess, sys, time
from concurrent.futures import ThreadPoolExecutor

ROOT = subprocess.run(["git", "rev-parse", "--show-toplevel"], capture_output=True, text=True).stdout.strip()
ZENI = [sys.executable, os.path.join(ROOT, "tools", "zeni.py")]
REG = os.environ.get("ZENI_TEST_REGISTRY", "zeni-locks-test")
RUN = str(int(time.time()))[-5:]
results = []


def z(agent, session, *args, ttl=None):
    env = dict(os.environ, ZENI_AGENT=agent, ZENI_SESSION=f"{agent}-test-{session}", ZENI_REGISTRY=REG)
    if ttl:
        env["ZENI_TTL_HOURS"] = str(ttl)
    r = subprocess.run(ZENI + list(args), capture_output=True, text=True, env=env, cwd=ROOT)
    return r.returncode, (r.stdout + r.stderr).strip()


def parallel(*calls):
    with ThreadPoolExecutor(len(calls)) as ex:
        return list(ex.map(lambda c: z(*c[0], *c[1]), calls))


def check(n, name, ok, detail=""):
    results.append(ok)
    print(f"{'✓' if ok else '✗'} {n}. {name}" + (f"\n    {detail}" if not ok and detail else ""))


T = lambda s: f"T{RUN}-{s}"


def purge():
    """Тестовый реестр: снять все блокировки тестовых сессий (в т.ч. оставшиеся от прерванных запусков)."""
    _, js = z("claude", "purge", "status", "--json")
    for k, v in json.loads(js)["locks"].items():
        if k.startswith("task:") and "-test-" in v["session"]:
            ag, ses = v["agent"], v["session"].split("-test-", 1)[1]
            z(ag, ses, "release", v["task"])
    for ag in ("claude", "codex"):
        z(ag, "f", "release-lock", "free")


purge()  # уникальные ID задач этого запуска

# 1. Три агента одновременно берут разные задачи
r = parallel((("claude", "a"), ("acquire", T("A"), "--modules", "bank-engine")),
             (("codex", "a"), ("acquire", T("B"), "--modules", "google-sheets")),
             (("duet-claude", "a"), ("acquire", T("C"), "--modules", "icon-studio")))
check(1, "три агента — три разные задачи", all(c == 0 for c, _ in r), r)

# 2. Два агента одновременно захватывают одну задачу
r = parallel((("claude", "b"), ("acquire", T("D"))), (("codex", "b"), ("acquire", T("D"))))
check(2, "одна задача — ровно один владелец", sorted(c for c, _ in r) == [0, 2], r)

# 3. Два агента — один компонент (разные задачи); проигравший не получает НИЧЕГО (атомарность)
r = parallel((("claude", "c"), ("acquire", T("E"), "--modules", "travel-engine,knowledge-engine")),
             (("codex", "c"), ("acquire", T("F"), "--modules", "travel-engine")))
_, st = z("claude", "c", "status")
loser_task = T("F") if r[0][0] == 0 else T("E")
check(3, "один компонент — один владелец, проигравший без частичных блокировок",
      sorted(c for c, _ in r) == [0, 2] and f"task:{loser_task}" not in st, (r, st))

# Компонент, уже занятый (не гонка): задача с двумя модулями, один из которых занят → не захвачено ничего
c, out = z("duet-claude", "d", "acquire", T("G"), "--modules", "daily,bank-engine")
_, st = z("claude", "c", "status")
check("3b", "частично свободный набор модулей — отказ целиком", c == 2 and "module:daily" not in st, (out, st))

# Чужую блокировку освободить нельзя
c, out = z("codex", "a", "release", T("A"))
check("3c", "освобождение чужой блокировки запрещено", c == 3, out)

# 7. Две схемы Room с одним номером версии
r = parallel((("claude", "e"), ("acquire", T("H"), "--modules", "database", "--db", f"v9{RUN}")),
             (("codex", "e"), ("acquire", T("I"), "--db", f"v9{RUN}")))
check(7, "один номер версии БД — одна бронь", sorted(c for c, _ in r) == [0, 2], r)

# 10. Два выпуска одновременно
r = parallel((("claude", "f"), ("release-lock", "acquire")), (("codex", "f"), ("release-lock", "acquire")))
check(10, "один выпуск одновременно", sorted(c for c, _ in r) == [0, 2], r)
for ag in ("claude", "codex"):
    z(ag, "f", "release-lock", "free")

# 5–6. Передача Claude → Codex → Duet Claude (ветка main, в её HANDOFF.md есть запись по AGENT-001)
HT = "AGENT-001"
z("claude", "g", "release", HT)
c1, o1 = z("claude", "g", "acquire", HT, "--branch", "main")
c2, o2 = z("codex", "g", "takeover", HT)  # без передачи — отказ
c3, o3 = z("claude", "g", "handoff", HT, "--to", "codex")
c4, o4 = z("codex", "g", "takeover", HT)
check(5, "передача Claude → Codex (без handoff — отказ, после — успех)", (c1, c2, c3, c4) == (0, 2, 0, 0), (o1, o2, o3, o4))
c5, o5 = z("codex", "g", "handoff", HT, "--to", "duet-claude")
c6, o6 = z("claude", "g", "takeover", HT)  # передано не ему
c7, o7 = z("duet-claude", "g", "takeover", HT)
check(6, "передача Codex → Duet Claude (чужой агент принять не может)", (c5, c7) == (0, 0) and c6 != 0, (o5, o6, o7))
z("duet-claude", "g", "release", HT)

# Устаревшая блокировка: истекла, передачи нет → без решения владельца не передаётся
c, _ = z("claude", "h", "acquire", T("J"), ttl=0.0003)
time.sleep(2)
c1, o1 = z("codex", "h", "takeover", T("J"))
c2, o2 = z("codex", "h", "takeover", T("J"), "--owner-approved", "selftest")
check("4*", "истёкшая блокировка: без разрешения — отказ, с разрешением — передача", (c, c1, c2) == (0, 4, 0), (o1, o2))

# Журнал
_, j = z("claude", "a", "journal", "-n", "200")
check("J", "журнал фиксирует захваты, передачи и отказы-без-записи", "acquire" in j and "takeover" in j and "handoff" in j, j[:300])

# --- Дополнительные сценарии (проверка владельца 13.12.2026)

def sh(*a):
    r = subprocess.run(list(a), capture_output=True, text=True, cwd=ROOT)
    return r.returncode, (r.stdout + r.stderr).strip()

# S1. Повторная отправка устаревшего состояния реестра: агент прочитал реестр, другой успел записать — старое не принимается
_, ls = sh("git", "ls-remote", "origin", f"refs/heads/{REG}")
old = ls.split()[0]
z("codex", "s1", "acquire", T("S1"))
sh("git", "fetch", "-q", "origin", f"+refs/heads/{REG}:refs/zeni/selftest-old")
_, tree = sh("git", "rev-parse", f"{old}^{{tree}}")
_, stale = sh("git", "commit-tree", tree, "-p", old, "-m", "stale replay")
c1, o1 = sh("git", "push", "origin", f"{stale}:refs/heads/{REG}", f"--force-with-lease=refs/heads/{REG}:{old}")
c2, o2 = sh("git", "push", "origin", f"{stale}:refs/heads/{REG}")  # даже без lease: не fast-forward — отклоняется
c3, o3 = sh("git", "push", "origin", f"{old}:refs/heads/{REG}")    # откат к старому коммиту
_, st = z("claude", "a", "status")
check("S1", "устаревшее состояние реестра (повтор, откат) не принимается", c1 != 0 and c2 != 0 and c3 != 0 and f"task:{T('S1')}" in st, (o1, o2, o3))

# S2. Одновременные продление и передача одной блокировки — обе операции применяются по очереди, состояние согласовано
z("claude", "s2", "release", "AGENT-001"); z("codex", "g", "release", "AGENT-001"); z("duet-claude", "g", "release", "AGENT-001")
z("claude", "s2", "acquire", "AGENT-001", "--branch", "main")
r = parallel((("claude", "s2"), ("renew", "AGENT-001")), (("claude", "s2"), ("handoff", "AGENT-001", "--to", "codex")))
_, js = z("claude", "a", "status", "--json")
lk = json.loads(js)["locks"].get("task:AGENT-001", {})
c, o = z("codex", "s2", "takeover", "AGENT-001")
check("S2", "продление и передача одновременно — без потерь, передача затем принимается", all(x == 0 for x, _ in r)
      and lk.get("state") == "handoff" and lk.get("handoff_to") == "codex" and c == 0, (r, lk, o))
z("codex", "s2", "release", "AGENT-001")

# S3. Объединение после потери блокировки: guard (и очередь) отклоняют PR, если блокировки нет или она истекла
BR = f"agent/claude/{T('K')}"
g = lambda: z("claude", "k", "guard", "--base", "486c84e^", "--head", "486c84e", "--branch", BR)
c0, o0 = g()
z("claude", "k", "acquire", T("K"), "--modules", "receipt-engine,tests", "--branch", BR, ttl=0.004)
c1, o1 = g()
time.sleep(16)
c2, o2 = g()
check("S3", "PR без блокировки / с истёкшей блокировкой не проходит проверку", c0 == 1 and c1 == 0 and c2 == 1
      and "не заблокирована" in o0 and "истекла" in o2, (o0[-200:], o1[-200:], o2[-200:]))
z("claude", "k", "release", T("K"))

# S4. Изменение области во время задачи: файл вне области — отказ; после согласованного extend — проходит
z("claude", "m", "acquire", T("M"), "--modules", "tests", "--branch", f"agent/claude/{T('M')}")
gm = lambda: z("claude", "m", "guard", "--base", "486c84e^", "--head", "486c84e", "--branch", f"agent/claude/{T('M')}")
c1, o1 = gm()
c2, o2 = z("codex", "m", "extend", T("M"), "receipt-engine")   # чужой агент расширить не может
c3, o3 = z("claude", "m", "extend", T("M"), "receipt-engine")
c4, o4 = gm()
check("S4", "область задачи: вне области — отказ; расширение только владельцем; после — проходит",
      c1 == 1 and "receipt-engine не входит" in o1 and c2 == 3 and c3 == 0 and c4 == 0, (o1[-200:], o2, o4[-200:]))
z("claude", "m", "release", T("M"))

# Уборка: освободить всё, что взял этот запуск
_, st = z("claude", "a", "status", "--json")
import json
for k, v in json.loads(st)["locks"].items():
    if k.startswith("task:") and v["task"].startswith(f"T{RUN}"):
        z(v["agent"], v["session"].split("-test-")[1], "release", v["task"])
_, st = z("claude", "a", "status")
check("C", "уборка тестовых блокировок", f"T{RUN}" not in st, st)

print(f"\n{sum(results)}/{len(results)} сценариев пройдено")
sys.exit(0 if all(results) else 1)
