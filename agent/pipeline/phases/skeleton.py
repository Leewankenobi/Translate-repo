"""skeleton: target-language frame of every package, no logic yet -> translated/.

0. build setup (once, if translated/build.json is missing): an agent picks the
   build tool, adds it via its wrapper and writes translated/build.json with
   the compile and test commands. Check: the compile command succeeds.
1. One agent job per package, in package-level order (token first). The agent
reads the original source at the graph's line ranges and writes stubs:
signatures, fields and constants; every body throws "TODO: <go id>". Each Go
id is marked once as `// go: <id>`, which later doubles as the Go -> Java map.

Check (no AI), after every job:
  a. everything in translated/ compiles (the "compile" command in build.json)
  b. every non-test graph id of the package appears exactly once as // go: <id>
  c. no two paths in translated/ differ only in upper/lowercase
2. Review: one reviewer agent for the whole skeleton (the same conversation
   continues from package to package within a run) checks each new package
   against the original and CONVENTIONS.md, fixes what it finds, and the
   check runs again over every package written so far. If the review fails
   its check, translated/ is restored to how the writer left it.
Packages whose ids are already all there are skipped, so a rerun continues
where the last one stopped. Nothing is committed.

Report: agent/reports/skeleton_report.md gets one section per package (writer
summary, reviewer findings, CONVENTIONS.md changes, attempts, cost, time).
"""
from __future__ import annotations

import difflib
import json
import re
import sys
from collections import Counter, defaultdict

from ..config import CONFIG
from ..graphs import decl_nodes, load_graph
from ..step import run_step
from ..util import context, now, prompt_file, sh

# `<line comment> go: <id>`, whatever the comment syntax (//, #, --, ;)
MARKER = re.compile(r"^\s*(?://|#|--|;;?)\s*" + re.escape(CONFIG["marker"]) + r"\s*(\S+)", re.M)


def package_order(g: dict) -> list[str]:
    return [p.removeprefix("pkg:") for p, lvl in
            sorted(g["package_levels"].items(), key=lambda kv: (kv[1], kv[0]))]


def java_files() -> list:
    """Target-language source files in translated/ (CONFIG['target_ext'])."""
    if not CONFIG["translated"].exists():
        return []
    return sorted(CONFIG["translated"].rglob("*" + CONFIG["target_ext"]))


def markers() -> Counter:
    """How often each `// go: <id>` appears in translated/."""
    c = Counter()
    for f in java_files():
        c.update(MARKER.findall(f.read_text(encoding="utf-8", errors="replace")))
    return c


def missing_ids(ids: list[str], seen: Counter) -> list[str]:
    return [i for i in ids if seen[i] == 0]


def build_commands() -> tuple[dict | None, str]:
    """translated/build.json, written by the build-setup agent."""
    p = CONFIG["translated"] / "build.json"
    if not p.exists():
        return None, f"{p} does not exist."
    try:
        b = json.loads(p.read_text(encoding="utf-8"))
    except json.JSONDecodeError as e:
        return None, f"{p} is not valid JSON: {e}"
    if not isinstance(b, dict):
        return None, f"{p} must be a JSON object."
    bad = [k for k in ("tool", "compile", "test") if not isinstance(b.get(k), str) or not b[k].strip()]
    if bad:
        return None, f"{p} needs non-empty strings for: {', '.join(bad)}"
    return b, ""


def compile_all() -> tuple[bool, str]:
    b, problem = build_commands()
    if not b:
        return False, problem
    return sh(["sh", "-c", b["compile"]], cwd=CONFIG["translated"])


def check_build_setup(_res) -> tuple[bool, str]:
    b, problem = build_commands()
    if not b:
        return False, problem
    ok, out = compile_all()
    return ok, "" if ok else f"The compile command `{b['compile']}` failed:\n{out[-4000:]}"


def build_setup() -> bool:
    print(f"  agent sets up the build tool ({CONFIG['translated']}/build.json)")
    prompt = prompt_file("build_setup") + "\n\n" + context(
        original_project=f"`{CONFIG['original']}`",
        target_folder=f"`{CONFIG['translated']}`",
    )
    return run_step("build setup", prompt, check_build_setup, tools=CONFIG["skeleton_tools"])


def case_clashes() -> list[str]:
    """Source files and their folders whose paths differ only in upper/lowercase."""
    paths = set()
    for f in java_files():
        rel = f.relative_to(CONFIG["translated"])
        paths.add(rel.as_posix())
        paths.update(p.as_posix() for p in rel.parents if p.as_posix() != ".")
    groups = defaultdict(list)
    for p in paths:
        groups[p.lower()].append(p)
    return [" vs ".join(sorted(v)) for v in groups.values() if len(v) > 1]


def check_package(ids: list[str], all_ids: set[str]) -> tuple[bool, str]:
    problems = []
    ok, out = compile_all()
    if not ok:
        problems.append("a. the compile command failed:\n" + out[-4000:])
    seen = markers()
    m = CONFIG["marker"]
    miss = missing_ids(ids, seen)
    if miss:
        problems.append(f"b. {len(miss)} ids have no `{m} <id>` marker: " + ", ".join(miss[:60]))
    twice = [i for i in ids if seen[i] > 1]
    if twice:
        problems.append("b. ids marked more than once (must be exactly once): " + ", ".join(twice))
    unknown = sorted(i for i in seen if i not in all_ids)
    if unknown:
        problems.append("b. markers for ids that are not in the graph: " + ", ".join(unknown[:40]))
    clashes = case_clashes()
    if clashes:
        problems.append("c. paths that differ only in upper/lowercase: " + "; ".join(clashes))
    return not problems, "\n\n".join(problems)


def fill(prompt: str) -> str:
    return (prompt.replace("{source}", CONFIG["source_language"])
            .replace("{target}", CONFIG["target_language"])
            .replace("{marker}", CONFIG["marker"]))


def conventions_text() -> str:
    p = CONFIG["translated"] / "CONVENTIONS.md"
    return p.read_text(encoding="utf-8") if p.exists() else ""


def snapshot() -> dict:
    """Source files + CONVENTIONS.md, to undo a review that breaks the check."""
    files = java_files() + [CONFIG["translated"] / "CONVENTIONS.md"]
    return {f: f.read_bytes() for f in files if f.exists()}


def restore(snap: dict) -> None:
    for f in java_files():
        if f not in snap:
            f.unlink()
    for f, data in snap.items():
        f.parent.mkdir(parents=True, exist_ok=True)
        f.write_bytes(data)


def diff(before: str, after: str) -> str:
    d = "".join(difflib.unified_diff(before.splitlines(True), after.splitlines(True),
                                     "CONVENTIONS.md before", "CONVENTIONS.md after"))
    return d or "(no changes)"


def report(pkg: str, n_ids: int, writer: dict, conv_writer: str,
           reviewer: dict | None, conv_review: str | None) -> None:
    """Append one readable section per package to the skeleton report."""
    def step_line(name: str, i: dict) -> str:
        return (f"- **{name}:** {'PASS' if i.get('passed') else 'FAILED'} after "
                f"{i.get('attempts', 0)} attempt(s), ${i.get('cost_usd', 0):.2f}, "
                f"{i.get('duration_s', 0)} s")
    parts = [f"\n## {pkg} ({n_ids} ids), {now()}\n", step_line("Writer", writer)]
    if reviewer is not None:
        parts.append(step_line("Reviewer", reviewer)
                     + ("" if reviewer.get("passed") else " (review undone)"))
    parts.append(f"\n### Writer summary\n\n{writer.get('answer', '').strip() or '(none)'}\n")
    if not writer.get("passed"):
        parts.append(f"### Last check output\n\n```\n{writer.get('last_check', '')}\n```\n")
    parts.append(f"### CONVENTIONS.md changes by the writer\n\n```diff\n{conv_writer}\n```\n")
    if reviewer is not None:
        parts.append(f"### Reviewer findings\n\n{reviewer.get('answer', '').strip() or '(none)'}\n")
        if not reviewer.get("passed"):
            parts.append(f"### Last check output\n\n```\n{reviewer.get('last_check', '')}\n```\n")
        parts.append(f"### CONVENTIONS.md changes by the reviewer\n\n```diff\n{conv_review}\n```\n")
    path = CONFIG["skeleton_report"]
    path.parent.mkdir(parents=True, exist_ok=True)
    if not path.exists():
        path.write_text("# Skeleton report\n\nOne section per package, newest last. "
                        "Written by `agent/run.py skeleton`.\n", encoding="utf-8")
    with path.open("a", encoding="utf-8") as f:
        f.write("\n".join(parts))


def cmd_skeleton(args) -> None:
    g = load_graph()
    order = package_order(g)
    if args.package and args.package not in order:
        sys.exit(f"Unknown package {args.package!r}; packages: {', '.join(order)}")
    nodes = decl_nodes(g, test=False)
    all_ids = {n["id"] for n in nodes}
    by_pkg = defaultdict(list)
    for n in nodes:
        by_pkg[n["package"]].append(n)
    pkg_ids = {p: [n["id"] for n in by_pkg[p]] for p in order}
    imports = defaultdict(list)
    for e in g["edges"]:
        if e["kind"] == "imports":
            imports[e["from"].removeprefix("pkg:")].append(e["to"].removeprefix("pkg:"))
    instructions = fill(prompt_file("skeleton"))
    review_instructions = fill(prompt_file("skeleton_review"))
    CONFIG["translated"].mkdir(parents=True, exist_ok=True)
    if not (CONFIG["translated"] / "build.json").exists():
        if not build_setup():
            print(f"    build setup failed; see {CONFIG['needs_human']}. Stopping.")
            return

    done, failed = [], []
    reviewer_session = None   # one reviewer conversation for the whole run
    for pkg in order:
        if args.package and pkg != args.package:
            continue
        pkg_nodes = sorted(by_pkg[pkg], key=lambda n: (n["file"], n["line"]))
        ids = [n["id"] for n in pkg_nodes]
        if not missing_ids(ids, markers()):
            print(f"  {pkg}: already there, skipped")
            done.append(pkg)
            continue
        deps = sorted(set(imports[pkg]))
        built = [p for p in order if p != pkg and pkg_ids[p] and not missing_ids(pkg_ids[p], markers())]
        not_built = [d for d in deps if d not in built]
        if not_built:
            print(f"  {pkg}: note, depends on packages without a skeleton yet: {', '.join(not_built)}")
        listing = "\n".join(f"- `{n['id']}` ({n['kind']}) {n['file']}:{n['line']}-{n['end_line']}"
                            for n in pkg_nodes)
        prompt = instructions + "\n\n" + context(
            package=f"`{pkg}` (original source in `{CONFIG['original'] / pkg}`; "
                    f"file paths below are relative to `{CONFIG['original']}`)",
            ids_to_write=f"{len(ids)} ids:\n{listing}",
            depends_on=", ".join(f"`{d}`" for d in deps) or "nothing (no project imports)",
            already_built="Packages with a skeleton in `translated/`: "
                          + (", ".join(f"`{p}`" for p in built) or "none yet; you are the first")
                          + ". Read `translated/CONVENTIONS.md` and the code of the packages "
                            "you depend on, and use their exact names.",
        )

        # 1. writer
        conv0 = conventions_text()
        writer: dict = {}
        print(f"  agent writes skeleton of {pkg} ({len(ids)} ids)")
        ok = run_step(f"skeleton {pkg}", prompt, lambda _res: check_package(ids, all_ids),
                      tools=CONFIG["skeleton_tools"], info=writer)
        conv1 = conventions_text()
        if not ok:
            report(pkg, len(ids), writer, diff(conv0, conv1), None, None)
            failed.append(pkg)
            print(f"    {pkg} failed; see {CONFIG['needs_human']} and {CONFIG['skeleton_report']}. "
                  "Stopping: later packages build on it.")
            break

        # 2. reviewer (same conversation for every package in this run)
        written = [p for p in order if pkg_ids[p] and not missing_ids(pkg_ids[p], markers())]
        written_ids = [i for p in written for i in pkg_ids[p]]
        review_context = context(
            package_to_review=f"`{pkg}` (original source in `{CONFIG['original'] / pkg}`; "
                              f"file paths below are relative to `{CONFIG['original']}`)\n\n"
                              f"{len(ids)} ids:\n{listing}",
            packages_written_so_far=", ".join(f"`{p}`" for p in written),
            writer_summary=writer.get("answer", "").strip() or "(none)",
        )
        review_prompt = (review_instructions + "\n\n" + review_context if reviewer_session is None
                         else "The next package is written. Review it the same way, keeping your "
                              "earlier judgments consistent.\n\n" + review_context)
        snap = snapshot()
        reviewer: dict = {}
        print(f"  agent reviews skeleton of {pkg}")
        run_step(f"skeleton review {pkg}", review_prompt,
                 lambda _res: check_package(written_ids, all_ids), on_fail=lambda: restore(snap),
                 tools=CONFIG["skeleton_tools"], session=reviewer_session, info=reviewer)
        reviewer_session = reviewer.get("session") or reviewer_session
        report(pkg, len(ids), writer, diff(conv0, conv1), reviewer, diff(conv1, conventions_text()))
        if not reviewer.get("passed"):
            print(f"    review of {pkg} failed its check; review undone, writer's version kept.")
        done.append(pkg)

    print(f"\nskeleton: {len(done)} packages done"
          + (f", failed: {', '.join(failed)}" if failed else "")
          + f". Output in {CONFIG['translated']}/, report in {CONFIG['skeleton_report']} "
            "(not committed: review and commit it yourself).")
