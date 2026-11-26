#!/usr/bin/env python3
"""PreToolUse (Write|Edit): the cheap text rules on the content Claude is about to write. Swift: the SwiftLint custom
rules on a copy of the file at the same path; Kotlin: Android/architecture/src/test/resources/text-rules.tsv. Only
what is new is blocked, so an old file still takes an unrelated change."""
import os
import shutil
import sys
import tempfile
from collections import Counter

sys.path.insert(0, os.path.dirname(__file__))
from hooks_lib import ANDROID_MAIN, ROOT, emit, guarded, is_ios_swift, read_event, relative, swiftlint, text_violations  # noqa: E402

SWIFT_RULES = [
    "no_sf_symbol_literal", "no_foreground_color", "no_corner_radius", "no_disable_autocorrection",
    "no_navigation_bar_items", "no_navigation_bar_title", "no_edges_ignoring_safe_area", "no_accent_color",
    "ds_system_font", "ds_raw_color", "ds_spacing_literal", "ds_shadow_literal", "ds_animation_literal",
    "ds_progress_view", "ds_radius_literal", "no_nonisolated_unsafe", "unchecked_sendable_needs_reason",
    "no_iso8601_formatter", "retry_policy_spelled_out", "no_focus_reset_on_disappear",
]


def proposed(tool, tool_input, current):
    if tool == "Write":
        return tool_input.get("content", "")
    old, new = tool_input.get("old_string", ""), tool_input.get("new_string", "")
    if not old or old not in current:
        return None
    return current.replace(old, new) if tool_input.get("replace_all") else current.replace(old, new, 1)


def deny(lines):
    emit({"hookSpecificOutput": {"hookEventName": "PreToolUse", "permissionDecision": "deny",
                                 "permissionDecisionReason": "Gravação barrada: o conteúdo novo viola regra garantida por ferramenta.\n"
                                                             + lines + "\nReescreva o trecho como a mensagem diz e grave de novo."}})


def main():
    event = read_event()
    tool, tool_input = event.get("tool_name"), event.get("tool_input") or {}
    rel = relative(tool_input.get("file_path"))
    if not rel:
        return
    absolute = os.path.join(ROOT, rel)
    current = open(absolute, encoding="utf-8").read() if os.path.exists(absolute) else ""

    if is_ios_swift(rel):
        after_text = proposed(tool, tool_input, current)
        if after_text is None:
            return
        scratch = tempfile.mkdtemp(prefix="pre-edit-")
        try:
            found = {}
            for label, text in (("before", current), ("after", after_text)):
                path = os.path.join(scratch, label, rel)
                os.makedirs(os.path.dirname(path), exist_ok=True)
                open(path, "w", encoding="utf-8").write(text)
                found[label] = swiftlint([path], baseline=False, only_rules=SWIFT_RULES)
            before = Counter(v["rule_id"] for v in found["before"])
            grown = {r for r, n in Counter(v["rule_id"] for v in found["after"]).items() if n > before.get(r, 0)}
            if grown:
                deny("\n".join(f"[regra {v['rule_id']}] {rel}:{v['line']}: {v['reason']}" for v in found["after"] if v["rule_id"] in grown))
        finally:
            shutil.rmtree(scratch, ignore_errors=True)

    elif rel.startswith(ANDROID_MAIN) and rel.endswith(".kt"):
        after_text = proposed(tool, tool_input, current)
        if after_text is None:
            return
        package = rel[len(ANDROID_MAIN):].split("/", 3)[-1]  # the path under com/<org>/<app>/
        before = Counter(v[0] for v in text_violations(package, current))
        after = text_violations(package, after_text)
        grown = {n for n, c in Counter(v[0] for v in after).items() if c > before.get(n, 0)}
        if grown:
            deny("\n".join(f"[regra {n}] {rel}:{line}: {code}\n  Faça: {fix}" for n, line, code, fix in after if n in grown))


if __name__ == "__main__":
    guarded(main)
