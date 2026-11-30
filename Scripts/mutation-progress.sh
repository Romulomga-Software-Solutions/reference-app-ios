#!/bin/sh
# Andamento da mutação (Scripts/mutation.sh), uma linha a cada 30 s: a fase, quantos mutantes já rodaram, mortos e
# sobreviventes, o ritmo e quando termina. Lê o que a ferramenta grava por mutante (o diário do cache na worktree) e o
# plano; a saída da ferramenta num arquivo sai em blocos e não serve para isso. Ctrl-C para sair.
#
#   Scripts/mutation-progress.sh          a cada 30 s
#   Scripts/mutation-progress.sh 60       a cada 60 s
#   Scripts/mutation-progress.sh --once   uma linha só
exec python3 - "$(dirname "$0")" "$@" <<'EOF'
import datetime, json, os, re, subprocess, sys, time

# The cache is the mutation script's own (`CACHE` in Scripts/mutation.py), so the same file serves any app.
SCRIPTS = sys.argv[1]
CACHE = os.path.expanduser(re.search(r'CACHE = os\.path\.expanduser\("([^"]+)"\)', open(os.path.join(SCRIPTS, "mutation.py")).read()).group(1))
PLAN = os.path.join(CACHE, "plan.json")
JOURNAL = os.path.join(CACHE, "worktree", ".swift-mutation-testing-cache", "journal.jsonl")

args = sys.argv[2:]
once = "--once" in args
numbers = [a for a in args if a.isdigit()]
interval = int(numbers[0]) if numbers else 30


def processes():
    return subprocess.run(["ps", "-axo", "etime=,command="], capture_output=True, text=True).stdout.splitlines()


def minutes(etime):
    """`ps` elapsed time ([[dd-]hh:]mm:ss) in minutes."""
    days, _, rest = etime.strip().rpartition("-")
    parts = [int(p) for p in rest.split(":")]
    while len(parts) < 3:
        parts.insert(0, 0)
    return (int(days or 0) * 24 * 60) + parts[0] * 60 + parts[1] + parts[2] / 60


def total_mutants():
    try:
        return len(json.load(open(PLAN))["mutants"])
    except (OSError, ValueError, KeyError):
        return None


def planned():
    """The fingerprints of this run's mutants: the journal outlives a run, and an older run's entries don't count."""
    try:
        return {m["fingerprint"] for m in json.load(open(PLAN))["mutants"] if "fingerprint" in m}
    except (OSError, ValueError, KeyError):
        return set()


def results():
    counts = {"killed": 0, "survived": 0, "timeout": 0, "unviable": 0, "noCoverage": 0}
    durations = []
    try:
        lines = open(JOURNAL).read().splitlines()
    except OSError:
        return counts, durations
    wanted = planned()
    latest = {}
    for number, line in enumerate(lines):
        try:
            entry = json.loads(line)
        except ValueError:
            continue
        fingerprint = entry.get("fingerprint")
        if wanted and fingerprint is not None and fingerprint not in wanted:
            continue
        # One result per mutant, the last one written.
        latest[fingerprint if fingerprint is not None else f"line-{number}"] = entry
    for entry in latest.values():
        status = entry.get("status")
        # {"kind": "killed", "by": "<test>"} / {"kind": "survived"} (swift-mutation-testing 1.7.1).
        name = status.get("kind", "") if isinstance(status, dict) else str(status or "")
        key = "killed" if name.startswith("killed") else name
        if key in counts:
            counts[key] += 1
        if entry.get("duration"):
            durations.append(entry["duration"])
    return counts, durations


def line():
    now = datetime.datetime.now()
    stamp = now.strftime("%H:%M:%S")
    # A Python running the mutation script, not any command line that names it (a shell, a grep).
    running = [p for p in processes() if re.search(r"[Pp]ython\S* \S*mutation\.py\b", p)]
    if not running:
        return f"[{stamp}] a mutação não está rodando (o relatório fica em {CACHE}/last)"

    total = total_mutants()
    counts, durations = results()
    done = sum(counts.values())
    if done == 0:
        building = [p for p in processes() if "xcodebuild build-for-testing" in p and "swift-mutation-testing" in p]
        phase = f"compilando a cópia do app (há {minutes(building[0].split()[0]):.0f} min)" if building else "preparando"
        return f"[{stamp}] {phase}; {total or '?'} mutantes na fila"

    percent = f" ({done / total:.1%})".replace(".", ",") if total else ""
    survived = "sobreviveu" if counts["survived"] == 1 else "sobreviveram"
    summary = (f"✓ {counts['killed']} mortos · ✗ {counts['survived']} {survived}"
               + (f" · ⏱ {counts['timeout']}" if counts["timeout"] else "")
               + (f" · ⚠ {counts['unviable']}" if counts["unviable"] else "")
               + (f" · – {counts['noCoverage']} sem teste" if counts["noCoverage"] else ""))

    # The rhythm is wall-clock since the run began (the tool's own process), so builds between batches count too.
    tool = [p for p in processes() if "/swift-mutation-testing " in p]
    eta = ""
    if tool and total:
        elapsed = minutes(tool[0].split()[0])
        rate = elapsed / done
        left = rate * (total - done)
        end = now + datetime.timedelta(minutes=left)
        eta = (f" · {rate:.1f} min por mutante".replace(".", ",")
               + f" · faltam ~{left / 60:.0f} h (termina {end.strftime('%d/%m %H:%M')})")
    return f"[{stamp}] {done}/{total or '?'}{percent} · {summary}{eta}"


while True:
    print(line(), flush=True)
    if once:
        break
    time.sleep(interval)
EOF
