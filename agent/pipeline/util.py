"""Small shared helpers: time, logging, state, prompts, shell, git."""
from __future__ import annotations

import datetime as dt
import json
import subprocess
import sys
from pathlib import Path

from .config import CONFIG


class UsageLimit(Exception):
    """Raised when the agent reports a usage/rate limit: stop and resume later."""


def now() -> str:
    return dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds")


def log(entry: dict) -> None:
    CONFIG["log"].parent.mkdir(parents=True, exist_ok=True)
    with CONFIG["log"].open("a", encoding="utf-8") as f:
        f.write(json.dumps({"time": now(), **entry}, sort_keys=True, default=str) + "\n")


def load_state() -> dict:
    p = CONFIG["state"]
    base = {"skeleton_done": [], "tests_done": [], "translate_done": [], "needs_human": [],
            "test_files": {}, "backcheck": {}}
    return {**base, **json.loads(p.read_text())} if p.exists() else base


def save_state(state: dict) -> None:
    CONFIG["state"].write_text(json.dumps(state, indent=2, sort_keys=True))


def prompt_file(name: str) -> str:
    p = CONFIG["prompts"] / f"{name}.md"
    if not p.exists():
        sys.exit(f"Missing prompt file {p}. Write it before running this phase.")
    return p.read_text(encoding="utf-8")


def read_optional(p: Path) -> str:
    return p.read_text(encoding="utf-8") if p.exists() else "(none yet)"


def sh(cmd: list[str], cwd: Path | None = None) -> tuple[bool, str]:
    r = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True, encoding="utf-8",
                       errors="replace")
    return r.returncode == 0, (r.stdout + r.stderr)


def git(*a: str) -> tuple[bool, str]:
    return sh(["git", *a])


def commit(message: str, paths: list[str] | None = None) -> None:
    name, email = CONFIG["agent_author"]
    paths = paths or [str(CONFIG["translated"]), str(CONFIG["gaps"])]
    git("add", "-A", "--", *[p for p in paths if Path(p).exists()])
    ok, _ = git("diff", "--cached", "--quiet")
    if not ok:  # there are staged changes
        git("-c", f"user.name={name}", "-c", f"user.email={email}", "commit", "-m", message)


def revert_translated() -> None:
    git("restore", "--staged", "--worktree", "--", str(CONFIG["translated"]))
    git("clean", "-fdq", "--", str(CONFIG["translated"] / "src"))


def changed_files(prefix: Path) -> list[str]:
    _, out = git("status", "--porcelain", "--", str(prefix))
    return [line[3:].strip() for line in out.splitlines() if line.strip()]


def context(**sections: str) -> str:
    return "\n\n".join(f"## {k.replace('_', ' ').title()}\n{v}" for k, v in sections.items())
