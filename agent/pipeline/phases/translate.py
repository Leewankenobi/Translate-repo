"""translate: fill in function bodies bottom-up, enabling tests as they become ready."""
from __future__ import annotations


from ..config import CONFIG
from ..go_frontend import go_source
from ..graphs import load_graph, translation_units
from ..java_target import enable_ready_tests, gradle, test_results
from ..step import run_step
from ..util import context, load_state, prompt_file, read_optional, save_state


def cmd_translate(args) -> None:
    g, state = load_graph(), load_state()
    instructions = prompt_file("translate")
    by_id = {n["id"]: n for n in g["nodes"]}
    done = set(m for u in state["translate_done"] for m in u.split("|"))
    for unit in translation_units(g):
        if args.level is not None and unit["level"] > args.level:
            break
        key = "|".join(unit["members"])
        if key in state["translate_done"]:
            continue
        prompt = instructions + "\n\n" + context(
            functions_to_implement="\n".join(f"- {m}" for m in unit["members"]),
            go_source="\n\n".join(f"### {m}\n```go\n{go_source(by_id[m])}\n```"
                                  for m in unit["members"]),
            conventions=read_optional(CONFIG["conventions"]),
            lessons_so_far=read_optional(CONFIG["gaps"]),
        )

        def check(unit=unit):
            ok, out = gradle("compileJava")
            if not ok:
                return False, "Compilation failed:\n" + out
            enabled = enable_ready_tests(g, done | set(unit["members"]))
            ok, out = gradle("test")
            if not ok:
                failing = [k for k, v in test_results().items() if v == "fail"]
                return False, ("Tests failing (newly enabled: "
                               f"{', '.join(enabled) or 'none'}):\n"
                               + "\n".join(failing[:40]) + "\n\n" + out[-3000:])
            return True, ""

        print(f"translate L{unit['level']}: {unit['id']}")
        if run_step(f"translate {unit['id']}", prompt, check):
            state["translate_done"].append(key)
            done.update(unit["members"])
        else:
            state["needs_human"].append(f"translate {unit['id']}")
        save_state(state)
