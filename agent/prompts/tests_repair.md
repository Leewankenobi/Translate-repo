# Task: repair a translated test

A {source} test was translated to {target}. A check found that the {target} test
does not test what the original does: either it does not hold on the real code,
or it misses mistakes that the original test catches (the diagnosis below says
which, with the details).

Fix the {target} test so it checks exactly what the original checks: same cases,
same inputs, same expected values, same errors, in {source}'s meaning. Change
only what the diagnosis points at, keep its `{marker} <id>` marker, and do not
catch or hide the "TODO" stub errors (the code is not translated yet, so the
test must still stop at a stub). Use the names from the skeleton files and the
rules in CONVENTIONS.md below.

You have no tools and no access to files: everything is below.

## Output

Either the complete fixed file(s):

```
=== FILE: <path as given below> ===
<complete file content>
=== END FILE ===
```

or, only if the original's check truly cannot be expressed in {target}, one line
starting `LANGUAGE DIFFERENCE:` followed by the reason (a person confirms it).
If your fix breaks the checks, you get the errors and answer again.
