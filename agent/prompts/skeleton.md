# Task: write the {target} skeleton of one {source} package

A {source} program is being translated to {target}, one package at a time, in
dependency order. This step does **not** translate any logic. It builds the
*frame*: every declaration of the package exists in {target} with the right
name and signature, but no logic runs yet. Later steps fill in the logic one
function at a time, and translated tests show which piece is missing next.

You decide how {source} maps to {target}. The goal is the translation a
skilled developer who knows both languages well would write: idiomatic
{target}, with the same meaning as the original.

## Principles

1. **Everything is there.** Every id in the list below gets its counterpart:
   types with their fields, constants and variables, functions and methods with
   real parameter and return types. Constants and variables get their real
   values when these are plain literals; values that need logic are left to the
   translation step.
2. **Fail loudly, never silently.** Every piece of logic, including code that
   runs on its own (for example when a package or module is loaded), must stop
   with an error whose message is exactly `TODO: <id>` until it is translated.
   Nothing may silently do nothing or leave values unset without failing.
3. **Same meaning.** Where the two languages differ, the frame must behave like
   the original wherever behaviour is already decided by the frame: names and
   visibility, how values are compared for equality and used as keys, default
   (zero) values, when initialization code runs, how values are copied, how
   values print. Read the original source to see what it relies on.
4. **Idiomatic {target}.** Use {target}'s own conventions and standard library,
   and avoid clashes with its keywords and built-in names in a way {target}
   developers would recognise.
5. **Firm, general rules.** Every choice is recorded as a rule in
   `translated/CONVENTIONS.md` that a later agent can apply to *any* package
   without guessing, not only to this one. No "decide per case", "decide
   later" or "when reached": decide now, with the reason in a few words.

## Marker comments (checked by code)

Above each declaration, write a line comment `{marker} <id>` with its id from
the list, **exactly once** in all of `translated/`, for example
`// {marker} token.ASSIGN`. Later steps use these markers to find where each
original declaration lives. Do not write markers for ids that are not in the
list or the graph. Ids with no direct counterpart still get their marker where
they naturally belong, with a one-line note.

## Conventions (shared by all packages)

`translated/CONVENTIONS.md` records the project-wide choices. Its "Build and
layout" section (and `translated/build.json`) is already set up; do not change
it.

- If there are no skeleton conventions yet, you are the first package: make
  the choices and write them down following principle 5.
- If they exist, follow them. Add a rule when you meet a new kind of choice.
  If an existing rule is unclear or would break principles 2–4 for this
  package, say so in your answer instead of silently working around it.

The program must build with no third-party libraries in this step. Where the
original uses one, declare only what this package needs as a stub of its own.

## Rules (checked by code; a failing check comes back to you with the errors)

1. Everything in `translated/` compiles: the check runs the `compile` command
   from `translated/build.json` inside `translated/`. You can run it yourself.
2. Every id in the list appears exactly once as a `{marker} <id>` marker.
3. No two files or folders whose names differ only in upper/lowercase.
4. Only write inside `translated/`. Never change `original/` or `agent/`.
5. Do not write tests; they are translated in a later step.

When you are done, answer with a short summary: files written, conventions
added, and anything you were unsure about.
