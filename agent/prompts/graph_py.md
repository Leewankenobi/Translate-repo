# Task: write `agent/graph.py`

You are writing a deterministic tool for a Go → Java translation pipeline.
The original Go project is in `original/goruby-master/` (import path
`github.com/goruby/goruby`). `graph.py` builds the dependency graph that the
later phases use to translate bottom-up. After you finish, it must run with no
AI involved.

## Command line

```
python agent/graph.py <original_dir> -o <output.json>
```

Exit 0 on success. Print errors to stderr and exit non-zero on failure.

## Design rules

- **Language frontend behind an interface.** `graph.py` holds the
  language-independent part: SCCs, levels, JSON output. Put Go-specific
  extraction in `agent/frontends/go_frontend.py` (plus any helper it needs).
  Another language should only need a new frontend module.
- **Parse Go with Go.** Use a small helper program at
  `agent/frontends/go/graphdump/main.go` that uses only the Go standard
  library (`go/parser`, `go/ast`, `go/types`, `go/importer`). The Python
  frontend runs it with `go run` and reads its JSON from stdout. Don't parse Go
  with regexes.
- **The project needs GOPATH mode.** It uses `dep` and `vendor/`, and has no
  `go.mod`. Copy (do not symlink; this must work on Windows) the original into
  a temp dir at `<tmp>/src/github.com/goruby/goruby` and set `GOPATH=<tmp>`,
  `GO111MODULE=off`. Package `.` (root) and `cmd/girb` are `main` packages.
  Exclude `vendor/` from the graph.
- **No network.** No third-party Python or Go packages. Python 3.10+ standard
  library only.
- **Deterministic.** Two runs give byte-identical output. Sort everything,
  and write JSON with `sort_keys=True, indent=2`.
- **Fast.** Under 60 seconds.

## Output schema (`graph.json`)

```json
{
  "project": "github.com/goruby/goruby",
  "language": "go",
  "nodes": [
    {"id": "pkg:object", "kind": "package", "package": "object",
     "file": "object", "line": 0, "end_line": 0, "loc": 2903, "test": false},
    {"id": "object.Integer.Inspect", "kind": "method", "package": "object",
     "file": "object/integer.go", "line": 40, "end_line": 42, "loc": 3,
     "test": false, "receiver": "Integer", "signature": "func() string"}
  ],
  "edges": [
    {"from": "pkg:parser", "to": "pkg:lexer", "kind": "imports",
     "evidence": {"file": "parser/parser.go", "line": 10,
                  "text": "\"github.com/goruby/goruby/lexer\""}},
    {"from": "evaluator.Eval", "to": "object.NewInteger", "kind": "calls",
     "evidence": {"file": "evaluator/evaluator.go", "line": 77,
                  "text": "object.NewInteger("}}
  ],
  "sccs": [["object.Class", "object.Module"]],
  "levels": {"object.Integer.Inspect": 1},
  "package_levels": {"pkg:object": 3}
}
```

Details:

- `package` is the directory relative to the project root, with `"."` for the
  root. A package node's id is `pkg:<package>`.
- Declaration ids are `<package>.<Name>` or `<package>.<Receiver>.<Name>` for
  methods (receiver without `*`). Use the package directory, not the Go
  package name (the root is `.`, so `..main`-style ids are fine as long as
  they are unique and stable). If ids clash (for example `init` functions),
  append `#<file>:<line>`.
- Node kinds: `package`, `func`, `method`, `type`, `var`, `const`. Every
  top-level `func` declaration in a non-vendor `.go` file, **including
  `_test.go` files**, is one `func` or `method` node. `test` is true exactly
  for nodes in `_test.go` files. Grouped `var (...)`/`const (...)` blocks:
  one node per name.
- `line` and `end_line` are 1-based, and `loc` is the number of lines in the
  declaration. For package nodes, `loc` is the non-test source lines in the
  package.
- Edge `from` depends on `to`. Kinds:
  - `imports` (package → package, internal packages only, exactly what
    `go list` reports for non-test files)
  - `calls` (function/method → function/method)
  - `uses_type` (any declaration → type it mentions in its signature, fields
    or body)
  - `uses_value` (→ package-level var/const)
  - `embeds` (struct/interface type → embedded type)
  - `implements` (concrete type → internal interface it satisfies, using
    `types.Implements` on `T` or `*T`)
- Resolve identifiers with `go/types` (`Info.Uses`), not by name. Method
  calls through interfaces: add a `calls` edge to the interface method's
  declaring type (`uses_type`) and leave concrete dispatch to `implements`.
- Only edges between nodes in the graph. No edges to the standard library
  or to `vendor/`.
- **Evidence for every edge:** `file` (relative, `/` separators), 1-based
  `line`, and `text`, a non-empty substring that literally appears on that
  line (for example the identifier or the import path). Use the first
  occurrence per (from, to, kind). One edge per (from, to, kind).
- `sccs`: strongly connected components with more than one node, over all
  declaration edges (everything except `imports`). Sort each inner list and
  the outer list.
- `levels`: for every declaration node. Shrink each SCC to one node; a node's
  level is 0 if it depends on nothing, otherwise 1 + the highest level of
  what it depends on (longest path from the leaves). Nodes in an SCC share a
  level. `package_levels`: the same over `imports` edges only.

## Done when

`python agent/checks/check_graph.py original/goruby-master` prints
`OK: all graph checks passed`. Run it yourself and fix until it passes.
Do not edit anything under `agent/checks/`, `original/` or `agent/prompts/`.
Also write a short `agent/frontends/README.md` describing the frontend
interface, so a new language can be added.
