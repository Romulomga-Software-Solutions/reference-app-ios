#!/usr/bin/env python3
"""The CI's simulator (DECISOES 50): `ci_simulator.py up` prints the UDID of "ReferenceApp CI", created on the newest
iOS runtime if missing (never a fixed UUID: the runner's Xcode is not this Mac's); `ci_simulator.py down` shuts it
down, so a finished job never leaves a simulator holding memory on the runner."""
import json
import subprocess
import sys

NAME = "ReferenceApp CI"
PREFERRED = "com.apple.CoreSimulator.SimDeviceType.iPhone-17"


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


def main():
    command = sys.argv[1] if len(sys.argv) > 1 else ""
    if command == "up":
        print(existing() or create())
        return 0
    if command == "down":
        # Cleanup never fails the job: with no simctl (the job already failed for it) there is nothing to shut down.
        try:
            udid = existing()
        except (subprocess.CalledProcessError, FileNotFoundError):
            return 0
        if udid:
            subprocess.run(["xcrun", "simctl", "shutdown", udid], capture_output=True)
        return 0
    print("uso: ci_simulator.py up|down", file=sys.stderr)
    return 64


if __name__ == "__main__":
    sys.exit(main())
