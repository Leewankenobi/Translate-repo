"""Project settings: paths, models, providers. The only file to edit for a new project."""
from __future__ import annotations

from pathlib import Path



CONFIG = {
    "original": Path("original/goruby-master"),
    "translated": Path("translated"),
    "go_import_path": "github.com/goruby/goruby",  # the original needs GOPATH mode
    "graph_script": Path("agent/graph.py"),
    "graph_static": Path("build/graph.json"),            # regenerated, no AI
    "graph_dynamic": Path("build/graph_dynamic.json"),   # regenerated, no AI
    "graph_agent": Path("agent/graph_agent.json"),       # agent output, committed
    "graph": Path("build/graph_reviewed.json"),          # merged; what phases read
    "coverage_workers": 4,
    "prompts": Path("agent/prompts"),
    "gaps": Path("agent/knowledge_gaps.md"),
    "conventions": Path("agent/conventions.md"),
    "state": Path("agent/state.json"),
    "log": Path("agent/logs/calls.jsonl"),
    "needs_human": Path("agent/needs_human.md"),
    "max_attempts": 3,
    "model": None,  # e.g. "sonnet"; None = Claude Code default
    "allowed_tools": "Read,Write,Edit,Glob,Grep",  # agents edit files; run.py runs builds
    "agent_author": ("translation-agent", "agent@translate.local"),
    # Which model backend each kind of call uses. "claude" = your normal Claude
    # Code login (Pro). Other providers are reached through Claude Code by
    # pointing it at an Anthropic-compatible endpoint for that one subprocess.
    "providers": {
        "claude": {"env": {}, "rates": None},  # cost comes from Claude Code itself
        "deepseek": {
            "env": {
                "ANTHROPIC_BASE_URL": "https://api.deepseek.com/anthropic",
                "ANTHROPIC_AUTH_TOKEN": "$DEEPSEEK_API_KEY",  # read from your env
                "ANTHROPIC_MODEL": "deepseek-flash",
                "ANTHROPIC_DEFAULT_OPUS_MODEL": "deepseek-flash",
                "ANTHROPIC_DEFAULT_SONNET_MODEL": "deepseek-flash",
                "ANTHROPIC_DEFAULT_HAIKU_MODEL": "deepseek-flash",
            },
            # USD per 1M tokens (api-docs.deepseek.com/quick_start/pricing, Dec 2026).
            # Peak = 01-04 and 06-10 UTC Mon-Fri; Chinese holidays are not handled.
            "rates": {"off_peak": {"hit": 0.003, "miss": 0.15, "out": 0.60},
                      "peak": {"hit": 0.006, "miss": 0.30, "out": 1.20}},
        },
    },
    "backcheck_provider": "deepseek",
}
