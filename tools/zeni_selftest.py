#!/usr/bin/env python3
"""
Самопроверка блокировок ZENI (AGENT-015) на отдельном тестовом реестре (ветка zeni-locks-test, не рабочий реестр).
Запуск: python3 tools/zeni_selftest.py   (нужен git push в origin). Выход 0 — все сценарии пройдены.
"""
import os, subprocess, sys, time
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


T = lambda s: f"T{RUN}-{s}"  # уникальные ID задач этого запуска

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
