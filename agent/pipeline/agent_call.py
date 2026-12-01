"""Calling the coding agent (Claude Code `claude -p`), on any provider, normal or isolated."""
from __future__ import annotations

import datetime as dt
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import time
from pathlib import Path

from .config import CONFIG
from .util import UsageLimit, log


def provider_env(provider: str) -> dict:
    """Environment for one agent subprocess. Only that process is redirected;
    your normal Claude Code login is untouched for every other call."""
    env = dict(os.environ)
    if provider == "claude":
        return env
    for k in list(env):  # don't let a global Anthropic key leak into the other backend
        if k in ("ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN", "ANTHROPIC_BASE_URL"):
            env.pop(k)
    for k, v in CONFIG["providers"][provider]["env"].items():
        if v.startswith("$"):
            if not os.environ.get(v[1:]):
                sys.exit(f"Provider '{provider}' needs the environment variable {v[1:]}")
            v = os.environ[v[1:]]
        env[k] = v
    return env


def token_cost(provider: str, usage: dict | None, reported: float | None) -> float | None:
    """Claude Code's total_cost_usd uses Anthropic prices, so for other providers
    compute the cost from token counts and that provider's own rates."""
    rates = CONFIG["providers"][provider]["rates"]
    if rates is None or not usage:
        return reported
    t = dt.datetime.now(dt.timezone.utc)
    peak = t.weekday() < 5 and (1 <= t.hour < 4 or 6 <= t.hour < 10)
    r = rates["peak" if peak else "off_peak"]
    miss = usage.get("input_tokens", 0) + usage.get("cache_creation_input_tokens", 0)
    hit = usage.get("cache_read_input_tokens", 0)
    out = usage.get("output_tokens", 0)
    return round((miss * r["miss"] + hit * r["hit"] + out * r["out"]) / 1e6, 6)


def call_agent(prompt: str, session: str | None, step: str, attempt: int,
               provider: str = "claude", cwd: Path | None = None,
               tools: str | None = None) -> dict:
    claude = shutil.which("claude")
    if not claude:
        sys.exit("'claude' CLI not found on PATH")
    cmd = [claude, "-p", prompt, "--output-format", "json",
           "--allowedTools", tools or CONFIG["allowed_tools"],
           "--permission-mode", "acceptEdits"]
    if CONFIG["model"] and provider == "claude":
        cmd += ["--model", CONFIG["model"]]
    if session:
        cmd += ["--resume", session]
    t0 = time.monotonic()
    r = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace",
                       cwd=cwd, env=provider_env(provider))
    try:
        res = json.loads(r.stdout)
    except json.JSONDecodeError:
        res = {"is_error": True, "result": (r.stdout + r.stderr)[-2000:]}
    model = (CONFIG["providers"][provider]["env"].get("ANTHROPIC_MODEL")
             or CONFIG["model"] or "default")
    log({"phase": "agent", "step": step, "attempt": attempt, "provider": provider,
         "model": model, "session_id": res.get("session_id"),
         "cost_usd": token_cost(provider, res.get("usage"), res.get("total_cost_usd")),
         "cost_usd_reported_by_cli": res.get("total_cost_usd"), "usage": res.get("usage"),
         "num_turns": res.get("num_turns"), "duration_s": round(time.monotonic() - t0, 1),
         "is_error": res.get("is_error"), "isolated": cwd is not None})
    text = str(res.get("result", ""))
    if res.get("is_error") and re.search(r"usage limit|rate limit|limit reached", text, re.I):
        raise UsageLimit(text[:300])
    return res


def call_agent_isolated(prompt: str, files: dict[str, str], step: str,
                        provider: str = "claude") -> tuple[dict, dict[str, str]]:
    """Run a fresh agent (no --resume) in an empty temp folder that contains ONLY
    `files`, with file tools only (no shell). It cannot see the repo, the
    original Go code or earlier sessions. Returns (result, files after the run)."""
    with tempfile.TemporaryDirectory(prefix="blind_agent_") as tmp:
        root = Path(tmp)
        for name, content in files.items():
            (root / name).parent.mkdir(parents=True, exist_ok=True)
            (root / name).write_text(content, encoding="utf-8")
        res = call_agent(prompt, None, step, 1, provider=provider, cwd=root,
                         tools="Read,Write,Edit,Glob,Grep")
        after = {p.relative_to(root).as_posix(): p.read_text(encoding="utf-8", errors="replace")
                 for p in root.rglob("*") if p.is_file()}
    return res, after
