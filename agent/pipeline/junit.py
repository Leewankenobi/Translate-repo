"""Reading test results in JUnit XML, the report format almost every test tool can
write (Maven, Gradle, go-junit-report/gotestsum, pytest, Jest, ...). This is how the
pipeline reads test results of any language without knowing the language."""
from __future__ import annotations

import glob
import re
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from pathlib import Path

BAD_XML_CHARS = re.compile("[^\x09\x0A\x0D\x20-\uD7FF\uE000-\uFFFD\U00010000-\U0010FFFF]"
                           "|&#(?:x0*[0-8bcef]|x0*1[0-9a-f]|0*(?:[0-8]|1[124-9]|2[0-9]|3[01]));", re.I)


@dataclass
class Case:
    name: str           # test name as the tool reports it
    classname: str      # suite / class / package as the tool reports it
    status: str         # "passed" | "failed" | "skipped"
    text: str           # failure/error message + details ("" when passed)


def read(paths) -> list[Case]:
    """All test cases in the given JUnit XML files (unreadable files are skipped)."""
    cases = []
    for p in paths:
        try:
            # test output may hold characters XML forbids (control codes): drop them
            raw = Path(p).read_text(encoding="utf-8", errors="replace")
            root = ET.fromstring(BAD_XML_CHARS.sub("", raw))
        except (ET.ParseError, OSError):
            continue
        for tc in root.iter("testcase"):
            bad = tc.find("failure")
            if bad is None:
                bad = tc.find("error")
            status = ("failed" if bad is not None
                      else "skipped" if tc.find("skipped") is not None else "passed")
            text = ""
            if bad is not None:
                text = "\n".join(x for x in (bad.get("message"), bad.text) if x)
            out = tc.find("system-out")
            if status == "failed" and out is not None and out.text:
                text += "\n" + out.text
            cases.append(Case(tc.get("name", ""), tc.get("classname", ""), status, text.strip()))
    return cases


def read_glob(base: Path, pattern: str) -> list[Case]:
    return read(sorted(glob.glob(str(base / pattern), recursive=True)))


def match_ids(cases: list[Case], ids_by_name: dict[str, list[str]]) -> dict[str, list[Case]]:
    """Map reported cases to graph ids. A case belongs to an id whose short name it
    equals or starts with followed by a non-name character (sub-tests such as
    `TestX/case_1`). When several packages have a test of the same short name, the
    id whose package path appears in the case's classname wins.
    The target language may name tests in its own style (`TestTreeToList`,
    `testTreeToList`, `test_tree_to_list`), so names are compared from strict to
    loose: exact, then ignoring the case of the first letter, then ignoring all case
    and underscores. The strictest level with a candidate from the case's own package
    wins (an original may have names that differ only in case, in one package or
    across packages); without one, the strictest level with any candidate."""
    levels = []
    for key in NAME_KEYS:
        by_key: dict[str, list[str]] = {}
        for name, ids in ids_by_name.items():
            by_key.setdefault(key(name), []).extend(ids)
        levels.append((key, by_key))
    out: dict[str, list[Case]] = {}
    for c in cases:
        m = re.match(r"[A-Za-z0-9_]+", c.name)
        found = [by_key.get(key(m.group(0)), []) for key, by_key in levels] if m else []
        own = [[i for i in ids if pkg_of(i) in c.classname] for ids in found]
        cands = next((ids for ids in own if ids), None) or next((ids for ids in found if ids), [])
        if cands:
            out.setdefault(cands[0], []).append(c)
    return out


NAME_KEYS = (lambda n: n,
             lambda n: n[:1].lower() + n[1:],
             lambda n: n.replace("_", "").lower())


def pkg_of(test_id: str) -> str:
    return test_id.rsplit(".", 1)[0]


def outcome(cases: list[Case]) -> str:
    """One result for a test from all its reported cases (sub-tests included)."""
    if not cases:
        return "missing"
    if any(c.status == "failed" for c in cases):
        return "failed"
    return "passed" if any(c.status == "passed" for c in cases) else "skipped"
