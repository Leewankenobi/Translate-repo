"""build setup: an agent picks the build tool for the translated project, once.

Runs before the first package of the skeleton (and is reused by later phases):
the agent chooses the tool, adds it via its wrapper (nothing installed
globally) and writes translated/build.json:
    {"tool": "<name>", "compile": "<command>", "test": "<command>"}
Commands run from inside translated/ with `sh -c`.
Check (no AI): build.json is valid and the compile command succeeds.
"""
from __future__ import annotations

import json

from ..config import CONFIG
from ..step import run_step
from ..util import context, prompt_file, sh


def build_file():
    return CONFIG["translated"] / "build.json"


def build_commands() -> tuple[dict | None, str]:
    """translated/build.json, or (None, what is wrong with it)."""
    p = build_file()
    if not p.exists():
        return None, f"{p} does not exist."
    try:
        b = json.loads(p.read_text(encoding="utf-8"))
    except json.JSONDecodeError as e:
        return None, f"{p} is not valid JSON: {e}"
    if not isinstance(b, dict):
        return None, f"{p} must be a JSON object."
    bad = [k for k in ("tool", "compile", "test", "clean") if not isinstance(b.get(k), str) or not b[k].strip()]
    if bad:
        return None, f"{p} needs non-empty strings for: {', '.join(bad)}"
    return b, ""


def run_build(command: str) -> tuple[bool, str]:
    """Run build.json's "compile", "test" or "clean" command inside translated/."""
    b, problem = build_commands()
    if not b:
        return False, problem
    return sh(["sh", "-c", b[command]], cwd=CONFIG["translated"])


def check_build_setup(_res) -> tuple[bool, str]:
    b, problem = build_commands()
    if not b:
        return False, problem
    ok, out = run_build("compile")
    return ok, "" if ok else f"The compile command `{b['compile']}` failed:\n{out[-4000:]}"


def ensure_build_setup() -> bool:
    """Set up the build tool unless translated/build.json already exists."""
    CONFIG["translated"].mkdir(parents=True, exist_ok=True)
    if build_file().exists():
        return True
    print(f"  agent sets up the build tool ({build_file()})")
    prompt = prompt_file("build_setup") + "\n\n" + context(
        original_project=f"`{CONFIG['original']}`",
        target_folder=f"`{CONFIG['translated']}`",
    )
    if run_step("build setup", prompt, check_build_setup, tools=CONFIG["skeleton_tools"]):
        return True
    print(f"    build setup failed; see {CONFIG['needs_human']}.")
    return False
