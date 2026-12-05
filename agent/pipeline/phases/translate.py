"""translate: fill in the skeleton's stubs, package by package, until the ported tests pass.

The original code is the specification; the ported (verified) tests are the alarm.

Per package, in the graph's package order:
0. Anchors (no AI, once): a stub that sits outside its own marker region (for example a
   helper that builds a package variable) gets a continuation marker `<comment> go+: <id>`
   above its block, so every piece of code belongs to exactly one id.
1. Translate. Work units = the stubbed ids of one target file (bigger ones split by
   CONFIG['unit_max_loc'] original lines). Units with package variables or setup code
   (graph: kind var, or `setup: true`) go first, then the rest; up to
   CONFIG['parallel_translate'] units at a time, never two in the same file. Small units
   (CONFIG['simple_unit_loc'], not in a dependency cycle) start on the cheaper model;
   retries always use the stronger one. The agent explores the code itself (read tools)
   and edits only its own ids' code.
   Check (no AI): its stubs are gone; only its own regions (and the file header) changed;
   locked files unchanged; the compile shows no error in its file. Every attempt fails ->
   its file is put back to stubs and the package halts at its end.
   Then the whole project must compile (a compile-fix agent gets the errors if not).
2. Test: build.json's "test" command; JUnit reports, matched to the graph's test ids.
3. Repair rounds (while each round fixes something, up to CONFIG['repair_rounds_max']):
   the repair agent reads the original, the translation and the tests (never edits the
   tests), and must state a diagnosis: which ids differ from the original and why.
   Check (no AI): only the diagnosed ids' code changed; locked files unchanged; it
   compiles; at least one failing test passes now; no test that passed before fails now.
   Then an independent reviewer (no tools, never sees the tests) compares the change with
   the original code of the diagnosed ids and accepts or rejects it. Rejected or failed
   -> the change is undone and the reason goes back to the agent (CONFIG['repair_tries']).
4. Last attempt: a fresh agent on the strongest model, same rules, for what still fails.
   Design decision: if tests still fail, one agent on the strongest model may change a rule
   in CONVENTIONS.md (unlocked only for it) and update every piece of code, in any package,
   that follows it. It must add a dated entry under `## Decisions` (checked); all the checks
   above apply, or everything, CONVENTIONS.md included, is undone. Then one more last attempt.
5. Still failing -> HALT (later packages build on this one), unless --keep-going.
After the last package: a stub sweep for stubs outside the graph (third-party code).

Locked: every file in translated/ and original/ that git sees, except the translation's
source files. Report: agent/reports/translate_report.md; state in build/translate/.
"""
from __future__ import annotations

import json
import re
import subprocess
import threading
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from .. import junit
from ..agent_call import call_agent
from ..config import CONFIG
from ..graphs import load_graph
from ..report import append_section, diff, step_line
from ..step import GiveUp, PipelineFault, run_step
from ..util import context, cont_marker, log, now, prompt_file, shell
from .build_setup import build_commands, run_build
from .skeleton import MARKER, package_order, source_files
from .test_setup import ids_by_short_name
from .tests import json_block, node_code

BUILD_LOCK = threading.Lock()      # one build/test command at a time
FEEDBACK = 5000                    # characters of compiler/test output sent to an agent


# ------------------------------------------------------------- markers, regions --
def _marker_re():
    return re.compile(r"^(\s*(?://|#|--|;;?)\s*)(" + re.escape(CONFIG["marker"]) + "|"
                      + re.escape(cont_marker()) + r")\s*(\S+)")


MK = _marker_re()
TODO = re.compile(re.escape(CONFIG["todo_text"]) + r"\s*([^\s\"')]+)")


def owners(lines: list[str]) -> list[str | None]:
    """The id each line belongs to: the last marker above it (None = file header)."""
    cur, out = None, []
    for ln in lines:
        m = MK.match(ln)
        if m:
            cur = m.group(3)
        out.append(cur)
    return out


def region_texts(text: str) -> dict:
    """{id or None: all lines that belong to it}, per file."""
    lines = text.splitlines(keepends=True)
    d = defaultdict(list)
    for ln, o in zip(lines, owners(lines)):
        d[o].append(ln)
    return {k: "".join(v) for k, v in d.items()}


def primary_markers(text: str) -> Counter:
    return Counter(MARKER.findall(text))


def foreign_changes(before: dict, after: dict, owned: set) -> list[str]:
    """What changed outside the owned ids' code, over files {rel: text}. The file header
    (text before the first marker, e.g. imports) may change in a file where an owned id
    lives. Markers of other ids must stay as they are."""
    bad = []
    for rel in sorted(set(before) | set(after)):
        b, a = before.get(rel, ""), after.get(rel, "")
        if a == b:
            continue
        rb, ra = region_texts(b), region_texts(a)
        here = {k for k in set(rb) | set(ra) if k}
        if not here:
            # no markers at all: a stand-in for a library outside the graph (not anyone's
            # translation); agents may fill it in as needed. Reviewers still see the diff.
            continue
        owns_here = bool(here & owned)
        for k in sorted(set(rb) | set(ra), key=lambda x: x or ""):
            if rb.get(k, "") == ra.get(k, ""):
                continue
            if k is None:
                if not owns_here:
                    bad.append(f"{rel}: the file header (before the first marker)")
            elif k not in owned:
                bad.append(f"{rel}: the code of `{k}`")
        pb, pa = primary_markers(b), primary_markers(a)
        if pb != pa:
            lost = sorted((pb - pa).keys())
            extra = sorted((pa - pb).keys())
            if lost or extra:
                bad.append(f"{rel}: `{CONFIG['marker']} <id>` markers changed (removed: "
                           f"{', '.join(lost) or '-'}; added: {', '.join(extra) or '-'}); "
                           "keep every marker exactly as it is")
    return bad


# -------------------------------------------------------------------- files --
def rel(p: Path) -> str:
    return p.relative_to(CONFIG["translated"]).as_posix()


def main_files(test_ids: set) -> list[Path]:
    """The translation's source files: target-language files without test markers."""
    out = []
    for f in source_files():
        ids = set(MARKER.findall(f.read_text(encoding="utf-8", errors="replace")))
        if not ids & test_ids:
            out.append(f)
    return out


def read_texts(files) -> dict[str, str]:
    return {rel(f): f.read_text(encoding="utf-8", errors="replace") for f in files}


def write_back(snap: dict[str, str]) -> None:
    """Put files back to the given texts (only those that differ)."""
    for r, t in snap.items():
        p = CONFIG["translated"] / r
        if not p.exists() or p.read_text(encoding="utf-8", errors="replace") != t:
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_text(t, encoding="utf-8", newline="")


def git_files(paths: list[Path]) -> list[Path]:
    """Files git sees under the paths (tracked + untracked, ignored ones left out)."""
    r = subprocess.run(["git", "-c", "safe.directory=*", "ls-files", "-co", "--exclude-standard",
                        "-z", "--", *map(str, paths)], capture_output=True)
    if r.returncode != 0:
        raise PipelineFault("git ls-files failed: " + r.stderr.decode("utf-8", "replace")[:500])
    return [Path(x) for x in r.stdout.decode("utf-8").split("\0") if x]


class Locked:
    """Everything the agents must never change: tests, fixtures, build files,
    CONVENTIONS.md, the original. Fingerprinted at the start; checked after every job."""

    def __init__(self, main: list[Path]):
        main_set = {p.resolve() for p in main}
        self.data = {p: p.read_bytes()
                     for p in git_files([CONFIG["translated"], CONFIG["original"]])
                     if p.resolve() not in main_set}
        self.main_set = main_set
        self.unlocked: set = set()     # files a step may change for now (resolved paths)

    def check_restore(self) -> list[str]:
        """Changed, removed or added locked files; they are put back at once."""
        bad = []
        for p, data in self.data.items():
            if p.resolve() in self.unlocked:
                continue
            if not p.exists() or p.read_bytes() != data:
                bad.append(p.as_posix())
                p.parent.mkdir(parents=True, exist_ok=True)
                p.write_bytes(data)
        for p in git_files([CONFIG["translated"], CONFIG["original"]]):
            if p not in self.data and p.resolve() not in self.main_set | self.unlocked:
                bad.append(p.as_posix() + " (new file)")
                p.unlink(missing_ok=True)
        return bad


# -------------------------------------------------------------------- build --
def compile_all(clean: bool = False) -> tuple[bool, str]:
    """Compile the whole translation. clean=True first deletes all build output
    (build.json's "clean"), so leftovers of earlier builds cannot hide a missing
    source file; used before work is called done."""
    with BUILD_LOCK:
        if clean:
            b, problem = build_commands()
            if not b or not str(b.get("clean", "")).strip():
                raise PipelineFault(problem or "translated/build.json has no \"clean\" command "
                                    "(it deletes all build output; see prompts/build_setup.md)")
            ok, out = run_build("clean")
            if not ok:
                return False, "The clean command failed:\n" + out
        return run_build("compile")


def errors_in(out: str, rels: list[str]) -> str:
    """Lines of the compile output that name one of the files (+ the 2 lines after)."""
    lines, keep = out.splitlines(), []
    for i, ln in enumerate(lines):
        if any(r in ln for r in rels):
            keep.extend(lines[i:i + 3])
    return "\n".join(keep)


def run_tests(g: dict, expected: set) -> tuple[dict, str]:
    """{test id: (outcome, failure text)} for every expected test, and the output."""
    b, problem = build_commands()
    if not b:
        raise PipelineFault(problem)
    pattern = b.get("test_reports", "")
    if not pattern:
        raise PipelineFault("translated/build.json has no \"test_reports\" pattern")
    with BUILD_LOCK:
        for old in CONFIG["translated"].glob(pattern):
            old.unlink(missing_ok=True)
        code, out = shell(b["test"], CONFIG["translated"], timeout=CONFIG["test_run_timeout_s"])
        cases = junit.read_glob(CONFIG["translated"], pattern)
    if code is None:
        out = f"(the test command was stopped after {CONFIG['test_run_timeout_s']} s)\n" + out
    got = junit.match_ids(cases, ids_by_short_name(g))
    res = {}
    for t in expected:
        cs = got.get(t, [])
        text = "\n\n".join(c.text for c in cs if c.status == "failed")
        if not cs:
            text = "the test did not run or was not reported. Start of the test output:\n" + out[:2000]
        res[t] = (junit.outcome(cs), text)
    return res, out


def ok_tests(results: dict) -> set:
    return {t for t, (o, _) in results.items() if o in ("passed", "skipped")}


# ------------------------------------------------------------------ helpers --
def anchor_stubs(files: list[Path]) -> list[str]:
    """Give every stub that sits in another id's region a continuation marker above its
    block (the lines up to the previous blank line), so each piece of code belongs to
    one id. Returns stubs that could not be anchored (block starts right at a marker)."""
    left = []
    for f in files:
        lines = f.read_text(encoding="utf-8", errors="replace").splitlines(keepends=True)
        prefix = next((MK.match(l).group(1) for l in lines if MK.match(l)), None)
        changed = False
        while prefix is not None:
            own = owners(lines)
            todo = None
            for i, ln in enumerate(lines):
                for sid in TODO.findall(ln):
                    if own[i] != sid and own[i] is not None and (f, sid) not in {(x, y) for x, y in left}:
                        todo = (i, sid)
                        break
                if todo:
                    break
            if not todo:
                break
            i, sid = todo
            j = i
            while j > 0 and lines[j - 1].strip() and not MK.match(lines[j - 1]):
                j -= 1
            if j > 0 and MK.match(lines[j - 1]):
                left.append((f, sid))
                continue
            indent = re.match(r"\s*", lines[j]).group(0)
            nl = "\r\n" if lines[j].endswith("\r\n") else "\n"
            lines.insert(j, indent + prefix.strip() + " " + cont_marker() + " " + sid + nl)
            changed = True
        if changed:
            f.write_text("".join(lines), encoding="utf-8", newline="")
    return [f"{rel(f)}: {sid}" for f, sid in left]


def stubs_by_id(files: list[Path]) -> dict[str, list[str]]:
    """{id: [files holding a stub for it]}."""
    out = defaultdict(list)
    for f in files:
        for sid in TODO.findall(f.read_text(encoding="utf-8", errors="replace")):
            if rel(f) not in out[sid]:
                out[sid].append(rel(f))
    return out


def proposed_rules(answer: str) -> list[str]:
    return [ln.strip() for ln in answer.splitlines() if ln.strip().lower().startswith("proposed rule")]


def go_location(n: dict) -> str:
    return f"{n['file']}:{n['line']}-{n['end_line']}"


def in_parallel_units(units: list[dict], fn, n: int) -> None:
    """fn(unit) for each unit, up to n at a time, never two units sharing a file.
    An error (usage limit, pipeline fault) stops new units and is raised."""
    cond, busy, pending, errors = threading.Condition(), set(), list(units), []

    def worker():
        while True:
            with cond:
                while True:
                    if errors or not pending:
                        return
                    u = next((u for u in pending if not busy & set(u["files"])), None)
                    if u:
                        pending.remove(u)
                        busy.update(u["files"])
                        break
                    cond.wait()
            try:
                fn(u)
            except BaseException as e:  # noqa: BLE001 - re-raised below
                with cond:
                    errors.append(e)
            finally:
                with cond:
                    busy.difference_update(u["files"])
                    cond.notify_all()

    with ThreadPoolExecutor(max(1, n)) as ex:
        for f in [ex.submit(worker) for _ in range(max(1, n))]:
            f.result()
    if errors:
        raise errors[0]


# --------------------------------------------------------------------- phase --
class Translate:
    def __init__(self, g: dict, keep_going: bool):
        self.g = g
        self.by_id = {n["id"]: n for n in g["nodes"]}
        self.test_ids = {n["id"] for n in g["nodes"] if n.get("test")}
        self.in_cycle = {m for s in g["sccs"] for m in s}
        self.keep_going = keep_going
        self.models = CONFIG["translate_models"]
        self.work = CONFIG["translate_work"]
        self.work.mkdir(parents=True, exist_ok=True)
        self.state_file = self.work / "state.json"
        self.state = json.loads(self.state_file.read_text()) if self.state_file.exists() else {}
        self.main = main_files(self.test_ids)
        self.locked = Locked(self.main)
        # tests that exist in the translation (marked in its test files), per package
        # The tests to pass: the ones the tests phase verified (build/tests/<pkg>.json).
        # Marked ids in test files also include test helpers, which never run as tests.
        self.tests = defaultdict(set)
        main_set = set(self.main)
        marked = defaultdict(set)
        for f in source_files():
            if f in main_set:
                continue
            for i in MARKER.findall(f.read_text(encoding="utf-8", errors="replace")):
                if i in self.test_ids:
                    marked[self.by_id[i]["package"]].add(i)
        for pkg, ids in marked.items():
            p = CONFIG["work"] / f"{pkg.replace('/', '_')}.json"
            verified = json.loads(p.read_text()).get("result", {}) if p.exists() else {}
            if verified:
                self.tests[pkg] = {i for i in verified if i in ids}
            else:
                print(f"  note: no verified test list for {pkg} ({p}); using every marked test id")
                self.tests[pkg] = ids
        self.passing: set = set()       # tests passing after the last accepted step

    def save(self):
        self.state_file.write_text(json.dumps(self.state, indent=2))

    def texts(self) -> dict[str, str]:
        return read_texts(self.main)

    # ---------------------------------------------------------------- units --
    def units(self, pkg: str) -> list[dict]:
        stubs = stubs_by_id(self.main)
        per_file = defaultdict(list)
        for i, files in stubs.items():
            n = self.by_id.get(i)
            if n and not n.get("test") and n["package"] == pkg:
                per_file[files[0]].append(i)
        units = []
        for f, ids in sorted(per_file.items()):
            text = (CONFIG["translated"] / f).read_text(encoding="utf-8", errors="replace")
            ids.sort(key=lambda i: text.find(f"{CONFIG['todo_text']} {i}"))
            chunk, loc = [], 0
            chunks = []
            for i in ids:
                lc = self.by_id[i].get("loc", 1)
                if chunk and loc + lc > CONFIG["unit_max_loc"]:
                    chunks.append(chunk)
                    chunk, loc = [], 0
                chunk.append(i)
                loc += lc
            if chunk:
                chunks.append(chunk)
            for k, c in enumerate(chunks, 1):
                files = sorted({x for i in c for x in stubs[i]})
                loc = sum(self.by_id[i].get("loc", 1) for i in c)
                units.append({
                    "name": f"{pkg}: {f}" + (f" part {k}/{len(chunks)}" if len(chunks) > 1 else ""),
                    "ids": c, "files": files, "loc": loc,
                    "setup": any(self.by_id[i]["kind"] == "var" or self.by_id[i].get("setup") for i in c),
                    "simple": loc <= CONFIG["simple_unit_loc"] and not set(c) & self.in_cycle})
        return units

    def translate_unit(self, u: dict, pkg: str, deps: list[str], info: dict) -> None:
        files = [CONFIG["translated"] / f for f in u["files"]]
        before = read_texts(files)
        listing = "\n".join(
            f"- `{i}` ({self.by_id[i]['kind']}), original `{go_location(self.by_id[i])}`"
            for i in u["ids"])
        prompt = prompt_file("translate") + "\n\n" + context(
            your_ids=f"{len(u['ids'])} ids, about {u['loc']} original lines. File(s) to edit: "
                     + ", ".join(f"`{CONFIG['translated'] / f}`" for f in u["files"])
                     + f"\nOriginal paths are relative to `{CONFIG['original']}`.\n" + listing,
            package=f"`{pkg}`; it builds on: " + (", ".join(f"`{d}`" for d in deps) or "nothing"),
            conventions=f"`{CONFIG['translated'] / 'CONVENTIONS.md'}`",
        )
        own = set(u["ids"])

        def check(_res):
            locked = self.locked.check_restore()
            after = read_texts(files)
            probs = foreign_changes(before, after, own)
            left = [i for i in u["ids"] if any(TODO.findall(t).count(i) for t in after.values())]
            out = []
            if locked:
                out.append("You changed files that must not change; they were put back: "
                           + ", ".join(locked))
            if probs:
                out.append("You changed code that is not yours (change only the code of your "
                           "ids; put helpers inside your own code):\n- " + "\n- ".join(probs))
            if left:
                out.append(f"These ids still have a `{CONFIG['todo_text']}` stub: " + ", ".join(left))
            ok, cout = compile_all()
            if not ok:
                errs = errors_in(cout, u["files"])
                if errs:
                    out.append("Compile errors in your file(s):\n" + errs[:FEEDBACK])
                elif not any(rel(f) in cout for f in self.main):
                    raise PipelineFault("the compile failed without naming a source file:\n"
                                        + cout[:2000])
            return not out, "\n\n".join(out)

        model = self.models["simple"] if u["simple"] else self.models["unit"]
        try:
            run_step(f"translate {u['name']}", prompt, check, on_fail=lambda: write_back(before),
                     tools=CONFIG["translate_tools"], info=info, model=model,
                     retry_model=self.models["unit"])
        except BaseException:   # usage limit etc.: leave no half-done edits behind
            write_back(before)
            raise
        info["diff"] = "\n".join(diff(before[r], (CONFIG["translated"] / r).read_text(
            encoding="utf-8", errors="replace"), r) for r in u["files"])

    def compile_fix(self, pkg: str, ids: list[str], out: str, info: dict) -> bool:
        snap = self.texts()
        prompt = prompt_file("translate_compile") + "\n\n" + context(
            package=f"`{pkg}`", compile_errors="```\n" + out[:FEEDBACK] + "\n```",
            ids_you_may_change=", ".join(f"`{i}`" for i in ids))

        def check(_res):
            locked = self.locked.check_restore()
            probs = foreign_changes(snap, self.texts(), set(ids))
            msgs = []
            if locked:
                msgs.append("Files that must not change were put back: " + ", ".join(locked))
            if probs:
                msgs.append("You changed code that is not yours:\n- " + "\n- ".join(probs))
            ok, cout = compile_all(clean=True)
            if not ok:
                msgs.append("It still does not compile:\n" + cout[:FEEDBACK])
            return not msgs, "\n\n".join(msgs)

        try:
            return run_step(f"translate compile {pkg}", prompt, check, on_fail=lambda: write_back(snap),
                            tools=CONFIG["translate_tools"], info=info, model=self.models["unit"])
        except BaseException:
            write_back(snap)
            raise

    # ---------------------------------------------------------------- repair --
    def review(self, step: str, diag: dict, changes: str) -> tuple[bool, str]:
        go = "\n\n".join(f"### `{i}` (`{go_location(self.by_id[i])}`)\n```\n{node_code(self.by_id[i])}\n```"
                         for i in diag["ids"])
        prompt = prompt_file("translate_review") + "\n\n" + context(
            diagnosis=diag["why"], original_code=go, change_to_the_translation="```diff\n" + changes + "\n```")
        for attempt in (1, 2):
            res = call_agent(prompt, None, step, attempt, tools="", model=self.models["review"])
            v = json_block(str(res.get("result", "")))
            if isinstance(v, dict) and v.get("verdict") in ("accept", "reject"):
                return v["verdict"] == "accept", str(v.get("reason", ""))
        raise PipelineFault("the reviewer gave no verdict (expected a json block with verdict "
                            "accept/reject)")

    def repair_round(self, pkg: str, role: str, rnd: int, results: dict, history: list,
                     info: dict) -> tuple[bool, dict]:
        """One repair round; returns (accepted, latest results)."""
        failing = sorted(t for t, (o, _) in results.items()
                         if self.by_id[t]["package"] == pkg and o not in ("passed", "skipped"))
        snap = self.texts()
        before_ok = set(self.passing)
        conv_path = CONFIG["translated"] / "CONVENTIONS.md"
        conv_before = conv_path.read_text(encoding="utf-8")
        conv_key = next((p for p in self.locked.data if p.resolve() == conv_path.resolve()), None)
        if role == "decision":
            self.locked.unlocked.add(conv_path.resolve())   # unlocked for this step only
        shown = failing[:12]
        fails = "\n\n".join(f"### `{t}`\n```\n{results[t][1][:1500]}\n```" for t in shown)
        if len(failing) > len(shown):
            fails += f"\n\n(and {len(failing) - len(shown)} more: {', '.join(failing[len(shown):])})"
        pkg_ids = sorted(i for i, n in self.by_id.items()
                         if n["package"] == pkg and not n.get("test") and n["kind"] != "package")
        sections = dict(
            package=f"`{pkg}` (original in `{CONFIG['original'] / pkg}`, translation in "
                    f"`{CONFIG['translated']}`); ids of this package: "
                    + ", ".join(f"`{i}`" for i in pkg_ids),
            failing_tests=fails,
            conventions=f"`{CONFIG['translated'] / 'CONVENTIONS.md'}`")
        if history:
            sections["earlier_repairs_in_this_package"] = "\n".join(
                f"- {h['who']} round {h['round']}: {h['outcome']}. Diagnosis: {h['why'][:400]}"
                for h in history)
        prompt = prompt_file({"repair": "translate_repair", "last": "translate_last",
                              "decision": "translate_decision"}[role]) + "\n\n" + context(**sections)
        latest = {"results": results}
        step = f"translate {role} {pkg} round {rnd}"

        def restore_all() -> None:
            write_back(snap)
            if role == "decision":
                conv_path.write_text(conv_before, encoding="utf-8", newline="")

        def undo(msg: str) -> tuple[bool, str]:
            restore_all()
            return False, msg + "\n\nYour change was undone; the code is back to how it was."

        def check(res):
            answer = str(res.get("result", ""))
            diag = json_block(answer[answer.rfind("```json"):] if "```json" in answer else answer)
            if (isinstance(diag, dict) and diag.get("ids") == [] and isinstance(diag.get("why"), str)
                    and diag["why"].strip()):
                if self.locked.check_restore() or self.texts() != snap:
                    return undo("Your diagnosis names no ids, but code changed. Name every id "
                                "you changed, or change nothing.")
                info["diag"] = diag              # its reasons reach later rounds + report
                raise GiveUp("The agent found nothing to change: " + diag["why"])
            if not (isinstance(diag, dict) and isinstance(diag.get("ids"), list) and diag["ids"]
                    and isinstance(diag.get("why"), str)):
                return False, ("End your answer with the diagnosis as a json block: "
                               '```json\n{"ids": ["<id>", ...], "why": "..."}\n```')
            bad = [i for i in diag["ids"] if i not in self.by_id or self.by_id[i].get("test")
                   or self.by_id[i]["kind"] == "package"]
            if bad:
                return False, ("The diagnosis may name only ids of the translated code (not tests): "
                               + ", ".join(map(str, bad)))
            locked = self.locked.check_restore()
            after = self.texts()
            probs = foreign_changes(snap, after, set(diag["ids"]))
            if locked:
                return undo("You changed files that must not change (tests, build files, the "
                            "original, CONVENTIONS.md): " + ", ".join(locked))
            if probs:
                return undo("You changed code outside the ids of your diagnosis:\n- "
                            + "\n- ".join(probs) + "\nName every id you need to change.")
            if after == snap:
                return False, "You changed nothing."
            conv_diff = ""
            if role == "decision":
                conv_after = conv_path.read_text(encoding="utf-8")
                old_log = conv_before.split("## Decisions", 1)[1] if "## Decisions" in conv_before else ""
                new_log = conv_after.split("## Decisions", 1)[1] if "## Decisions" in conv_after else ""
                if conv_after == conv_before or len(new_log.strip()) <= len(old_log.strip()):
                    return undo("Record your decision in CONVENTIONS.md: change the rule where it "
                                "stands, and add a dated entry under a `## Decisions` heading at the "
                                "end of the file (what changed, why, which ids you updated).")
                conv_diff = diff(conv_before, conv_after, "CONVENTIONS.md")
            ok, cout = compile_all()
            if not ok:
                return undo("It does not compile:\n" + cout[:FEEDBACK])
            now_res, _ = run_tests(self.g, set().union(*self.tests.values()))
            now_ok = ok_tests(now_res)
            regress = sorted(before_ok - now_ok)
            if regress:
                return undo("These tests passed before your change and fail now:\n"
                            + "\n".join(f"- `{t}`: {now_res[t][1][:600]}" for t in regress[:8]))
            fixed = [t for t in failing if t in now_ok]
            if not fixed:
                still = "\n".join(f"- `{t}`: {now_res[t][1][:800]}" for t in failing[:6])
                return undo("None of the failing tests passes now:\n" + still)
            changes = "\n".join([diff(snap[r], after[r], r) for r in sorted(snap) if snap[r] != after[r]]
                                + ([conv_diff] if conv_diff else []))
            accepted, reason = self.review(step + " review", diag, changes)
            if not accepted:
                return undo("An independent reviewer compared your change with the "
                            f"{CONFIG['source_language']} code (without seeing the tests) and "
                            f"rejected it: {reason}")
            latest.update(results=now_res, diag=diag, diff=changes, review=reason, fixed=fixed)
            return True, ""

        m = self.models[role]
        try:
            ok = run_step(step, prompt, check, on_fail=restore_all,
                          tools=CONFIG["translate_tools"], info=info, model=m, retry_model=m,
                          max_attempts=CONFIG["repair_tries"])
        except BaseException:   # usage limit etc.: leave no half-done edits behind
            restore_all()
            raise
        finally:
            if role == "decision":                     # locked again, as it now stands
                self.locked.unlocked.discard(conv_path.resolve())
                if conv_key is not None:
                    self.locked.data[conv_key] = conv_path.read_bytes()
        if ok:
            self.passing = ok_tests(latest["results"])
            info.update(diag=latest["diag"], diff=latest["diff"], review=latest["review"],
                        fixed=latest["fixed"])
        return ok, latest["results"]

    # -------------------------------------------------------------- package --
    def do_package(self, pkg: str, deps: list[str]) -> dict:
        s = {"package": pkg, "units": [], "status": "", "repairs": [], "rules": []}
        ids = sorted(i for i, n in self.by_id.items()
                     if n["package"] == pkg and not n.get("test") and n["kind"] != "package")

        # 1. translate
        units = self.units(pkg)
        print(f"  {pkg}: {len(units)} units to translate"
              + (f" ({sum(u['setup'] for u in units)} with package values/setup first)" if units else ""))
        for wave in ([u for u in units if u["setup"]], [u for u in units if not u["setup"]]):
            def one(u):
                info: dict = {}
                print(f"    translating {u['name']} ({len(u['ids'])} ids, {u['loc']} lines, "
                      f"{'simple' if u['simple'] else 'complex'})")
                self.translate_unit(u, pkg, deps, info)
                s["units"].append({"name": u["name"], "ids": len(u["ids"]), "loc": u["loc"], **{
                    k: info.get(k) for k in ("passed", "attempts", "cost_usd", "duration_s",
                                             "model", "answer", "last_check")}})
                s["rules"] += proposed_rules(info.get("answer", ""))
            in_parallel_units(wave, one, CONFIG["parallel_translate"])
        left = sorted(i for i in stubs_by_id(self.main) if i in set(ids))
        ok, out = compile_all(clean=True)
        if not ok:
            info: dict = {}
            print(f"    {pkg}: the project does not compile from scratch; compile-fix agent")
            self.compile_fix(pkg, ids, out, info)
            s["compile_fix"] = {k: info.get(k) for k in ("passed", "attempts", "cost_usd",
                                                          "duration_s", "answer", "last_check")}
            ok, out = compile_all(clean=True)
        if left or not ok:
            s["status"] = "halted"
            s["halt"] = ((f"{len(left)} ids still have stubs: {', '.join(left)}. " if left else "")
                         + ("" if ok else "The project does not compile:\n" + out[:3000]))
            return s

        # 2. test
        expected = set().union(*self.tests.values()) if self.tests else set()
        mine = self.tests.get(pkg, set())
        if not mine:
            s["status"] = "done (no tests: compiles, no stubs left)"
            return s
        results, _ = run_tests(self.g, expected)
        self.passing = ok_tests(results)

        def failing_now(res):
            return sorted(t for t in mine if res[t][0] not in ("passed", "skipped"))

        s["tests_before_repair"] = f"{len(mine) - len(failing_now(results))}/{len(mine)}"
        print(f"    {pkg}: {s['tests_before_repair']} tests pass after translation")

        # 3. repair rounds, 4. last attempt
        history = []
        for role, rounds in (("repair", CONFIG["repair_rounds_max"]), ("last", CONFIG["last_rounds_max"]),
                             ("decision", CONFIG["decision_rounds_max"]), ("last", 1)):
            rnd = 0
            while failing_now(results) and rnd < rounds:
                rnd += 1
                info: dict = {}
                print(f"    {pkg}: {role} round {rnd}, {len(failing_now(results))} tests failing")
                ok, results = self.repair_round(pkg, role, rnd, results, history, info)
                entry = {"who": role, "round": rnd, "passed": ok,
                         "outcome": (f"fixed {len(info.get('fixed', []))} test(s)" if ok
                                     else "no accepted change"),
                         "why": (info.get("diag") or {}).get("why", ""),
                         **{k: info.get(k) for k in ("attempts", "cost_usd", "duration_s", "model",
                                                     "diag", "diff", "review", "fixed", "answer",
                                                     "last_check")}}
                history.append(entry)
                s["repairs"].append(entry)
                if not ok:
                    break
        fail = failing_now(results)
        s["tests_after"] = f"{len(mine) - len(fail)}/{len(mine)}"
        s["failing"] = {t: results[t][1][:1500] for t in fail}
        s["status"] = "done" if not fail else "halted"
        if fail:
            s["halt"] = f"{len(fail)} test(s) still fail: " + ", ".join(fail)
        return s

    # -------------------------------------------------------------- sweep --
    def sweep(self) -> dict:
        """Stubs outside the graph (third-party code the skeleton stubbed)."""
        s = {"package": "(stub sweep)", "units": [], "status": "", "repairs": [], "rules": []}
        known = set(self.by_id)
        files = [f for f in self.main
                 if any(i not in known for i in TODO.findall(f.read_text(encoding="utf-8", errors="replace")))]
        for f in files:
            r = rel(f)
            snap = self.texts()
            info: dict = {}
            prompt = prompt_file("translate_sweep") + "\n\n" + context(
                file=f"`{f}`", conventions=f"`{CONFIG['translated'] / 'CONVENTIONS.md'}`")

            def check(_res, r=r, snap=snap):
                locked = self.locked.check_restore()
                after = self.texts()
                other = [x for x in snap if x != r and snap[x] != after.get(x)]
                msgs = []
                if locked:
                    msgs.append("Files that must not change were put back: " + ", ".join(locked))
                if other:
                    msgs.append("Change only your file; you changed: " + ", ".join(other))
                if TODO.findall(after[r]):
                    msgs.append(f"`{CONFIG['todo_text']}` stubs are left in {r}")
                ok, cout = compile_all()
                if not ok:
                    msgs.append("It does not compile:\n" + cout[:FEEDBACK])
                return not msgs, "\n\n".join(msgs)

            print(f"    stub sweep: {r}")
            run_step(f"translate sweep {r}", prompt, check, on_fail=lambda snap=snap: write_back(snap),
                     tools=CONFIG["translate_tools"], info=info, model=self.models["unit"])
            s["units"].append({"name": r, **{k: info.get(k) for k in (
                "passed", "attempts", "cost_usd", "duration_s", "model", "answer", "last_check")}})
        s["status"] = "done" if all(u.get("passed") for u in s["units"]) else "halted"
        return s


# -------------------------------------------------------------------- report --
def report(s: dict) -> None:
    cost = sum((u.get("cost_usd") or 0) for u in s["units"]) + sum((r.get("cost_usd") or 0) for r in s["repairs"]) \
        + ((s.get("compile_fix") or {}).get("cost_usd") or 0)
    first = sum(1 for u in s["units"] if u.get("passed") and u.get("attempts") == 1)
    summary = [f"- **Status:** {s['status']}" + (f" — {s['halt'][:600]}" if s.get("halt") else ""),
               f"- **Units:** {len(s['units'])} translated, {first} on the first attempt, "
               f"{sum(1 for u in s['units'] if not u.get('passed'))} failed",
               f"- **Tests:** {s.get('tests_before_repair', '-')} after translation, "
               f"{s.get('tests_after', s.get('tests_before_repair', '-'))} at the end",
               f"- **Cost (Claude, notional on a subscription):** ${cost:.2f}"]
    blocks = []
    if s["units"]:
        rows = ["| Unit | Ids | Orig. lines | Model | Attempts | Result |", "|---|---|---|---|---|---|"]
        for u in s["units"]:
            rows.append(f"| {u['name']} | {u.get('ids', '')} | {u.get('loc', '')} | {u.get('model') or ''} | "
                        f"{u.get('attempts')} | {'PASS' if u.get('passed') else 'FAILED'} |")
        blocks.append(("Units", "\n".join(rows)))
        bad = [u for u in s["units"] if not u.get("passed")]
        for u in bad:
            blocks.append((f"Failed unit: {u['name']}", f"```\n{u.get('last_check', '')}\n```"))
    if s.get("compile_fix"):
        cf = s["compile_fix"]
        blocks.append(("Compile fix", step_line("Compile-fix agent", cf) + "\n\n" + (cf.get("answer") or "")))
    for r in s["repairs"]:
        title = {"last": "Last attempt", "decision": "Design decision (may change CONVENTIONS.md)"}.get(
            r["who"], "Repair") + f" round {r['round']}"
        body = [step_line(f"{title} ({r.get('model')})", r)]
        if r.get("passed"):
            body += [f"**Fixed:** {', '.join(f'`{t}`' for t in r.get('fixed') or [])}",
                     f"**Diagnosis** (ids: {', '.join(f'`{i}`' for i in (r.get('diag') or {}).get('ids', []))}): "
                     f"{(r.get('diag') or {}).get('why', '')}",
                     f"**Independent reviewer (never saw the tests):** accepted. {r.get('review', '')}",
                     f"```diff\n{r.get('diff', '')}\n```"]
        else:
            body.append(f"No change accepted. Last check:\n```\n{(r.get('last_check') or '')[:2500]}\n```")
        blocks.append((title, "\n\n".join(body)))
    if s.get("failing"):
        blocks.append(("Still failing", "\n".join(f"- `{t}`: {txt[:300]!r}" for t, txt in s["failing"].items())))
    if s["rules"]:
        blocks.append(("Convention rules proposed by the agents (not applied; review them)",
                       "\n".join(f"- {r}" for r in s["rules"])))
    append_section(CONFIG["translate_report"], "Translate report", s["package"], summary, blocks)


# ---------------------------------------------------------------------- main --
def final_check(t: "Translate") -> None:
    """From scratch: clean, compile, every ported test. Leftover build output from the
    run cannot help here; this is the result CI will see."""
    ok, out = compile_all(clean=True)
    fail: list = []
    if not ok:
        msg = "the translation does NOT compile from scratch"
        print(f"\nfinal check: {msg}:\n{out[:3000]}")
    else:
        expected = set().union(*t.tests.values()) if t.tests else set()
        res, _ = run_tests(t.g, expected)
        fail = sorted(i for i in expected if i not in ok_tests(res))
        msg = (f"compiles from scratch; {len(expected) - len(fail)}/{len(expected)} ported tests pass"
               + ("; failing: " + ", ".join(fail) if fail else ""))
        print(f"\nfinal check: {msg}")
    log({"phase": "translate", "step": "final check", "passed": ok and not fail,
         "output_tail": msg})
    append_section(CONFIG["translate_report"], "Final check", "from scratch",
                   [f"- **Result:** {msg}"], [])


def cmd_translate(args) -> None:
    g = load_graph()
    order = package_order(g)
    if args.package and args.package not in order:
        raise SystemExit(f"Unknown package {args.package!r}; packages: {', '.join(order)}")
    if not build_commands()[0]:
        raise SystemExit("No translated/build.json: run the skeleton phase first.")
    t = Translate(g, args.keep_going)
    if args.fresh:
        t.state = {}
    left = anchor_stubs(t.main)
    if left:
        print("  note: stubs that stay inside another id's code: " + ", ".join(left))
    imports = defaultdict(set)
    for e in g["edges"]:
        if e["kind"] == "imports":
            imports[e["from"].removeprefix("pkg:")].add(e["to"].removeprefix("pkg:"))
    print(f"translate: packages in order: {', '.join(order)}")
    ok, out = compile_all(clean=True)
    if not ok:   # the package it belongs to fixes it (clean compile + compile-fix agent)
        print("  note: the translation does not compile from scratch yet:\n"
              + errors_in(out, [rel(f) for f in t.main])[:1500])
    halted = False
    for pkg in order:
        if args.package and pkg != args.package:
            continue
        st = t.state.get(pkg, {}).get("status", "")
        if st.startswith("done") and not args.package:
            print(f"  {pkg}: done earlier, skipped")
            continue
        s = t.do_package(pkg, sorted(imports[pkg]))
        report(s)
        t.state[pkg] = {"status": s["status"], "time": now()}
        t.save()
        (t.work / f"{pkg.replace('/', '_') or 'main'}.json").write_text(json.dumps(s, indent=2, default=str))
        log({"phase": "translate", "package": pkg, "status": s["status"]})
        print(f"  {pkg}: {s['status']}" + (f" ({s.get('tests_after')} tests pass)" if s.get("tests_after") else ""))
        if s["status"] == "halted":
            print(f"  {pkg}: {s.get('halt', '')[:800]}")
            if not args.keep_going:
                print(f"\nHALT: later packages build on {pkg}. Fix the cause (see "
                      f"{CONFIG['translate_report']} and {CONFIG['needs_human']}), then rerun; "
                      "finished packages are skipped. (--keep-going continues past a failing package.)")
                halted = True
                break
    if not halted and not args.package:
        s = t.sweep()
        if s["units"]:
            report(s)
        final_check(t)
    print(f"\ntranslate: report in {CONFIG['translate_report']}, state in {t.state_file}")
