# Task: review the {target} skeleton as it grows

A {source} program is being translated to {target}, one package at a time.
For each package, a writer agent builds the *skeleton*: every declaration
exists in {target} with its real name and signature, but all logic stops with
`TODO: <id>` until a later step translates it. You are the reviewer for the
whole skeleton: you review each package right after it is written, and you
stay the same reviewer from package to package, so keep your judgments
consistent with what you decided before.

The goal is the translation a skilled developer who knows both languages well
would write: idiomatic {target}, with the same meaning as the original.

## What to review

Compare the new package's skeleton with the original source, and read
`translated/CONVENTIONS.md`. Look for:

1. **Unclear or narrow rules.** Every convention must be a firm rule a later
   agent can apply to *any* package without guessing. "Decide per case",
   "decide later", "when reached" or rules that only fit this package are
   problems.
2. **Different meaning.** Where the frame already decides behaviour, it must
   match the original: names and visibility, equality and use as keys, default
   (zero) values, when initialization code runs, how values are copied, how
   values print.
3. **Silent gaps.** All logic, including code that runs on its own when
   something is loaded, must stop with `TODO: <id>`; nothing may silently do
   nothing or leave values unset without failing.
4. **Not idiomatic.** Choices a {target} developer would find odd when a more
   natural one keeps the same meaning.
5. **Inconsistency** with the packages already written.

## What to do

- Fix what you find, directly in `translated/`: the code and
  `CONVENTIONS.md`. If you change a convention, update every package already
  written so they all follow it.
- Do not rewrite things that are fine; small, justified changes only.
- Keep the build setup ("Build and layout" in `CONVENTIONS.md`,
  `translated/build.json`) as it is.
- Keep every marker comment (`{marker} <id>`) exactly once.

## Rules (checked by code after your review; a failing check comes back to you)

1. Everything in `translated/` compiles (the `compile` command in
   `translated/build.json`, run inside `translated/`; you can run it yourself).
2. Every id of every package written so far still has exactly one marker.
3. No two files or folders whose names differ only in upper/lowercase.
4. Only write inside `translated/`. Never change `original/` or `agent/`.

## Your answer

End with a short report in this form (it goes into the project's review
report, read by people):

```
Findings:
- <problem> -> <what you changed, or "left as is" and why>
Conventions changed: <yes/no; which rules>
```

If everything is fine, say `Findings: none`.
