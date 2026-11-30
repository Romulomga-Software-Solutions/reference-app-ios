#!/usr/bin/env python3
"""The CI's simulator (DECISOES 50) and the job's last step (DECISOES 56).

`ci_simulator.py up` prints the UDID of "ReferenceApp CI", created on the newest iOS runtime if missing (never a fixed
UUID: the runner's Xcode is not this Mac's).

`ci_simulator.py down` leaves nothing of the job alive on the runner, passed, failed or cancelled:
  1. the job's processes still running, by this job's RUNNER_TRACKING_ID or by working inside the checkout (or the
     mutation's worktree): a step the runner cancelled can leave its child, the mutation's Python or an xcodebuild,
     running until the job ends;
  2. the job's simulators: "ReferenceApp CI", "ReferenceApp Mutation", the mutation tool's "XMR-<pid>-…" clones whose
     tool is no longer running (a live one is another job's mutation on the shared Mac) and xcodebuild's
     parallel-testing clones of them, shut down, and the clones deleted. A simulator is born from
     CoreSimulator, not from the job, so the runner's own cleanup never finds it: an xcodebuild killed mid-test (30/11)
     left "ReferenceApp CI" booted with 218 processes;
  3. a count of what is still alive, the line to read in the log, and a warning for an orphan simulator (running, with
     no device in any set), which is never killed here because nothing says it belongs to this job.
Only by name, by this job's id and by this job's folders, never `simctl shutdown all` nor a kill by process name: the Mac is shared with the
Android jobs and other repositories. It never fails the job."""
import json
import os
import re
import signal
import subprocess
import sys
import time

NAME = "ReferenceApp CI"
PREFERRED = "com.apple.CoreSimulator.SimDeviceType.iPhone-17"
OURS = ("ReferenceApp CI", "ReferenceApp Mutation")  # Scripts/mutation.py's SIMULATOR is the second
CLONE_PREFIX = "XMR-"  # the mutation tool's clones
TEST_DEVICES = os.path.expanduser("~/Library/Developer/XCTestDevices")
TIMEOUT = 60


def simctl(*args):
    return subprocess.run(["xcrun", "simctl", *args], check=True, capture_output=True, text=True).stdout


def existing():
    devices = json.loads(simctl("list", "devices", "available", "-j"))["devices"]
    for runtime, entries in sorted(devices.items(), reverse=True):
        if "iOS" in runtime:
            for device in entries:
                if device["name"] == NAME:
                    return device["udid"]
    return None


def create():
    runtimes = [r for r in json.loads(simctl("list", "runtimes", "available", "-j"))["runtimes"]
                if r.get("platform") == "iOS"]
    if not runtimes:
        raise SystemExit("Nenhum runtime de iOS instalado no runner: Xcode > Settings > Components.")
    newest = max(runtimes, key=lambda r: [int(p) for p in r["version"].split(".")])
    types = [t["identifier"] for t in newest.get("supportedDeviceTypes", []) if t.get("productFamily") == "iPhone"]
    if not types:
        raise SystemExit(f"O runtime {newest['identifier']} não tem iPhone.")
    kind = PREFERRED if PREFERRED in types else types[-1]
    return simctl("create", NAME, kind, newest["identifier"]).strip()


# MARK: down

def quiet(command):
    """A cleanup command: never raises, never hangs past TIMEOUT."""
    try:
        return subprocess.run(command, capture_output=True, text=True, timeout=TIMEOUT)
    except (OSError, subprocess.TimeoutExpired):
        return None


def device_sets():
    """(label, simctl prefix, devices) for the default set and xcodebuild's parallel-testing set."""
    found = []
    for label, prefix in (("padrão", []), ("XCTestDevices", ["--set", TEST_DEVICES])):
        listed = quiet(["xcrun", "simctl", *prefix, "list", "devices", "-j"])
        try:
            devices = [d for entries in json.loads(listed.stdout)["devices"].values() for d in entries]
        except (AttributeError, ValueError, KeyError):
            continue
        found.append((label, prefix, devices))
    return found


def is_clone(name):
    """A device made from one of ours for a run: the tool's XMR-… and xcodebuild's "Clone 1 of …"."""
    return name.startswith(CLONE_PREFIX) or (name.startswith("Clone ") and (CLONE_PREFIX in name or any(o in name for o in OURS)))


def is_ours(name):
    return name in OURS or is_clone(name)


def ancestors():
    """This process and the ones above it (the step's shell carries the job's id too)."""
    chain, pid = set(), os.getpid()
    while pid > 1 and pid not in chain:
        chain.add(pid)
        listed = quiet(["ps", "-o", "ppid=", "-p", str(pid)])
        try:
            pid = int(listed.stdout.strip())
        except (AttributeError, ValueError):
            break
    return chain


def working_folders():
    """pid -> current folder of this user's processes."""
    listed = quiet(["lsof", "-a", "-d", "cwd", "-u", str(os.getuid()), "-Fpn"])
    folders, pid = {}, None
    for line in (listed.stdout if listed else "").splitlines():
        if line.startswith("p"):
            pid = int(line[1:])
        elif line.startswith("n") and pid is not None:
            folders[pid] = line[1:]
    return folders


def job_processes(tracking_id, job_folders, spared):
    """(pid, command) of the processes this job started: the ones with the id the runner puts in each step's
    environment, or working inside the job's folders. Both are needed: macOS hides the environment of some binaries,
    xcodebuild's among them (30/11), from `ps` and from the runner's own cleanup; xcodebuild still works in the
    checkout. This script and its own children are spared (they carry the id and work in the checkout)."""
    if not tracking_id and not job_folders:
        return []
    listed = quiet(["ps", "-axww", "-E", "-o", "pid=,ppid=,command="])  # -E appends the environment
    folders = working_folders() if job_folders else {}
    found = []
    for line in (listed.stdout if listed else "").splitlines():
        fields = line.split()
        if len(fields) < 3 or not fields[0].isdigit():
            continue
        pid, ppid = int(fields[0]), int(fields[1])
        if pid in spared or ppid == os.getpid():
            continue
        tagged = tracking_id and f"RUNNER_TRACKING_ID={tracking_id}" in fields[2:]
        folder = folders.get(pid, "")
        inside = any(folder == f or folder.startswith(f + "/") for f in job_folders)
        if tagged or inside:
            found.append((pid, fields[2]))
    return found


def stop_processes(processes):
    for pid, command in processes:
        print(f"Encerrando o processo {pid} do job: {command}")
        try:
            os.kill(pid, signal.SIGTERM)
        except OSError:
            pass
    deadline = time.time() + 10
    while time.time() < deadline and any(alive(pid) for pid, _ in processes):
        time.sleep(0.5)
    for pid, _ in processes:
        if alive(pid):
            try:
                os.kill(pid, signal.SIGKILL)
            except OSError:
                pass


def alive(pid):
    try:
        os.kill(pid, 0)
        return True
    except OSError:
        return False


def tool_pid(name):
    """The mutation tool names its clones XMR-<its pid>-…: XMR-12252-… belonged to the swift-mutation-testing pid 12252
    of a ReciboJa run cancelled on the same runner a minute before (30/11)."""
    found = re.search(re.escape(CLONE_PREFIX) + r"(\d+)-", name)
    return int(found.group(1)) if found else None


def stop_simulators():
    for label, prefix, devices in device_sets():
        for device in devices:
            name, udid = device["name"], device["udid"]
            if not is_ours(name):
                continue
            owner = tool_pid(name)
            if owner and alive(owner):
                # This job's tools were already stopped: a live owner is another job's mutation on the shared Mac.
                print(f"O clone \"{name}\" ({label}) é de uma mutação viva de outro job (pid {owner}): fica.")
                continue
            if device.get("state") != "Shutdown":
                print(f"Desligando o simulador \"{name}\" ({label}, {udid})")
                quiet(["xcrun", "simctl", *prefix, "shutdown", udid])
            if is_clone(name):
                print(f"Apagando o clone \"{name}\" ({label})")
                quiet(["xcrun", "simctl", *prefix, "delete", udid])


def orphan_simulators(known):
    """launchd_sim running for a device no set lists any more (Scripts/mutation.py has the same check)."""
    listed = quiet(["ps", "-axo", "pid=,command="])
    orphans = []
    for line in (listed.stdout if listed else "").splitlines():
        found = re.match(r"\s*(\d+) launchd_sim .*/([0-9A-F-]{36})/data/var/run/launchd_bootstrap\.plist", line)
        if found and found.group(2) not in known:
            orphans.append(found.group(1))
    return orphans


def down():
    tracking_id = os.environ.get("RUNNER_TRACKING_ID", "")
    # The checkout, and the mutation's worktree (Scripts/mutation.py's WORKTREE), only inside a job: on the owner's
    # Mac the checkout is the working repository, with Xcode open in it.
    workspace = os.environ.get("GITHUB_WORKSPACE", "")
    job_folders = [workspace, os.path.expanduser("~/Library/Caches/referenceapp-mutation")] if workspace else []
    spared = ancestors()
    # More than one pass: a process stopped in one can start another on its way out (the xcodebuild of a cancelled
    # run, 30/11, ran a simctl after the first pass had listed the job's processes).
    for _ in range(3):
        running = job_processes(tracking_id, job_folders, spared)
        if not running:
            break
        stop_processes(running)
    stop_simulators()

    sets = device_sets()
    booted = [f"\"{d['name']}\" ({label})" for label, _, devices in sets for d in devices
              if is_ours(d["name"]) and d.get("state") != "Shutdown"
              and not (tool_pid(d["name"]) and alive(tool_pid(d["name"])))]
    left = job_processes(tracking_id, job_folders, spared)
    orphans = orphan_simulators({d["udid"] for _, _, devices in sets for d in devices})
    if booted or left:
        print("::warning::Ficou vivo depois do fim do job: "
              + "; ".join([f"simulador {b}" for b in booted] + [f"processo {pid} ({cmd})" for pid, cmd in left]))
    else:
        print("Nada do job ficou vivo: nenhum simulador do ReferenceApp ligado e nenhum processo do job"
              + ("." if tracking_id or workspace else " (fora do CI: só os simuladores foram conferidos)."))
    if orphans:
        print(f"::warning::Simulador órfão no runner (de pé sem aparelho, de outro job ou do Xcode): pid {', '.join(orphans)}. "
              "Encerre no runner com kill -TERM <pid>.")
    return 0


def main():
    command = sys.argv[1] if len(sys.argv) > 1 else ""
    if command == "up":
        print(existing() or create())
        return 0
    if command == "down":
        try:
            return down()
        except Exception as error:  # cleanup never fails the job
            print(f"::warning::A limpeza do fim do job falhou: {error}")
            return 0
    print("uso: ci_simulator.py up|down", file=sys.stderr)
    return 64


if __name__ == "__main__":
    sys.exit(main())
