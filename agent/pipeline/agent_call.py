"""Calling the coding agent: Claude Code in print mode (`claude -p`)."""
from __future__ import annotations

import json
import re
import shutil
import subprocess
import sys
import time

from .config import CONFIG
from .util import UsageLimit, log

# Claude Code reports `total_cost_usd` for the whole conversation so far, so a
# resumed session (retries, the skeleton reviewer) repeats earlier calls' cost.
# Remember each session's last total and count only the difference.
_session_totals: dict[str, float] = {}


def call_agent(prompt: str, session: str | None, step: str, attempt: int,
               tools: str | None = None) -> dict:
    """One agent call. With `session`, it continues that conversation (used for
    retries, so the agent remembers what it tried). res["call_cost_usd"] is the
    cost of this call alone. `tools` are the
    agent's allowed tools (default: read-only, CONFIG['analyse_tools']). Every call is logged."""
    claude = shutil.which("claude")
    if not claude:
        sys.exit("'claude' CLI not found on PATH")
    cmd = [claude, "-p", prompt, "--output-format", "json",
           "--allowedTools", tools or CONFIG["analyse_tools"], "--permission-mode", "acceptEdits"]
    if CONFIG["model"]:
        cmd += ["--model", CONFIG["model"]]
    if session:
        cmd += ["--resume", session]
    t0 = time.monotonic()
    r = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace")
    try:
        res = json.loads(r.stdout)
    except json.JSONDecodeError:
        res = {"is_error": True, "result": (r.stdout + r.stderr)[-2000:]}
    text = str(res.get("result", ""))
    sid, total = res.get("session_id"), res.get("total_cost_usd") or 0.0
    before = _session_totals.get(sid, 0.0) if sid else 0.0
    res["call_cost_usd"] = max(total - before, 0.0)
    if sid:
        _session_totals[sid] = max(total, before)
    log({"phase": "agent", "step": step, "attempt": attempt,
         "model": CONFIG["model"] or "default", "session_id": sid,
         "cost_usd": round(res["call_cost_usd"], 6),      # this call only
         "session_cost_usd": total,                       # whole conversation so far
         "usage": res.get("usage"),
         "num_turns": res.get("num_turns"), "duration_s": round(time.monotonic() - t0, 1),
         "is_error": res.get("is_error"),
         **({"error": text[-1500:]} if res.get("is_error") else {})})
    if res.get("is_error"):
        print(f"  [{step}] agent error: {text[:300]}")
    if res.get("is_error") and re.search(r"usage limit|rate limit|limit reached", text, re.I):
        raise UsageLimit(text[:300])
    return res
