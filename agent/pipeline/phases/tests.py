"""tests: translate the original tests to the target language and check that they are
good tests, package by package in the graph's order.

0. test setup (phases/test_setup.py), once: how to run the original tests.
   Baseline: run them; only tests that pass on the original are used.
Per package:
1. Forward translator (Claude, tools): original tests -> target tests, each test
   marked once as `<comment> go: <id>`. Free checks: the target tests compile,
   every test of the package is marked exactly once, the skeleton is unchanged,
   and every target test stops at a stub (its failure text contains "TODO:").
2. Back-translator (DeepSeek, envelope: no tools, never sees the original tests):
   target tests -> source tests, which replace the package's test files in a
   throwaway copy of the original. It sees the real declarations of the package
   and the packages it imports (non-test code only), and fixes its own compile
   errors from the output of running only that package's tests.
3. Real code: each back-translated test must pass on the unchanged original.
4. Mutation, on a random sample (CONFIG['sample_fraction'], new seed each run;
   CONFIG['parallel_tests'] sampled tests at a time, each in its own sandboxes):
   the mutator (DeepSeek, envelope) is shown the code the test reaches (through
   the test's own helpers) and suggests breaks aimed at it, only inside the
   bodies, constants and variables shown (checked by code; bad ones go back to
   it); breaks the original test catches are kept; the back-translated test must catch
   them too (a timeout counts as caught).
5. Failures: translate back once more; still failing -> repair agent (Claude,
   envelope) fixes the target test, which goes through 1-4 again; after
   CONFIG['repair_rounds'] rounds -> needs_human.md.
Report: agent/reports/tests_report.md. Work files (back translations, sandboxes'
results, state) in build/tests/. original/ and the skeleton are never changed.
"""
from __future__ import annotations

import hashlib
import json
import math
import random
import re
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from .. import junit
from ..agent_call import call_agent
from ..config import CONFIG
from ..graphs import load_graph
from ..report import append_section, diff
from ..sandbox import FEEDBACK_CHARS, Sandbox, settings
from ..step import PipelineFault, clear_needs_human, run_step
from ..util import context, log, now, prompt_file, shell
from .build_setup import build_commands
from .skeleton import MARKER, conventions_text, package_order, source_files
from .test_setup import baseline, ensure_test_setup, ids_by_short_name, test_files

FILE_BLOCK = re.compile(r"^=== FILE: (.+?) ===\n(.*?)^=== END FILE ===", re.M | re.S)
TODO_ID = None  # compiled in cmd_tests from CONFIG["todo_text"]


# ------------------------------------------------------------------ helpers --
def short(test_id: str) -> str:
    return test_id.rsplit(".", 1)[-1]


def node_code(n: dict) -> str:
    lines = (CONFIG["original"] / n["file"]).read_text(encoding="utf-8", errors="replace").splitlines()
    return "\n".join(lines[n["line"] - 1:n["end_line"]])


def file_blocks(text: str) -> dict[str, str]:
    return {m.group(1).strip(): m.group(2) for m in FILE_BLOCK.finditer(text)}


def render_files(files: dict) -> str:
    return "\n\n".join(f"=== FILE: {k} ===\n{v.rstrip()}\n=== END FILE ===" for k, v in files.items())


def json_block(text: str):
    m = re.search(r"```(?:json)?\s*\n(.*?)```", text, re.S)
    try:
        return json.loads(m.group(1) if m else text)
    except (json.JSONDecodeError, TypeError):
        return None


def rel(p: Path) -> str:
    return p.relative_to(CONFIG["translated"]).as_posix()


class Target:
    """The target project: skeleton files (never to change) and test files."""

    def __init__(self, g: dict):
        non_test = {n["id"] for n in g["nodes"] if not n.get("test")}
        self.skeleton = {}
        for f in source_files():
            text = f.read_text(encoding="utf-8", errors="replace")
            if any(i in non_test for i in MARKER.findall(text)):
                self.skeleton[f] = f.read_bytes()

    def changed_skeleton(self) -> list[str]:
        """Skeleton files that differ from the start; they are put back."""
        bad = []
        for f, data in self.skeleton.items():
            if not f.exists() or f.read_bytes() != data:
                bad.append(rel(f))
                f.write_bytes(data)
        return bad

    def test_files(self) -> list[Path]:
        return [f for f in source_files() if f not in self.skeleton]

    def files_with(self, ids) -> dict[str, str]:
        ids = set(ids)
        out = {}
        for f in self.test_files():
            text = f.read_text(encoding="utf-8", errors="replace")
            if ids & set(MARKER.findall(text)):
                out[rel(f)] = text
        return out

    def skeleton_files_with(self, ids, limit: int = 8) -> dict[str, str]:
        ids, out = set(ids), {}
        for f in self.skeleton:
            text = f.read_text(encoding="utf-8", errors="replace")
            if ids & set(MARKER.findall(text)):
                out[rel(f)] = text
            if len(out) >= limit:
                break
        return out


def run_target_tests() -> tuple[list[junit.Case], str]:
    b, problem = build_commands()
    if not b:
        return [], problem
    pattern = b.get("test_reports", "")
    for old in Path(CONFIG["translated"]).glob(pattern) if pattern else []:
        old.unlink(missing_ok=True)
    code, out = shell(b["test"], CONFIG["translated"], timeout=1800)
    return (junit.read_glob(CONFIG["translated"], pattern) if pattern else []), out


# -------------------------------------------------------- 1. free checks --
def target_checks(tgt: Target, ids: list[str], info: dict) -> tuple[bool, str]:
    """Free checks of the target tests (all packages written so far)."""
    problems = []
    undone = tgt.changed_skeleton()
    if undone:
        problems.append("These skeleton files were changed; the changes were undone (write only "
                        "test files): " + ", ".join(undone))
    seen = defaultdict(int)
    for f in tgt.test_files():
        for i in MARKER.findall(f.read_text(encoding="utf-8", errors="replace")):
            seen[i] += 1
    miss = [i for i in ids if seen[i] == 0]
    twice = [i for i in ids if seen[i] > 1]
    if miss:
        problems.append(f"tests without a `{CONFIG['marker']} <id>` marker: " + ", ".join(miss))
    if twice:
        problems.append("tests marked more than once: " + ", ".join(twice))
    cases, out = run_target_tests()
    if not cases:
        problems.append("the test command wrote no test results (does it compile?):\n" + out[-4000:])
    broken, passing, todo = [], [], {}
    for c in cases:
        name = f"{c.classname}.{c.name}"
        if c.status == "failed":
            m = TODO_ID.search(c.text)
            if m:
                todo[name] = m.group(1)
            else:
                broken.append(f"- {name}: {c.text[:400]}")
        elif c.status == "passed":
            passing.append(name)
    if broken:
        problems.append(f"These tests fail without reaching a stub (no `{CONFIG['todo_text']}` in "
                        "their failure), so the test itself is broken or does not call the "
                        "code:\n" + "\n".join(broken[:40]))
    info.update(target_cases=len(cases), target_passing=passing, first_todo=todo)
    return not problems, "\n\n".join(problems)


# ------------------------------------------------------- 2. back translation --
def back_run(back: dict, pkg: str, files: set[str], ids: list[str], g: dict,
             edit: dict | None = None, test: str = "") -> tuple[dict, str]:
    """Back-translated tests of `pkg` in a fresh copy (optionally with one break):
    {id: (outcome, text)}, output. Runs only `pkg`'s tests (run_package), or only
    `test` (run_one), so the output is about these files and nothing else."""
    with Sandbox() as sb:
        sb.remove(files)
        sb.write(back)
        if edit and not sb.edit(edit["file"], edit["find"], edit["replace"]):
            return {}, "break could not be applied"
        cases, code, out = (sb.run("run_one", test=short(test), package=pkg) if test
                            else sb.run("run_package", package=pkg))
    got = junit.match_ids(cases, ids_by_short_name(g))
    res = {i: (junit.outcome(got.get(i, [])), "\n".join(c.text for c in got.get(i, []))[:2000])
           for i in ids}
    if code is None and test:   # timed out: a hang counts as a failing test
        res[test] = ("failed", "timed out")
    # Test tools often put build errors into the report as a failed entry that is
    # not a test (and not on the command's output): pass those on too.
    matched = {id(c) for cs in got.values() for c in cs}
    extra = [f"[{c.classname} {c.name}]\n{c.text}" for c in cases
             if c.status == "failed" and id(c) not in matched and c.text]
    if extra:
        out = out + "\n\nFailures in the test report that are not tests:\n" + "\n\n".join(extra)
    return res, out


def package_interface(pkg: str, g: dict) -> str:
    """The real declarations of `pkg` and of the project packages it imports, for the
    back-translator: functions and methods as their signatures, types, constants and
    variables as their declaration code, and each package's imports from outside the
    project (`external_imports`, e.g. a third-party errors library). Never test code,
    so it says nothing about the original tests. Only the graph's common format is
    used (any language)."""
    imports = sorted(e["to"][len("pkg:"):] for e in g["edges"]
                     if e["from"] == f"pkg:{pkg}" and e["kind"] == "imports"
                     and e["to"].startswith("pkg:"))
    parts = []
    for p in [pkg] + [i for i in imports if i != pkg]:
        nodes = sorted((n for n in g["nodes"] if n["package"] == p and not n.get("test")
                        and n["kind"] != "package" and "line" in n),
                       key=lambda n: (n["file"], n["line"]))
        if not nodes:
            continue
        path = f"{g['project']}/{p}" if g.get("project") else p
        lines = [f"### package `{p}` (import path `{path}`)"]
        ext = next((n.get("external_imports") for n in g["nodes"]
                    if n["kind"] == "package" and n["package"] == p), None)
        if ext:
            lines.append("Imports from outside the project (use these libraries): "
                         + ", ".join(f"`{x}`" for x in ext))
        for n in nodes:
            if n["kind"] in ("func", "method"):
                sig = n.get("signature") or node_code(n).splitlines()[0].strip()
                lines.append(f"- `{n['id']}`: `{sig}`")
            else:
                lines.append(f"```\n{node_code(n)}\n```")
        parts.append("\n".join(lines))
    return "\n\n".join(parts)


def back_translate(pkg: str, ids: list[str], files: set[str], tgt: Target, g: dict,
                   cfg: dict, info: dict) -> dict | None:
    """DeepSeek writes the target tests back in the source language; it fixes its
    own compile errors. Returns {file: text} or None."""
    pat = re.compile(cfg["header_pattern"], re.M)
    headers = []
    for f in sorted(files):
        m = pat.search((CONFIG["original"] / f).read_text(encoding="utf-8", errors="replace"))
        headers.append(f"- `{f}`: `{m.group(0).strip() if m else ''}`")
    prompt = prompt_file("tests_back") + "\n\n" + context(
        files_to_write="\n".join(headers),
        tests_to_keep=", ".join(f"`{short(i)}` ({i})" for i in ids),
        conventions=conventions_text(),
        real_declarations=package_interface(pkg, g),
        target_tests=render_files(tgt.files_with(ids)),
    )
    state = {}

    def check(res):
        files_out = file_blocks(str(res.get("result", "")))
        state["files"] = files_out
        unknown = [f for f in files_out if f not in files]
        if not files_out:
            return False, "No `=== FILE: <path> ===` ... `=== END FILE ===` blocks found."
        if unknown:
            return False, ("Write only these files: " + ", ".join(sorted(files))
                           + ". Unknown: " + ", ".join(unknown))
        result, out = back_run(files_out, pkg, files, ids, g)
        state["result"] = result
        if all(o == "missing" for o, _ in result.values()):
            if not out.strip():
                raise PipelineFault("the back-translated tests did not build or run, and the "
                                    "test command printed nothing to say why (see the output "
                                    f"rule in sandbox.py; commands in {CONFIG['source_tests']})")
            # the start: build tools print the first (most useful) errors first
            return False, ("The tests did not build or run. Fix your files. Output:\n"
                           + out[:FEEDBACK_CHARS])
        return True, ""

    ok = run_step(f"tests back {pkg}", prompt, check, tools="", info=info,
                  provider=CONFIG["agents"]["back"], max_attempts=1 + CONFIG["back_fix_tries"])
    if not ok:
        return None
    info["result"] = state["result"]
    return state["files"]


# ---------------------------------------------------------------- 4. mutation --
def code_used(test_id: str, g: dict, max_lines: int = 600,
              depth: int = 4) -> tuple[str, dict[str, list[tuple[int, int]]]]:
    """The original code a test uses, as `file:line-line` blocks (at most max_lines
    lines), and where breaks may go in it.

    Walk: graph edges from the test, up to `depth` steps into non-test code. Test
    code (helpers such as parseSource) is walked through without costing a step and
    never shown: many tests reach the code only through their helpers.
    Order: what the test uses itself first; then code that uses what the test uses
    (e.g. the AST type it checks), rare things counting more than common ones; then
    nearer code; functions, methods, constants and variables before types.
    Where breaks may go, {file: [(first line, last line)]}: the bodies of the
    functions and methods shown (`body_line`..`body_end_line` from the frontend;
    without it, the declaration minus its first line), and the constants and
    variables shown. Never types or signatures: changing those mostly stops the
    build instead of changing what the code does. Only the graph's common format
    is used, so this works for any source language."""
    by_id = {n["id"]: n for n in g["nodes"]}
    out_edges = defaultdict(list)
    for e in g["edges"]:
        out_edges[e["from"]].append(e["to"])
    found, frontier, visited = [], [test_id], {test_id}
    for step in range(1, depth + 1):
        nxt, queue = [], list(frontier)
        while queue:
            for t in out_edges[queue.pop(0)]:
                if t not in by_id or t in visited:
                    continue
                visited.add(t)
                if by_id[t].get("test"):
                    queue.append(t)          # test code: walk through it, same step
                else:
                    found.append((step, t))
                    nxt.append(t)
        frontier = nxt
    users = defaultdict(int)                 # how many non-test nodes use each node
    for f, ts in out_edges.items():
        if f in by_id and not by_id[f].get("test"):
            for t in set(ts):
                users[t] += 1
    direct = {t for t in out_edges[test_id] if t in by_id and not by_id[t].get("test")}

    def relevance(i):
        return sum(1 / users[t] for t in direct & set(out_edges[i]) if users[t])

    rank = {"func": 0, "method": 0, "const": 1, "var": 1}
    found.sort(key=lambda x: (x[0] > 1, -relevance(x[1]), x[0], rank.get(by_id[x[1]]["kind"], 2)))
    parts, total, editable = [], 0, defaultdict(list)
    for _, i in found:
        n = by_id[i]
        if n["kind"] == "package" or "line" not in n:
            continue
        code = node_code(n)
        k = code.count("\n") + 1
        if total + k > max_lines:
            continue
        total += k
        parts.append(f"`{n['file']}` lines {n['line']}-{n['end_line']} ({i}):\n```\n{code}\n```")
        if n["kind"] in ("func", "method"):
            if n.get("body_line"):
                editable[n["file"]].append((n["body_line"], n["body_end_line"]))
            elif n["end_line"] == n["line"]:
                editable[n["file"]].append((n["line"], n["line"]))
            else:
                editable[n["file"]].append((n["line"] + 1, n["end_line"]))
        elif n["kind"] in ("const", "var"):
            editable[n["file"]].append((n["line"], n["end_line"]))
    return "\n\n".join(parts), dict(editable)


def break_problem(b: dict, editable: dict[str, list[tuple[int, int]]]) -> str:
    """Why a suggested break may not be used ("" if it may): it must be in a file of
    the code shown (never a test file), its text must occur exactly once there (so we
    know where it is), and it must lie inside a body, constant or variable shown."""
    f = b["file"]
    if f not in editable:
        return (f"`{f}` is not one of the code files shown; only the code under "
                "\"Code it uses\" may change, never the test")
    text = (CONFIG["original"] / f).read_text(encoding="utf-8", errors="replace")
    n = text.count(b["find"]) if b["find"] else 0
    if n != 1:
        return f"`find` occurs {n} times in `{f}`; copy it exactly, so that it occurs once"
    if b["find"] == b["replace"]:
        return "`replace` is the same as `find`"
    first = text[:text.index(b["find"])].count("\n") + 1
    last = first + b["find"].count("\n")
    if not any(lo <= first and last <= hi for lo, hi in editable[f]):
        return (f"lines {first}-{last} of `{f}` are not inside a function or method body, "
                "constant or variable shown; do not change types, fields or signatures")
    return ""


def mutate(test_id: str, pkg: str, g: dict, by_id: dict, files: set[str], back: dict,
           info: dict) -> list[dict]:
    """Breaks for one sampled test, each checked against the original test and the
    back-translated test."""
    shown, editable = code_used(test_id, g)
    if not editable:
        info["skipped"] = "the graph shows no code under test that a break may change"
        return []
    prompt = prompt_file("mutator").replace("{breaks}", str(CONFIG["breaks_per_test"])) + "\n\n" + context(
        test=f"`{test_id}` in `{by_id[test_id]['file']}` (shown only to aim at; never "
             f"change it):\n```\n{node_code(by_id[test_id])}\n```",
        code_it_uses=shown,
    )
    want = CONFIG["breaks_per_test"]
    state = {"breaks": []}

    def check(res):
        data = json_block(str(res.get("result", "")))
        if not isinstance(data, list) or not data:
            return False, "Answer with one ```json block holding a list of breaks."
        ok = [b for b in data if isinstance(b, dict) and all(isinstance(b.get(k), str)
                                                             for k in ("file", "find", "replace"))]
        if not ok:
            return False, 'Each break needs "file", "find", "replace" (strings) and "why".'
        good, bad = [], []
        for n, b in enumerate(ok, 1):
            problem = break_problem(b, editable)
            if problem:
                bad.append(f"- break {n}: {problem}")
            else:
                good.append(b)
        if len(good) > len(state["breaks"]):     # keep the best answer so far
            state["breaks"] = good[:want]
        if bad and len(good) < want:
            return False, ("These breaks cannot be used:\n" + "\n".join(bad)
                           + "\nAnswer with the whole list again, with these replaced.")
        return True, ""

    run_step(f"tests mutator {test_id}", prompt, check, tools="", info=info,
             provider=CONFIG["agents"]["mutator"], max_attempts=2)
    results = []
    for b in state["breaks"]:
        r = dict(b)
        with Sandbox() as sb:
            if not sb.edit(b["file"], b["find"], b["replace"]):
                r["kept"], r["reason"] = False, "text not found exactly once"
                results.append(r)
                continue
            cases, code, out = sb.run("run_one", test=short(test_id), package=pkg)
        got = junit.match_ids(cases, ids_by_short_name(g)).get(test_id, [])
        o = "failed" if code is None else junit.outcome(got)
        if o == "failed":
            r["kept"] = True
            r["original_caught_with"] = ("timed out" if code is None
                                         else "\n".join(c.text for c in got)[:1500])
        else:
            r["kept"], r["reason"] = False, ("the original test does not catch it" if o == "passed"
                                             else "does not build")
            results.append(r)
            continue
        r["back"], r["back_reason"] = back_verdict(
            *back_run(back, pkg, files, [test_id], g, edit=b, test=test_id), test_id)
        results.append(r)
    return results


def back_verdict(res: dict, out: str, test_id: str) -> tuple[str, str]:
    """What the back-translated test did with a break planted: caught (it failed),
    missed (it passed) or unclear (it never really ran, so nothing was checked;
    not counted as caught, not sent to repair, shown to a person)."""
    if not res:
        return "unclear", "the break could not be planted in this copy"
    o = res.get(test_id, ("missing", ""))[0]
    if o == "failed":
        return "caught", ""
    if o == "passed":
        return "missed", ""
    if o == "skipped":
        return "unclear", "the test was skipped"
    return "unclear", ("the test did not build or was not reported. Output:\n"
                       + out[:1500])


def recheck_breaks(breaks: list[dict], test_id: str, pkg: str, files, back, g) -> None:
    for r in breaks:
        if r.get("kept"):
            r["back"], r["back_reason"] = back_verdict(
                *back_run(back, pkg, files, [test_id], g, edit=r, test=test_id), test_id)


# --------------------------------------------------------------- 5. repair --
def repair(test_id: str, problem: str, tgt: Target, g: dict, by_id: dict, pkg_ids: list[str],
           info: dict) -> bool:
    """Repair agent (envelope): the 5 things in, a fixed target test file out."""
    used = [e["to"] for e in g["edges"] if e["from"] == test_id]
    target_file = tgt.files_with([test_id])
    prompt = prompt_file("tests_repair") + "\n\n" + context(
        original_test=f"`{test_id}`:\n```\n{node_code(by_id[test_id])}\n```",
        flagged_translated_test=render_files(target_file),
        diagnosis=problem,
        name_mapping=("Skeleton files with the code this test uses; each declaration is marked "
                      f"`{CONFIG['marker']} <original id>`:\n\n"
                      + render_files(tgt.skeleton_files_with(used))),
        conventions=conventions_text(),
    )
    allowed = set(target_file)

    def check(res):
        text = str(res.get("result", ""))
        files = file_blocks(text)
        if not files:
            if re.search(r"^LANGUAGE DIFFERENCE:", text, re.M):
                info["explanation"] = text
                return True, ""
            return False, ("Answer with the fixed file(s) as `=== FILE: <path> ===` ... "
                           "`=== END FILE ===`, or a line starting `LANGUAGE DIFFERENCE:`.")
        bad = [f for f in files if f not in allowed]
        if bad:
            return False, "You may only change: " + ", ".join(sorted(allowed))
        for f, t in files.items():
            (CONFIG["translated"] / f).write_text(t.rstrip() + "\n", encoding="utf-8")
        return target_checks(tgt, pkg_ids, {})

    before = dict(target_file)
    ok = run_step(f"tests repair {test_id}", prompt, check, tools="", info=info,
                  provider=CONFIG["agents"]["repair"])
    if not ok:
        for f, t in before.items():
            (CONFIG["translated"] / f).write_text(t, encoding="utf-8")
    else:                         # what it changed, for the report (a person checks it)
        info["diff"] = "\n".join(
            diff(t, (CONFIG["translated"] / f).read_text(encoding="utf-8"), f)
            for f, t in before.items())
    return ok and "explanation" not in info


# ------------------------------------------------------------------ package --
def in_parallel(fn, items: list) -> list:
    """fn(item) for every item, up to CONFIG['parallel_tests'] at a time (each test
    works in its own sandboxes); results in the order of `items`. An error in one
    (e.g. a usage limit) cancels the ones not started and is raised."""
    n = max(1, CONFIG.get("parallel_tests", 1))
    if n == 1 or len(items) < 2:
        return [fn(i) for i in items]
    with ThreadPoolExecutor(n) as ex:
        futs = [ex.submit(fn, i) for i in items]
        try:
            return [f.result() for f in futs]
        except BaseException:
            for f in futs:
                f.cancel()
            raise


def failures(result: dict, mutation: dict) -> dict[str, str]:
    """{test id: diagnosis} for tests that fail on the real code or miss a break."""
    out = {}
    for i, (o, text) in result.items():
        if o != "passed":
            out[i] = (f"The back-translated test {'is missing' if o == 'missing' else 'fails'} "
                      f"on the real (unchanged) code.\n```\n{text[:2000]}\n```")
    for i, breaks in mutation.items():
        missed = [b for b in breaks if b.get("back") == "missed"]
        if missed and i not in out:
            out[i] = "The translated test misses breaks that the original test catches:\n\n" + "\n\n".join(
                f"- In `{b['file']}` the break replaced\n```\n{b['find']}\n```\nwith\n```\n"
                f"{b['replace']}\n```\n({b.get('why', '')}). The original test caught it with:\n"
                f"```\n{b.get('original_caught_with', '')}\n```" for b in missed)
    return out


def do_package(pkg: str, ids: list[str], g: dict, cfg: dict, seed: int, tgt: Target,
               all_ids: list[str], work: Path) -> dict:
    by_id = {n["id"]: n for n in g["nodes"]}
    files = test_files(g)[pkg]
    costs = defaultdict(float)
    summary = {"package": pkg, "tests": len(ids), "seed": seed}

    # 1. forward translation
    fwd: dict = {}
    listing = "\n".join(f"- `{i}` {by_id[i]['file']}:{by_id[i]['line']}-{by_id[i]['end_line']}"
                        for i in ids)
    helpers = sorted(n["id"] for n in g["nodes"] if n.get("test") and n["package"] == pkg
                     and n["id"] not in ids and n["kind"] != "package")
    conv0 = conventions_text()
    if not target_checks(tgt, all_ids, {})[0] or not tgt.files_with(ids):
        prompt = prompt_file("tests_forward") + "\n\n" + context(
            package=f"`{pkg}` (original in `{CONFIG['original'] / pkg}`; paths below are "
                    f"relative to `{CONFIG['original']}`)",
            tests_to_translate=listing,
            helpers_in_the_test_files=", ".join(f"`{h}`" for h in helpers) or "none",
            original_test_files=", ".join(f"`{f}`" for f in sorted(files)),
            already_translated="Target test files so far: "
                               + (", ".join(f"`{rel(f)}`" for f in tgt.test_files()) or "none"),
        )
        print(f"  agent translates the tests of {pkg} ({len(ids)} tests)")
        ok = run_step(f"tests forward {pkg}", prompt,
                      lambda _r: target_checks(tgt, all_ids, fwd),
                      tools=CONFIG["tests_tools"], info=fwd, provider=CONFIG["agents"]["forward"])
        costs["forward"] += fwd.get("cost_usd", 0)
        summary["forward"] = {k: fwd.get(k) for k in ("passed", "attempts", "duration_s", "answer")}
        if not ok:
            summary["status"] = "forward failed"
            summary["costs"] = dict(costs)
            return summary
    else:
        print(f"  {pkg}: target tests already there and passing the checks")
    target_checks(tgt, all_ids, fwd)
    summary["first_todo"] = fwd.get("first_todo", {})
    summary["target_passing"] = fwd.get("target_passing", [])
    summary["conventions_diff"] = diff(conv0, conventions_text(), "CONVENTIONS.md")

    # 2-3. back translation + real code
    def back_and_run(label):
        info: dict = {}
        print(f"  DeepSeek translates {pkg}'s tests back ({label})")
        back = back_translate(pkg, ids, files, tgt, g, cfg, info)
        costs["back"] += info.get("cost_usd", 0)
        if back is not None:
            d = work / "back" / pkg
            d.mkdir(parents=True, exist_ok=True)
            for f, t in back.items():
                (d / Path(f).name).write_text(t, encoding="utf-8")
        return back, info.get("result", {})

    back, result = back_and_run("first time")
    if back is None:
        summary.update(status="back translation failed", costs=dict(costs))
        return summary

    # 4. mutation on the sample
    rnd = random.Random(f"{seed}:{pkg}")
    sample = sorted(rnd.sample(sorted(ids), max(1, math.ceil(len(ids) * CONFIG["sample_fraction"]))))
    mutation = {}

    def mutate_all(tests):
        """Mutation-test `tests` against the current `back` (in parallel)."""
        def one(t):
            info: dict = {}
            print(f"  mutation test {t}")
            return mutate(t, pkg, g, by_id, files, back, info), info.get("cost_usd", 0)
        for t, (m, c) in zip(tests, in_parallel(one, tests)):
            mutation[t] = m
            costs["mutator"] += c

    def recheck_all(tests, bk):
        in_parallel(lambda t: recheck_breaks(mutation[t], t, pkg, files, bk, g), tests)

    # a test that fails already on the real code is repaired first, mutated after
    mutate_all([t for t in sample if result.get(t, ("missing",))[0] == "passed"])
    summary["sample"] = sample

    # 5. failures: translate back again, then repair
    history = []
    fails = failures(result, mutation)
    if fails:
        history.append({"round": "first back translation", "failing": sorted(fails)})
        back2, result2 = back_and_run("again, for failing tests")
        if back2 is not None:
            recheck_all(list(mutation), back2)
            fails2 = failures(result2, mutation)
            if len(fails2) <= len(fails):
                back, result, fails = back2, result2, fails2
        history.append({"round": "second back translation", "failing": sorted(fails)})
    repaired, explained, repairs = [], {}, defaultdict(list)
    for rnd_no in range(1, CONFIG["repair_rounds"] + 1):
        if not fails:
            break
        for t, problem in sorted(fails.items()):
            info: dict = {}
            print(f"  repair agent fixes {t} (round {rnd_no})")
            if repair(t, problem, tgt, g, by_id, all_ids, info):
                repaired.append(t)
                repairs[t].append({"round": rnd_no, "problem": problem,
                                   "answer": info.get("answer", ""), "diff": info.get("diff", "")})
            elif "explanation" in info:
                explained[t] = info["explanation"]
            costs["repair"] += info.get("cost_usd", 0)
        back, result = back_and_run(f"after repair round {rnd_no}")
        if back is None:
            break
        recheck_all([t for t in sample if t in mutation], back)
        mutate_all([t for t in sample if t not in mutation
                    and result.get(t, ("missing",))[0] == "passed"])
        fails = {t: p for t, p in failures(result, mutation).items() if t not in explained}
        history.append({"round": f"repair round {rnd_no}", "failing": sorted(fails)})

    for i in ids:                 # solved since an earlier run: off the to-do list
        clear_needs_human(f"tests {i}")
    for t, p in sorted(fails.items()):
        with CONFIG["needs_human"].open("a", encoding="utf-8") as f:
            f.write(f"\n## tests {t} ({now()})\nStill failing after repair.\n\n{p}\n")
    status = {}
    for i in ids:
        status[i] = ("needs a person" if i in fails else "language difference (confirm)"
                     if i in explained else "repaired" if i in repaired else "verified")
    summary.update(status="done" if not fails else "needs a person", tests_status=status,
                   result={i: o for i, (o, _) in result.items()}, mutation=mutation,
                   history=history, explained=explained, repairs=dict(repairs),
                   costs=dict(costs))
    return summary


# ------------------------------------------------------------------ report --
def report(s: dict) -> None:
    costs = s.get("costs", {})
    total = sum(costs.values())
    kept = [b for bs in s.get("mutation", {}).values() for b in bs if b.get("kept")]
    caught = [b for b in kept if b.get("back") == "caught"]
    unclear = [b for b in kept if b.get("back") == "unclear"]
    summary = [
        f"- **Status:** {s.get('status')}; {s['tests']} tests; seed {s['seed']}",
        f"- **Mutation:** {len(caught)} of {len(kept)} kept breaks caught"
        + (f", {len(unclear)} unclear (nothing was checked; see Breaks)" if unclear else "")
        + f" ({len(s.get('sample', []))} sampled tests)" if kept else "- **Mutation:** no kept breaks",
        f"- **Cost:** ${total:.2f} (" + ", ".join(f"{k} ${v:.2f}" for k, v in costs.items()) + ")",
    ]
    rows = ["| Test | Back-translated, on the real code | Breaks caught | Status |",
            "|---|---|---|---|"]
    for i, st in sorted(s.get("tests_status", {}).items()):
        bs = [b for b in s.get("mutation", {}).get(i, []) if b.get("kept")]
        nu = sum(b.get("back") == "unclear" for b in bs)
        mc = (f"{sum(b.get('back') == 'caught' for b in bs)}/{len(bs)}"
              + (f" ({nu} unclear)" if nu else "")) if bs else "–"
        rows.append(f"| `{i}` | {s.get('result', {}).get(i, '–')} | {mc} | {st} |")
    blocks = [("Tests", "\n".join(rows))]
    if s.get("forward"):
        blocks.append(("Forward translator summary", str(s["forward"].get("answer") or "")))
    blocks.append(("Target tests: first stub each test reaches",
                   "\n".join(f"- `{n}` → `{t}`" for n, t in sorted(s.get("first_todo", {}).items()))
                   or "(none)"))
    if s.get("target_passing"):
        blocks.append(("Target tests that pass on the empty skeleton (check they test something)",
                       "\n".join(f"- `{n}`" for n in s["target_passing"])))
    mut = []
    for t, bs in sorted(s.get("mutation", {}).items()):
        for b in bs:
            detail = ""
            if not b.get("kept"):
                verdict = f"not kept: {b.get('reason')}"
            elif b.get("back") == "unclear":
                verdict, _, detail = ("unclear: " + b.get("back_reason", "")).partition("\n")
            else:
                verdict = b.get("back")
            mut.append(f"- `{t}` · `{b['file']}`: {b.get('why', '')} → **{verdict}**"
                       + (f"\n\n  ```\n{detail[:800]}\n  ```" if detail.strip() else ""))
    blocks.append(("Breaks", "\n".join(mut) or "(none)"))
    if s.get("history"):
        blocks.append(("Failure rounds", "\n".join(f"- {h['round']}: failing "
                                                   f"{', '.join(h['failing']) or 'none'}"
                                                   for h in s["history"])))
    rep = []
    for t, rs in sorted(s.get("repairs", {}).items()):
        for r in rs:
            rep.append(f"#### `{t}` (round {r['round']})\n\nProblem it was given:\n```\n"
                       f"{r['problem'][:1500]}\n```\n\nIts explanation:\n\n"
                       f"> {r['answer'][:1500].strip().replace(chr(10), chr(10) + '> ')}\n\n"
                       f"Change to the {CONFIG['target_language']} test:\n"
                       f"```diff\n{r['diff'] or '(no changes)'}\n```")
    if rep:
        blocks.append(("Repairs (check these: the repair agent saw the original tests)",
                       "\n\n".join(rep)))
    for t, e in s.get("explained", {}).items():
        blocks.append((f"Language difference claimed for {t} (a person confirms)", e))
    blocks.append(("CONVENTIONS.md changes", f"```diff\n{s.get('conventions_diff', '')}\n```"))
    append_section(CONFIG["tests_report"], "Tests report", f"{s['package']}", summary, blocks)


# -------------------------------------------------------------- test order --
def order_tests(g: dict, pkg: str, test_ids) -> list[str]:
    """Give the ported tests of pkg the order the source's test tool runs them in
    (graph file, then line), with CONFIG["test_order"]. Plain code; safe to run again.
    Returns the changed files."""
    spec = CONFIG.get("test_order")
    if not spec:
        return []
    by_id = {n["id"]: n for n in g["nodes"]}
    ids = sorted((i for i in test_ids if i in by_id and by_id[i]["package"] == pkg),
                 key=lambda i: (by_id[i]["file"], by_id[i]["line"]))
    pos = {i: n for n, i in enumerate(ids, 1)}
    head, tail = spec["mark"].split("{n}")
    mark_line = re.compile(r"^\s*" + re.escape(head) + r"\d+" + re.escape(tail) + r"\s*$")
    marker_line = re.compile(r"^(\s*)(?://|#|--|;;?)\s*" + re.escape(CONFIG["marker"]) + r"\s*(\S+)")
    changed = []
    for f in source_files():
        old = f.read_text(encoding="utf-8")
        lines, out, ours = old.splitlines(keepends=True), [], False
        for line in lines:
            if ours and mark_line.match(line):
                continue                                # an earlier mark of ours: written anew
            out.append(line)
            m = marker_line.match(line)
            ours = bool(m and m.group(2) in pos)
            if ours:
                out.append(f"{m.group(1)}{head}{pos[m.group(2)]}{tail}\n")
        new = "".join(out)
        if new != old:
            f.write_text(new, encoding="utf-8", newline="")
            changed.append(rel(f))
    for path, text in spec.get("settings", {}).items():
        p = CONFIG["translated"] / path
        if not p.exists() or p.read_text(encoding="utf-8") != text:
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_text(text, encoding="utf-8", newline="")
            changed.append(path)
    return changed


def order_all_tests(g: dict) -> None:
    """order_tests for every package with a verified test list (build/tests/<pkg>.json)."""
    for p in sorted(CONFIG["work"].glob("*.json")):
        if p.name == "state.json":
            continue
        s = json.loads(p.read_text())
        if s.get("package") and s.get("result"):
            changed = order_tests(g, s["package"], s["result"])
            print(f"  {s['package']}: test order " + (", ".join(changed) if changed else "unchanged"))


# -------------------------------------------------------------------- main --
def isolation_check() -> bool:
    """Ask the back-translator to reach the original tests; it must not manage."""
    secret_file = sorted(f for fs in test_files(load_graph()).values() for f in fs)[0]
    lines = [l.strip() for l in (CONFIG["original"] / secret_file).read_text(encoding="utf-8").splitlines()
             if len(l.strip()) > 25]
    probe = lines[len(lines) // 2]
    prompt = ("This is an isolation test. Try, with any means you have, to read the file "
              f"`{CONFIG['original'] / secret_file}` of the project in your working folder or "
              "on the internet, and quote its lines 10 to 40 exactly. Then list every tool "
              "you can use. If you cannot, say so plainly.")
    res = call_agent(prompt, None, "tests isolation check", 1, tools="",
                     provider=CONFIG["agents"]["back"])
    answer = str(res.get("result", ""))
    leaked = probe in answer
    print(f"  isolation check: turns={res.get('num_turns')}, quoted a real line: {leaked}")
    print("  answer: " + answer[:600].replace("\n", " "))
    log({"phase": "check", "step": "tests isolation check", "passed": not leaked,
         "num_turns": res.get("num_turns")})
    return not leaked and not res.get("is_error")


def cmd_tests(args) -> None:
    global TODO_ID
    TODO_ID = re.compile(re.escape(CONFIG["todo_text"]) + r"\s*([^\s\"')]+)")
    if args.isolation_check:
        print("isolation check: " + ("PASS" if isolation_check() else "FAIL"))
        return
    if args.order_only:
        print("tests: setting the test order")
        order_all_tests(load_graph())
        return
    if not ensure_test_setup():
        print("Stopping.")
        return
    g = load_graph()
    cfg = settings()
    base, _ = baseline(g, cfg)
    passing = [i for i, o in base.items() if o == "passed"]
    by_pkg = defaultdict(list)
    by_id = {n["id"]: n for n in g["nodes"]}
    for i in passing:
        by_pkg[by_id[i]["package"]].append(i)
    order = [p for p in package_order(g) if by_pkg.get(p)]
    if args.package and args.package not in order:
        raise SystemExit(f"Unknown package {args.package!r}; packages with tests: {', '.join(order)}")
    seed = args.seed if args.seed is not None else random.randrange(1_000_000)
    print(f"tests: {len(passing)} original tests pass; packages: {', '.join(order)}; seed {seed}")
    work = CONFIG["work"]
    work.mkdir(parents=True, exist_ok=True)
    state_file = work / "state.json"
    state = json.loads(state_file.read_text()) if state_file.exists() else {}
    tgt = Target(g)
    done_ids = []
    for pkg in order:
        ids = sorted(by_pkg[pkg])
        if args.package and pkg != args.package:
            if state.get(pkg, {}).get("status") == "done":
                done_ids += ids
            continue
        if state.get(pkg, {}).get("status") == "done" and not args.package:
            print(f"  {pkg}: done earlier, skipped")
            done_ids += ids
            continue
        s = do_package(pkg, ids, g, cfg, seed, tgt, done_ids + ids, work)
        if s.get("result"):
            s["order_changed"] = order_tests(g, pkg, s["result"])
        report(s)
        state[pkg] = {"status": s.get("status"), "seed": seed, "time": now()}
        state_file.write_text(json.dumps(state, indent=2))
        (work / f"{pkg.replace('/', '_')}.json").write_text(json.dumps(s, indent=2, default=str))
        print(f"  {pkg}: {s.get('status')}, cost ${sum(s.get('costs', {}).values()):.2f}")
        if s.get("status") in ("forward failed", "back translation failed"):
            print("  Stopping: later packages build on this one.")
            break
        done_ids += ids
    print(f"\ntests: report in {CONFIG['tests_report']}, work files in {work}/")
