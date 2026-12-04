"""Throwaway copies of the original project, to run its tests (original, back-translated,
or on code with a planted break) without ever touching original/.

How to run the tests is not known here: it comes from CONFIG['source_tests']
(agent/source_tests.json), written once by the setup agent:
    {"prepare":  "<optional command, run once in a fresh copy>",
     "run_all":  "<command: run every test, write JUnit XML to $REPORT>",
     "run_package": "<command: run every test of package $PACKAGE only, JUnit XML to $REPORT>",
     "run_one":  "<command: run only test $TEST of package $PACKAGE, JUnit XML to $REPORT>",
     "header_pattern": "<regex: the line in a test file that says which package it is in>"}
The commands must also print what the test tool prints (build and load errors
included) on their own output: it is all an agent without tools is shown when its
test files do not build. For run_package the error must come within the first
FEEDBACK_CHARS characters, the part that agent is sent (checked in phases/test_setup.py).
Commands run with `sh -c` from inside the copy, with these variables set:
    SANDBOX  the sandbox folder (free for the commands to use)
    PROJECT  the copy of the project (also the working folder)
    REPORT   where the JUnit XML must be written
    TEST     the test's short name (run_one)
    PACKAGE  the test's package in the graph (run_package, run_one)
"""
from __future__ import annotations

import json
import shutil
import tempfile
from pathlib import Path

from . import junit
from .config import CONFIG
from .util import shell

# How much of a failed run's output (its start) an agent is shown to fix its files.
FEEDBACK_CHARS = 5000


def settings() -> dict | None:
    p = CONFIG["source_tests"]
    if not p.exists():
        return None
    return json.loads(p.read_text(encoding="utf-8"))


class Sandbox:
    """with Sandbox() as sb: sb.write(...); cases, code, out = sb.run("run_all")"""

    def __init__(self, cfg: dict | None = None):
        self.cfg = cfg or settings()
        self.root = Path(tempfile.mkdtemp(prefix="sandbox_")).resolve()
        self.project = self.root / "project"
        shutil.copytree(CONFIG["original"], self.project, ignore=shutil.ignore_patterns(".git"))
        self.prepare_output = ""
        if self.cfg.get("prepare"):
            code, out = shell(self.cfg["prepare"], self.project, self.env(),
                              CONFIG["test_timeout_s"])
            self.prepare_output = out
            if code != 0:
                raise RuntimeError(f"prepare failed ({code}):\n{out[-3000:]}")

    def env(self, **extra) -> dict:
        return {"SANDBOX": str(self.root), "PROJECT": str(self.project),
                "REPORT": str(self.root / "report.xml"), **extra}

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        shutil.rmtree(self.root, ignore_errors=True)

    # ------------------------------------------------------------- files --
    def remove(self, rel_paths) -> None:
        for r in rel_paths:
            (self.project / r).unlink(missing_ok=True)

    def write(self, files: dict[str, str]) -> None:
        for rel, text in files.items():
            p = (self.project / rel).resolve()
            if self.project not in p.parents:
                raise ValueError(f"path outside the project: {rel}")
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_text(text, encoding="utf-8")

    def edit(self, rel: str, find: str, replace: str) -> bool:
        """Replace text that occurs exactly once; False if it doesn't."""
        p = self.project / rel
        if not find or not p.is_file():
            return False
        s = p.read_text(encoding="utf-8", errors="replace")
        if s.count(find) != 1:
            return False
        p.write_text(s.replace(find, replace), encoding="utf-8")
        return True

    # --------------------------------------------------------------- run --
    def run(self, kind: str = "run_all", test: str = "", package: str = "",
            timeout: float | None = None) -> tuple[list[junit.Case], int | None, str]:
        """Run run_all / run_one; returns (cases from $REPORT, exit code (None =
        timed out), output)."""
        report = self.root / "report.xml"
        report.unlink(missing_ok=True)
        code, out = shell(self.cfg[kind], self.project, self.env(TEST=test, PACKAGE=package),
                          timeout or CONFIG["test_timeout_s"])
        cases = junit.read([report]) if report.exists() else []
        return cases, code, out
