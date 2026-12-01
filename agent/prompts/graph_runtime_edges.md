# Task: find dependencies the static graph is missing

You review one package of a program that will be translated to another
language. A dependency graph of the whole program already exists. It was built
by the compiler's type checker, so every dependency that is *written* in the
code is in it. Your job is to find dependencies that only happen *at runtime*,
which the type checker cannot see, and report them as new edges.

## What a missing dependency looks like

Look for code where the function that runs is chosen while the program runs,
for example:

- **Dispatch by name or key:** functions stored in a map or table and looked up
  by a string or value later (the code that does the lookup depends on every
  function it can reach that way).
- **Callbacks:** a function passed around or stored as a value and called later
  by other code.
- **Reflection:** code that finds or calls things by name at runtime.
- **Anything else** where one function clearly needs another at runtime but no
  line of code names it directly.

Edge direction: `from` depends on `to` (`from` needs `to` to work).

## How to work

1. Read the graph file named below to learn the node ids and what is already
   connected. Only use ids that exist there.
2. Explore the package's source code, and any other code you need to follow
   where things are really called from.
3. Report only edges that are **not** already in the graph.

You can only read files. Do not try to change anything.

## Your answer

End your final answer with exactly one JSON list in a ```json block. Each edge:

```json
[
  {
    "from": "<id that depends>",
    "to": "<id it needs at runtime>",
    "kind": "runtime_dispatch | callback | reflection | runtime_other",
    "evidence": {"file": "<path relative to the original project>",
                 "line": <1-based line number>,
                 "text": "<text that literally appears on that line>"},
    "reason": "<one line: why from needs to at runtime>"
  }
]
```

Rules (checked by code; a failing answer comes back to you with the errors):

- Only additions: one edge per (from, to); nothing that is already in the graph.
- `evidence.text` must appear literally on that line of the original source,
  at the place that ties the two together (for example the table entry that
  stores the function, or the line that does the lookup).
- If nothing is missing in this package, answer with `[]`.
