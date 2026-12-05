# Members:

- **Musa Trawally: mt2239861@gmail.com**
- **Leah Zerezghi: leahyoseph2005@gmail.com**

# Translate-repo

- **Project:** [goruby](https://github.com/goruby/goruby), a Ruby interpreter written in Go
- **Commit hash:** `9834360071855fb833f07b59d23302b5607d4867`
- **Language pair:** Go → Java

The original project is in `original/goruby-master/` (MIT License, © 2021 GoRuby, see
`original/goruby-master/LICENSE`). All credit for goruby goes to its authors.

## Procedure for translation

The translation runs in phases. Each phase uses agents for the work and plain code to check
the result. A failed check goes back to the agent with the error; what it cannot fix after a few
tries goes to `agent/needs_human.md`.

1. **Map the code.** Go's own parser and type checker build a graph of every package,
   function and type, and how they depend on each other. An agent adds the links the type
   checker cannot see, such as lookups by name. Each added link must quote the line that
   proves it.
2. **Order the work.** The graph gives the order: what everything else depends on comes first.
3. **Build a skeleton.** Agents write every Java class and method signature with empty bodies,
   plus a `CONVENTIONS.md` recording how Go names and constructs map to Java. The skeleton
   must compile.
4. **Port and verify the tests first.** The original tests are the measure of correctness, so
   they are translated before the code. Then they are checked:
   - a second model translates them back to Go without seeing the originals, and they must
     pass on the original code;
   - they must catch the same planted bugs as the originals.
5. **Translate the code** package by package in graph order, until the ported tests pass:
   - agents fill in the stubs (up to 3 at once, never two in one file), package values and
     setup code first; each may change only the code of its own declarations (checked by
     code, using the `// go:` markers);
   - failing tests go to a repair agent, which must first diagnose which declarations differ
     from the Go original. Its fix may touch only those, must not break a passing test, and is
     judged by an independent reviewer that compares it with the Go code and never sees the
     tests;
   - the tests, build files and the original are locked: any change is undone;
   - a package whose tests still fail after a last attempt halts the run, so problems do not
     spread into the packages built on it.

The pipeline is meant to be reusable: only the frontend that reads Go
(`agent/frontends/`) and the agent-written settings are specific to this project.

## Status

| Phase       | What it does                                                                                   | Status                                                |
| ----------- | ---------------------------------------------------------------------------------------------- | ----------------------------------------------------- |
| `analyse`   | Dependency graph of the Go code (Go's own type checker) plus an agent review for runtime links | done                                                  |
| `plan`      | Translation order from the graph                                                               | done                                                  |
| `skeleton`  | Java declarations of every package, bodies are stubs                                           | done                                                  |
| `tests`     | All 168 Go tests translated to Java, then checked (below)                                      | done: 168/168 verified, 121/121 planted breaks caught |
| `translate` | Fill in the stub bodies until the ported tests pass                                            | built, not run yet                                    |

The Java tests compile and run. Until the code is translated they fail on the stubs (`TODO: ...`), as expected.

## Setup

1. `docker build -t translate-env .`
2. Create `.env` in the repo root (gitignored, never commit it):
   - `CLAUDE_CODE_OAUTH_TOKEN`: your own token, from `docker run --rm -it translate-env claude setup-token`
   - `DEEPSEEK_API_KEY`: for the `tests` phase (back-translator and mutator run on DeepSeek; paid per use on your DeepSeek account)

## Run the pipeline

```
docker run --rm -it --env-file .env -v "${PWD}:/work" translate-env python3 agent/run.py analyse
docker run --rm -it -v "${PWD}:/work" translate-env python3 agent/run.py plan
docker run --rm -it --env-file .env -v "${PWD}:/work" -v translate-home:/root translate-env python3 agent/run.py skeleton
docker run --rm -it --env-file .env -v "${PWD}:/work" -v translate-home:/root translate-env python3 agent/run.py tests
docker run --rm -it --env-file .env -v "${PWD}:/work" -v translate-home:/root translate-env python3 agent/run.py translate
```

- **`analyse`** writes `agent/graph_reviewed.json`. Use `--no-agent` for the static graph only (no token needed).
- **`plan`** prints the translation order.
- **`skeleton`** first lets an agent set up the build tool (`translated/build.json`). Then it writes Java stubs of every package to `translated/`. Use `--package token` for one package only.
- **`-v translate-home:/root`** keeps the build tool's downloads between runs. It is a Docker volume, so nothing is installed on your computer.
- **`tests`** works through the packages in order.
  - `--package object` runs one package; `--seed N` fixes the mutation sample.
  - Packages already marked done in `build/tests/state.json` are skipped. Delete `build/tests/` to start over.
- **`translate`** works through the packages in order and halts at a package whose tests still
  fail after repairs; the reasons are in `agent/reports/translate_report.md` and
  `agent/needs_human.md`. Rerun to continue (finished packages are skipped).
  - `--package parser` runs one package; `--keep-going` continues past a failing package;
    `--fresh` forgets which packages are done (the translated code is kept).
  - Claude models per role (Haiku for small pieces, Sonnet, Opus for the last attempt) are set
    in `agent/pipeline/config.py`.

## Build and test the translation

Maven runs in the container; nothing is installed on your computer.

```
docker run --rm -it -v "${PWD}:/work" -v translate-home:/root -w /work/translated translate-env ./mvnw -B clean compile
docker run --rm -it -v "${PWD}:/work" -v translate-home:/root -w /work/translated translate-env ./mvnw -B test
```

Add `-Dtest=ParserTest` (or `AstTest`, `LexerTest`, `ObjectTest`, `EvaluatorTest`, `InterpreterTest`) to run one package's tests.

## How the tests are checked

The ported tests are the measure of correctness, so the pipeline checks them before any code is translated:

1. **Forward (Claude):** the Go tests of a package are translated to Java. They must compile against the skeleton.
2. **Back (DeepSeek):** a second model translates the Java tests back to Go.
   - It has no tools and never sees the original tests. It gets only the Java tests and the declarations (non-test code) of the package.
   - The result must pass on the original Go code.
   - `--isolation-check` verifies it cannot reach the original tests.
3. **Mutation (DeepSeek):** on a random 25% sample, an agent plants small breaks in the code each test uses.
   - Breaks the original test catches are kept.
   - The back-translated test must catch them too.
   - Breaks are validated by code: only inside function bodies, never in tests.
4. **Repair (Claude):** a test that fails a check is repaired. Each change is shown in the report as a diff for a person to review.

Results are in `agent/reports/tests_report.md`. Anything the agents could not solve goes to `agent/needs_human.md`.

## Cost

- **Claude** (via Claude Code, model pinned in `agent/pipeline/config.py`): a Claude Pro subscription. There is no per-use cost.
- **DeepSeek** (`deepseek-flash`, back-translator and mutator in the `tests` phase): paid per use. **$2.23** so far, including development runs (from `agent/logs/calls.jsonl`).
