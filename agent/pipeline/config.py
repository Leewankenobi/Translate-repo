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

    # tests: translate the original tests and check them (back translation + mutation)
    "source_tests": Path("agent/source_tests.json"),  # how to run the original's tests;
                                                      # written by the setup agent
    "tests_tools": "Read,Glob,Grep,Write,Edit,Bash",  # setup agent + forward translator
    "todo_text": "TODO:",               # what a skeleton stub says when it is reached
    "sample_fraction": 0.25,            # share of each package's tests that get mutation-tested
    "breaks_per_test": 3,               # breaks the mutator suggests per sampled test
    "parallel_tests": 4,                # sampled tests mutation-tested at the same time
                                        # (each in its own sandboxes; 1 = one by one)
    "back_fix_tries": 2,                # back-translator fixes its own compile errors
    "repair_rounds": 2,                 # repair agent rounds before needs_human.md
    "test_timeout_s": 120,              # one test command in a sandbox, compile included
                                        # (a hang counts as caught)
    # Test order (plain code, after each package): the source's test tool runs a package's
    # tests in a fixed order (Go: file by file, top to bottom), and tests that share package
    # state depend on it. The ported tests get the same order, taken from the graph's
    # file/line. "mark" goes on the line after each test's marker ({n} = position);
    # "settings" are files that make the target's test tool obey the marks.
    # None = the source's tool has no fixed order; nothing is added.
    "test_order": {
        "mark": "@org.junit.jupiter.api.Order({n})",
        "settings": {"src/test/resources/junit-platform.properties":
                     "junit.jupiter.testmethod.order.default="
                     "org.junit.jupiter.api.MethodOrderer$OrderAnnotation\n"},
    },
    "work": Path("build/tests"),        # sandboxes, back translations, state (not committed)
    "tests_report": Path("agent/reports/tests_report.md"),

    # translate: fill in the stubs, package by package (phases/translate.py)
    "translate_tools": "Read,Glob,Grep,Edit",   # no Bash: the pipeline builds (one at a time)
                                                # and returns the errors; no Write: no new files
    "translate_models": {               # Claude model per role
        "simple": "haiku",              # small units (<= simple_unit_loc, not in a cycle)
        "unit": "sonnet",               # other units, and every retry
        "repair": "sonnet", "review": "sonnet",
        "last": "opus",                 # last attempt per package, fresh eyes
        "decision": "opus",             # design decision: may change a rule in CONVENTIONS.md
    },
    "parallel_translate": 3,            # units translated at the same time (never two in one file)
    "simple_unit_loc": 60,              # original lines up to which a unit counts as simple
    "unit_max_loc": 400,                # original lines per unit at most (bigger files are split)
    "repair_tries": 3,                  # attempts per repair round (same conversation)
    "repair_rounds_max": 6,             # repair rounds per package while each one fixes something
    "last_rounds_max": 3,               # same for the last-attempt agent
    "decision_rounds_max": 1,           # design decisions per package (each may change a rule)
    "test_run_timeout_s": 900,          # one run of build.json's "test" (a hang = a failure)
    "agent_timeout_s": 2400,            # one agent call at most (a hung call is stopped)
    "translate_work": Path("build/translate"),
    "translate_report": Path("agent/reports/translate_report.md"),

    # model per agent: "claude" = your Claude Code login (CONFIG["model"]);
    # "deepseek" = DeepSeek through Claude Code, only for that one call
    "agents": {
        "test_setup": "claude", "forward": "claude", "repair": "claude",
        "back": "deepseek", "mutator": "deepseek",
    },
    "providers": {
        "deepseek": {
            "model": "deepseek-flash",
            "env": {"ANTHROPIC_BASE_URL": "https://api.deepseek.com/anthropic",
                    "ANTHROPIC_AUTH_TOKEN": "$DEEPSEEK_API_KEY"},
            # USD per 1M tokens (api-docs.deepseek.com, 2026-12-03); peak = 01-04 and
            # 06-10 UTC Mon-Fri. Claude Code's own cost figure assumes Anthropic prices.
            "rates": {"peak": {"miss": 0.3, "hit": 0.006, "out": 1.2},
                      "off_peak": {"miss": 0.15, "hit": 0.003, "out": 0.6}},
        },
    },

    # bookkeeping
    "log": Path("agent/logs/calls.jsonl"),
    "needs_human": Path("agent/needs_human.md"),
    "skeleton_report": Path("agent/reports/skeleton_report.md"),  # committed, for people
}
