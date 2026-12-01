"""Language-independent graph algorithms: cycles, levels, translation units, test dependencies."""
from __future__ import annotations

import json
import sys
from collections import defaultdict

from .config import CONFIG


def decl_nodes(g: dict, test: bool | None = None) -> list[dict]:
    return [n for n in g["nodes"] if n["kind"] != "package"
            and (test is None or n["test"] == test)]


def translation_units(g: dict) -> list[dict]:
    """Non-test funcs/methods, grouped by cycle, ordered by level then id."""
    by_id = {n["id"]: n for n in g["nodes"]}
    in_cycle = {m: tuple(s) for s in g["sccs"] for m in s}
    seen, units = set(), []
    for n in sorted(decl_nodes(g, test=False), key=lambda n: (g["levels"][n["id"]], n["id"])):
        if n["kind"] not in ("func", "method") or n["id"] in seen:
            continue
        members = [m for m in in_cycle.get(n["id"], (n["id"],))
                   if by_id[m]["kind"] in ("func", "method") and not by_id[m]["test"]]
        seen.update(members)
        units.append({"id": members[0] if len(members) == 1 else "cycle:" + members[0],
                      "members": members, "level": g["levels"][n["id"]]})
    return units


def test_dependencies(g: dict) -> dict[str, set[str]]:
    """Go test node -> the declarations it needs.
    If coverage shows what the test actually executed (dynamic 'executes' edges),
    use exactly that. Otherwise fall back to everything statically reachable."""
    adj = defaultdict(set)
    executed = defaultdict(set)
    for e in g["edges"]:
        if e["kind"] == "executes":
            executed[e["from"]].add(e["to"])
        elif e["kind"] != "imports":
            adj[e["from"]].add(e["to"])
    memo: dict[str, set[str]] = {}

    def walk(start: str) -> set[str]:
        if start in memo:
            return memo[start]
        out, stack = set(), [start]
        while stack:
            for w in adj[stack.pop()]:
                if w not in out:
                    out.add(w)
                    stack.append(w)
        memo[start] = out
        return out
    return {n["id"]: executed[n["id"]] or walk(n["id"]) for n in decl_nodes(g, test=True)}


def sccs_and_levels(ids: list[str], edges: list[tuple[str, str]]) -> tuple[list, dict]:
    """Cycles (SCCs with >1 node) and levels: 0 = depends on nothing, otherwise
    1 + highest level it depends on; members of a cycle share a level."""
    idset = set(ids)
    adj = defaultdict(set)
    for u, v in edges:
        if u in idset and v in idset and u != v:
            adj[u].add(v)
    index, low, on, comp, stack = {}, {}, set(), {}, []
    counter = cid = 0
    for root in sorted(ids):
        if root in index:
            continue
        work = [(root, iter(sorted(adj[root])))]
        index[root] = low[root] = counter
        counter += 1
        stack.append(root)
        on.add(root)
        while work:
            v, it = work[-1]
            pushed = False
            for w in it:
                if w not in index:
                    index[w] = low[w] = counter
                    counter += 1
                    stack.append(w)
                    on.add(w)
                    work.append((w, iter(sorted(adj[w]))))
                    pushed = True
                    break
                if w in on:
                    low[v] = min(low[v], index[w])
            if pushed:
                continue
            work.pop()
            if work:
                low[work[-1][0]] = min(low[work[-1][0]], low[v])
            if low[v] == index[v]:
                while True:
                    w = stack.pop()
                    on.discard(w)
                    comp[w] = cid
                    if w == v:
                        break
                cid += 1
    cadj = defaultdict(set)
    for u in adj:
        for v in adj[u]:
            if comp[u] != comp[v]:
                cadj[comp[u]].add(comp[v])
    level: dict[int, int] = {}
    for c in range(cid):  # Tarjan emits components in reverse topological order
        level[c] = 1 + max((level[d] for d in cadj[c]), default=-1)
    members = defaultdict(list)
    for n, c in comp.items():
        members[c].append(n)
    cycles = sorted(sorted(m) for m in members.values() if len(m) > 1)
    return cycles, {n: level[comp[n]] for n in ids}


def load_graph() -> dict:
    if not CONFIG["graph"].exists():
        sys.exit(f"No {CONFIG['graph']} yet: run `python agent/run.py analyse` first.")
    return json.loads(CONFIG["graph"].read_text())
