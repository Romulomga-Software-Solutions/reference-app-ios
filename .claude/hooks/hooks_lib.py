"""Shared helpers for the Claude Code hooks of the iOS app (.claude/settings.json).

PreToolUse denies with `permissionDecision`; PostToolUse and Stop block with `decision` + `reason`. Every message
names the rule, the file and line, and what to write instead.
"""
import json
import os
import re
import subprocess
import sys

ROOT = os.environ.get("CLAUDE_PROJECT_DIR") or os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
IOS_PREFIXES = ("App/", "Tools/ArchitectureRules/Tests/")
SWIFTLINT = "/opt/homebrew/bin/swiftlint" if os.path.exists("/opt/homebrew/bin/swiftlint") else "swiftlint"


def read_event():
    try:
        return json.load(sys.stdin)
    except json.JSONDecodeError:
        return {}


def relative(path):
    path = os.path.abspath(path or "")
    return os.path.relpath(path, ROOT) if path.startswith(ROOT + os.sep) else None


def is_ios_swift(rel):
    return bool(rel) and rel.endswith(".swift") and rel.startswith(IOS_PREFIXES)



def emit(payload):
    print(json.dumps(payload, ensure_ascii=False))
    sys.exit(0)


def guarded(main):
    """A broken hook says so on screen; it never lets the task through silently."""
    try:
        main()
    except SystemExit:
        raise
    except Exception as error:
        print(json.dumps({"systemMessage": f"Hook {os.path.basename(sys.argv[0])} quebrou: {type(error).__name__}: {error}. "
                                           "A verificação NÃO rodou; corrija o hook em .claude/hooks/."}))


def swiftlint(paths, *, baseline=True, only_rules=None):
    command = [SWIFTLINT, "lint", "--strict", "--quiet", "--reporter", "json", "--config", os.path.join(ROOT, ".swiftlint.yml")]
    if baseline:
        command += ["--baseline", os.path.join(ROOT, ".swiftlint.baseline.json")]
    for rule in only_rules or []:
        command += ["--only-rule", rule]
    result = subprocess.run(command + list(paths), cwd=ROOT, capture_output=True, text=True)
    try:
        return json.loads(result.stdout or "[]")
    except json.JSONDecodeError:
        return []


def describe(violations):
    return "\n".join(f"[regra {v.get('rule_id')}] {v.get('file')}:{v.get('line')}: {v.get('reason')}" for v in violations)



# MARK: twin texts (owner, 27/11: one platform per session; a warning, never a block)

TWIN_TEXTS = ("ARQUITETURA.md", "DECISOES.md")


def twin_root():
    """The sibling repository, from the folder name: `<app>-ios` <-> `<app>-android`."""
    base = os.path.basename(ROOT)
    for mine, other in (("-ios", "-android"), ("-android", "-ios")):
        if base.endswith(mine):
            path = os.path.join(os.path.dirname(ROOT), base[: -len(mine)] + other)
            return path if os.path.isdir(path) else None
    return None


def twin_notice(changed):
    twin = twin_root()
    if not twin:
        return ""
    differ = [name for name in TWIN_TEXTS if name in changed and os.path.exists(os.path.join(ROOT, name))
              and os.path.exists(os.path.join(twin, name))
              and open(os.path.join(ROOT, name), "rb").read() != open(os.path.join(twin, name), "rb").read()]
    if not differ:
        return ""
    return ("Aviso (gêmeos): esta tarefa mudou " + ", ".join(differ) + f", que ficou diferente de {os.path.basename(twin)}. "
            "O texto novo vai no \"Prompt para o gêmeo\"; esta sessão não edita o outro repositório.")
