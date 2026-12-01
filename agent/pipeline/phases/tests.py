"""tests: one agent call per Go test file ports the tests (disabled until ready)."""
from __future__ import annotations

from collections import defaultdict
from pathlib import Path

from ..config import CONFIG
from ..graphs import decl_nodes, load_graph
from ..java_target import gradle, test_results
from ..step import run_step
from ..util import changed_files, context, load_state, prompt_file, read_optional, save_state


def cmd_tests(_args) -> None:
    g, state = load_graph(), load_state()
    instructions = prompt_file("tests")
    by_file = defaultdict(list)
    for n in decl_nodes(g, test=True):
        by_file[n["file"]].append(n)
    for f in sorted(by_file):
        if f in state["tests_done"]:
            continue
        go_ids = [n["id"] for n in by_file[f]]
        prompt = instructions + "\n\n" + context(
            go_test_file=f,
            conventions=read_optional(CONFIG["conventions"]),
            test_ids_to_mark_pending="\n".join(go_ids),
            go_source=f"```go\n{(CONFIG['original'] / f).read_text(encoding='utf-8')}\n```",
        )

        def check(f=f):
            ok, out = gradle("compileTestJava")
            if not ok:
                return False, "Test compilation failed:\n" + out
            new = [p for p in changed_files(CONFIG["translated"] / "src/test")
                   if p.endswith(".java")]
            if not new:
                return False, "No new or changed test files under translated/src/test."
            state["test_files"][f] = sorted(new)  # used later by backcheck
            classes = {Path(p).stem for p in new}
            gradle("test", "-PrunDisabled")  # run even @Disabled tests, against stubs
            passing_on_stubs = [k for k, v in test_results().items()
                                if v == "pass" and k.split(".")[-2] in classes]
            if passing_on_stubs:
                return False, ("These tests PASS against the stubs, so they test nothing "
                               "yet. Make them assert real behaviour:\n"
                               + "\n".join(passing_on_stubs))
            return True, ""

        print(f"tests: {f}")
        if run_step(f"tests {f}", prompt, check):
            state["tests_done"].append(f)
        else:
            state["needs_human"].append(f"tests {f}")
        save_state(state)
