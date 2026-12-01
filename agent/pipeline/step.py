"""The core cycle every phase uses: agent -> check -> retry with feedback -> commit or give up."""
from __future__ import annotations


from .agent_call import call_agent
from .config import CONFIG
from .util import commit, log, now, prompt_file, revert_translated


def run_step(step: str, prompt: str, check, commit_paths: list[str] | None = None) -> bool:
    """The core cycle: agent -> check -> retry with feedback -> commit or give up.
    `check()` returns (passed, feedback_text)."""
    session = None
    feedback = ""
    for attempt in range(1, CONFIG["max_attempts"] + 1):
        if attempt == 1:
            text = prompt
        else:
            text = (prompt_file("fixer") + "\n\n## Check output\n```\n"
                    + feedback[-6000:] + "\n```")
        res = call_agent(text, session, step, attempt)
        session = res.get("session_id") or session
        passed, feedback = check()
        log({"phase": "check", "step": step, "attempt": attempt, "passed": passed,
             "output_tail": feedback[-1500:]})
        print(f"  [{step}] attempt {attempt}: {'PASS' if passed else 'fail'}")
        if passed:
            commit(f"agent: {step} (attempt {attempt})", commit_paths)
            return True
    revert_translated()
    with CONFIG["needs_human"].open("a", encoding="utf-8") as f:
        f.write(f"\n## {step} ({now()})\nSession `{session}`. Last check output:\n"
                f"```\n{feedback[-3000:]}\n```\n")
    return False
