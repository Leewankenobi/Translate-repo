"""Small shared helpers: time, the call log, prompts, shell, git."""
from __future__ import annotations

import datetime as dt
import json
import subprocess
import sys
from pathlib import Path

from .config import CONFIG


class UsageLimit(Exception):
    """The agent reported a usage/rate limit: stop now, rerun later to continue."""


def now() -> str:
    return dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds")


def log(entry: dict) -> None:
    """Append one line to agent/logs/calls.jsonl (model, tokens, cost, checks)."""
    CONFIG["log"].parent.mkdir(parents=True, exist_ok=True)
    with CONFIG["log"].open("a", encoding="utf-8") as f:
        f.write(json.dumps({"time": now(), **entry}, sort_keys=True, default=str) + "\n")


def prompt_file(name: str) -> str:
    p = CONFIG["prompts"] / f"{name}.md"
    if not p.exists():
        sys.exit(f"Missing prompt file {p}.")
    return p.read_text(encoding="utf-8")


def context(**sections: str) -> str:
    """Render the per-call context appended under a prompt file."""
    return "\n\n".join(f"## {k.replace('_', ' ').title()}\n{v}" for k, v in sections.items())


def sh(cmd: list[str], cwd: Path | None = None) -> tuple[bool, str]:
    r = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True, encoding="utf-8",
                       errors="replace")
    return r.returncode == 0, (r.stdout + r.stderr)


def git(*a: str) -> tuple[bool, str]:
    return sh(["git", *a])


def commit_as_agent(message: str, paths: list[str]) -> None:
    """Commit only `paths`, under the agent's git author (so its share can be measured)."""
    name, email = CONFIG["agent_author"]
    git("add", "-A", "--", *[p for p in paths if Path(p).exists()])
    nothing_staged, _ = git("diff", "--cached", "--quiet")
    if not nothing_staged:
        git("-c", f"user.name={name}", "-c", f"user.email={email}", "commit", "-m", message)
