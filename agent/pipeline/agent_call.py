"""Calling an agent: Claude Code in print mode (`claude -p`), on Claude or another provider.

Two modes:
  - with tools: the agent reads/writes the repo itself (analyse, skeleton, setup, forward).
  - envelope (tools=""): no tools at all, run from an empty folder. The agent sees only
    the prompt and answers with text; used for the sandboxed test agents.
Other providers (DeepSeek) are reached by pointing Claude Code at their
Anthropic-compatible endpoint for that one subprocess.
"""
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

from .config import CONFIG
from .util import UsageLimit, log

# Claude Code reports `total_cost_usd` for the whole conversation so far, so a
# resumed session (retries, the skeleton reviewer) repeats earlier calls' cost.
# Remember each session's last total and count only the difference.
_session_totals: dict[str, float] = {}


def provider_env(provider: str) -> dict:
    """Environment for one agent subprocess; only that process is redirected."""
    env = dict(os.environ)
    if provider == "claude":
        return env
    for k in ("ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN", "ANTHROPIC_BASE_URL",
              "CLAUDE_CODE_OAUTH_TOKEN"):        # never send one provider's key to another
        env.pop(k, None)
    p = CONFIG["providers"][provider]
    for k, v in p["env"].items():
        if v.startswith("$"):
            if not os.environ.get(v[1:]):
                sys.exit(f"Provider '{provider}' needs {v[1:]} in .env")
            v = os.environ[v[1:]]
        env[k] = v
    env["ANTHROPIC_MODEL"] = p["model"]
    return env


def provider_cost(provider: str, usage: dict | None) -> float | None:
    """Cost of one call from token counts and the provider's own prices."""
    rates = CONFIG["providers"][provider].get("rates")
    if not rates or not usage:
        return None
    t = dt.datetime.now(dt.timezone.utc)
    peak = t.weekday() < 5 and (1 <= t.hour < 4 or 6 <= t.hour < 10)
    r = rates["peak" if peak else "off_peak"]
    miss = usage.get("input_tokens", 0) + usage.get("cache_creation_input_tokens", 0)
    hit = usage.get("cache_read_input_tokens", 0)
    return (miss * r["miss"] + hit * r["hit"] + usage.get("output_tokens", 0) * r["out"]) / 1e6


def call_agent(prompt: str, session: str | None, step: str, attempt: int,
               tools: str | None = None, provider: str = "claude",
               model: str | None = None) -> dict:
    """One agent call. With `session`, it continues that conversation (retries).
    res["call_cost_usd"] is the cost of this call alone. `tools`: the allowed tools
    (default: read-only, CONFIG['analyse_tools']); "" = envelope, no tools at all.
    `model`: a Claude model for this call only (default CONFIG['model']).
    A call longer than CONFIG['agent_timeout_s'] is stopped and counts as an error.
    The prompt goes in on stdin (no length limit). Every call is logged."""
    claude = shutil.which("claude")
    if not claude:
        sys.exit("'claude' CLI not found on PATH")
    tools = CONFIG["analyse_tools"] if tools is None else tools
    envelope = tools == ""
    cmd = [claude, "-p", "--output-format", "json"]
    if envelope:
        cmd += ["--tools", ""]
    else:
        # --tools limits which tools exist at all; --allowedTools only pre-approves them
        cmd += ["--tools", tools, "--allowedTools", tools, "--permission-mode", "acceptEdits"]
    model = (model or CONFIG["model"]) if provider == "claude" else CONFIG["providers"][provider]["model"]
    if model:
        cmd += ["--model", model]
    if session:
        cmd += ["--resume", session]
    # an envelope agent runs in an empty folder: no project files, no project settings
    cwd = tempfile.mkdtemp(prefix="envelope_") if envelope else None
    t0 = time.monotonic()
    timeout = CONFIG.get("agent_timeout_s")
    try:
        r = subprocess.run(cmd, input=prompt, capture_output=True, text=True, encoding="utf-8",
                           errors="replace", env=provider_env(provider), cwd=cwd, timeout=timeout)
        stdout, stderr = r.stdout, r.stderr
    except subprocess.TimeoutExpired:
        stdout, stderr = "", f"the agent call was stopped after {timeout} s (time limit)"
    finally:
        if cwd:
            shutil.rmtree(cwd, ignore_errors=True)
    try:
        res = json.loads(stdout)
    except json.JSONDecodeError:
        res = {"is_error": True, "result": (stdout + stderr)[-2000:]}
    text = str(res.get("result", ""))
    sid, total = res.get("session_id"), res.get("total_cost_usd") or 0.0
    own = provider_cost(provider, res.get("usage")) if provider != "claude" else None
    if own is not None:
        res["call_cost_usd"] = own
    else:
        before = _session_totals.get(sid, 0.0) if sid else 0.0
        res["call_cost_usd"] = max(total - before, 0.0)
        if sid:
            _session_totals[sid] = max(total, before)
    log({"phase": "agent", "step": step, "attempt": attempt, "provider": provider,
         "model": model or "default", "envelope": envelope, "session_id": sid,
         "cost_usd": round(res["call_cost_usd"], 6),      # this call only
         "session_cost_usd": total,                       # Claude Code's running total
         "usage": res.get("usage"),
         "num_turns": res.get("num_turns"), "duration_s": round(time.monotonic() - t0, 1),
         "is_error": res.get("is_error"),
         **({"error": text[-1500:]} if res.get("is_error") else {})})
    if res.get("is_error"):
        print(f"  [{step}] agent error: {text[:300]}")
    if res.get("is_error") and re.search(r"usage limit|rate limit|limit reached|hit your .{0,20}limit|insufficient balance",
                                         text, re.I):
        raise UsageLimit(text[:300])
    return res
