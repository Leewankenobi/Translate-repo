"""The cycle every agent job goes through: agent -> check -> retry with the error -> done or give up."""
from __future__ import annotations

from .agent_call import call_agent
from .config import CONFIG
from .util import log, now


def run_step(step: str, prompt: str, check, on_fail=None) -> bool:
    """Run one agent job until `check()` passes, at most CONFIG['max_attempts'] times.

    check(res) -> (passed, feedback): no AI, decides whether the result is kept;
                `res` is the agent's reply (its final answer is res['result']).
    on_fail  -> optional cleanup when every attempt failed.
    Retries resume the same agent session and send it the check's output.
    After the last failure the job is written to needs_human.md and the
    pipeline moves on. Nothing is committed automatically."""
    session, feedback = None, ""
    for attempt in range(1, CONFIG["max_attempts"] + 1):
        text = prompt if attempt == 1 else (
            "The check failed. Fix your output (not the check) so it passes.\n\n"
            f"## Check output\n```\n{feedback[-6000:]}\n```")
        res = call_agent(text, session, step, attempt)
        session = res.get("session_id") or session
        passed, feedback = check(res)
        log({"phase": "check", "step": step, "attempt": attempt, "passed": passed,
             "output_tail": feedback[-1500:]})
        print(f"  [{step}] attempt {attempt}: {'PASS' if passed else 'fail'}")
        if passed:
            return True
    if on_fail:
        on_fail()
    CONFIG["needs_human"].parent.mkdir(parents=True, exist_ok=True)
    with CONFIG["needs_human"].open("a", encoding="utf-8") as f:
        f.write(f"\n## {step} ({now()})\nSession `{session}`. Last check output:\n"
                f"```\n{feedback[-3000:]}\n```\n")
    return False
