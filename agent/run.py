#!/usr/bin/env python3
"""Orchestrator for the Go -> Java translation pipeline.

run.py decides WHAT happens next. The agent (Claude Code, `claude -p`) only does
narrow jobs, and every agent result is checked by deterministic code before it
is committed. Progress is saved in agent/state.json, so any subcommand can be
stopped (e.g. at a usage limit) and rerun to continue where it left off.

Subcommands (run from the repository root):
    python agent/run.py analyse      build build/graph_reviewed.json from three sources:
                                       1. static   graph.py, Go type checker (no AI)
                                       2. dynamic  per-test coverage of the original (no AI)
                                       3. agent    runtime edges for code no test runs
                                                   (only with --agent; result is committed
                                                   in agent/graph_agent.json and reused)
                                     then merges + checks them. Every later phase
                                     reads only graph_reviewed.json.
    python agent/run.py plan         print the translation order (no AI)
    python agent/run.py skeleton     one agent call per package: write stubs
    python agent/run.py tests        one agent call per Go test file: port tests
    python agent/run.py backcheck    blind back-translation of each ported test on
                                     another model (DeepSeek); needs DEEPSEEK_API_KEY
    python agent/run.py translate    one agent call per function group, bottom-up
    python agent/run.py finish       metrics: tests passing, cost, agent share
    python agent/run.py status       show progress from state.json
    python agent/run.py all          analyse -> skeleton -> tests -> translate -> finish

Every step follows the same cycle:
    prepare context (no AI) -> agent call -> check (no AI)
    pass -> commit as the agent's git author
    fail -> resume the same agent session with the error (max 3 tries)
         -> still failing: revert, record in agent/needs_human.md, move on

Conventions the prompts must make the agent follow (checked here):
  * every Java declaration made from a Go declaration carries a comment
    `// go: <graph node id>` on the line above it
  * stub bodies are `throw new UnsupportedOperationException("TODO");`
  * every ported test starts disabled: `@Disabled("pending:<go test node id>")`
    run.py removes that line when everything the test depends on is translated
  * translated/build.gradle passes the JUnit setting below when -PrunDisabled
    is given, so the tests phase can check that new tests FAIL on the stubs:
        test { if (project.hasProperty('runDisabled'))
                 systemProperty 'junit.jupiter.conditions.deactivate',
                                'org.junit.*DisabledCondition' }

WARNING: a failed step reverts uncommitted changes under translated/.
Commit your own manual edits before running.

Code layout (agent/pipeline/):
    config.py        project settings (paths, models, providers)
    util.py          logging, state, prompts, shell, git
    agent_call.py    calling the agent, normal or isolated, any provider
    step.py          the agent -> check -> retry -> commit cycle
    graphs.py        cycles, levels, translation units (language independent)
    go_frontend.py   SOURCE language plug-in (Go)
    java_target.py   TARGET language plug-in (Java)
    phases/*.py      one module per subcommand
"""
from __future__ import annotations

import argparse
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from pipeline.phases.analyse import cmd_analyse  # noqa: E402
from pipeline.phases.backcheck import cmd_backcheck  # noqa: E402
from pipeline.phases.finish import cmd_finish  # noqa: E402
from pipeline.phases.plan import cmd_plan, cmd_status  # noqa: E402
from pipeline.phases.skeleton import cmd_skeleton  # noqa: E402
from pipeline.phases.tests import cmd_tests  # noqa: E402
from pipeline.phases.translate import cmd_translate  # noqa: E402
from pipeline.util import UsageLimit  # noqa: E402

COMMANDS = {
    "analyse": cmd_analyse, "plan": cmd_plan, "skeleton": cmd_skeleton,
    "tests": cmd_tests, "backcheck": cmd_backcheck, "translate": cmd_translate,
    "finish": cmd_finish, "status": cmd_status,
}


def cmd_all(args) -> None:
    for fn in (cmd_analyse, cmd_skeleton, cmd_tests, cmd_translate, cmd_finish):
        fn(args)



def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__,
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest="cmd", required=True)
    for name in ("analyse", "plan", "skeleton", "tests", "backcheck", "finish", "status",
                 "all"):
        sub.add_parser(name)
    for name in ("analyse", "all"):
        sub.choices[name].add_argument("--agent", action="store_true",
                                       help="also run the runtime-gaps agent")
    t = sub.add_parser("translate")
    t.add_argument("--level", type=int, help="stop after this level")
    sub.choices["all"].add_argument("--level", type=int, default=None)
    args = ap.parse_args()
    try:
        (cmd_all if args.cmd == "all" else COMMANDS[args.cmd])(args)
    except UsageLimit as e:
        print(f"\nUsage limit reached; progress is saved. Rerun later to continue.\n{e}")
        return 3
    return 0


if __name__ == "__main__":
    sys.exit(main())
