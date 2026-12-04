"""test setup: an agent works out how to run the ORIGINAL project's tests, once.

It writes CONFIG['source_tests'] (see sandbox.py for the format) and adds
"test_reports" (where the target's test tool writes JUnit XML) to
translated/build.json. The pipeline then runs tests of any language the same way:
shell commands from these files, results read as JUnit XML.

Check (no AI): in a throwaway copy, every original test passes with these
commands, every reported test is a test in the graph, every package with tests is
covered, running one package or one test works (and runs only that), header_pattern
matches each test file, and a test file broken on purpose shows its error (naming the
file) on the commands' output (for run_package, within the part an agent is sent).
"""
from __future__ import annotations

import json
import re
from collections import defaultdict

from .. import junit
from ..config import CONFIG
from ..graphs import load_graph
from ..sandbox import FEEDBACK_CHARS, Sandbox, settings
from ..step import run_step
from ..util import context, prompt_file
from .build_setup import build_commands


def test_nodes(g: dict) -> list[dict]:
    return [n for n in g["nodes"] if n.get("test") and n["kind"] != "package"]


def ids_by_short_name(g: dict) -> dict[str, list[str]]:
    out = defaultdict(list)
    for n in test_nodes(g):
        out[n["id"].rsplit(".", 1)[-1]].append(n["id"])
    return out


def test_files(g: dict) -> dict[str, set[str]]:
    """package -> its test files (paths relative to the original), from the graph."""
    out = defaultdict(set)
    for n in test_nodes(g):
        out[n["package"]].add(n["file"])
    return out


def baseline(g: dict, cfg: dict | None = None) -> tuple[dict[str, str], str]:
    """Run every original test once: {test id: outcome}, plus the raw output."""
    with Sandbox(cfg) as sb:
        cases, code, out = sb.run("run_all")
    by_id = junit.match_ids(cases, ids_by_short_name(g))
    res = {i: junit.outcome(cs) for i, cs in by_id.items()}
    unmatched = [c.name for c in cases if not any(c in cs for cs in by_id.values())]
    if unmatched:
        res["__unmatched__"] = ", ".join(sorted(set(unmatched))[:40])
    return res, out


def check_setup(_res) -> tuple[bool, str]:
    p = CONFIG["source_tests"]
    if not p.exists():
        return False, f"{p} does not exist."
    try:
        cfg = json.loads(p.read_text(encoding="utf-8"))
    except json.JSONDecodeError as e:
        return False, f"{p} is not valid JSON: {e}"
    bad = [k for k in ("run_all", "run_package", "run_one", "header_pattern")
           if not isinstance(cfg.get(k), str) or not cfg[k].strip()]
    if bad:
        return False, f"{p} needs non-empty strings for: {', '.join(bad)}"
    g = load_graph()
    problems = []
    try:
        pat = re.compile(cfg["header_pattern"], re.M)
    except re.error as e:
        return False, f"header_pattern is not a valid (Python) regex: {e}"
    files = test_files(g)
    for pkg, fs in files.items():
        for f in fs:
            text = (CONFIG["original"] / f).read_text(encoding="utf-8", errors="replace")
            if not pat.search(text):
                problems.append(f"header_pattern does not match {f}")
    b, _ = build_commands()
    if not b or not isinstance(b.get("test_reports"), str) or not b["test_reports"].strip():
        problems.append("translated/build.json needs a non-empty \"test_reports\" "
                        "(glob, relative to translated/, of the JUnit XML files the test command writes)")
    try:
        res, out = baseline(g, cfg)
    except RuntimeError as e:
        return False, "\n".join(problems + [str(e)])
    if "__unmatched__" in res:
        problems.append("reported tests that are not tests in the graph: " + res.pop("__unmatched__"))
    if not res:
        problems.append("run_all wrote no test results to $REPORT. Output:\n" + out[-3000:])
    failing = [i for i, o in res.items() if o not in ("passed", "skipped")]
    if failing:
        problems.append("these original tests did not pass: " + ", ".join(failing)
                        + "\nOutput:\n" + out[-3000:])
    for pkg in files:
        if not any(i.startswith(pkg + ".") for i in res):
            problems.append(f"no results for package {pkg} (it has test files)")
    if res and not failing:
        one = sorted(res)[0]
        with Sandbox(cfg) as sb:
            cases, code, out1 = sb.run("run_one", test=one.rsplit(".", 1)[-1],
                                       package=one.rsplit(".", 1)[0])
        got = junit.match_ids(cases, ids_by_short_name(g))
        if junit.outcome(got.get(one, [])) != "passed":
            problems.append(f"run_one with TEST={one.rsplit('.', 1)[-1]} PACKAGE="
                            f"{one.rsplit('.', 1)[0]} did not report that test as passed. "
                            f"Output:\n{out1[-2000:]}")
        elif len(got) > 1:
            problems.append(f"run_one ran more than the one test: {', '.join(sorted(got))}")
        pkg = one.rsplit(".", 1)[0]
        with Sandbox(cfg) as sb:
            cases, code, out2 = sb.run("run_package", package=pkg)
        got = junit.match_ids(cases, ids_by_short_name(g))
        want = sorted(i for i in res if i.startswith(pkg + "."))
        missing = [i for i in want if junit.outcome(got.get(i, [])) not in ("passed", "skipped")]
        other = sorted(i for i in got if not i.startswith(pkg + "."))
        if missing:
            problems.append(f"run_package with PACKAGE={pkg} did not report these tests of it as "
                            f"passed: {', '.join(missing)}. Output:\n{out2[:2000]}")
        if other:
            problems.append(f"run_package with PACKAGE={pkg} also ran tests of other packages "
                            f"(it must run only that package): {', '.join(other[:20])}")
        problems += check_errors_visible(g, cfg, one)
    return not problems, "\n\n".join(problems)


BROKEN_LINE = "\n)( this line breaks the test file on purpose (test setup check) )(\n"


def check_errors_visible(g: dict, cfg: dict, one: str) -> list[str]:
    """When a test file does not build or load, its error must appear on the commands'
    own output: that is all an agent without tools sees to fix its files. Break the
    file of test `one` on purpose (a line that is not code in any language) and look
    for the file's name in the output of run_all, run_package and run_one. For
    run_package (what the back-translator is shown) it must be within the first
    FEEDBACK_CHARS characters, the part that is sent."""
    f = {n["id"]: n for n in g["nodes"]}[one]["file"]
    name = f.rsplit("/", 1)[-1]
    problems = []
    for kind in ("run_all", "run_package", "run_one"):
        with Sandbox(cfg) as sb:
            p = sb.project / f
            p.write_text(p.read_text(encoding="utf-8", errors="replace") + BROKEN_LINE,
                         encoding="utf-8")
            _, _, out = sb.run(kind, test=one.rsplit(".", 1)[-1], package=one.rsplit(".", 1)[0])
        if name not in out:
            problems.append(
                f"With {f} broken on purpose (a line that is not code at its end), the output "
                f"of {kind} does not name {name}, so the error is hidden. The commands must "
                "print what the test tool prints. If you save that output to a file for a "
                "converter, print the file too (e.g. with cat); a pipe through tee does not "
                f"print it. Output was:\n{out[-1500:] or '(empty)'}")
        elif kind == "run_package" and name not in out[:FEEDBACK_CHARS]:
            problems.append(
                f"With {f} broken on purpose, run_package names {name} only after the first "
                f"{FEEDBACK_CHARS} characters of its output, the part an agent is sent. Make "
                "the command quieter (e.g. the tool's quiet option) so errors come early. "
                f"Output starts:\n{out[:1500]}")
    return problems


def ensure_test_setup() -> bool:
    if settings() is not None and check_setup(None)[0]:
        return True
    print(f"  agent works out how to run the original tests ({CONFIG['source_tests']})")
    g = load_graph()
    listing = "\n".join(f"- `{p}`: " + ", ".join(sorted(fs)) for p, fs in sorted(test_files(g).items()))
    prompt = prompt_file("test_setup") + "\n\n" + context(
        original_project=f"`{CONFIG['original']}`",
        settings_file=f"`{CONFIG['source_tests']}`",
        test_files_by_package=listing,
        target_build_file=f"`{CONFIG['translated'] / 'build.json'}`",
    )
    if run_step("test setup", prompt, check_setup, tools=CONFIG["tests_tools"]):
        return True
    print(f"    test setup failed; see {CONFIG['needs_human']}.")
    return False
