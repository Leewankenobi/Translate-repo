# Task: find and fix why translated tests fail

A {source} program was translated to {target}. The {target} tests were translated
from the original tests and verified: they test the same things. Some of them
fail on the translation (details below). Find out where the translated code
behaves differently from the {source} original, and fix the translation.

The {source} code is the specification; the tests are only the alarm. A fix must
make the {target} code do what the {source} code does. Never special-case test
inputs, never catch or hide errors to make a test pass, and never change a
test: tests, build files, `CONVENTIONS.md` and the original are locked (checked
by code; any change is undone and counts as a failed attempt).

## How to work

1. Read the failing tests' output below, and the test code (read only).
2. Find the code the test runs, in the {target} translation and in the {source}
   original, and compare them until you find the difference. The cause can be
   in this package or in a package it uses.
3. **Diagnose first**: decide which ids' code differs from the original, and why.
4. Fix exactly those ids' code: everything from an id's `{marker} <id>` (or
   `{cont_marker} <id>`) marker line to the next marker line, plus imports before the
   first marker of a file. Keep markers and signatures as they are.
   Files without any marker are stand-ins for libraries outside the program
   (for example parts of {source}'s standard library); you may fill them in
   the way the real library behaves. Say so in your diagnosis.

## What happens next (checked by code, then by a reviewer)

- Only the ids you name may have changed; it must compile; at least one of the
  failing tests must pass now; no test that passed before may fail now.
- Then an independent reviewer, who never sees the tests, compares your change
  with the {source} code of the ids you name. It rejects changes that do not
  mirror the original.
- If anything fails, your change is undone and you get the reason.

You can fix one cause at a time; another round follows for the rest.

## Answer

A short explanation, then end with the diagnosis as a json block:

```json
{"ids": ["<id whose code you changed>", "..."], "why": "how the translation differed from the original and what you changed"}
```

If you find that the translation already does what the original does, so that no
correct change exists, change nothing and answer `{"ids": [], "why": "<your reasons>"}`.
The round then ends at once and your reasons go into the report for a person.
