"""The cycle every agent job goes through: agent -> check -> retry with the error -> done or give up."""
from __future__ import annotations

import re
import time

from .agent_call import call_agent
from .config import CONFIG
from .util import FILE_LOCK, log, now


class GiveUp(Exception):
    """Raised by a check when the agent says, with reasons, that no correct output
    exists for this job (for example: the code already matches the original). Asking
    again cannot help, so run_step stops at once; unlike PipelineFault this is no fault
    of the pipeline, and the message is kept as the check output."""


class PipelineFault(Exception):
    """Raised by a check when the fault is the pipeline's, not the agent's: for example,
    the check cannot see why the agent's output failed. Retrying cannot help, so
    run_step stops at once."""


def clear_needs_human(step: str) -> None:
    """Take a job's old entries off needs_human.md once it has succeeded: the file is
    a to-do list for a person, and solved problems do not belong on it (every attempt
    stays in the log). Entries are sections headed `## <step> (<time>)`."""
    p = CONFIG["needs_human"]
    with FILE_LOCK:
        if not p.exists():
            return
        text = p.read_text(encoding="utf-8")
        parts = re.split(r"(?m)^(?=## )", text)
        keep = [s for s in parts if not s.startswith(f"## {step} (")]
        if len(keep) != len(parts):
            p.write_text("".join(keep), encoding="utf-8")


def run_step(step: str, prompt: str, check, on_fail=None, tools: str | None = None,
             session: str | None = None, info: dict | None = None,
             provider: str = "claude", max_attempts: int | None = None,
             model: str | None = None, retry_model: str | None = None) -> bool:
    """Run one agent job until `check()` passes, at most CONFIG['max_attempts'] times.

    check(res) -> (passed, feedback): no AI, decides whether the result is kept;
                `res` is the agent's reply (its final answer is res['result']).
                A failed check must say why (non-empty feedback): the agent can
                only fix what it is told. A check may raise PipelineFault.
    on_fail  -> optional cleanup when every attempt failed.
    tools    -> the agent's allowed tools (default: read-only, CONFIG['analyse_tools']).
    session  -> continue this earlier agent conversation instead of starting a new one.
    info     -> optional dict, filled with what happened: session, answer (the
                agent's last final answer), attempts, passed, cost_usd, duration_s.
    provider -> "claude" or another provider in CONFIG['providers'] (DeepSeek).
    max_attempts -> default CONFIG['max_attempts'].
    model / retry_model -> Claude model for the first attempt / for retries
                (default CONFIG['model']; a retry continues the same conversation).
    Retries resume the same agent session and send it the check's output.
    After the last failure the job is written to needs_human.md and the
    pipeline moves on; when it later passes, its old entries are taken off. A failed check with empty feedback, or a PipelineFault,
    stops at once and is written to needs_human.md as a pipeline fault (info
    gets "fault"). Nothing is committed automatically."""
    info = {} if info is None else info
    info.update(session=session, answer="", attempts=0, passed=False, cost_usd=0.0)
    t0, feedback, fault, gave_up = time.monotonic(), "", "", False
    for attempt in range(1, (max_attempts or CONFIG["max_attempts"]) + 1):
        text = prompt if attempt == 1 else (
            "The check failed. Fix your output (not the check) so it passes.\n\n"
            f"## Check output\n```\n{feedback[-6000:]}\n```")
        res = call_agent(text, session, step, attempt, tools, provider,
                         model=(retry_model or model) if attempt > 1 else model)
        info["model"] = (retry_model or model) if attempt > 1 else model
        session = res.get("session_id") or session
        info.update(session=session, answer=str(res.get("result", "")), attempts=attempt)
        info["cost_usd"] += res.get("call_cost_usd") or 0
        try:
            passed, feedback = check(res)
        except PipelineFault as e:
            passed, feedback, fault = False, "", str(e)
        except GiveUp as e:
            passed, feedback, gave_up = False, str(e), True
        if not passed and not fault and not feedback.strip():
            fault = "the check failed without saying why (empty check output)"
        log({"phase": "check", "step": step, "attempt": attempt, "passed": passed,
             "output_tail": (fault or feedback)[-1500:]})
        print(f"  [{step}] attempt {attempt}: {'PASS' if passed else 'fail'}"
              + (f" (pipeline fault: {fault})" if fault else ""))
        if passed:
            info.update(passed=True, duration_s=round(time.monotonic() - t0))
            clear_needs_human(step)
            return True
        if fault or gave_up:
            break
    info.update(duration_s=round(time.monotonic() - t0), last_check=(fault or feedback)[-3000:])
    if fault:
        info["fault"] = fault
    if on_fail:
        on_fail()
    kind = "Pipeline fault (fix the pipeline, not the agent's output)" if fault else "Last check output"
    CONFIG["needs_human"].parent.mkdir(parents=True, exist_ok=True)
    with FILE_LOCK, CONFIG["needs_human"].open("a", encoding="utf-8") as f:
        f.write(f"\n## {step} ({now()})\nSession `{session}`. {kind}:\n"
                f"```\n{(fault or feedback)[-3000:]}\n```\n")
    return False
