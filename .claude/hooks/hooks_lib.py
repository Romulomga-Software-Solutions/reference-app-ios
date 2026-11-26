"""Shared helpers for the Claude Code hooks of the app (.claude/settings.json), for iOS/ and Android/ alike.

PreToolUse denies with `permissionDecision`; PostToolUse and Stop block with `decision` + `reason`. Every message
names the rule, the file and line, and what to write instead.
"""
import json
import os
import re
import subprocess
import sys

ROOT = os.environ.get("CLAUDE_PROJECT_DIR") or os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ANDROID = os.path.join(ROOT, "Android")
IOS_PREFIXES = ("iOS/App/", "iOS/Tools/ArchitectureRules/Tests/")
ANDROID_MAIN = "Android/app/src/main/kotlin/"
TEXT_RULES = os.path.join(ANDROID, "architecture/src/test/resources/text-rules.tsv")
CLASSPATH = os.path.join(ANDROID, "app/build/ktlint/classpath.txt")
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


def is_android_kotlin(rel):
    return bool(rel) and rel.startswith("Android/") and rel.endswith((".kt", ".kts")) and not rel.startswith(
        ("Android/CoreKit-Android/", "Android/DSKit-Android/")) and "/build/" not in rel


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


def text_rules():
    rules = []
    for line in open(TEXT_RULES, encoding="utf-8"):
        if line.strip() and not line.startswith("#"):
            name, scope, pattern, fix = line.rstrip("\n").split("\t")
            rules.append((name, scope, re.compile(pattern), fix))
    return rules


def text_violations(rel_in_package, text):
    found = []
    for name, scope, pattern, fix in text_rules():
        if scope != "all" and rel_in_package.startswith(scope[1:]):
            continue
        for number, line in enumerate(text.split("\n"), 1):
            if not line.strip().startswith("//") and pattern.search(line):
                found.append((name, number, line.strip(), fix))
    return found


def ktlint(android_relative_paths):
    if not os.path.exists(CLASSPATH):
        subprocess.run(["./gradlew", ":app:ktlintClasspath", "-q"], cwd=ANDROID, capture_output=True)
    if not os.path.exists(CLASSPATH):
        return "ktlint: classpath ausente (rode ./gradlew :app:ktlintClasspath em Android/)"
    result = subprocess.run(["java", "-cp", open(CLASSPATH).read().strip(), "com.pinterest.ktlint.Main", "--relative",
                             *android_relative_paths], cwd=ANDROID, capture_output=True, text=True)
    return (result.stdout + result.stderr).strip() if result.returncode != 0 else ""
