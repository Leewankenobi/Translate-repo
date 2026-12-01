"""TARGET-language plug-in (Java): build, test results, stubs, enabling ported tests.
A new target language = a new target module with the same functions."""
from __future__ import annotations

import os
import re
import xml.etree.ElementTree as ET

from .config import CONFIG
from .graphs import decl_nodes, test_dependencies
from .util import sh


TODO_MARK = 'UnsupportedOperationException("TODO")'


PENDING_RE = re.compile(r'^\s*@Disabled\("pending:(?P<id>[^"]+)"\)\s*$')


def gradle(*tasks: str) -> tuple[bool, str]:
    wrapper = "gradlew.bat" if os.name == "nt" else "./gradlew"
    return sh([wrapper, "--no-daemon", "-q", *tasks], cwd=CONFIG["translated"])


def java_stub_ids() -> set[str]:
    ids = set()
    for p in (CONFIG["translated"] / "src").rglob("*.java"):
        ids.update(re.findall(r"//\s*go:\s*(\S+)", p.read_text(encoding="utf-8")))
    return ids


def test_results() -> dict[str, str]:
    """classname.method -> 'pass' | 'fail' | 'skip' from Gradle's JUnit XML."""
    out = {}
    for p in (CONFIG["translated"] / "build/test-results/test").glob("*.xml"):
        for tc in ET.parse(p).getroot().iter("testcase"):
            key = f'{tc.get("classname")}.{tc.get("name")}'
            if tc.find("failure") is not None or tc.find("error") is not None:
                out[key] = "fail"
            elif tc.find("skipped") is not None:
                out[key] = "skip"
            else:
                out[key] = "pass"
    return out


def enable_ready_tests(g: dict, done: set[str]) -> list[str]:
    """Remove @Disabled("pending:<id>") for Go tests whose whole dependency
    closure is translated. Deterministic text edit, no AI."""
    reach = test_dependencies(g)
    translatable = {n["id"] for n in decl_nodes(g, test=False)
                    if n["kind"] in ("func", "method")}
    ready = {t for t, deps in reach.items() if (deps & translatable) <= done}
    enabled = []
    for p in (CONFIG["translated"] / "src/test").rglob("*.java"):
        lines = p.read_text(encoding="utf-8").splitlines(keepends=True)
        keep = []
        for line in lines:
            m = PENDING_RE.match(line)
            if m and m.group("id") in ready:
                enabled.append(m.group("id"))
                continue
            keep.append(line)
        if len(keep) != len(lines):
            p.write_text("".join(keep), encoding="utf-8")
    return enabled
