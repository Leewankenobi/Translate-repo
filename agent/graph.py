#!/usr/bin/env python3
"""Build the dependency graph of the original project (no AI).

    python agent/graph.py <original_dir> -o <output.json>

The language-specific part (which declarations exist, what uses what) comes
from a frontend in agent/frontends/. This file is language-independent: it
computes cycles (SCCs) and levels and writes deterministic JSON.
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

AGENT_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(AGENT_DIR))

from frontends import go_frontend  # noqa: E402
from pipeline.graphs import sccs_and_levels  # noqa: E402

FRONTENDS = {"go": go_frontend}
DEFAULT_IMPORT_PATH = "github.com/goruby/goruby"


def build_graph(original: Path, language: str, import_path: str) -> dict:
    g = FRONTENDS[language].extract(original, import_path)
    nodes, edges = g["nodes"], g["edges"]

    decl_ids = [n["id"] for n in nodes if n["kind"] != "package"]
    decl_edges = [(e["from"], e["to"]) for e in edges if e["kind"] != "imports"]
    sccs, levels = sccs_and_levels(decl_ids, decl_edges)

    pkg_ids = [n["id"] for n in nodes if n["kind"] == "package"]
    pkg_edges = [(e["from"], e["to"]) for e in edges if e["kind"] == "imports"]
    _, package_levels = sccs_and_levels(pkg_ids, pkg_edges)

    return {
        "project": g["project"],
        "language": g["language"],
        "nodes": sorted(nodes, key=lambda n: n["id"]),
        "edges": sorted(edges, key=lambda e: (e["from"], e["to"], e["kind"])),
        "sccs": sccs,
        "levels": levels,
        "package_levels": package_levels,
    }


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("original", type=Path)
    ap.add_argument("-o", "--output", type=Path, required=True)
    ap.add_argument("--language", default="go", choices=sorted(FRONTENDS))
    ap.add_argument("--import-path", default=DEFAULT_IMPORT_PATH)
    args = ap.parse_args()
    try:
        g = build_graph(args.original, args.language, args.import_path)
    except Exception as e:  # noqa: BLE001 - report any frontend failure clearly
        print(f"graph.py: {e}", file=sys.stderr)
        return 1
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(g, sort_keys=True, indent=2) + "\n", encoding="utf-8")
    return 0


if __name__ == "__main__":
    sys.exit(main())
