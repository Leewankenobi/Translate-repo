#!/usr/bin/env python3
"""Acceptance check for agent/graph.py (no AI involved).

Runs graph.py on the original Go project and verifies graph.json against
facts computed independently here (go list + simple source scans).

Usage:
    python agent/checks/check_graph.py original/goruby-master [--graph-script agent/graph.py]

Exit code 0 = all checks passed, 1 = at least one failed. Failures are printed
one per line so they can be fed straight back to the agent.
"""
from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
from collections import defaultdict
from pathlib import Path

MODULE_PATH = "github.com/goruby/goruby"  # import path the original expects
REQUIRED_NODE_KEYS = {"id", "kind", "package", "file", "line", "end_line", "loc", "test"}
NODE_KINDS = {"package", "func", "method", "type", "var", "const"}
REQUIRED_EDGE_KEYS = {"from", "to", "kind", "evidence"}
FUNC_RE = re.compile(r"^func\s")
TIMEOUT_S = 300

failures: list[str] = []


def fail(msg: str) -> None:
    failures.append(msg)


# ---------------------------------------------------------------- go facts --
def stage_gopath(original: Path) -> tuple[Path, Path]:
    """Copy the project into a temp GOPATH (copy, not symlink: works on Windows)."""
    gopath = Path(tempfile.mkdtemp(prefix="checkgraph_gopath_"))
    dest = gopath / "src" / Path(MODULE_PATH)
    shutil.copytree(original, dest, ignore=shutil.ignore_patterns(".git"))
    return gopath, dest


def go_list(original: Path) -> list[dict]:
    gopath, dest = stage_gopath(original)
    env = {**os.environ, "GOPATH": str(gopath), "GO111MODULE": "off", "GOFLAGS": ""}
    try:
        out = subprocess.run(
            ["go", "list", "-e", "-json", "./..."],
            cwd=dest, env=env, capture_output=True, text=True, check=True,
        ).stdout
    finally:
        shutil.rmtree(gopath, ignore_errors=True)
    pkgs, dec = [], json.JSONDecoder()
    i = 0
    while i < len(out):
        while i < len(out) and out[i].isspace():
            i += 1
        if i >= len(out):
            break
        obj, i = dec.raw_decode(out, i)
        pkgs.append(obj)
    return [p for p in pkgs if "/vendor/" not in p["ImportPath"]]


def rel_pkg(import_path: str) -> str:
    """github.com/goruby/goruby/object -> object ; module root -> '.'"""
    if import_path == MODULE_PATH:
        return "."
    return import_path[len(MODULE_PATH) + 1:]


# --------------------------------------------------------------- graph algos --
def tarjan_scc(nodes: list[str], adj: dict[str, list[str]]) -> dict[str, int]:
    """Iterative Tarjan. Returns node -> component index."""
    index, low, on_stack, comp = {}, {}, set(), {}
    stack, counter, comp_id = [], 0, 0
    for root in nodes:
        if root in index:
            continue
        work = [(root, iter(adj.get(root, ())))]
        index[root] = low[root] = counter
        counter += 1
        stack.append(root)
        on_stack.add(root)
        while work:
            v, it = work[-1]
            advanced = False
            for w in it:
                if w not in index:
                    index[w] = low[w] = counter
                    counter += 1
                    stack.append(w)
                    on_stack.add(w)
                    work.append((w, iter(adj.get(w, ()))))
                    advanced = True
                    break
                if w in on_stack:
                    low[v] = min(low[v], index[w])
            if advanced:
                continue
            work.pop()
            if work:
                low[work[-1][0]] = min(low[work[-1][0]], low[v])
            if low[v] == index[v]:
                while True:
                    w = stack.pop()
                    on_stack.discard(w)
                    comp[w] = comp_id
                    if w == v:
                        break
                comp_id += 1
    return comp


def check_levels(label: str, ids: list[str], edges: list[tuple[str, str]],
                 levels: dict, sccs: list | None) -> None:
    """Edge u->v means u depends on v. Require level[u] > level[v] across SCCs,
    equal levels inside an SCC, and levels starting at 0."""
    idset = set(ids)
    adj = defaultdict(list)
    for u, v in edges:
        if u in idset and v in idset:
            adj[u].append(v)
    comp = tarjan_scc(sorted(ids), adj)

    missing = [i for i in ids if i not in levels]
    if missing:
        fail(f"{label}: {len(missing)} nodes have no level, e.g. {missing[:5]}")
        return
    for u, v in edges:
        if u not in idset or v not in idset:
            continue
        if comp[u] == comp[v]:
            if levels[u] != levels[v]:
                fail(f"{label}: {u} and {v} are in the same cycle but have levels "
                     f"{levels[u]} and {levels[v]}")
        elif not levels[u] > levels[v]:
            fail(f"{label}: edge {u} -> {v} but level {levels[u]} is not > {levels[v]}")
    if ids and min(levels[i] for i in ids) != 0:
        fail(f"{label}: lowest level should be 0")

    if sccs is not None:
        expected = defaultdict(set)
        for n, c in comp.items():
            expected[c].add(n)
        want = sorted(sorted(s) for s in expected.values() if len(s) > 1)
        got = sorted(sorted(s) for s in sccs if len(s) > 1)
        if want != got:
            fail(f"{label}: cycles (sccs with >1 node) differ from recomputed ones. "
                 f"expected {len(want)} cycles, got {len(got)}; "
                 f"first expected: {want[:1]}, first got: {got[:1]}")


# -------------------------------------------------------------------- main --
def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("original", type=Path)
    ap.add_argument("--graph-script", type=Path, default=Path("agent/graph.py"))
    args = ap.parse_args()
    original = args.original.resolve()

    if not args.graph_script.exists():
        print(f"FAIL: {args.graph_script} does not exist")
        return 1

    # 1. graph.py runs, twice, deterministically
    outputs = []
    with tempfile.TemporaryDirectory() as tmp:
        for n in (1, 2):
            out = Path(tmp) / f"graph{n}.json"
            try:
                r = subprocess.run(
                    [sys.executable, str(args.graph_script), str(original), "-o", str(out)],
                    capture_output=True, text=True, timeout=TIMEOUT_S,
                )
            except subprocess.TimeoutExpired:
                print(f"FAIL: graph.py took longer than {TIMEOUT_S}s")
                return 1
            if r.returncode != 0:
                print(f"FAIL: graph.py exited with {r.returncode}\n--- stderr ---\n{r.stderr[-3000:]}")
                return 1
            if not out.exists():
                print("FAIL: graph.py exited 0 but did not write the -o file")
                return 1
            outputs.append(out.read_bytes())
    if outputs[0] != outputs[1]:
        fail("output is not deterministic: two runs produced different graph.json")
    try:
        g = json.loads(outputs[0])
    except json.JSONDecodeError as e:
        print(f"FAIL: output is not valid JSON: {e}")
        return 1

    # 2. schema
    for key in ("nodes", "edges", "sccs", "levels", "package_levels"):
        if key not in g:
            fail(f"top-level key '{key}' missing")
    if failures:
        return report()
    nodes, edges = g["nodes"], g["edges"]
    by_id = {}
    for n in nodes:
        miss = REQUIRED_NODE_KEYS - n.keys()
        if miss:
            fail(f"node {n.get('id')} missing keys {sorted(miss)}")
            continue
        if n["kind"] not in NODE_KINDS:
            fail(f"node {n['id']} has unknown kind '{n['kind']}'")
        if n["id"] in by_id:
            fail(f"duplicate node id {n['id']}")
        by_id[n["id"]] = n
    for e in edges:
        miss = REQUIRED_EDGE_KEYS - e.keys()
        if miss:
            fail(f"edge {e} missing keys {sorted(miss)}")
            continue
        for end in ("from", "to"):
            if e[end] not in by_id:
                fail(f"edge {e['from']} -> {e['to']}: '{e[end]}' is not a node id")
    if failures:
        return report()

    # 3. evidence must point at real source text
    file_cache: dict[str, list[str]] = {}
    bad_evidence = 0
    for e in edges:
        ev = e["evidence"]
        try:
            f, line, text = ev["file"], int(ev["line"]), str(ev["text"]).strip()
        except (KeyError, TypeError, ValueError):
            fail(f"edge {e['from']} -> {e['to']}: evidence needs file, line, text")
            continue
        if f not in file_cache:
            p = original / f
            file_cache[f] = p.read_text(encoding="utf-8").splitlines() if p.is_file() else []
        lines = file_cache[f]
        if not (1 <= line <= len(lines)) or not text or text not in lines[line - 1]:
            bad_evidence += 1
            if bad_evidence <= 10:
                fail(f"edge {e['from']} -> {e['to']}: evidence text {text!r} "
                     f"not found on {f}:{line}")
    if bad_evidence > 10:
        fail(f"... {bad_evidence - 10} more edges with bad evidence")

    # 4. packages and imports match go list exactly
    pkgs = go_list(original)
    pkg_nodes = {n["package"]: n["id"] for n in nodes if n["kind"] == "package"}
    expected_pkg_edges = set()
    for p in pkgs:
        name = rel_pkg(p["ImportPath"])
        if name not in pkg_nodes:
            fail(f"package '{name}' has no package node (use the dir relative to the "
                 f"project root, '.' for the root)")
        for imp in p.get("Imports", []):
            if imp.startswith(MODULE_PATH + "/") and "/vendor/" not in imp:
                expected_pkg_edges.add((name, rel_pkg(imp)))
    id_to_pkg = {v: k for k, v in pkg_nodes.items()}
    got_pkg_edges = {
        (id_to_pkg[e["from"]], id_to_pkg[e["to"]])
        for e in edges
        if e["kind"] == "imports" and e["from"] in id_to_pkg and e["to"] in id_to_pkg
    }
    for pe in sorted(expected_pkg_edges - got_pkg_edges):
        fail(f"missing package import edge {pe[0]} -> {pe[1]} (kind 'imports')")
    for pe in sorted(got_pkg_edges - expected_pkg_edges):
        fail(f"extra package import edge {pe[0]} -> {pe[1]} that go list does not report")

    # 5. every non-vendor .go file is covered; func/method counts match source
    go_files = sorted(
        p.relative_to(original).as_posix()
        for p in original.rglob("*.go")
        if "vendor" not in p.relative_to(original).parts
    )
    files_with_nodes = {n["file"] for n in nodes if n["kind"] != "package"}
    for f in go_files:
        if f not in files_with_nodes:
            fail(f"file {f} has no declaration nodes")
    for is_test in (False, True):
        expected = sum(
            1 for f in go_files if f.endswith("_test.go") == is_test
            for line in (original / f).read_text(encoding="utf-8").splitlines()
            if FUNC_RE.match(line)
        )
        got = sum(1 for n in nodes if n["kind"] in ("func", "method") and n["test"] == is_test)
        label = "test" if is_test else "non-test"
        if expected != got:
            fail(f"{label} func+method nodes: expected {expected} (lines starting with "
                 f"'func ' in {label} files), got {got}")
    for n in nodes:
        if n["kind"] != "package":
            if n["test"] != n["file"].endswith("_test.go"):
                fail(f"node {n['id']}: 'test' flag does not match its file {n['file']}")
            if not (isinstance(n["line"], int) and isinstance(n["end_line"], int)
                    and 1 <= n["line"] <= n["end_line"]):
                fail(f"node {n['id']}: bad line/end_line {n['line']}..{n['end_line']}")

    # 6. levels consistent with edges (declarations and packages)
    decl_ids = [n["id"] for n in nodes if n["kind"] != "package"]
    decl_edges = [(e["from"], e["to"]) for e in edges if e["kind"] != "imports"]
    check_levels("declaration levels", decl_ids, decl_edges, g["levels"], g["sccs"])
    pkg_ids = list(pkg_nodes.values())
    pkg_edges = [(e["from"], e["to"]) for e in edges if e["kind"] == "imports"]
    check_levels("package levels", pkg_ids, pkg_edges, g["package_levels"], None)

    # 7. sanity: a graph with almost no declaration edges is useless
    if len(decl_edges) < len(decl_ids) // 2:
        fail(f"only {len(decl_edges)} declaration edges for {len(decl_ids)} declarations; "
             f"calls and type uses are probably missing")

    return report()


def report() -> int:
    if failures:
        print(f"FAILED {len(failures)} check(s):")
        for f in failures[:60]:
            print(f"- {f}")
        if len(failures) > 60:
            print(f"- ... and {len(failures) - 60} more")
        return 1
    print("OK: all graph checks passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
