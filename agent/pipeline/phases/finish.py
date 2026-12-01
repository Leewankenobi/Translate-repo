"""finish: metrics for the report (tests passing, cost, agent-written share)."""
from __future__ import annotations

import json
from collections import defaultdict

from ..config import CONFIG
from ..java_target import gradle, test_results
from ..util import git


def cmd_finish(_args) -> None:
    gradle("test")
    res = test_results()
    counts = defaultdict(int)
    for v in res.values():
        counts[v] += 1
    cost = 0.0
    if CONFIG["log"].exists():
        for line in CONFIG["log"].read_text(encoding="utf-8").splitlines():
            cost += json.loads(line).get("cost_usd") or 0.0
    lines_by_author = defaultdict(int)
    _, files = git("ls-files", "--", str(CONFIG["translated"] / "src"))
    for f in files.split():
        _, blame = git("blame", "--line-porcelain", f)
        for line in blame.splitlines():
            if line.startswith("author-mail "):
                lines_by_author[line.split()[1]] += 1
    total = sum(lines_by_author.values()) or 1
    agent = lines_by_author.get(f"<{CONFIG['agent_author'][1]}>", 0)
    print(f"tests: {counts['pass']} pass, {counts['fail']} fail, {counts['skip']} disabled")
    print(f"reported agent cost: ${cost:.2f}")
    print(f"agent-written share of translated/src: {agent}/{total} lines "
          f"({100 * agent / total:.1f}%)")
