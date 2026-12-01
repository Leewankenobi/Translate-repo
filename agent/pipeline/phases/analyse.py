"""analyse: static graph + per-test coverage (+ optional agent) -> graph_reviewed.json."""
from __future__ import annotations

import json
import sys
from collections import defaultdict
from pathlib import Path

from ..config import CONFIG
from ..go_frontend import collect_dynamic, go_source
from ..graphs import decl_nodes, sccs_and_levels
from ..step import run_step
from ..util import commit, context, prompt_file, sh


AGENT_EDGE_KINDS = {"runtime_dispatch", "runtime_file", "runtime_other"}


def check_agent_edges(edges: list, node_ids: set[str]) -> list[str]:
    """Add-only edges, each with real evidence. No AI."""
    problems = []
    for i, e in enumerate(edges):
        if not isinstance(e, dict) or {"from", "to", "kind", "evidence"} - e.keys():
            problems.append(f"edge {i}: needs from, to, kind, evidence")
            continue
        if e["from"] not in node_ids or e["to"] not in node_ids:
            problems.append(f"edge {i}: {e['from']} -> {e['to']}: unknown node id")
        if e["kind"] not in AGENT_EDGE_KINDS:
            problems.append(f"edge {i}: kind must be one of {sorted(AGENT_EDGE_KINDS)}")
        ev = e["evidence"] if isinstance(e["evidence"], dict) else {}
        p = CONFIG["original"] / str(ev.get("file", ""))
        try:
            src = p.read_text(encoding="utf-8").splitlines() if p.is_file() else []
            line, text = int(ev.get("line", 0)), str(ev.get("text", "")).strip()
        except ValueError:
            src, line, text = [], 0, ""
        if not (1 <= line <= len(src)) or not text or text not in src[line - 1]:
            problems.append(f"edge {i}: evidence {ev} not found in the original source")
    return problems


def agent_runtime_gaps(static: dict, dynamic: dict) -> None:
    """For each package with functions no test executed, ask the agent which
    runtime-only dependencies (dispatch by Ruby name, files loaded at runtime, ...)
    those functions have. Output is add-only and evidence-checked, then stored
    in agent/graph_agent.json (committed, so reruns don't need the agent)."""
    store = (json.loads(CONFIG["graph_agent"].read_text())
             if CONFIG["graph_agent"].exists() else {"reviewed_packages": {}, "edges": []})
    node_ids = {n["id"] for n in static["nodes"]}
    covered = set(dynamic["covered"]) | set(dynamic["baseline"])
    uncovered = defaultdict(list)
    for n in decl_nodes(static, test=False):
        if n["kind"] in ("func", "method") and n["id"] not in covered:
            uncovered[n["package"]].append(n)
    instructions = prompt_file("runtime_gaps")
    for pkg in sorted(uncovered):
        if pkg in store["reviewed_packages"]:
            continue
        out_file = Path("build") / f"agent_edges_{pkg.replace('/', '_') or 'root'}.json"
        out_file.unlink(missing_ok=True)
        prompt = instructions + "\n\n" + context(
            package=pkg,
            output_file=f"Write a JSON list of edges to `{out_file.as_posix()}`.",
            node_ids_you_may_use="Any id from `build/graph.json` (read it).",
            uncovered_functions="\n\n".join(
                f"### {n['id']} ({n['file']}:{n['line']})\n```go\n{go_source(n)}\n```"
                for n in uncovered[pkg]),
        )

        def check(out_file=out_file):
            if not out_file.exists():
                return False, f"{out_file} was not written."
            try:
                edges = json.loads(out_file.read_text())
            except json.JSONDecodeError as e:
                return False, f"{out_file} is not valid JSON: {e}"
            if not isinstance(edges, list):
                return False, "The file must contain a JSON list of edges."
            problems = check_agent_edges(edges, node_ids)
            return (not problems), "\n".join(problems[:40])

        print(f"  agent: runtime gaps in {pkg} ({len(uncovered[pkg])} uncovered functions)")
        if run_step(f"runtime gaps {pkg}", prompt, check, commit_paths=[]):
            new = json.loads(out_file.read_text())
            for e in new:
                e["source"] = "agent"
            store["edges"].extend(new)
            store["reviewed_packages"][pkg] = [n["id"] for n in uncovered[pkg]]
            CONFIG["graph_agent"].write_text(json.dumps(store, indent=2, sort_keys=True))
            commit(f"agent: runtime gaps {pkg}", [str(CONFIG["graph_agent"])])


def merge_graph(static: dict, dynamic: dict, agent: dict) -> dict:
    """graph_reviewed.json = static + dynamic + agent, every edge tagged with its
    source, every function node tagged with how well it is backed. Levels and
    cycles are recomputed over all dependency edges. No AI."""
    edges = [{**e, "source": "static"} for e in static["edges"]]
    edges += dynamic["edges"] + agent.get("edges", [])
    covered, baseline = set(dynamic["covered"]), set(dynamic["baseline"])
    reviewed = {i for ids in agent.get("reviewed_packages", {}).values() for i in ids}
    nodes = []
    for n in static["nodes"]:
        n = dict(n)
        if n["kind"] in ("func", "method") and not n["test"]:
            n["status"] = ("covered" if n["id"] in covered
                           else "startup" if n["id"] in baseline
                           else "agent_reviewed" if n["id"] in reviewed
                           else "static_only")
        nodes.append(n)
    decl_ids = [n["id"] for n in nodes if n["kind"] != "package"]
    dep_edges = [(e["from"], e["to"]) for e in edges if e["kind"] != "imports"]
    cycles, levels = sccs_and_levels(decl_ids, dep_edges)
    return {**{k: v for k, v in static.items() if k not in ("nodes", "edges")},
            "nodes": nodes, "edges": edges, "sccs": cycles, "levels": levels}


def cmd_analyse(args) -> None:
    CONFIG["graph"].parent.mkdir(parents=True, exist_ok=True)
    print("1/4 static graph (graph.py)")
    ok, out = sh([sys.executable, str(CONFIG["graph_script"]), str(CONFIG["original"]),
                  "-o", str(CONFIG["graph_static"])])
    if not ok:
        sys.exit(f"graph.py failed:\n{out[-3000:]}")
    static = json.loads(CONFIG["graph_static"].read_text())

    print("2/4 dynamic graph (per-test coverage of the original)")
    dynamic = collect_dynamic(static)
    CONFIG["graph_dynamic"].write_text(json.dumps(dynamic, indent=2, sort_keys=True))

    if getattr(args, "agent", False):
        print("3/4 agent: runtime edges for code no test executed")
        agent_runtime_gaps(static, dynamic)
    else:
        print("3/4 agent step skipped (use --agent); reusing agent/graph_agent.json if present")
    agent = (json.loads(CONFIG["graph_agent"].read_text())
             if CONFIG["graph_agent"].exists() else {})

    print("4/4 merge + check -> graph_reviewed.json")
    problems = check_agent_edges(agent.get("edges", []), {n["id"] for n in static["nodes"]})
    if problems:
        sys.exit("agent/graph_agent.json has invalid edges:\n" + "\n".join(problems[:20]))
    g = merge_graph(static, dynamic, agent)
    CONFIG["graph"].write_text(json.dumps(g, indent=2, sort_keys=True))

    by_source = defaultdict(int)
    for e in g["edges"]:
        by_source[e["source"]] += 1
    status = defaultdict(int)
    for n in g["nodes"]:
        if "status" in n:
            status[n["status"]] += 1
    total = sum(status.values()) or 1
    print(f"\n{CONFIG['graph']}: {len(g['nodes'])} nodes, {len(g['edges'])} edges "
          f"({', '.join(f'{k} {v}' for k, v in sorted(by_source.items()))})")
    print("functions: " + ", ".join(f"{k} {v} ({100 * v / total:.0f}%)"
                                     for k, v in sorted(status.items())))
    print(f"{len(g['sccs'])} cycles, levels 0-{max(g['levels'].values())}, "
          f"{dynamic['tests_run']} tests traced")
