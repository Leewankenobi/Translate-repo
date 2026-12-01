"""SOURCE-language plug-in (Go): read original code, run the original tests with coverage.
A new source language = a new frontend module with the same functions."""
from __future__ import annotations

import os
import re
import shutil
import subprocess
import tempfile
from collections import defaultdict
from pathlib import Path

from .config import CONFIG
from .graphs import decl_nodes


def go_source(node: dict) -> str:
    lines = (CONFIG["original"] / node["file"]).read_text(encoding="utf-8").splitlines()
    return "\n".join(lines[node["line"] - 1: node["end_line"]])


def stage_original() -> tuple[Path, Path]:
    """Copy the original Go project into a temp GOPATH (it needs GOPATH mode)."""
    gopath = Path(tempfile.mkdtemp(prefix="gopath_"))
    dest = gopath / "src" / CONFIG["go_import_path"]
    shutil.copytree(CONFIG["original"], dest, ignore=shutil.ignore_patterns(".git"))
    return gopath, dest


COVER_LINE = re.compile(r"^(.+?):(\d+)\.\d+,(\d+)\.\d+ \d+ (\d+)$")


def go_env(gopath: Path) -> dict:
    return {**os.environ, "GOPATH": str(gopath), "GO111MODULE": "off", "GOFLAGS": ""}


def covered_lines(profile: Path) -> dict[str, set[int]]:
    """file (relative to project) -> lines inside executed blocks."""
    out = defaultdict(set)
    prefix = CONFIG["go_import_path"] + "/"
    if not profile.exists():
        return out
    for line in profile.read_text().splitlines()[1:]:
        m = COVER_LINE.match(line)
        if m and int(m.group(4)) > 0:
            f = m.group(1).removeprefix(prefix)
            out[f].update(range(int(m.group(2)), int(m.group(3)) + 1))
    return out


def funcs_hit(lines: dict[str, set[int]], funcs_by_file: dict[str, list[dict]]) -> set[str]:
    hit = set()
    for f, ls in lines.items():
        for n in funcs_by_file.get(f, ()):
            if any(n["line"] <= x <= n["end_line"] for x in ls):
                hit.add(n["id"])
    return hit


def collect_dynamic(static: dict) -> dict:
    """Run every original Go test ON ITS OWN with coverage and record which
    functions it executed. Start-up code (init, package vars) runs before every
    test, so a baseline run with no tests is subtracted. No AI."""
    from concurrent.futures import ThreadPoolExecutor
    funcs = [n for n in decl_nodes(static, test=False) if n["kind"] in ("func", "method")]
    funcs_by_file = defaultdict(list)
    for n in funcs:
        funcs_by_file[n["file"]].append(n)
    tests = [n for n in decl_nodes(static, test=True)
             if n["kind"] == "func" and re.match(r"Test[A-Z_0-9]", n["id"].split("#")[0]
                                                .rsplit(".", 1)[-1])]
    gopath, dest = stage_original()
    env = go_env(gopath)
    try:
        r = subprocess.run(["go", "list", "./..."], cwd=dest, env=env, capture_output=True,
                           text=True, check=True)
        coverpkg = ",".join(p for p in r.stdout.split() if "/vendor/" not in p)
        prof_dir = Path(tempfile.mkdtemp(prefix="cover_"))

        def run(pkg: str, pattern: str, name: str) -> dict[str, set[int]]:
            prof = prof_dir / f"{name}.out"
            subprocess.run(["go", "test", "-vet=off", "-count=1", "-run", pattern,
                            f"-coverpkg={coverpkg}", f"-coverprofile={prof}", "./" + pkg],
                           cwd=dest, env=env, capture_output=True, text=True)
            return covered_lines(prof)

        pkgs = sorted({t["package"] for t in tests})
        baseline = set()
        for p in pkgs:  # what runs with zero tests selected = start-up code
            baseline |= funcs_hit(run(p, "^$", f"baseline_{p.replace('/', '_')}"),
                                  funcs_by_file)

        def one(t: dict) -> tuple[dict, set[str]]:
            name = t["id"].split("#")[0].rsplit(".", 1)[-1]
            safe = re.sub(r"\W", "_", t["id"])
            return t, funcs_hit(run(t["package"], f"^{name}$", safe), funcs_by_file) - baseline

        print(f"  coverage: running {len(tests)} tests one by one "
              f"({CONFIG['coverage_workers']} in parallel)...")
        with ThreadPoolExecutor(CONFIG["coverage_workers"]) as ex:
            results = list(ex.map(one, tests))
    finally:
        shutil.rmtree(gopath, ignore_errors=True)
    by_id = {n["id"]: n for n in funcs}
    edges, covered = [], set()
    for t, hit in results:
        covered |= hit
        for f in sorted(hit):
            edges.append({"from": t["id"], "to": f, "kind": "executes", "source": "dynamic",
                          "evidence": {"test": t["id"], "file": by_id[f]["file"],
                                       "line": by_id[f]["line"]}})
    return {"edges": edges, "covered": sorted(covered), "baseline": sorted(baseline),
            "tests_run": len(tests)}


GO_TEST_FUNC = re.compile(r"^func (Test\w+)\(", re.M)


# Rough "how much does this test check" count: direct failure calls plus calls to
# helpers that take t as first argument (goruby uses checkError(t, ...), etc.).
GO_ASSERT = re.compile(r"\bt\.(Error|Errorf|Fatal|Fatalf|Fail|FailNow)\(|\b\w+\(t,")
