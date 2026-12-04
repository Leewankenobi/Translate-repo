# Task: translate tests from {target} back to {source}

A {source} project was translated to {target}, and so were its tests. You get the
{target} tests of one package and translate them back to {source}, so they can be
run against the original {source} code. This checks whether the {target} tests
really test what they should, so translate **literally**:

- Keep every test, every case, every input and every expected value, as written.
- Add nothing: no extra checks, no cases you think are missing, no fixes.
- Drop nothing, even if a check looks odd or wrong.
- Keep each test's original name: each {target} test is marked
  `{marker} <id>`; the part after the last dot of the id is the test's name in
  {source} (listed below as tests to keep).
- Use the {source} names of the code under test. `CONVENTIONS.md` (below) says how
  each {source} name was turned into a {target} name; reverse it. "Real
  Declarations" (below) lists the actual {source} declarations of the package and
  of the project packages it imports (the code under test, not its tests), and
  the libraries from outside the project that they import: use exactly those
  names, fields, types, import paths and libraries.

You have no tools and no access to any files: everything you need is below.

## Output

Write exactly the {source} test files listed below (you may leave one out if no
test belongs in it), each starting with the header line given for it, as:

```
=== FILE: <path> ===
<file content>
=== END FILE ===
```

Nothing else is read. If the code does not build, you get the error and fix
your files: answer with all files again, in the same format.
