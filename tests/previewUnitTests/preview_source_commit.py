"""Resolve the actual source commit shared by consecutive Preview-only CI edits."""
import re
import subprocess
import sys

WORKFLOW = ".github/workflows/devlatan-preview.yml"
SHA = re.compile(r"[0-9a-f]{40}")


def git(*args, check=True):
    return subprocess.run(["git", *args], check=check, capture_output=True, text=True)


def source_commit(expected):
    head = git("rev-parse", "HEAD").stdout.strip()
    if not SHA.fullmatch(expected) or head != expected:
        raise ValueError("Expected the exact checked-out Preview HEAD")
    current = head
    while True:
        parent = git("rev-parse", "--verify", current + "^1", check=False)
        if parent.returncode:
            # Shallow boundary (or initial commit). Keep the exact checkout identity
            # unless a source-changing parent edge was actually verified.
            return head
        previous = parent.stdout.strip()
        if not SHA.fullmatch(previous):
            raise ValueError("Invalid parent SHA")
        diff = git(
            "diff-tree", "--quiet", "--no-ext-diff", "--no-renames", "--ignore-submodules=none", "-r",
            previous, current, "--", ".", f":(top,exclude,literal){WORKFLOW}",
            check=False,
        )
        if diff.returncode == 1:
            return current
        if diff.returncode != 0:
            raise RuntimeError("Unable to compare tracked source trees")
        current = previous


if __name__ == "__main__":
    print(source_commit(sys.argv[1]))
