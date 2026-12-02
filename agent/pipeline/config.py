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

    # skeleton: Java frame of every package (stubs), written by the agent
    "translated": Path("translated"),
    "source_language": "Go",
    "target_language": "Java",
    "target_ext": ".java",              # source files the skeleton checks scan
    "marker": "go:",                    # marker comment: `<comment> go: <id>`

    # agent calls
    "prompts": Path("agent/prompts"),
    "model": "sonnet",                   # pinned: Claude Code's default differs per machine
                                         # (Windows: Opus, container: Sonnet). Sonnet while
                                         # developing; "opus" for the real runs.
    "analyse_tools": "Read,Glob,Grep",  # analyse: the agent only reads; code writes
    "skeleton_tools": "Read,Glob,Grep,Write,Edit,Bash",  # build setup + skeleton: write translated/, run the build
    "max_attempts": 3,

    # bookkeeping
    "log": Path("agent/logs/calls.jsonl"),
    "needs_human": Path("agent/needs_human.md"),
    "skeleton_report": Path("agent/reports/skeleton_report.md"),  # committed, for people
}
