"""skeleton: target-language frame of every package, no logic yet -> translated/.

0. build setup (phases/build_setup.py), once, if translated/build.json is missing.
1. Writer: one agent job per package, in package-level order (token first). It
   reads the original source at the graph's line ranges and writes stubs:
   declarations with real names and signatures, all logic stopping with
   "TODO: <id>". Each id is marked once as `<comment> go: <id>`, which later
   doubles as the original -> translation map.
2. Reviewer: one reviewer agent for the whole skeleton (the same conversation
   continues from package to package within a run) checks each new package
   against the original and CONVENTIONS.md and fixes what it finds. If its
   check fails, translated/ is restored to how the writer left it.

Check (no AI), after every job:
  a. everything in translated/ compiles (the "compile" command in build.json)
  b. every non-test graph id appears exactly once as a marker (writer: its
     package; reviewer: every package written so far)
  c. no two source paths differ only in upper/lowercase
Packages whose ids are already all there are skipped, so a rerun continues
where the last one stopped. Nothing is committed.

Report: agent/reports/skeleton_report.md gets one section per package (writer
summary, reviewer findings, CONVENTIONS.md changes, attempts, cost, time).
"""
from __future__ import annotations

import re
import sys
from collections import Counter, defaultdict

from ..config import CONFIG
from ..graphs import decl_nodes, load_graph
from ..report import append_section, diff, step_line
from ..step import run_step
from ..util import context, prompt_file
from .build_setup import ensure_build_setup, run_build

# `<line comment> go: <id>`, whatever the comment syntax (//, #, --, ;)
MARKER = re.compile(r"^\s*(?://|#|--|;;?)\s*" + re.escape(CONFIG["marker"]) + r"\s*(\S+)", re.M)


# ------------------------------------------------------------------ checks --
def source_files() -> list:
    """Target-language source files in translated/ (CONFIG['target_ext'])."""
    if not CONFIG["translated"].exists():
        return []
    return sorted(CONFIG["translated"].rglob("*" + CONFIG["target_ext"]))


def markers() -> Counter:
    """How often each marker id appears in translated/."""
    c = Counter()
    for f in source_files():
        c.update(MARKER.findall(f.read_text(encoding="utf-8", errors="replace")))
    return c


def missing_ids(ids: list[str], seen: Counter) -> list[str]:
    return [i for i in ids if seen[i] == 0]


def case_clashes() -> list[str]:
    """Source files and their folders whose paths differ only in upper/lowercase."""
    paths = set()
    for f in source_files():
        rel = f.relative_to(CONFIG["translated"])
        paths.add(rel.as_posix())
        paths.update(p.as_posix() for p in rel.parents if p.as_posix() != ".")
    groups = defaultdict(list)
    for p in paths:
        groups[p.lower()].append(p)
    return [" vs ".join(sorted(v)) for v in groups.values() if len(v) > 1]


def check_package(ids: list[str], all_ids: set[str]) -> tuple[bool, str]:
    problems = []
    ok, out = run_build("compile")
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


# ----------------------------------------------------------------- helpers --
def package_order(g: dict) -> list[str]:
    return [p.removeprefix("pkg:") for p, lvl in
            sorted(g["package_levels"].items(), key=lambda kv: (kv[1], kv[0]))]


def conventions_text() -> str:
    p = CONFIG["translated"] / "CONVENTIONS.md"
    return p.read_text(encoding="utf-8") if p.exists() else ""


def snapshot() -> dict:
    """Source files + CONVENTIONS.md, to undo a review that breaks the check."""
    files = source_files() + [CONFIG["translated"] / "CONVENTIONS.md"]
    return {f: f.read_bytes() for f in files if f.exists()}


def restore(snap: dict) -> None:
    for f in source_files():
        if f not in snap:
            f.unlink()
    for f, data in snap.items():
        f.parent.mkdir(parents=True, exist_ok=True)
        f.write_bytes(data)


def report(pkg: str, n_ids: int, writer: dict, conv_writer: str,
           reviewer: dict | None = None, conv_review: str = "") -> None:
    summary = [step_line("Writer", writer)]
    blocks = [("Writer summary", writer.get("answer", ""))]
    if not writer.get("passed"):
        blocks.append(("Last check output", f"```\n{writer.get('last_check', '')}\n```"))
    blocks.append(("CONVENTIONS.md changes by the writer", f"```diff\n{conv_writer}\n```"))
    if reviewer is not None:
        summary.append(step_line("Reviewer", reviewer)
                       + ("" if reviewer.get("passed") else " (review undone)"))
        blocks.append(("Reviewer findings", reviewer.get("answer", "")))
        if not reviewer.get("passed"):
            blocks.append(("Last check output", f"```\n{reviewer.get('last_check', '')}\n```"))
        blocks.append(("CONVENTIONS.md changes by the reviewer", f"```diff\n{conv_review}\n```"))
    append_section(CONFIG["skeleton_report"], "Skeleton report", f"{pkg} ({n_ids} ids)",
                   summary, blocks)


# -------------------------------------------------------------------- main --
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
    instructions = prompt_file("skeleton")
    review_instructions = prompt_file("skeleton_review")
    if not ensure_build_setup():
        print("Stopping.")
        return

    def written() -> list[str]:
        seen = markers()
        return [p for p in order if pkg_ids[p] and not missing_ids(pkg_ids[p], seen)]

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
        built = [p for p in written() if p != pkg]
        deps = sorted(set(imports[pkg]))
        not_built = [d for d in deps if d not in built]
        if not_built:
            print(f"  {pkg}: note, depends on packages without a skeleton yet: {', '.join(not_built)}")
        package = (f"`{pkg}` (original source in `{CONFIG['original'] / pkg}`; "
                   f"file paths below are relative to `{CONFIG['original']}`)")
        listing = f"{len(ids)} ids:\n" + "\n".join(
            f"- `{n['id']}` ({n['kind']}) {n['file']}:{n['line']}-{n['end_line']}" for n in pkg_nodes)

        # 1. writer
        prompt = instructions + "\n\n" + context(
            package=package,
            ids_to_write=listing,
            depends_on=", ".join(f"`{d}`" for d in deps) or "nothing (no project imports)",
            already_built="Packages with a skeleton in `translated/`: "
                          + (", ".join(f"`{p}`" for p in built) or "none yet; you are the first")
                          + ". Read `translated/CONVENTIONS.md` and the code of the packages "
                            "you depend on, and use their exact names.",
        )
        conv0 = conventions_text()
        writer: dict = {}
        print(f"  agent writes skeleton of {pkg} ({len(ids)} ids)")
        ok = run_step(f"skeleton {pkg}", prompt, lambda _res: check_package(ids, all_ids),
                      tools=CONFIG["skeleton_tools"], info=writer)
        conv1 = conventions_text()
        if not ok:
            report(pkg, len(ids), writer, diff(conv0, conv1, "CONVENTIONS.md"))
            failed.append(pkg)
            print(f"    {pkg} failed; see {CONFIG['needs_human']} and {CONFIG['skeleton_report']}. "
                  "Stopping: later packages build on it.")
            break

        # 2. reviewer (same conversation for every package in this run)
        now_written = written()
        written_ids = [i for p in now_written for i in pkg_ids[p]]
        review_context = context(
            package_to_review=f"{package}\n\n{listing}",
            packages_written_so_far=", ".join(f"`{p}`" for p in now_written),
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
        report(pkg, len(ids), writer, diff(conv0, conv1, "CONVENTIONS.md"),
               reviewer, diff(conv1, conventions_text(), "CONVENTIONS.md"))
        if not reviewer.get("passed"):
            print(f"    review of {pkg} failed its check; review undone, writer's version kept.")
        done.append(pkg)

    print(f"\nskeleton: {len(done)} packages done"
          + (f", failed: {', '.join(failed)}" if failed else "")
          + f". Output in {CONFIG['translated']}/, report in {CONFIG['skeleton_report']} "
            "(not committed: review and commit it yourself).")
