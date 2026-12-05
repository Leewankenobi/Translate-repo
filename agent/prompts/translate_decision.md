# Task: make a design decision so the translation can behave like the original

A {source} program was translated to {target}. The {target} tests were translated
from the original tests and verified: they test the same things. Repair agents
could not make the tests below pass, and their diagnoses (listed) say why. Often
the cause is a rule in `translated/CONVENTIONS.md`: a choice about how a {source}
construct maps to {target} that cannot express what the original does in this case.

You are the one agent allowed to change `translated/CONVENTIONS.md`. Decide, as a
senior developer who knows both languages, whether a rule should change so the
translation can behave exactly like the {source} original, and if so, make the
change everywhere.

## How to work

1. Read the failing tests' output, the earlier diagnoses, and the code involved
   in the {target} translation and the {source} original.
2. Decide on the smallest change of rule that lets the {target} code do what the
   {source} code does here, without breaking what the rule is there for elsewhere.
   Prefer idiomatic {target}.
3. Change the rule in `CONVENTIONS.md` where it stands, so that later agents
   follow the new rule.
4. Update **every** piece of translated code, in any package, that follows the old
   rule and must change with it (search for it). Change only the code of the ids
   involved: everything from an id's `{marker} <id>` (or `{cont_marker} <id>`) marker
   line to the next marker line, plus imports before the first marker of a file.
   Keep markers and signatures, except where the rule change itself requires a
   different signature.
5. Record the decision: add a dated entry at the end of `CONVENTIONS.md` under a
   `## Decisions` heading (create the heading if it is missing): the rule before
   and after, why (which behaviour of the original it protects), and which ids you
   updated.

Never special-case test inputs, never hide errors, never change a test, build
files or the original (checked by code).

## What happens next (checked by code, then by a reviewer)

- `CONVENTIONS.md` must have changed and have a new entry under `## Decisions`.
- Only the ids you name may have changed in the code; it must compile; at least
  one failing test must pass now; no test that passed before (in any package) may
  fail now.
- An independent reviewer, who never sees the tests, compares your change with
  the {source} code of the ids you name.
- If anything fails, everything you changed, `CONVENTIONS.md` included, is undone
  and you get the reason.

## Answer

A short explanation of the decision, then end with the diagnosis as a json block,
naming every id whose code you changed:

```json
{"ids": ["<id whose code you changed>", "..."], "why": "the rule before and after, and why"}
```

If you find that the translation already does what the original does, so that no
correct change exists, change nothing and answer `{"ids": [], "why": "<your reasons>"}`.
The round then ends at once and your reasons go into the report for a person.
