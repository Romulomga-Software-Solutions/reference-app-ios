#!/usr/bin/env python3
"""Stop: before Claude ends a task, the architecture rules (swift test of Tools/ArchitectureRules, without building the
app) and the lint of the changed files; a warning when a twin text differs from the Android repository. Committed
work counts too (since the HEAD of the last pass). Runs only when something relevant changed; after 3 blocked attempts
in a row it lets the task end with a warning."""
import hashlib
import json
import os
import re
import subprocess
import sys
import tempfile

sys.path.insert(0, os.path.dirname(__file__))
from hooks_lib import ROOT, describe, emit, guarded, is_ios_swift, read_event, swiftlint, twin_notice  # noqa: E402

MAX_ATTEMPTS = 3


def git(*args):
    return subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True).stdout.strip()


def changed_files(since):
    """Every file the task touched (working tree plus commits since the last pass), and the ones the checks read."""
    # unstripped: line[3:] needs the leading status column
    files = [line[3:].split(" -> ")[-1].strip('"') for line in subprocess.run(["git", "status", "--porcelain", "--untracked-files=all"], cwd=ROOT, capture_output=True, text=True).stdout.splitlines()]
    base = since or git("rev-parse", "--verify", "--quiet", "@{upstream}")
    if base and base != git("rev-parse", "HEAD"):
        files += git("diff", "--name-only", f"{base}..HEAD").splitlines()
    every = sorted(set(files))
    return every, [f for f in every if f.startswith(("App/", "Tools/"))]


def fingerprint(files):
    digest = hashlib.sha256(git("rev-parse", "HEAD").encode())
    for f in files:
        digest.update(f.encode())
        path = os.path.join(ROOT, f)
        if os.path.isfile(path):
            digest.update(open(path, "rb").read())
    return digest.hexdigest()


def ios_failures():
    try:
        result = subprocess.run(["swift", "test", "--package-path", "Tools/ArchitectureRules"], cwd=ROOT,
                                capture_output=True, text=True, timeout=840)
    except subprocess.TimeoutExpired:
        return ["[Tools/ArchitectureRules] swift test passou de 14 min (build frio?)."]
    if result.returncode == 0:
        return []
    issues, keep = [], 0
    for line in (result.stdout + result.stderr).splitlines():
        if "recorded an issue" in line or "error:" in line:
            issues.append(line.strip())
            keep = 8
        elif keep:
            issues.append("   " + line.strip())
            keep -= 1
    return issues[:80] or [(result.stdout + result.stderr)[-3000:]]



# MARK: test guard (a warning, never a block)

CHECK_LINE = re.compile(r"@Test\b|#expect\(|#require\(|XCTAssert|XCTFail|@Test\b|\bassert\w*\(|\bcoVerify\b|\bverify\(")
SKIP_LINE = re.compile(r"\.disabled\(|XCTSkip|@Ignore\b|\bassumeTrue\(")
IS_TEST = lambda f: (lambda f: f.endswith('.swift') and ('Tests/' in f or f.endswith('Tests.swift')))(f) or (lambda f: f.endswith('.kt') and ('/src/test/' in f or '/src/androidTest/' in f or f.startswith('src/test/')))(f)


def weakened_tests(since):
    """Test checks the task removed (a removed @Test or assertion not re-added elsewhere) and skips it added: the
    owner's rule is that a failing test is never deleted, skipped or loosened to pass."""
    base = since or git("rev-parse", "--verify", "--quiet", "@{upstream}") or "HEAD"
    removed, added, skipped, old, path = [], set(), [], None, None
    for line in git("diff", "-U0", "--no-color", base).splitlines():
        if line.startswith("--- "):
            old = line[6:] if line.startswith("--- a/") else None
            continue
        if line.startswith("+++ "):
            path = line[6:] if line.startswith("+++ b/") else old
            continue
        if not path or not IS_TEST(path):
            continue
        if line.startswith("-") and CHECK_LINE.search(line):
            removed.append((path, line[1:].strip()))
        elif line.startswith("+"):
            added.add(line[1:].strip())
            if SKIP_LINE.search(line):
                skipped.append((path, line[1:].strip()))
    # A test that only changed its attributes (`@Test` → `@Test(.disabled(…))`) still exists: compare from `func`/`fun`.
    def key(text):
        for word in ("func ", "fun "):
            if word in text:
                return text[text.index(word):]
        return text

    kept = {key(text) for text in added}
    found = [f"tirou  {p}: {text}" for p, text in removed if key(text) not in kept]
    found += [f"pulou  {p}: {text}" for p, text in skipped]
    if not found:
        return ""
    return ("Aviso (teste): a tarefa tirou ou pulou verificações de teste:\n" + "\n".join(found[:12])
            + "\nTeste que falha nunca é apagado, pulado nem afrouxado para passar; se foi de propósito, diga o motivo.")


def main():
    event = read_event()
    state_file = os.path.join(tempfile.gettempdir(), "claude-stop-check", f"{os.path.basename(ROOT)}-{event.get('session_id') or 'default'}.json")
    os.makedirs(os.path.dirname(state_file), exist_ok=True)
    state = json.load(open(state_file)) if os.path.exists(state_file) else {}
    every, files = changed_files(state.get("head"))
    twin = twin_notice(every)
    if not files:
        if twin and state.get("twin") != twin:
            json.dump({**state, "twin": twin}, open(state_file, "w"))
            emit({"systemMessage": twin})
        return
    current = fingerprint(files)
    if state.get("ok") == current:
        return
    weak = "\n\n".join(text for text in (weakened_tests(state.get("head")), twin) if text)

    failures = ios_failures()
    swift = [f for f in files if is_ios_swift(f) and os.path.isfile(os.path.join(ROOT, f))]
    lint = swiftlint(swift) if swift else []
    if lint:
        failures.append("SwiftLint (--strict, contra a baseline) nos arquivos mudados:\n" + describe(lint))

    head = git("rev-parse", "HEAD")
    if not failures:
        json.dump({"ok": current, "head": head, "attempts": 0}, open(state_file, "w"))
        if weak:
            emit({"systemMessage": weak})
        return
    attempts = state.get("attempts", 0) + 1
    if attempts >= MAX_ATTEMPTS:
        json.dump({"ok": state.get("ok"), "head": state.get("head"), "attempts": 0}, open(state_file, "w"))
        emit({"systemMessage": f"A verificação do fim da tarefa ainda falha depois de {MAX_ATTEMPTS} tentativas; encerrando mesmo assim."})
    json.dump({"ok": state.get("ok"), "head": state.get("head"), "attempts": attempts}, open(state_file, "w"))
    emit({"decision": "block", "reason": f"A tarefa não termina enquanto a verificação falhar (tentativa {attempts} de {MAX_ATTEMPTS}).\n"
                                         + "\n".join(failures + ([weak] if weak else [])) + "\nCorrija o código apontado (não a baseline) e encerre de novo."})


if __name__ == "__main__":
    guarded(main)
