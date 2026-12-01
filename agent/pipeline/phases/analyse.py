"""analyse: static dependency graph + agent fills in missing pieces -> agent/graph_reviewed.json.

1. static  agent/graph.py (Go's own type checker) -> build/graph.json            (no AI)
2. start   graph_reviewed.json = static graph + additions accepted in earlier runs
3. agent   one job per package not reviewed yet: the agent explores the code
           (read-only) and answers with a JSON list of missing edges. A check
           (no AI) accepts only pure additions with real evidence; then code
           adds them to graph_reviewed.json and commits it as the agent.

The agent never touches the graph file, so nothing can be removed.
--fresh forgets earlier additions and reviews every package again.
"""
from __future__ import annotations

import json
import re
import sys

from ..config import CONFIG
from ..graphs import sccs_and_levels
from ..step import run_step
from ..util import commit_as_agent, context, prompt_file, sh

ALLOWED_KINDS = ("runtime_dispatch", "callback", "reflection", "runtime_other")
REQUIRED = ("from", "to", "kind", "evidence", "reason")


def build_static() -> dict:
    if not CONFIG["graph_script"].exists():
        sys.exit(f"{CONFIG['graph_script']} is missing (see agent/frontends/README.md).")
    CONFIG["graph_static"].parent.mkdir(parents=True, exist_ok=True)
    ok, out = sh([sys.executable, str(CONFIG["graph_script"]), str(CONFIG["original"]),
                  "-o", str(CONFIG["graph_static"])])
    if not ok:
        sys.exit(f"graph.py failed:\n{out[-3000:]}")
    return json.loads(CONFIG["graph_static"].read_text())


def recompute(g: dict) -> dict:
    """Cycles and levels over every dependency edge, static and added."""
    decl = [n["id"] for n in g["nodes"] if n["kind"] != "package"]
    g["sccs"], g["levels"] = sccs_and_levels(
        decl, [(e["from"], e["to"]) for e in g["edges"] if e["kind"] != "imports"])
    return g


def start_reviewed(static: dict, fresh: bool) -> dict:
    """Static graph + agent edges from the previous graph_reviewed.json (if any)."""
    g = {**static, "edges": [{**e, "source": "static"} for e in static["edges"]],
         "reviewed_packages": []}
    if fresh or not CONFIG["graph"].exists():
        return recompute(g)
    old = json.loads(CONFIG["graph"].read_text())
    ids = {n["id"] for n in static["nodes"]}
    keep = [e for e in old["edges"] if e.get("source") == "agent"
            and e["from"] in ids and e["to"] in ids]
    if len(keep) < sum(1 for e in old["edges"] if e.get("source") == "agent"):
        print("    note: some earlier agent edges point at ids that no longer exist; dropped")
    g["edges"] += keep
    g["reviewed_packages"] = old.get("reviewed_packages", [])
    return recompute(g)


def parse_answer(text: str):
    """The agent's final answer must contain one JSON list (a ```json block is fine)."""
    blocks = re.findall(r"```(?:json)?\s*(\[.*?\])\s*```", text, re.S)
    raw = blocks[-1] if blocks else text[text.find("["): text.rfind("]") + 1]
    return json.loads(raw)


def check_additions(edges, g: dict) -> list[str]:
    """Accept only pure additions with real evidence. Returns problems (empty = OK)."""
    if not isinstance(edges, list):
        return ["Answer with one JSON list of edges ([] if nothing is missing)."]
    ids = {n["id"] for n in g["nodes"] if n["kind"] != "package"}
    existing = {(e["from"], e["to"]) for e in g["edges"]}
    seen, problems, cache = set(), [], {}
    for i, e in enumerate(edges):
        if not isinstance(e, dict) or any(k not in e for k in REQUIRED):
            problems.append(f"edge {i}: needs the keys {', '.join(REQUIRED)}")
            continue
        tag = f"edge {i} ({e['from']} -> {e['to']})"
        if e["from"] not in ids or e["to"] not in ids:
            problems.append(f"{tag}: both ends must be declaration ids from {CONFIG['graph_static']}")
        if e["from"] == e["to"]:
            problems.append(f"{tag}: an edge from a node to itself adds nothing")
        if e["kind"] not in ALLOWED_KINDS:
            problems.append(f"{tag}: kind must be one of {', '.join(ALLOWED_KINDS)}")
        if (e["from"], e["to"]) in existing:
            problems.append(f"{tag}: already in the graph, so it is not missing")
        if (e["from"], e["to"]) in seen:
            problems.append(f"{tag}: listed twice")
        seen.add((e["from"], e["to"]))
        if not str(e["reason"]).strip():
            problems.append(f"{tag}: give a one-line reason")
        ev = e["evidence"] if isinstance(e["evidence"], dict) else {}
        f = str(ev.get("file", ""))
        if f not in cache:
            p = CONFIG["original"] / f
            cache[f] = p.read_text(encoding="utf-8").splitlines() if f and p.is_file() else []
        try:
            line, text = int(ev.get("line", 0)), str(ev.get("text", "")).strip()
        except (TypeError, ValueError):
            line, text = 0, ""
        if not (1 <= line <= len(cache[f])) or not text or text not in cache[f][line - 1]:
            problems.append(f"{tag}: evidence {ev} is not on that line of the original")
    return problems


def review(g: dict) -> None:
    """One agent job per package not reviewed yet; accepted edges go straight into g."""
    instructions = prompt_file("graph_runtime_edges")
    for pkg in sorted(n["package"] for n in g["nodes"] if n["kind"] == "package"):
        if pkg in g["reviewed_packages"]:
            continue
        prompt = instructions + "\n\n" + context(
            package=f"`{pkg}` (directory `{CONFIG['original'] / pkg}`)",
            graph=f"`{CONFIG['graph']}`: the graph so far; only use ids that exist there",
        )
        accepted = []

        def check(res):
            try:
                edges = parse_answer(str(res.get("result", "")))
            except (json.JSONDecodeError, ValueError) as e:
                return False, f"Could not read a JSON list from your answer: {e}"
            problems = check_additions(edges, g)
            if not problems:
                accepted[:] = edges
            return not problems, "\n".join(problems[:40])

        print(f"  agent reviews package {pkg}")
        if run_step(f"graph review {pkg}", prompt, check):
            for e in accepted:
                e["source"] = "agent"
            g["edges"] += accepted
            g["reviewed_packages"].append(pkg)
            recompute(g)
            CONFIG["graph"].write_text(json.dumps(g, indent=2, sort_keys=True))
            commit_as_agent(f"agent: graph review {pkg} (+{len(accepted)} edges)",
                            [str(CONFIG["graph"])])
            print(f"    added {len(accepted)} edges")


def cmd_analyse(args) -> None:
    print("1/3 static graph (graph.py)")
    static = build_static()
    print(f"    {len(static['nodes'])} nodes, {len(static['edges'])} edges")

    print("2/3 start from static graph + earlier additions")
    g = start_reviewed(static, fresh=args.fresh)
    CONFIG["graph"].write_text(json.dumps(g, indent=2, sort_keys=True))

    if args.no_agent:
        print("3/3 agent review skipped (--no-agent)")
    else:
        print("3/3 agent fills in missing pieces (add only, checked)")
        review(g)

    n_agent = sum(1 for e in g["edges"] if e["source"] == "agent")
    largest = max((len(c) for c in g["sccs"]), default=0)
    print(f"\n{CONFIG['graph']}: {len(g['nodes'])} nodes, {len(g['edges'])} edges "
          f"({len(g['edges']) - n_agent} static + {n_agent} added by the agent); "
          f"{len(g['reviewed_packages'])} packages reviewed")
    print(f"{len(g['sccs'])} cycles (largest {largest}), levels 0-{max(g['levels'].values())}")
