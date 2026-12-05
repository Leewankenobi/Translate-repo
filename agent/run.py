#!/usr/bin/env python3
"""Go -> Java translation pipeline. Built step by step; only the current steps exist.

Run from the repository root:
    python3 agent/run.py analyse             static graph + agent fills in missing pieces
                                             -> agent/graph_reviewed.json
    python3 agent/run.py analyse --no-agent  static graph only (no AI)
    python3 agent/run.py analyse --fresh     forget earlier agent additions, review all again
    python3 agent/run.py plan                print the order the graph implies (no AI)
    python3 agent/run.py skeleton            Java stubs of every package -> translated/
    python3 agent/run.py skeleton --package token   one package only
    python3 agent/run.py tests               translate the tests and check them
                                             (back translation + mutation)
    python3 agent/run.py tests --package ast --seed 7   one package, fixed sample
    python3 agent/run.py tests --isolation-check        can the back-translator
                                             reach the original tests? (must not)
    python3 agent/run.py tests --order-only             give the ported tests the original's
                                             run order (no AI; also done after each package)
    python3 agent/run.py translate           fill in the stubs package by package until
                                             the ported tests pass; halts at a package
                                             whose tests still fail (rerun continues)
    python3 agent/run.py translate --package token  one package only
    python3 agent/run.py translate --keep-going     continue past a failing package

Code layout (agent/pipeline/):
    config.py        project settings (paths, model, attempts)
    util.py          call log, prompts (language placeholders filled in), shell
    agent_call.py    calling Claude Code (claude -p) on Claude or DeepSeek; with
                     tools, or as an "envelope" (no tools, prompt in, text out)
    sandbox.py       throwaway copies of the original to run its tests
    junit.py         reading test results (JUnit XML, any language)
    step.py          agent -> check -> retry with the error (max 3) -> needs_human.md
    graphs.py        cycles, levels, translation units (any language)
    report.py        readable reports in agent/reports/ (committed)
    phases/          one module per subcommand; build_setup.py is shared by
                     skeleton and later phases
The graph tool itself (agent/graph.py, agent/frontends/) was written by hand
with Claude's help, outside the pipeline, and is verified by
agent/checks/check_graph.py (no AI).
"""
from __future__ import annotations

import argparse
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from pipeline.phases.analyse import cmd_analyse  # noqa: E402
from pipeline.phases.plan import cmd_plan  # noqa: E402
from pipeline.phases.skeleton import cmd_skeleton  # noqa: E402
from pipeline.phases.tests import cmd_tests  # noqa: E402
from pipeline.phases.translate import cmd_translate  # noqa: E402
from pipeline.util import UsageLimit  # noqa: E402


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__,
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest="cmd", required=True)
    a = sub.add_parser("analyse", help="build agent/graph_reviewed.json")
    a.add_argument("--no-agent", action="store_true", help="static graph only")
    a.add_argument("--fresh", action="store_true", help="review every package again")
    sub.add_parser("plan", help="print the order the graph implies")
    s = sub.add_parser("skeleton", help="Java stubs of every package -> translated/")
    s.add_argument("--package", help="only this package (e.g. token)")
    t = sub.add_parser("tests", help="translate the tests and check them")
    t.add_argument("--package", help="only this package (e.g. ast)")
    t.add_argument("--seed", type=int, help="sample seed (default: a new random one)")
    t.add_argument("--isolation-check", action="store_true",
                   help="only check that the back-translator cannot reach the original tests")
    t.add_argument("--order-only", action="store_true",
                   help="only give the ported tests the original's run order (no AI)")
    tr = sub.add_parser("translate", help="fill in the stubs until the ported tests pass")
    tr.add_argument("--package", help="only this package (e.g. token)")
    tr.add_argument("--fresh", action="store_true",
                    help="forget which packages are done (translated code is kept)")
    tr.add_argument("--keep-going", action="store_true",
                    help="continue past a package whose tests still fail, instead of halting")
    args = ap.parse_args()
    try:
        {"analyse": cmd_analyse, "plan": cmd_plan, "skeleton": cmd_skeleton,
         "tests": cmd_tests, "translate": cmd_translate}[args.cmd](args)
    except UsageLimit as e:
        print(f"\nUsage limit reached; accepted work is saved. Rerun later to continue.\n{e}")
        return 3
    return 0


if __name__ == "__main__":
    sys.exit(main())
