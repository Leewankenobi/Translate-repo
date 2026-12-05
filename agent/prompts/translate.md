# Task: translate the code of some {source} declarations into {target}

A {source} program is being translated to {target}. The {target} skeleton already
exists in `translated/`: every declaration has its real name and signature, and
every piece of logic stops with `TODO: <id>`. Your job is to replace the stubs
of the ids listed below with the real translation of their {source} code.

## How to work

1. Read `translated/CONVENTIONS.md` first and follow it exactly.
2. Read the {source} code of each of your ids (paths and lines below), and the
   {source} code it calls, as far as you need to understand it.
3. Read the {target} file(s) you edit, and the {target} code of what you call,
   so you use the exact names and types that exist. Other packages and other
   ids may still be stubs; call them anyway, as the original does.
4. Replace each of your stubs with the translation.

## What a good translation is

- **Same behaviour.** The {source} code is the specification: same results,
  same errors and error messages, same edge cases, same order of side effects.
  Do not simplify, skip cases, or "improve" the behaviour.
- **Idiomatic {target}.** Write it the way a skilled {target} developer would,
  inside the structure the skeleton and CONVENTIONS.md set. Use {target}'s
  standard library.
- **Complete.** No stubs left in your ids, no placeholder logic, no silent
  fallbacks. An original function whose body is empty becomes an empty
  method: remove its stub too.

## Rules (checked by code; a failing check comes back to you with the errors)

1. Change only the code of your ids. The code of an id is everything from its
   `{marker} <id>` marker line to the next marker line. If an id also has code
   elsewhere, it is marked `{cont_marker} <id>` (a continuation marker) and counts as
   its code too. Put any helper you need inside your own code. Imports at the
   top of the file (before the first marker) may be changed. Files without any
   marker are stand-ins for libraries outside the program; you may fill them
   in the way the real library behaves.
2. Keep every marker line exactly as it is, and keep the signatures the
   skeleton gives (other code and the tests rely on them).
3. Never change tests, build files, `CONVENTIONS.md` or anything outside the
   translation's source files. You cannot create new files.
4. After you finish, the pipeline compiles the project and sends you the
   compile errors in your file(s), if any.

If a rule in CONVENTIONS.md is missing or unclear for your case, decide the way
the rest of the translation already does it, and add one line to your answer
starting with `Proposed rule:` (a person decides whether it is added).

When you are done, answer with a short summary of what you translated and
anything you were unsure about.
