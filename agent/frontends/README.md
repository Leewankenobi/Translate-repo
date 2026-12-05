# Language frontends

`agent/graph.py` is language-independent: it computes cycles and levels and
writes `graph.json`. Everything that depends on the source language lives in a
frontend here. To support a new source language, add one module and register
it in `FRONTENDS` in `graph.py`.

## Interface

A frontend is a Python module with:

```python
LANGUAGE = "go"

def extract(original: Path, import_path: str) -> dict:
    """Return {"project", "language", "nodes", "edges"}."""
```

- **nodes**: one per package and per top-level declaration, including test
  files. Required keys: `id`, `kind` (`package`, `func`, `method`, `type`,
  `var`, `const`), `package`, `file`, `line`, `end_line`, `loc`, `test`.
  Optional: `receiver`, `signature`, and for funcs/methods `body_line` /
  `body_end_line`: the lines that hold the body's statements, without the
  signature (a one-line function: its line; left out if the body is empty).
  The pipeline lets the mutator change only these lines (and const/var
  declarations). `test` must be true for all test code, shared test helpers
  included; test code is never shown to the mutator. For packages, optional
  `external_imports`: the import paths from outside the project (standard
  library and third-party) that the package's non-test files import; the
  back-translator is told them, so it uses the right libraries. Optional
  `setup: true` on code that runs on its own when the package is loaded (Go:
  `func init`); the translate phase translates it first, with the package's
  variables, because the rest of the package depends on it. Ids are `<package>.<Name>` or
  `<package>.<Receiver>.<Name>`, `pkg:<package>` for packages, with
  `#<file>:<line>` appended when names clash.
- **edges**: `from` depends on `to`. Kinds: `imports` (package level),
  `calls`, `uses_type`, `uses_value`, `embeds`, `implements`. Every edge has
  `evidence` = `{file, line, text}` where `text` literally appears on that
  line of the original source. One edge per (from, to, kind).

Rules: use the language's own parser and type checker (never regexes), no
network, deterministic output. `agent/checks/check_graph.py` verifies the
result.

## Go (`go_frontend.py`)

1. Copies the project into a temporary GOPATH (goruby has no `go.mod`).
2. Runs `go/graphdump/main.go`, a standard-library-only Go program that
   type-checks every package (with `go/types` and the source importer) and
   prints nodes and edges as JSON.
3. Returns them in the common format.

Calls through an interface become a `uses_type` edge to the interface;
concrete types get `implements` edges to the interfaces they satisfy
(`types.Implements` on `T` or `*T`). `vendor/` and the standard library are
left out.

Dependencies that only exist at runtime (lookup by name, callbacks, calls
through interfaces) are not in the static graph. `run.py analyse` has an
agent scan for those, add-only and evidence-checked; see
`agent/pipeline/phases/analyse.py`.
