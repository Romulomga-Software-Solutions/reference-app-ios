#!/usr/bin/env python3
"""Mutation testing of the changed files (Scripts/mutation.sh is the entry point; read it for the usage).

The owner's rules (26-27/11/2026), checked here:
- never in the working repository: the tool runs on a git worktree at a fixed path (so its build and its cache are
  reused), and the repository's `git status` is compared before and after;
- scope with a goal: Domain/, the ViewModels, and Data's DTOs and repositories; the rest is never mutated;
- goal: 80 % per changed file, and no survivor in a file that was already at 100 % (Scripts/mutation-perfect.txt);
- an equivalent mutant only counts as such when it is in Scripts/mutation-equivalents.tsv, which grows only with the
  owner's ok;
- a survivor is fixed with a new or stronger test, never by changing production code.

Exit codes: 0 goal met; 1 below the goal; 2 no verdict (the tool or the copy failed, or kills whose mutated code never
ran survived one retry); 3 the estimate is over the budget (rerun with --yes after the owner's ok); 64 usage.
"""
import argparse
import json
import math
import os
import re
import shutil
import subprocess
import sys
import time

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
APP = "App/Sources/"
TESTS = "App/Tests/"
# Data with rules: repositories, DTOs and the store writes (`Store+<Assunto>`); the network glue stays out.
SCOPE = re.compile(r"^App/Sources/(Domain/.+|Features/.+ViewModel|Data/.+(Repository|DTO|Sync)|Data/.+/Store\+\w+)\.swift$")
PROJECT = ["--project", "App/ReferenceApp.xcodeproj"]
SCHEME = "ReferenceApp"
TEST_TARGET = "ReferenceAppTests"
GOAL = 80.0
BUDGET_MINUTES = 30
CACHE = os.path.expanduser("~/Library/Caches/referenceapp-mutation")
WORKTREE = os.path.join(CACHE, "worktree")
SIMULATOR = "ReferenceApp Mutation"
EQUIVALENTS = os.path.join(ROOT, "Scripts/mutation-equivalents.tsv")
PERFECT = os.path.join(ROOT, "Scripts/mutation-perfect.txt")
TOOL = shutil.which("swift-mutation-testing") or os.path.expanduser("~/.local/bin/swift-mutation-testing")
TOOL_TAG = "v1.7.1"


def run(command, cwd=ROOT, check=True, capture=True):
    result = subprocess.run(command, cwd=cwd, text=True, capture_output=capture)
    if check and result.returncode != 0:
        raise SystemExit(f"falhou: {' '.join(command)}\n{(result.stdout or '')[-2000:]}{(result.stderr or '')[-2000:]}")
    return result


def git(*args, cwd=ROOT):
    return run(["git", *args], cwd=cwd).stdout


def say(text=""):
    print(text, flush=True)


MIN_FREE_GB = 6


def enough_disk():
    """The copy, its build and the simulator clones fill the disk mid-run (seen twice on 27/11): check first."""
    free = shutil.disk_usage(os.path.expanduser("~")).free / 1024 ** 3
    if free >= MIN_FREE_GB:
        return True
    say(f"Só {free:.1f} GB livres; a mutação precisa de {MIN_FREE_GB} GB. Libere espaço (os sandboxes da ferramenta em "
        "$TMPDIR/swift-mutation-testing e as pastas em ~/Library/Caches/*-mutation* se refazem sozinhos) e rode de novo.")
    return False


# MARK: what to mutate

def changed_files(base):
    """Changed against the merge base with `base`, including what is not committed yet."""
    merge_base = git("merge-base", "HEAD", base).strip()
    files = set(git("diff", "--name-only", merge_base).split())
    files |= set(git("ls-files", "--others", "--exclude-standard").split())
    return merge_base, files


def in_scope(files):
    return sorted(f for f in files if SCOPE.match(f) and "Mock" not in f and os.path.isfile(os.path.join(ROOT, f)))


def mirror_of(path):
    """App/Sources/X/Y.swift -> App/Tests/X/YTests.swift (the test that should kill its mutants)."""
    return TESTS + path[len(APP):-len(".swift")] + "Tests.swift"


# MARK: the copy

def status_lines():
    return [line for line in git("status", "--porcelain=v1", "--untracked-files=all").splitlines()
            if not line.endswith("Scripts/mutation-perfect.txt")]


def snapshot():
    """The repository's state, minus the one file the script itself may append to."""
    return "\n".join(status_lines()) + "\n" + git("diff", "HEAD", "--", ".", ":(exclude)Scripts/mutation-perfect.txt")


def prepare_worktree():
    os.makedirs(CACHE, exist_ok=True)
    # Spotlight indexing every copy, build and simulator clone a run makes froze the Mac (27/11): never index them.
    for folder in (CACHE, os.path.expanduser("~/Library/Developer/XCTestDevices"),
                   os.path.join(os.environ.get("TMPDIR", "/tmp"), "swift-mutation-testing")):
        os.makedirs(folder, exist_ok=True)
        open(os.path.join(folder, ".metadata_never_index"), "a").close()
    if os.path.exists(WORKTREE):
        run(["git", "worktree", "remove", "--force", WORKTREE], check=False)
        shutil.rmtree(WORKTREE, ignore_errors=True)
    run(["git", "worktree", "prune"])
    git("worktree", "add", "--detach", WORKTREE, "HEAD")
    patch = git("diff", "HEAD", "--binary")
    if patch.strip():
        applied = subprocess.run(["git", "apply", "--whitespace=nowarn"], cwd=WORKTREE, input=patch, text=True,
                                 capture_output=True)
        if applied.returncode != 0:
            raise SystemExit(f"falhou ao levar as mudanças não commitadas para a cópia:\n{applied.stderr[-1500:]}")
    for path in git("ls-files", "--others", "--exclude-standard").split():
        target = os.path.join(WORKTREE, path)
        os.makedirs(os.path.dirname(target), exist_ok=True)
        shutil.copy2(os.path.join(ROOT, path), target)
    run(["xcodegen", "generate", "--quiet"], cwd=os.path.join(WORKTREE, "App"))
    cached = os.path.join(CACHE, "tool-cache")
    if os.path.isdir(cached):
        shutil.copytree(cached, os.path.join(WORKTREE, ".swift-mutation-testing-cache"), dirs_exist_ok=True)


def keep_cache():
    produced = os.path.join(WORKTREE, ".swift-mutation-testing-cache")
    if os.path.isdir(produced):
        shutil.copytree(produced, os.path.join(CACHE, "tool-cache"), dirs_exist_ok=True)


def remove_worktree():
    run(["git", "worktree", "remove", "--force", WORKTREE], check=False)
    run(["git", "worktree", "prune"], check=False)


def remove_clones():
    """The simulator clones a run leaves behind fill the disk (54 GB on 27/11): the tool's own (`XMR-…`) and the ones
    xcodebuild makes for parallel testing (in ~/Library/Developer/XCTestDevices), once they are shut down."""
    for device_set in ([], ["--set", os.path.expanduser("~/Library/Developer/XCTestDevices")]):
        listed = run(["xcrun", "simctl", *device_set, "list", "devices", "-j"], check=False)
        try:
            devices = json.loads(listed.stdout)["devices"]
        except (ValueError, KeyError):
            continue
        for entries in devices.values():
            for device in entries:
                if device["name"].startswith("XMR-"):  # the tool's pool, from this run
                    run(["xcrun", "simctl", "shutdown", device["udid"]], check=False)
                    run(["xcrun", "simctl", "delete", device["udid"]], check=False)
                elif device_set and device.get("state") == "Shutdown":  # never one a test of yours is using
                    run(["xcrun", "simctl", *device_set, "delete", device["udid"]], check=False)


# MARK: the tool

def simulator():
    """The dedicated, empty simulator (a used one holds gigabytes that every clone copies)."""
    devices = json.loads(run(["xcrun", "simctl", "list", "devices", "-j"]).stdout)["devices"]
    for runtime, entries in devices.items():
        for device in entries:
            if device["name"] == SIMULATOR and device.get("isAvailable"):
                return device["udid"]
    runtimes = [r for r in json.loads(run(["xcrun", "simctl", "list", "runtimes", "-j"]).stdout)["runtimes"]
                if r["platform"] == "iOS" and r.get("isAvailable")]
    newest = sorted(runtimes, key=lambda r: [int(p) for p in r["version"].split(".")])[-1]["identifier"]
    return run(["xcrun", "simctl", "create", SIMULATOR, "com.apple.CoreSimulator.SimDeviceType.iPhone-17", newest]).stdout.strip()


def source_packages():
    """The SwiftPM checkouts Xcode already has for this workspace (6-7 GB: never a second copy), else a cache of ours."""
    derived = os.path.expanduser("~/Library/Developer/Xcode/DerivedData")
    workspace = os.path.join(ROOT, "App/ReferenceApp.xcodeproj")
    candidates = []
    for name in sorted(os.listdir(derived)) if os.path.isdir(derived) else []:
        info = os.path.join(derived, name, "info.plist")
        packages = os.path.join(derived, name, "SourcePackages")
        if not (name.startswith(SCHEME + "-") and os.path.isdir(os.path.join(packages, "checkouts"))):
            continue
        text = open(info, errors="ignore").read() if os.path.isfile(info) else ""
        if workspace in text:
            return packages
        if not text:  # Xcode sometimes drops the info.plist; a folder of unknown origin is the second choice
            candidates.append(packages)
    return candidates[0] if candidates else os.path.join(CACHE, "SourcePackages")


def tool_command(udid, targets, *, plan=False, workers=2):
    every = run(["git", "ls-files", APP], cwd=WORKTREE).stdout.split()
    excluded = [f for f in every if f.endswith(".swift") and f not in targets]
    packages = source_packages()
    command = [TOOL] + (["plan"] if plan else []) + [
        WORKTREE, *PROJECT, "--scheme", SCHEME,
        "--destination", f"platform=iOS Simulator,id={udid}", "--target", TEST_TARGET,
        "--testing-framework", "swift-testing", "--operator-tier", "experimental",
        "--sources-path", APP.rstrip("/"),
    ]
    for path in excluded:
        command += ["--exclude", path]
    if not plan:
        command += ["--concurrency", str(workers), "--timeout", "600", "--build-timeout", "1500"]
        command += ["--xcodebuild-arg", "-clonedSourcePackagesDirPath", "--xcodebuild-arg", packages,
                    "--xcodebuild-arg", "-skipPackageUpdates", "--xcodebuild-arg", "-skipMacroValidation"]
        if os.path.isdir(os.path.join(packages, "checkouts")):
            command += ["--xcodebuild-arg", "-disableAutomaticPackageResolution"]
    return command


def estimate(udid, targets):
    out = os.path.join(CACHE, "plan.json")
    result = run(tool_command(udid, targets, plan=True) + ["--output", out], cwd=WORKTREE, check=False)
    found = re.search(r"Discovery: (\d+) mutants", result.stdout + result.stderr)
    mutants = int(found.group(1)) if found else 0
    # Measured on the Homer (27/11, 28 mutants, two workers): 11 min to build cold, 2 min for the baseline, 2.8 min per
    # mutant (every one opens the app on the simulator). Warm: ~2 min to build. The skeleton is smaller; same rule.
    warm = os.path.isdir(os.path.join(os.environ.get("TMPDIR", "/tmp"), "swift-mutation-testing"))
    return mutants, math.ceil((2 if warm else 11) + 2 + mutants * 2.8)


# MARK: the verdict

def equivalents():
    found = []
    if os.path.exists(EQUIVALENTS):
        for line in open(EQUIVALENTS, encoding="utf-8"):
            if line.strip() and not line.startswith("#"):
                # An optional fifth column holds the line before, for a line whose text appears twice in the file.
                fields = line.rstrip("\n").split("\t")
                path, operator, code, reason = fields[:4]
                before = fields[4].strip() if len(fields) > 4 else None
                found.append((path, operator, code.strip(), reason, before))
    return found


def perfect():
    return {line.strip() for line in open(PERFECT, encoding="utf-8")} if os.path.exists(PERFECT) else set()


def verdict(report_path, targets):
    report = json.load(open(report_path))
    known = equivalents()
    best = perfect()
    failed, rows, outside = False, [], []
    for target in targets:
        entry = report["files"].get("/" + target) or report["files"].get(target)
        if not entry:
            rows.append((target, None, "nenhum mutante (função de uma linha não vira mutante: a garantia é o teste espelho)"))
            continue
        lines = entry["source"].split("\n")
        mirror = mirror_of(target)
        # A Swift type cannot hold a "+": `Store+ItemsTests.swift` declares `StoreItemsTests`.
        suite = os.path.basename(mirror)[:-len(".swift")].replace("+", "")
        counts = {"killed": 0, "survived": 0, "nocov": 0, "equivalent": 0, "unviable": 0, "unreliable": 0}
        survivors = []
        for mutant in entry["mutants"]:
            line = mutant["location"]["start"]["line"]
            code = lines[line - 1].strip() if 0 < line <= len(lines) else ""
            status = mutant["status"]
            if status in ("CompileError", "RuntimeError", "Ignored"):
                counts["unviable"] += 1
                continue
            previous = lines[line - 2].strip() if 1 < line <= len(lines) else ""
            if status in ("Survived", "NoCoverage") and any(
                    p == target and o == mutant["mutatorName"] and c == code and (b is None or b == previous)
                    for p, o, c, _, b in known):
                counts["equivalent"] += 1
                continue
            if status in ("Killed", "Timeout") and mutant.get("activated") is False:
                # The mutated code never ran: the runner failed (a simulator that would not answer), not a test.
                counts["unreliable"] += 1
                continue
            if status in ("Killed", "Timeout"):
                counts["killed"] += 1
                killers = mutant.get("killedBy") or []
                if killers and not any(k.split("/")[0] == suite for k in killers):
                    outside.append(f"  {target}:{line}  {mutant['mutatorName']}  morto por {', '.join(killers)}, não pelo {suite}")
            else:
                counts["nocov" if status == "NoCoverage" else "survived"] += 1
                survivors.append((line, mutant["mutatorName"], mutant.get("originalText", ""), mutant.get("replacement", ""), code, status))
        total = counts["killed"] + counts["survived"] + counts["nocov"]
        score = 100.0 * counts["killed"] / total if total else 100.0
        note = []
        if total == 0:
            note.append("nenhum mutante contável")
        if counts["unreliable"]:
            note.append(f"SEM NOTA: {counts['unreliable']} mortes sem o código mutado rodar (o simulador não falou com o "
                        f"teste; não é falta de teste)")
        elif score < GOAL:
            failed = True
            note.append(f"abaixo da meta de {GOAL:.0f} %")
        if target in best and survivors:
            failed = True
            note.append("estava em 100 % (Scripts/mutation-perfect.txt) e ganhou sobrevivente")
        rows.append((target, (score, counts, survivors, mirror), "; ".join(note)))
    return failed, rows, outside


def unreliable_targets(rows):
    return [t for t, data, _ in rows if data and data[1]["unreliable"]]


def report_text(rows, outside):
    say("\nResultado por arquivo (nota = mortos ÷ (mortos + sobreviventes + sem cobertura); equivalentes da lista fora):")
    for target, data, note in rows:
        if data is None:
            say(f"\n- {target}: {note}")
            continue
        score, counts, survivors, mirror = data
        shown = "sem nota" if counts["unreliable"] else f"{score:.1f} %"
        say(f"\n- {target}: {shown}  (mortos {counts['killed']}, sobreviventes {counts['survived']}, "
            f"sem cobertura {counts['nocov']}, equivalentes {counts['equivalent']}, sem build {counts['unviable']}, "
            f"não confiáveis {counts['unreliable']})"
            + (f"  ← {note}" if note else ""))
        has_mirror = os.path.isfile(os.path.join(ROOT, mirror))
        for line, operator, original, replacement, code, status in survivors:
            kind = "sem cobertura" if status == "NoCoverage" else "sobreviveu"
            say(f"    {target}:{line}  {operator}  {original} → {replacement}  ({kind})")
            say(f"      código: {code}")
            say(f"      teste que devia pegar: {mirror}" + ("" if has_mirror else "  (NÃO EXISTE: crie o teste espelho)"))
    if outside:
        say("\nMortos por teste de outro arquivo (o espelho não pega sozinho; vale reforçar o teste espelho):")
        say("\n".join(outside))


def mark_perfect(rows):
    best = perfect()
    new = [t for t, data, _ in rows if data and data[0] == 100.0 and data[1]["killed"] > 0
           and not data[1]["unreliable"] and t not in best]
    if new:
        with open(PERFECT, "a", encoding="utf-8") as handle:
            handle.writelines(f"{t}\n" for t in new)
        say("\nChegaram a 100 % e entraram no Scripts/mutation-perfect.txt (commite junto): " + ", ".join(new))


# MARK: one run of the tool

# The Mac's own signal before it freezes: memory pressure "critical" (kern.memorystatus_vm_pressure_level 4; 1 is
# normal, 2 a warning), held for a minute. The swap's free space is no guide: macOS adds a swap file as one fills, so a
# run on the 8 GB runner read 273 MB free while compiling, on a Mac doing nothing else (30/11). What stops the swap
# from growing is the disk, so a nearly full one stops the run too.
CRITICAL_PRESSURE = 4
CRITICAL_SECONDS = 60
MIN_DISK_FREE_GB = 5


def orphan_simulators():
    """Simulators still running whose device no longer exists in any device set: a Previews simulator from 23/11
    kept 101 processes and most of the swap alive after Xcode closed, and `simctl` no longer lists it (28/11)."""
    known = set()
    for device_set in ([], ["--set", os.path.expanduser("~/Library/Developer/XCTestDevices")], ["--set", "previews"]):
        listed = run(["xcrun", "simctl", *device_set, "list", "devices", "-j"], check=False)
        try:
            known |= {d["udid"] for entries in json.loads(listed.stdout)["devices"].values() for d in entries}
        except (ValueError, KeyError):
            continue
    orphans = []
    for line in run(["ps", "-axo", "pid=,command="], check=False).stdout.splitlines():
        found = re.match(r"\s*(\d+) launchd_sim (.*/([0-9A-F-]{36})/data/var/run/launchd_bootstrap\.plist)", line)
        if found and found.group(3) not in known:
            orphans.append((found.group(1), found.group(2)))
    return orphans


def describe_orphans(orphans):
    return "\n".join(f"  pid {pid}: {path}\n    encerre com: kill -TERM {pid}" for pid, path in orphans)



def memory_pressure():
    """1 normal, 2 warning, 4 critical (the kernel's level); None when it can't be read."""
    level = run(["sysctl", "-n", "kern.memorystatus_vm_pressure_level"], check=False).stdout.strip()
    return int(level) if level.isdigit() else None


def disk_free_gb():
    """Free space where macOS writes the swap files (the VM volume, or the system disk on an older layout)."""
    folder = "/System/Volumes/VM" if os.path.isdir("/System/Volumes/VM") else "/"
    stats = os.statvfs(folder)
    return stats.f_bavail * stats.f_frsize / 1_000_000_000


def memory_trouble(critical_since, now):
    """Why the run must stop, or None. `critical_since` is when the pressure turned critical (None while it isn't)."""
    if disk_free_gb() < MIN_DISK_FREE_GB:
        return f"o disco ficou com menos de {MIN_DISK_FREE_GB} GB livres, e a troca de memória não tem onde crescer"
    if critical_since is not None and now - critical_since >= CRITICAL_SECONDS:
        return f"a pressão de memória ficou crítica por {CRITICAL_SECONDS} s"
    return None


def guarded(command, cwd):
    """Run the tool, and stop it when the Mac runs out of memory: Gradle, two simulators and Spotlight together froze
    the Mac (27/11). The load average is no guide here: a run alone reaches 170 and the Mac is fine."""
    process = subprocess.Popen(command, cwd=cwd, text=True)
    critical_since = None
    while True:
        try:
            return process.wait(timeout=20)
        except subprocess.TimeoutExpired:
            now = time.time()
            critical_since = (critical_since or now) if memory_pressure() == CRITICAL_PRESSURE else None
            reason = memory_trouble(critical_since, now)
            if reason:
                process.terminate()
                orphans = orphan_simulators()
                say(f"\nPARADO: {reason}. Feche o que estiver pesado (um Gradle, outro simulador, um simulador órfão "
                    "do Previews) e rode de novo."
                    + (f"\nSimuladores órfãos ainda de pé:\n{describe_orphans(orphans)}" if orphans else ""))
                process.wait()
                return None


def drop_tool_cache():
    """The tool caches verdicts, the false kills too, in the copy and in our cache folder: drop both."""
    shutil.rmtree(os.path.join(CACHE, "tool-cache"), ignore_errors=True)
    shutil.rmtree(os.path.join(WORKTREE, ".swift-mutation-testing-cache"), ignore_errors=True)


def run_tool(udid, targets, workers, folder="last"):
    out = os.path.join(CACHE, folder)
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    report = os.path.join(out, "report.json")
    returncode = guarded(tool_command(udid, targets, workers=workers) + ["--output", report, "--keep-logs",
                                                                         os.path.join(out, "logs"), "--timing"], WORKTREE)
    if returncode is None:
        return None, None, None, report
    keep_cache()
    if not os.path.exists(report):
        say(f"A ferramenta não gerou relatório (saída {returncode}); os logs estão em {out}/logs.")
        return None, None, None, report
    failed, rows, outside = verdict(report, targets)
    return failed, rows, outside, report


# MARK: main

def main():
    parser = argparse.ArgumentParser(description="Mutação nos arquivos mudados (veja Scripts/mutation.sh).")
    parser.add_argument("--base", help="ramo de comparação (padrão: origin/develop, senão origin/main ou origin/master)")
    parser.add_argument("--all", action="store_true", help="todo o escopo, não só o que mudou (a rodada noturna)")
    parser.add_argument("--yes", action="store_true", help=f"roda mesmo acima de {BUDGET_MINUTES} min estimados")
    parser.add_argument("--workers", type=int, default=2,
                        help="simuladores em paralelo (padrão 2; 1 quando o simulador falha ao falar com o teste)")
    parser.add_argument("files", nargs="*", help="arquivos específicos (no lugar dos mudados)")
    args = parser.parse_args()

    if not os.path.exists(TOOL):
        say(f"swift-mutation-testing não encontrado. Compile da tag {TOOL_TAG}: git clone --branch {TOOL_TAG} "
            "https://github.com/ericodx/swift-mutation-testing && swift build -c release && cp "
            ".build/release/swift-mutation-testing ~/.local/bin/")
        return 2

    if run(["git", "rev-parse", "--verify", "--quiet", "HEAD"], check=False).returncode != 0:
        say("O repositório ainda não tem commit: a mutação roda numa cópia do último commit. Faça o primeiro antes.")
        return 64
    if args.files:
        # A path from anywhere (absolute, or relative to where the script was called) becomes repository-relative.
        targets = in_scope([os.path.relpath(os.path.abspath(f), ROOT) for f in args.files])
        if not targets:
            say("Nenhum desses arquivos está no escopo da mutação: " + ", ".join(args.files))
            return 64
    elif args.all:
        targets = in_scope(git("ls-files", APP).split())
    else:
        base = args.base or next((b for b in ("origin/develop", "origin/main", "origin/master")
                                  if run(["git", "rev-parse", "--verify", "--quiet", b], check=False).returncode == 0), None)
        if not base:
            say("Sem ramo de comparação: passe --base <ramo>.")
            return 64
        merge_base, files = changed_files(base)
        targets = in_scope(files)
        say(f"Comparado com {base} (merge base {merge_base[:9]}).")
    if not targets:
        say("Nada no escopo da mutação mudou (Domain/, ViewModels, repositórios, DTOs e escritas do store). Nada a rodar.")
        return 0
    say("Arquivos no escopo:\n" + "\n".join(f"  {t}" for t in targets))

    if not enough_disk():
        return 2
    orphans = orphan_simulators()
    if orphans:
        say("Simulador de pé sem aparelho (o Xcode fechou sem desligá-lo; ele segura memória e swap):\n"
            f"{describe_orphans(orphans)}\nEncerre e rode de novo.")
        return 2
    if memory_pressure() == CRITICAL_PRESSURE or disk_free_gb() < MIN_DISK_FREE_GB:
        say(f"A pressão de memória está crítica ou o disco tem menos de {MIN_DISK_FREE_GB} GB livres: feche o que "
            "estiver pesado (ou libere espaço) antes da mutação.")
        return 2
    before, before_status = snapshot(), status_lines()
    code = 2
    try:
        prepare_worktree()
        udid = simulator()
        mutants, minutes = estimate(udid, targets)
        say(f"Estimativa: {mutants} mutantes, ~{minutes} min.")
        if minutes > BUDGET_MINUTES and not args.yes:
            if sys.stdin.isatty():
                if input(f"Passa de {BUDGET_MINUTES} min. Rodar? [s/N] ").strip().lower() != "s":
                    return 3
            else:
                say(f"Passa de {BUDGET_MINUTES} min: pergunte ao dono e, com o ok, rode de novo com --yes.")
                return 3
        failed, rows, outside, report = run_tool(udid, targets, args.workers)
        if rows is None:
            return 2
        retry = unreliable_targets(rows)
        if retry:
            # The runner sometimes cannot reach the simulator after a mutant's own build (27/11): the tool already
            # retried those kills once. One more pass, only on those files, one simulator, nothing from the cache.
            say("\nMortes sem o código mutado rodar em " + ", ".join(retry) + ": repetindo esses arquivos uma vez, "
                "com um simulador e sem cache.")
            drop_tool_cache()
            shutil.rmtree(os.path.join(os.environ.get("TMPDIR", "/tmp"), "swift-mutation-testing"), ignore_errors=True)
            remove_clones()
            _, again, again_outside, report = run_tool(udid, retry, 1, folder="last-retry")
            if again is None:
                return 2
            redone = {t: (d, n) for t, d, n in again}
            rows = [(t, *redone[t]) if t in redone else (t, d, n) for t, d, n in rows]
            outside = [o for o in outside if not any(o.strip().startswith(t) for t in retry)] + again_outside
            failed = any("abaixo da meta" in n or "ganhou sobrevivente" in n for _, _, n in rows)
        report_text(rows, outside)
        mark_perfect(rows)
        say(f"\nRelatório completo: {report}")
        if unreliable_targets(rows):
            drop_tool_cache()
            say("\nSEM VEREDITO (não é falta de teste): " + ", ".join(unreliable_targets(rows)) + " ainda têm mortes em que "
                "o código mutado não rodou, porque o simulador não falou com o teste. Não escreva teste por isso: rode "
                "de novo mais tarde (o Simulator fechado ajuda).")
            code = 2
        elif failed:
            say("\nMETA NÃO ATINGIDA. Cada sobrevivente se resolve com teste novo ou asserção mais forte, nunca mudando "
                "o código de produção. Equivalente só entra no Scripts/mutation-equivalents.tsv com o ok do dono.")
            code = 1
        else:
            say("\nMeta atingida.")
            code = 0
        return code
    finally:
        remove_worktree()
        remove_clones()
        after = snapshot()
        if after != before:
            changed = [line for line in status_lines() if line not in before_status][:20] or [
                "(um arquivo que já estava modificado mudou de conteúdo: compare com o git diff)"]
            say("\nATENÇÃO: o repositório de trabalho mudou durante a mutação (não devia). Confira e desfaça o que não é "
                "seu:\n" + "\n".join(changed))


if __name__ == "__main__":
    sys.exit(main())
