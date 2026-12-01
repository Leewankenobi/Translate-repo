"""Project settings: paths, model, attempts. The only file to edit for a new project."""
from pathlib import Path

CONFIG = {
    # the project being translated
    "original": Path("original/goruby-master"),

    # analyse: inputs and outputs
    "graph_script": Path("agent/graph.py"),          # static graph tool; check: agent/checks/check_graph.py
    "graph_static": Path("build/graph.json"),        # step 1, regenerated, no AI
    "graph": Path("agent/graph_reviewed.json"),      # static + accepted agent additions; committed;
                                                     # what the next phase reads

    # agent calls
    "prompts": Path("agent/prompts"),
    "model": None,                       # e.g. "sonnet"; None = Claude Code default
    "allowed_tools": "Read,Glob,Grep",  # analyse: the agent only reads; code writes
    "max_attempts": 3,
    "agent_author": ("translation-agent", "agent@translate.local"),

    # bookkeeping
    "log": Path("agent/logs/calls.jsonl"),
    "needs_human": Path("agent/needs_human.md"),
}
