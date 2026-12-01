"""backcheck: blind back-translation of ported tests on another model."""
from __future__ import annotations

import json
import os
import re
import shutil
import subprocess
from pathlib import Path

from ..agent_call import call_agent_isolated
from ..config import CONFIG
from ..go_frontend import GO_ASSERT, GO_TEST_FUNC, stage_original
from ..util import context, load_state, now, prompt_file, save_state


def cmd_backcheck(_args) -> None:
    """Blind back-translation: a fresh agent on another model sees only the
    ported Java test and writes it back as Go. That Go test must pass against
    the ORIGINAL project, and its shape is compared with the original test.
    Results are recorded, not auto-fixed: disagreements go to needs_human.md."""
    state = load_state()
    provider = CONFIG["backcheck_provider"]
    instructions = prompt_file("backtranslate")
    for go_file, java_files in sorted(state["test_files"].items()):
        if go_file in state["backcheck"]:
            continue
        original_src = (CONFIG["original"] / go_file).read_text(encoding="utf-8")
        go_pkg = re.search(r"^package (\w+)", original_src, re.M).group(1)
        files = {Path(p).name: Path(p).read_text(encoding="utf-8") for p in java_files}
        prompt = instructions + "\n\n" + context(
            go_package=go_pkg,
            java_test_files="\n".join(files),
            output_file="back_test.go",
        )
        print(f"backcheck ({provider}): {go_file}")
        res, after = call_agent_isolated(prompt, files, f"backcheck {go_file}", provider)
        back = after.get("back_test.go")
        verdict = {"provider": provider, "session_id": res.get("session_id")}
        if back is None:
            verdict.update(passed=False, reason="agent wrote no back_test.go")
        else:
            # Run the back-translated test in place of the original test file.
            gopath, dest = stage_original()
            try:
                (dest / go_file).write_text(back, encoding="utf-8")
                pkg_dir = "./" + (Path(go_file).parent.as_posix() or ".")
                env = {**os.environ, "GOPATH": str(gopath), "GO111MODULE": "off"}
                r = subprocess.run(["go", "test", "-vet=off", pkg_dir], cwd=dest, env=env,
                                   capture_output=True, text=True, encoding="utf-8",
                                   errors="replace")
            finally:
                shutil.rmtree(gopath, ignore_errors=True)
            orig_tests = set(GO_TEST_FUNC.findall(original_src))
            back_tests = set(GO_TEST_FUNC.findall(back))
            verdict.update(
                passed=r.returncode == 0,
                go_test_output=(r.stdout + r.stderr)[-2000:],
                tests_missing=sorted(orig_tests - back_tests),
                tests_extra=sorted(back_tests - orig_tests),
                asserts_original=len(GO_ASSERT.findall(original_src)),
                asserts_back=len(GO_ASSERT.findall(back)),
            )
        state["backcheck"][go_file] = verdict
        flagged = (not verdict["passed"] or verdict.get("tests_missing")
                   or verdict.get("asserts_back", 0) < 0.8 * verdict.get("asserts_original", 0))
        print(f"  {'FLAG' if flagged else 'ok'}: "
              f"{ {k: v for k, v in verdict.items() if k != 'go_test_output'} }")
        if flagged:
            with CONFIG["needs_human"].open("a", encoding="utf-8") as fh:
                fh.write(f"\n## backcheck {go_file} ({now()})\n```json\n"
                         f"{json.dumps(verdict, indent=2)}\n```\n")
        save_state(state)
