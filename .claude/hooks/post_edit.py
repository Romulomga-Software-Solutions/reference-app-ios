#!/usr/bin/env python3
"""PostToolUse (Write|Edit): SwiftLint --strict (with the baseline) on the edited .swift; a new .swift in App/ also
regenerates the Xcode project (xcodegen does not follow new files)."""
import os
import subprocess
import sys

sys.path.insert(0, os.path.dirname(__file__))
from hooks_lib import ROOT, describe, emit, guarded, is_ios_swift, read_event, relative, swiftlint  # noqa: E402

IOS_APP = os.path.join(ROOT, "App")


def regenerate_if_new(rel):
    projects = [p for p in os.listdir(IOS_APP) if p.endswith(".xcodeproj")] if os.path.isdir(IOS_APP) else []
    if not rel.startswith("App/") or not projects:
        return None
    if os.path.basename(rel) in open(os.path.join(IOS_APP, projects[0], "project.pbxproj"), encoding="utf-8").read():
        return None
    result = subprocess.run(["xcodegen", "generate"], cwd=IOS_APP, capture_output=True, text=True)
    return "regenerado (xcodegen)" if result.returncode == 0 else f"xcodegen falhou: {result.stderr[-400:]}"


def main():
    rel = relative((read_event().get("tool_input") or {}).get("file_path"))
    if is_ios_swift(rel):
        generated = regenerate_if_new(rel)
        violations = swiftlint([rel])
        if violations:
            emit({"decision": "block", "reason": "SwiftLint (--strict, contra a baseline) acusou o que você acabou de gravar:\n"
                                                 f"{describe(violations)}\nCorrija agora, no mesmo arquivo."})
        if generated:
            emit({"hookSpecificOutput": {"hookEventName": "PostToolUse", "additionalContext": f"Arquivo novo: projeto Xcode {generated}."}})


if __name__ == "__main__":
    guarded(main)
