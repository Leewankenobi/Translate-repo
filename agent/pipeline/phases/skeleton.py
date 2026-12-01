"""skeleton: one agent call per package writes compiling stubs."""
from __future__ import annotations

from collections import defaultdict

from ..config import CONFIG
from ..graphs import decl_nodes, load_graph
from ..java_target import gradle, java_stub_ids
from ..step import run_step
from ..util import context, load_state, prompt_file, read_optional, save_state


def cmd_skeleton(_args) -> None:
    g, state = load_graph(), load_state()
    instructions = prompt_file("skeleton")
    by_pkg = defaultdict(list)
    for n in decl_nodes(g, test=False):
        by_pkg[n["package"]].append(n)
    for pkg_id, _lvl in sorted(g["package_levels"].items(), key=lambda kv: (kv[1], kv[0])):
        pkg = pkg_id.removeprefix("pkg:")
        if pkg in state["skeleton_done"]:
            continue
        nodes = by_pkg[pkg]
        files = sorted({n["file"] for n in nodes})
        prompt = instructions + "\n\n" + context(
            package=pkg,
            conventions=read_optional(CONFIG["conventions"]),
            declarations_to_stub="\n".join(f"- {n['id']} ({n['kind']})" for n in nodes),
            go_source="\n\n".join(
                f"### {f}\n```go\n{(CONFIG['original'] / f).read_text(encoding='utf-8')}\n```"
                for f in files),
        )

        def check(nodes=nodes):
            ok, out = gradle("compileJava")
            if not ok:
                return False, "Compilation failed:\n" + out
            missing = [n["id"] for n in nodes if n["id"] not in java_stub_ids()]
            if missing:
                return False, ("These declarations have no `// go: <id>` stub yet:\n"
                               + "\n".join(missing))
            return True, ""

        print(f"skeleton: {pkg}")
        if run_step(f"skeleton {pkg}", prompt, check):
            state["skeleton_done"].append(pkg)
        else:
            state["needs_human"].append(f"skeleton {pkg}")
        save_state(state)
