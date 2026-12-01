#!/usr/bin/env python3
"""Have a coding agent (Claude Code) write a pipeline tool from a spec, then
verify it with a deterministic acceptance check and feed failures back.

Example (run from the repository root):
    python agent/write_tool.py \
        --spec agent/prompts/graph_py.md \
        --check "python agent/checks/check_graph.py original/goruby-master" \
        --name graph

The same script can write run.py, check_tests.py, ... with another spec and check.

Every agent call is appended to agent/logs/calls.jsonl (model, tokens, cost,
duration). On success the agent's files are committed under the agent's own
git author, so agent-written code can be measured with git blame. After
--max-attempts failed checks, the task is appended to agent/needs_human.md.
"""
from __future__ import annotations

import argparse
import datetime as dt
import json
import shutil
import subprocess
import sys
import time
from pathlib import Path

DEFAULT_TOOLS = "Read,Write,Edit,Glob,Grep,Bash(python:*),Bash(python3:*),Bash(go:*),Bash(ls:*)"
AGENT_NAME = "translation-agent"
AGENT_EMAIL = "agent@translate.local"
LOG_FILE = Path("agent/logs/calls.jsonl")
NEEDS_HUMAN = Path("agent/needs_human.md")
CHECK_OUTPUT_LIMIT = 6000  # chars of check output sent back to the agent


def now() -> str:
    return dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds")


def log(entry: dict) -> None:
    LOG_FILE.parent.mkdir(parents=True, exist_ok=True)
    with LOG_FILE.open("a", encoding="utf-8") as f:
        f.write(json.dumps(entry, sort_keys=True) + "\n")


def run_agent(claude: str, prompt: str, args, session_id: str | None) -> dict:
    cmd = [claude, "-p", prompt, "--output-format", "json",
           "--allowedTools", args.allowed_tools, "--permission-mode", "acceptEdits"]
    if args.model:
        cmd += ["--model", args.model]
    if session_id:
        cmd += ["--resume", session_id]
    start = time.monotonic()
    r = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8")
    duration = round(time.monotonic() - start, 1)
    try:
        out = json.loads(r.stdout)
    except json.JSONDecodeError:
        out = {"is_error": True, "result": (r.stdout + r.stderr)[-2000:]}
    out["_duration_s"] = duration
    out["_returncode"] = r.returncode
    return out


def run_check(check: str) -> tuple[bool, str]:
    r = subprocess.run(check, shell=True, capture_output=True, text=True, encoding="utf-8")
    output = (r.stdout + r.stderr).strip()
    return r.returncode == 0, output


def git(*a: str) -> subprocess.CompletedProcess:
    return subprocess.run(["git", *a], capture_output=True, text=True)


def commit(name: str, paths: list[str], attempts: int) -> None:
    if git("rev-parse", "--is-inside-work-tree").returncode != 0:
        print("(not a git repository, skipping commit)")
        return
    # Logs are written by this script, not the agent: keep them out of agent commits.
    git("add", "-A", "--", *paths, ":(exclude)agent/logs")
    if git("diff", "--cached", "--quiet").returncode == 0:
        print("(nothing to commit)")
        return
    r = git("-c", f"user.name={AGENT_NAME}", "-c", f"user.email={AGENT_EMAIL}",
            "commit", "-m", f"agent: write {name} tool ({attempts} attempt(s))")
    print(r.stdout.strip() or r.stderr.strip())


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__,
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--spec", required=True, type=Path, help="prompt/spec markdown file")
    ap.add_argument("--check", required=True, help="shell command; exit 0 = accepted")
    ap.add_argument("--name", required=True, help="short tool name for logs and commits")
    ap.add_argument("--max-attempts", type=int, default=3)
    ap.add_argument("--model", default=None, help="e.g. sonnet or opus (default: CLI default)")
    ap.add_argument("--allowed-tools", default=DEFAULT_TOOLS)
    ap.add_argument("--commit-paths", nargs="+", default=["agent"],
                    help="paths to stage for the agent commit")
    ap.add_argument("--no-commit", action="store_true")
    args = ap.parse_args()

    claude = shutil.which("claude")  # finds claude.cmd on Windows too
    if not claude:
        print("error: 'claude' CLI not found on PATH", file=sys.stderr)
        return 2
    spec = args.spec.read_text(encoding="utf-8")

    prompt = (
        f"{spec}\n\n---\nWhen you think you are done, run the acceptance check "
        f"yourself:\n\n    {args.check}\n\nStop when it passes."
    )
    session_id = None
    total_cost = 0.0
    output = ""
    for attempt in range(1, args.max_attempts + 1):
        print(f"[{args.name}] attempt {attempt}/{args.max_attempts}: running agent...")
        res = run_agent(claude, prompt, args, session_id)
        session_id = res.get("session_id") or session_id
        cost = res.get("total_cost_usd") or 0.0
        total_cost += cost
        log({
            "time": now(), "tool": args.name, "phase": "write_tool", "attempt": attempt,
            "model": args.model or "default", "session_id": session_id,
            "cost_usd": cost, "usage": res.get("usage"), "num_turns": res.get("num_turns"),
            "duration_s": res["_duration_s"], "is_error": res.get("is_error"),
        })
        if res.get("is_error") or res["_returncode"] != 0:
            print(f"[{args.name}] agent error: {str(res.get('result'))[:500]}")

        ok, output = run_check(args.check)
        log({"time": now(), "tool": args.name, "phase": "check", "attempt": attempt,
             "passed": ok, "output_tail": output[-1500:]})
        print(output[-1500:])
        if ok:
            print(f"[{args.name}] accepted after {attempt} attempt(s), "
                  f"reported cost ${total_cost:.2f}")
            if not args.no_commit:
                commit(args.name, args.commit_paths, attempt)
            return 0

        prompt = (
            "The acceptance check failed. Its output:\n\n```\n"
            f"{output[-CHECK_OUTPUT_LIMIT:]}\n```\n\n"
            "Fix the tool (not the check) and run the check again until it passes."
        )

    NEEDS_HUMAN.parent.mkdir(parents=True, exist_ok=True)
    with NEEDS_HUMAN.open("a", encoding="utf-8") as f:
        f.write(f"\n## {args.name} tool ({now()})\n\nFailed after {args.max_attempts} "
                f"attempts. Session: `{session_id}`. Last check output:\n\n```\n"
                f"{output[-3000:]}\n```\n")
    print(f"[{args.name}] gave up after {args.max_attempts} attempts; see {NEEDS_HUMAN}")
    return 1


if __name__ == "__main__":
    sys.exit(main())
