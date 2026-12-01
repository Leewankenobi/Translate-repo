"""plan: print the order the graph implies (no AI)."""
from __future__ import annotations

from collections import defaultdict

from ..graphs import load_graph, translation_units


def cmd_plan(_args) -> None:
    g = load_graph()
    print("Package order (level: package):")
    for p, lvl in sorted(g["package_levels"].items(), key=lambda kv: (kv[1], kv[0])):
        print(f"  {lvl:>2}  {p}")
    units = translation_units(g)
    per_level = defaultdict(int)
    for u in units:
        per_level[u["level"]] += 1
    cycles = [u for u in units if len(u["members"]) > 1]
    print(f"\nFunctions: {len(units)} units over {len(per_level)} levels; "
          f"{len(cycles)} units are cycles (largest {max((len(u['members']) for u in cycles), default=0)})")
    for lvl in sorted(per_level):
        print(f"  level {lvl:>2}: {per_level[lvl]:>3} units")
