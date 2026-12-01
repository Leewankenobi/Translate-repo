"""plan and status: print the translation order and progress (no AI)."""
from __future__ import annotations

from collections import defaultdict

from ..graphs import load_graph, translation_units
from ..util import load_state


def cmd_plan(_args) -> None:
    g = load_graph()
    pkgs = sorted(g["package_levels"].items(), key=lambda kv: (kv[1], kv[0]))
    print("Skeleton order (package: level):")
    for p, lvl in pkgs:
        print(f"  {lvl:>2}  {p}")
    units = translation_units(g)
    per_level = defaultdict(int)
    for u in units:
        per_level[u["level"]] += 1
    print(f"\nTranslate: {len(units)} units over {len(per_level)} levels")
    for lvl in sorted(per_level):
        print(f"  level {lvl:>2}: {per_level[lvl]:>3} units")


def cmd_status(_args) -> None:
    s = load_state()
    for k in ("skeleton_done", "tests_done", "translate_done", "needs_human"):
        print(f"{k:>15}: {len(s[k])}")
