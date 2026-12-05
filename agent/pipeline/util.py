"""Small shared helpers: time, the call log, prompts, shell."""
from __future__ import annotations

import datetime as dt
import json
import subprocess
import sys
import threading
from pathlib import Path

from .config import CONFIG

# Shared files (call log, needs_human.md) are written from parallel jobs too.
FILE_LOCK = threading.RLock()


class UsageLimit(Exception):
    """The agent reported a usage/rate limit: stop now, rerun later to continue."""


def now() -> str:
    return dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds")


def log(entry: dict) -> None:
    """Append one line to agent/logs/calls.jsonl (model, tokens, cost, checks)."""
    CONFIG["log"].parent.mkdir(parents=True, exist_ok=True)
    line = json.dumps({"time": now(), **entry}, sort_keys=True, default=str) + "\n"
    with FILE_LOCK, CONFIG["log"].open("a", encoding="utf-8") as f:
        f.write(line)


def prompt_file(name: str) -> str:
    """A prompt from agent/prompts/, with {source}, {target} and {marker} filled
    in from the config, so prompts stay language-neutral."""
    p = CONFIG["prompts"] / f"{name}.md"
    if not p.exists():
        sys.exit(f"Missing prompt file {p}.")
    return (p.read_text(encoding="utf-8")
            .replace("{source}", CONFIG["source_language"])
            .replace("{target}", CONFIG["target_language"])
            .replace("{cont_marker}", cont_marker())
            .replace("{marker}", CONFIG["marker"]))


def cont_marker() -> str:
    """The continuation marker, e.g. "go+:" for the marker "go:": more code of the same id."""
    m = CONFIG["marker"]
    return m[:-1] + "+:" if m.endswith(":") else m + "+"


def context(**sections: str) -> str:
    """Render the per-call context appended under a prompt file."""
    return "\n\n".join(f"## {k.replace('_', ' ').title()}\n{v}" for k, v in sections.items())


def sh(cmd: list[str], cwd: Path | None = None) -> tuple[bool, str]:
    r = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True, encoding="utf-8",
                       errors="replace")
    return r.returncode == 0, (r.stdout + r.stderr)


def shell(command: str, cwd: Path, env: dict | None = None,
          timeout: float | None = None) -> tuple[int | None, str]:
    """Run a shell command string; returns (exit code, output), exit code None on timeout."""
    import os
    try:
        r = subprocess.run(["sh", "-c", command], cwd=cwd, env={**os.environ, **(env or {})},
                           capture_output=True, text=True, encoding="utf-8", errors="replace",
                           timeout=timeout)
        return r.returncode, r.stdout + r.stderr
    except subprocess.TimeoutExpired as e:
        out = (e.stdout or b"") + (e.stderr or b"")
        return None, out.decode("utf-8", "replace") if isinstance(out, bytes) else str(out)

