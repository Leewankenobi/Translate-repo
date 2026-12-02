"""Readable reports for people (agent/reports/*.md, committed): one section per job."""
from __future__ import annotations

import difflib
from pathlib import Path

from .util import now


def diff(before: str, after: str, name: str) -> str:
    """Unified diff of a text file's before/after, or "(no changes)"."""
    d = "".join(difflib.unified_diff(before.splitlines(True), after.splitlines(True),
                                     f"{name} before", f"{name} after"))
    return d or "(no changes)"


def step_line(name: str, info: dict) -> str:
    """One line from run_step's `info`: pass/fail, attempts, cost, time."""
    return (f"- **{name}:** {'PASS' if info.get('passed') else 'FAILED'} after "
            f"{info.get('attempts', 0)} attempt(s), ${info.get('cost_usd', 0):.2f}, "
            f"{info.get('duration_s', 0)} s")


def append_section(path: Path, report_title: str, title: str, summary: list[str],
                   blocks: list[tuple[str, str]]) -> None:
    """Append `## title` with summary lines and `### heading` blocks to a report."""
    path.parent.mkdir(parents=True, exist_ok=True)
    if not path.exists():
        path.write_text(f"# {report_title}\n\nOne section per job, newest last. "
                        "Written by `agent/run.py`.\n", encoding="utf-8")
    parts = [f"\n## {title}, {now()}\n", *summary, ""]
    for heading, body in blocks:
        parts.append(f"### {heading}\n\n{body.strip() or '(none)'}\n")
    with path.open("a", encoding="utf-8") as f:
        f.write("\n".join(parts))
