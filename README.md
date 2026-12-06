# goruby in Java: an agentic Go → Java translation

- **Project:** [goruby](https://github.com/goruby/goruby), a Ruby interpreter written in Go
- **Commit hash:** `9834360071855fb833f07b59d23302b5607d4867`
- **Language pair:** Go → Java 21

The original project is in `original/goruby-master/` (MIT License, © 2021 GoRuby; see
`original/goruby-master/LICENSE`). All credit for goruby goes to its authors. The Java
translation in `translated/` is a derivative work under the same license.

## Contents

1. [Setup](#setup)
2. [Build and test the translation](#build-and-test-the-translation)
3. [Run the interpreter in Java](#run-the-interpreter-in-java)
   - [Demo programs](#demo-programs)
4. [Result](#result)
5. [Repository layout](#repository-layout)
6. [Continuous integration](#continuous-integration)
7. [How the translation was made](#how-the-translation-was-made)
   - [How the tests are checked](#how-the-tests-are-checked)
   - [Agents and models](#agents-and-models)
   - [Reusable on other projects](#reusable-on-other-projects)
8. [Rerun the agent setup](#rerun-the-agent-setup)
   - [Run the phases](#run-the-phases)
   - [If the pipeline halts](#if-the-pipeline-halts)
9. [Cost](#cost)
10. [Known limits](#known-limits)

## Setup

Everything runs in Docker, so Docker is the only thing to install. Run all commands from the
repository root (PowerShell or bash).

If you are using Git Bash on Windows, start each command with `MSYS_NO_PATHCONV=1` (for example
`MSYS_NO_PATHCONV=1 docker run ...`); otherwise Git Bash rewrites the paths in the commands and
Docker rejects them.

1. Build the image (Java 21, Go, Python, Claude Code):

   ```
   docker build -t translate-env .
   ```

2. Only to rerun the agents: create `.env` in the repository root (gitignored):
   - `CLAUDE_CODE_OAUTH_TOKEN`: your own token, from `docker run --rm -it translate-env claude setup-token`
   - `DEEPSEEK_API_KEY`: for the `tests` phase (paid per use on your DeepSeek account)


## Build and test the translation

```
docker run --rm -it -v "${PWD}:/work" -v translate-home:/root -w /work/translated translate-env ./mvnw -B clean test
```

- Expected: `Tests run: 276, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.
- One package's tests: add `-Dtest=ParserTest` (or `AstTest`, `LexerTest`, `ObjectTest`,
  `EvaluatorTest`, `InterpreterTest`).
- Only compile: `./mvnw -B clean compile`.
- `-v translate-home:/root` keeps Maven's downloads in a Docker volume between runs.
- Without Docker: with Java 21 installed, run `./mvnw -B clean test` (Windows:
  `mvnw.cmd -B clean test`) inside `translated/`.
  Maven 3.9.9 is pinned by the wrapper, and every dependency version is pinned in `pom.xml`.

## Run the interpreter in Java

After a build, the compiled classes are in `translated/target/classes`.

```
# a one-line Ruby program
docker run --rm -v "${PWD}:/work" -w /work/translated translate-env java -cp target/classes goruby.main.Mains -e 'puts 1 + 2'

# a Ruby script file (path relative to translated/)
docker run --rm -v "${PWD}:/work" -w /work/translated translate-env java -cp target/classes goruby.main.Mains path/to/script.rb

# the interactive console (girb); leave with Ctrl+D
docker run --rm -it -v "${PWD}:/work" -w /work/translated translate-env java -cp target/classes goruby.cmd.girb.Girbs
```

goruby supports a subset of Ruby; code outside it gives the same errors as the Go original.

### Demo programs

`demo/` holds small Ruby programs; `demo/go.sh` runs the Go original, so each program can be
run in both and the outputs compared:

```
# Java translation
docker run --rm -v "${PWD}:/work" -w /work/translated translate-env java -cp target/classes goruby.main.Mains ../demo/account.rb

# Go original (builds it first, a few seconds)
docker run --rm -v "${PWD}:/work" -v translate-home:/root translate-env sh /work/demo/go.sh /work/demo/account.rb
```

| Program | Shows | Java and Go |
| --- | --- | --- |
| `account.rb` | a class with state, a rescued error, then an uncaught one | same output; both stop with exit code 1 |
| `tour.rb` | inheritance, blocks, recursion, hashes, `rescue` | same output |

To try your own program, put it in `demo/` and change the file name in both commands. If you
create the file from Windows PowerShell, save it with `Set-Content -Encoding ascii`: Files saved from an editor such as VS Code
are fine.

## Result

The translation in `translated/` was produced by one run of the pipeline from an empty
`translated/` folder, with the commands in [Run the phases](#run-the-phases).

| | |
| --- | --- |
| Packages translated | 10 of 10 (`token`, `ast`, `lexer`, `parser`, `object`, `evaluator`, `interpreter`, `main`, `repl`, `cmd/girb`) |
| Ported tests | **168 of 168 pass** (276 JUnit cases with sub-cases; the 2 sub-cases Go skips with `t.Skip` are kept as empty, commented blocks, so JUnit reports 0 skipped) |
| Test verification | all 168 checked by back translation; 77 of 77 planted bugs caught |
| Build | compiles from scratch; no stubs left |
| Human help | one generated test fixed by hand when the run halted (see [If the pipeline halts](#if-the-pipeline-halts)) |
| CI | GitHub Actions: clean build and full test suite on every push |
| Size | Go: about 8,300 lines (plus about 13,000 lines of tests); Java: 150 files, about 11,700 lines (plus about 8,300 lines of tests) |
| Cost | $18.56 Claude (notional, subscription) + $0.57 DeepSeek; about 3 hours of running (see [Cost](#cost)) |

## Repository layout

```
original/goruby-master/   the Go project, unchanged (with its LICENSE)
translated/               the Java translation (Maven project)
  src/main/java/            translated code; `// go: <id>` markers link each part to its Go original
  src/test/java/            the ported tests (one class per Go package with tests)
  CONVENTIONS.md            how Go names and constructs map to Java (written and kept by the agents)
  build.json                build, test and clean commands (written by an agent)
agent/                    the agent setup that produced the translation
  run.py                    entry point: one subcommand per phase
  pipeline/                 the pipeline (language-neutral); phases/ holds one module per phase
  prompts/                  every agent prompt
  frontends/                the only Go-specific part: reads Go code into the dependency graph
  graph.py, checks/         the graph tool and its independent check
  graph_reviewed.json       the dependency graph the translation followed
  source_tests.json         how to run the original Go tests (written by an agent)
  reports/                  what each phase did: per package, with diffs of every repair
  needs_human.md            anything the agents could not solve
demo/                     small Ruby programs to run in Java and Go (go.sh runs the Go original)
.github/workflows/ci.yml  the CI workflow
Dockerfile                the environment: Java 21, Go, Python, Claude Code
```

## Continuous integration

`.github/workflows/ci.yml` runs on every push (every branch and tag, including the
`submission` tag), on pull requests and by hand from the Actions tab. It sets up Java 21
(Temurin), runs `./mvnw -B clean test` in `translated/`, writes a per-class test summary to
the run page and keeps the JUnit reports as a downloadable artifact.

## How the translation was made

The translation was produced by a pipeline of agents, in phases. Each agent job is checked by
plain code (no AI); a failed check goes back to the agent with the error, at most 3 times, and
what it still cannot fix goes to `agent/needs_human.md`. Every phase remembers which packages
are done, so a rerun continues where it stopped.

1. **`analyse`: map the code.** Go's own parser and type checker build a graph of every
   package, function and type and what uses what (1,246 declarations, 5,245 edges). An agent
   adds links the type checker cannot see, such as lookups by name; each must quote the source
   line that proves it, and code checks the quote.
2. **`plan`: order the work.** The graph gives the order: dependencies first, cycles kept
   together, package-level values and setup code before functions.
3. **`skeleton`: build the frame.** An agent chooses the build tool (Maven) and writes
   `translated/build.json`. Agents write every Java class and method signature with stub bodies,
   plus `CONVENTIONS.md`; a second agent reviews. The skeleton must compile.
4. **`tests`: port and verify the tests first.** The original tests are the measure of
   correctness, so they are translated before the code and then checked (see below). Plain code
   then gives the Java tests the same run order as Go (file by file, top to bottom).
5. **`translate`: fill in the code**, package by package in graph order:
   - agents fill in the stubs of one Java file at a time (up to 3 at once, never two in one
     file); each may change only the code of its own declarations, checked through the
     `// go:` markers;
   - failing tests go to a repair agent, which must first diagnose which declarations differ
     from the Go original; its fix may touch only those and must not break a passing test;
   - an independent reviewer compares every fix with the Go code, never seeing the tests;
   - if repairs fail, an Opus agent makes a last attempt, and then may make a recorded design
     decision (a dated entry in `CONVENTIONS.md`); if that fails too, the package halts the run,
     so problems do not spread into the packages built on it;
   - tests, build files, the original and `CONVENTIONS.md` are locked: any change is undone;
   - before a package counts as done, the project must build from scratch (clean build); the
     phase ends with a final check: clean build and every ported test.

### How the tests are checked

1. **Forward (Claude):** the Go tests of a package are translated to JUnit and must compile
   against the skeleton.
2. **Back (DeepSeek):** a second model translates the Java tests back to Go. It has no tools
   and never sees the original tests, only the Java tests and the package's declarations; the
   result must pass on the original Go code. `tests --isolation-check` verifies that it cannot
   reach the original tests.
3. **Planted bugs (DeepSeek):** for a random 25% sample of tests, an agent plants small bugs in
   the Go code each test uses. The back-translated test must catch every bug the original
   catches. Bugs are validated by code: only inside function bodies, never in tests.
4. **Repair (Claude):** a test that fails a check is repaired; every change is shown as a diff
   in `agent/reports/tests_report.md`.

### Agents and models

| Role | Model | Tools |
| --- | --- | --- |
| Graph review, build setup, skeleton writer and reviewer, test setup, forward test translation, test repair | Claude Sonnet | read, write, shell |
| Back-translator, bug planter (mutator) | DeepSeek (`deepseek-flash`) | none |
| Unit translator | Claude Haiku (small units), Claude Sonnet (others and retries) | read, edit |
| Repair, compile fix, reviewer | Claude Sonnet | read, edit (reviewer: none) |
| Last attempt, design decision | Claude Opus | read, edit |

All agents run through Claude Code (`claude -p`) in the Docker container; DeepSeek is reached
through its Anthropic-compatible API. Models and limits are set in `agent/pipeline/config.py`.

### Reusable on other projects

Only the frontend that reads Go (`agent/frontends/`, contract in `agent/frontends/README.md`)
knows the source language. How to build and test the target and how to run the original's
tests are written by agents into `translated/build.json` and `agent/source_tests.json`, and test
results are read as JUnit XML. A new project needs `agent/pipeline/config.py` and, for a new
source language, a new frontend.

## Rerun the agent setup

### Run the phases

This needs the image and the `.env` file from [Setup](#setup). The agents read the Go original
from `original/goruby-master/`, which is already in the repository. Run the phases in order,
from the repository root:

```
docker run --rm -it --env-file .env -v "${PWD}:/work" -v translate-home:/root translate-env python3 agent/run.py analyse
docker run --rm -it --env-file .env -v "${PWD}:/work" -v translate-home:/root translate-env python3 agent/run.py plan
docker run --rm -it --env-file .env -v "${PWD}:/work" -v translate-home:/root translate-env python3 agent/run.py skeleton
docker run --rm -it --env-file .env -v "${PWD}:/work" -v translate-home:/root translate-env python3 agent/run.py tests
docker run --rm -it --env-file .env -v "${PWD}:/work" -v translate-home:/root translate-env python3 agent/run.py translate
```

| Phase | Options |
| --- | --- |
| `analyse` | `--no-agent`: static graph only, no AI; `--fresh`: review every package again |
| `skeleton` | `--package token`: one package only |
| `tests` | `--package object`, `--seed N` (fixes the mutation sample), `--isolation-check`, `--order-only` (reapply the Go test order, no AI) |
| `translate` | `--package parser`, `--keep-going` (continue past a failing package), `--fresh` (forget which packages are done; the code is kept) |

- **Resuming:** finished packages are skipped on a rerun (`build/tests/state.json`,
  `build/translate/state.json`). If Claude's usage limit is reached, accepted work is kept and
  the command exits with code 3; run the same command again after the limit resets.
- **Results:** `agent/reports/` (one report per phase, with every repair as a diff),
  `agent/needs_human.md` (open problems) and `agent/logs/calls.jsonl` (every agent call with its
  model, tokens and cost; not committed).

### If the pipeline halts

A halt is a safeguard, not a crash: the agents found a problem they must not or cannot fix,
and stopping keeps it from spreading into the packages built on it. The terminal shows the
package, the agents' explanation and `HALT: ... Fix the cause ..., then rerun`.

1. Read the newest entries at the end of `agent/needs_human.md`: every agent explains what it
   found and why it changed nothing. `agent/reports/translate_report.md` lists the failing
   tests and every attempted repair as a diff.
2. Fix the cause:
   - **the translated code is wrong:** fix it in `translated/src/main/`;
   - **a ported test is wrong:** fix the test in `translated/src/test/`. Only a person may do
     this: agents can never change tests, so they cannot make a test pass by weakening it;
   - **the pipeline itself is wrong** (a check misreads a correct result): fix it in `agent/`.
3. Run the same command again. Finished packages are skipped; the halted one is retried.

Example from the run that produced this translation: `ast` halted because the ported test
`testTreeToList` built its expected list as an `ArrayList` while the code (like Go) returns a
linked list, and the test's comparison requires the same list type. Every agent (repair, last
attempt, design decision) found the code correct and named the test as the cause. One line in
`AstTest.java` (`new ArrayList<>()` → `new LinkedList<>()`) was fixed by hand, and the rerun
continued. 

## Cost

Measured on the run that produced this translation (all phases, from an empty `translated/`):
* Note: Claude ran on a Claude Pro subscription, so the Claude figure is what the same calls would
  cost through the API; DeepSeek is paid per use.

| Phase | Claude (Pro subscription, notional) | DeepSeek (paid) |
| --- | --- | --- |
| `analyse` | $0.94 | – |
| `skeleton` (with build setup) | $3.34 | – |
| `tests` | $4.81 | $0.57 |
| `translate` | $9.48 | – |
| **Total** | **$18.56** | **$0.57** |

- 218 agent calls. Models: Claude Haiku, Sonnet and Opus (via Claude Code); DeepSeek
  `deepseek-flash`.
- About 3 hours of running time, not counting the time the run waited at halts.
- Every agent call is logged with its cost in
  `agent/logs/calls.jsonl`.

## Known limits

- **Deep recursion:** the Java version overflows its stack at about 250 nested Ruby calls;
  Go's growing stacks handle 3,000 and more.
- **Console:** `girb` reads plain lines; Java has no portable terminal raw mode (no
  arrow-key editing).
- **Coverage:** the ported tests are the measure of correctness; behaviour they do not exercise
  is not checked automatically.
