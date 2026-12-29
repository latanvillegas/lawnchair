"""Summarize cache decisions and Kotlin/KSP local diagnostics; never upload reports."""
import re
import sys
from pathlib import Path

VARIANT = "LawnWithQuickstepGithubRelease"
TARGETS = (
    f":generate{VARIANT}BuildConfig",
    f":process{VARIANT}MainManifest",
    f":process{VARIANT}Resources",
    f":ksp{VARIANT}Kotlin",
    f":compile{VARIANT}Kotlin",
    f":compile{VARIANT}JavaWithJavac",
    f":transform{VARIANT}ClassesWithAsm",
    f":minify{VARIANT}WithR8",
)
KOTLIN_TASK = f":compile{VARIANT}Kotlin"
# Only root variant target names and hexadecimal fingerprints are emitted.
CACHE_KEY = re.compile(r"^Build cache key for task '([^']+)' is ([0-9a-fA-F]{16,128})$")
CACHE_DECISION = re.compile(r"^(Caching disabled for task|Task) '([^']+)'(?: is not up-to-date)? because:$")
TASK_RESULT = re.compile(r"^> Task (\S+)(?: (FROM-CACHE|UP-TO-DATE|NO-SOURCE|SKIPPED|FAILED))?$")
KOTLIN_HEADER = re.compile(r"^Task '([^']+)' finished(?: in .*)?$")
KOTLIN_REASON = re.compile(r"^Non-incremental compilation will be performed:\s*([A-Z0-9_, ]+)$")
KOTLIN_METRIC = re.compile(
    r"^(Total Gradle task time|Task action|Run compilation|Incremental compilation in daemon|"
    r"Compiler initialization time|Compiler code analysis|Compiler code generation|"
    r"Total compiler iteration):\s*([\d.,]+(?:\s+(?:ms|s|m))?)$"
)
KSP_SECTIONS = (
    "All Files", "Modified", "Removed", "Disappeared Outputs",
    "Affected By CP", "Affected By new syms", "Affected By sealed", "CP changes", "Dirty:",
)


def gradle_summary(lines):
    facts = {task: {"result": "unknown", "keys": set(), "decisions": set()} for task in TARGETS}
    for raw in lines:
        line = raw.strip()
        if (match := TASK_RESULT.fullmatch(line)) and match[1] in facts:
            facts[match[1]]["result"] = match[2] or "executed"
        elif (match := CACHE_KEY.fullmatch(line)) and match[1] in facts:
            facts[match[1]]["keys"].add(match[2].lower())
        elif (match := CACHE_DECISION.fullmatch(line)) and match[2] in facts:
            facts[match[2]]["decisions"].add(
                "caching_disabled" if match[1] == "Caching disabled for task" else "not_up_to_date"
            )
    return facts


def kotlin_summary(lines):
    active = False
    rows = []
    for raw in lines:
        line = raw.strip()
        if match := KOTLIN_HEADER.fullmatch(line):
            active = match[1] == KOTLIN_TASK
        if not active:
            continue
        if match := KOTLIN_REASON.fullmatch(line):
            rows.append(("non_incremental_reason", match[1].strip()))
        elif match := KOTLIN_METRIC.fullmatch(line):
            rows.append((match[1], match[2]))
    return rows


def ksp_summary(lines):
    counts = {}
    active = None
    for raw in lines:
        line = raw.strip()
        if raw.rstrip("\r\n") in KSP_SECTIONS:
            active = line
            counts[active] = 0
        elif raw.startswith("  ") and line and active is not None:
            counts[active] += 1
        else:
            active = None
    # If the report is absent/incomplete, do not invent a zero dirty set.
    if "All Files" not in counts or "Dirty:" not in counts:
        return None
    return counts


def read_lines(path):
    try:
        return path.read_text(encoding="utf-8", errors="replace").splitlines()
    except OSError:
        return []


def main():
    log, kotlin_dir, ksp_dir = map(Path, sys.argv[1:])
    print("Gradle cache decisions (missing fingerprints do not imply a cache miss):")
    for task, data in gradle_summary(read_lines(log)).items():
        print(f"{task} | {data['result']} | keys={','.join(sorted(data['keys'])) or 'unknown'}"
              f" | decisions={','.join(sorted(data['decisions'])) or 'unknown'}")

    print("Kotlin root Release metrics (no source paths or compiler arguments):")
    kotlin_rows = []
    for path in sorted(kotlin_dir.rglob("*.txt")):
        kotlin_rows.extend(kotlin_summary(read_lines(path)))
    if not kotlin_rows:
        print("::warning::No recognized Kotlin metrics; incremental status is unknown.")
    for name, value in kotlin_rows:
        print(f"{name} | {value}")

    print("KSP root dirty-set section counts (no source paths):")
    reports = 0
    for path in sorted(ksp_dir.rglob("kspDirtySet.log")):
        # Only root Preview variant; Gradle/KSP directory capitalization may differ.
        if not any(part.lower() == VARIANT.lower() for part in path.parts):
            continue
        counts = ksp_summary(read_lines(path))
        if counts is None:
            continue
        reports += 1
        print(" | ".join(f"{label}={count}" for label, count in counts.items()))
    if not reports:
        print("::warning::No recognized root KSP dirty-set report; status is unknown.")


if __name__ == "__main__":
    main()
