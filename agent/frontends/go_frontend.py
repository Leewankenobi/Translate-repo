"""Go frontend for graph.py: runs the graphdump helper (go/types) on the original
project and returns its declarations and dependencies in the common format.

The original needs GOPATH mode (dep + vendor/, no go.mod), so the project is
copied (not symlinked, so this works on Windows) into a temporary GOPATH.
"""
from __future__ import annotations

import json
import os
import shutil
import subprocess
import tempfile
from pathlib import Path

LANGUAGE = "go"
HELPER_DIR = Path(__file__).resolve().parent / "go" / "graphdump"
NODE_KINDS = {"package", "func", "method", "type", "var", "const"}
EDGE_KINDS = {"imports", "calls", "uses_type", "uses_value", "embeds", "implements"}


def extract(original: Path, import_path: str) -> dict:
    """Return {"project", "language", "nodes", "edges"} for a Go project."""
    original = Path(original).resolve()
    gopath = Path(tempfile.mkdtemp(prefix="graph_gopath_"))
    try:
        dest = gopath / "src" / Path(import_path)
        shutil.copytree(original, dest, ignore=shutil.ignore_patterns(".git"))
        env = {**os.environ, "GOPATH": str(gopath), "GO111MODULE": "off", "GOFLAGS": ""}
        r = subprocess.run(["go", "run", "main.go", str(dest), import_path],
                           cwd=HELPER_DIR, env=env, capture_output=True, text=True,
                           encoding="utf-8")
    finally:
        shutil.rmtree(gopath, ignore_errors=True)
    if r.returncode != 0:
        raise RuntimeError(f"graphdump failed ({r.returncode}):\n{r.stderr[-3000:]}")
    if r.stderr.strip():
        print(r.stderr.strip(), file=__import__("sys").stderr)
    data = json.loads(r.stdout)
    for n in data["nodes"]:
        assert n["kind"] in NODE_KINDS, n
    for e in data["edges"]:
        assert e["kind"] in EDGE_KINDS, e
    return {"project": import_path, "language": LANGUAGE,
            "nodes": data["nodes"], "edges": data["edges"]}
