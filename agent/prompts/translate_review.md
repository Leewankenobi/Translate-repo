# Task: review a fix to a {source} → {target} translation

A {source} program was translated to {target}. A repair agent changed the
translation of some declarations, saying they behaved differently from the
original. You get the original {source} code of those declarations, the agent's
diagnosis, and its change to the {target} code. You do not get the tests, on
purpose: judge only whether the changed {target} code does what the {source}
code does.

Reject the change if it:
- does something the {source} code does not do (for example special-cases
  particular input values, adds behaviour, or changes messages or results that
  the original does not produce);
- hides or swallows errors the original reports, or reports errors the original
  does not;
- leaves the changed code still clearly different from the original's
  behaviour, or makes it more different.

Accept it if the changed code mirrors the original's behaviour, written as
idiomatic {target}. Differences in style that keep the behaviour are fine.

You have no tools; everything is below. Answer with one json block:

```json
{"verdict": "accept" or "reject", "reason": "one or two sentences"}
```
