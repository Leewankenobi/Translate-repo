"""The cycle every agent job goes through: agent -> check -> retry with the error -> done or give up."""
from __future__ import annotations

import time

from .agent_call import call_agent
from .config import CONFIG
from .util import log, now


def run_step(step: str, prompt: str, check, on_fail=None, tools: str | None = None,
             session: str | None = None, info: dict | None = None) -> bool:
    """Run one agent job until `check()` passes, at most CONFIG['max_attempts'] times.

    check(res) -> (passed, feedback): no AI, decides whether the result is kept;
                `res` is the agent's reply (its final answer is res['result']).
    on_fail  -> optional cleanup when every attempt failed.
    tools    -> the agent's allowed tools (default: read-only, CONFIG['analyse_tools']).
    session  -> continue this earlier agent conversation instead of starting a new one.
    info     -> optional dict, filled with what happened: session, answer (the
                agent's last final answer), attempts, passed, cost_usd, duration_s.
    Retries resume the same agent session and send it the check's output.
    After the last failure the job is written to needs_human.md and the
    pipeline moves on. Nothing is committed automatically."""
    info = {} if info is None else info
    info.update(session=session, answer="", attempts=0, passed=False, cost_usd=0.0)
    t0, feedback = time.monotonic(), ""
    for attempt in range(1, CONFIG["max_attempts"] + 1):
        text = prompt if attempt == 1 else (
            "The check failed. Fix your output (not the check) so it passes.\n\n"
            f"## Check output\n```\n{feedback[-6000:]}\n```")
        res = call_agent(text, session, step, attempt, tools)
        session = res.get("session_id") or session
        info.update(session=session, answer=str(res.get("result", "")), attempts=attempt)
        info["cost_usd"] += res.get("total_cost_usd") or 0
        passed, feedback = check(res)
        log({"phase": "check", "step": step, "attempt": attempt, "passed": passed,
             "output_tail": feedback[-1500:]})
        print(f"  [{step}] attempt {attempt}: {'PASS' if passed else 'fail'}")
        if passed:
            info.update(passed=True, duration_s=round(time.monotonic() - t0))
            return True
    info.update(duration_s=round(time.monotonic() - t0), last_check=feedback[-3000:])
    if on_fail:
        on_fail()
    CONFIG["needs_human"].parent.mkdir(parents=True, exist_ok=True)
    with CONFIG["needs_human"].open("a", encoding="utf-8") as f:
        f.write(f"\n## {step} ({now()})\nSession `{session}`. Last check output:\n"
                f"```\n{feedback[-3000:]}\n```\n")
    return False
