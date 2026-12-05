# Task: set up the build tool for the translated project

A {source} program is being translated to {target} into the folder `translated/`, one
package at a time. Before any code is written, choose the build tool that
suits this project best and add it to `translated/`, so every later step
(skeleton, translation, tests) builds the same way from the start.

## What to do

1. Look at the original project (named below) to see what the translation
   will need: its size and package structure, and that its tests will be
   translated later (they need a test framework).
2. Choose the build tool most suitable for the project and say why in one or
   two sentences.
3. Add it to `translated/` so that it needs **nothing installed globally**:
   for example a wrapper script committed inside `translated/` that downloads
   the tool itself, or the tool that ships with the {target} toolchain
   already installed here. You may download what you need to generate the wrapper; only
   the files inside `translated/` are kept.
4. Target the {target} version installed here.
5. Use the tool's standard source layout, with separate places for code and
   for the tests that come later. Do not write any {target} code yet.
6. Add `translated/.gitattributes` so scripts that run in Linux keep Linux
   line endings, and `translated/.gitignore` for the tool's output and cache
   folders.
7. Write `translated/build.json`, which the pipeline reads to build and test:

   ```json
   {"tool": "<name>", "compile": "<command>", "test": "<command>",
    "clean": "<command>", "test_reports": "<glob>"}
   ```

   `clean` deletes everything the build tool produced (compiled files, reports),
   so that the next `compile` starts from the sources alone. The pipeline uses it
   before it calls work done: leftover build output can hide a missing source file.

   `test_reports` is a glob, relative to `translated/`, of the JUnit XML files
   the `test` command writes (enable that output if it is not on by default).

   Commands run from inside `translated/` with `sh -c`, for example
   `"./<wrapper> <compile task>"`. `compile` must succeed on a project with
   no sources yet and also once sources exist.
8. Create `translated/CONVENTIONS.md` with a "Build and layout" section that
   records the tool, the {target} version, the layout and the commands. Later
   steps add their own sections to this file.

## Rules (checked by code; a failing check comes back to you with the errors)

- `translated/build.json` exists, is valid JSON and has `tool`, `compile`,
  `test` and `clean` strings.
- The `compile` command succeeds when run from `translated/`.
- Only write inside `translated/`. Never change `original/` or `agent/`.

When you are done, answer with the tool you chose, why, and the files you
wrote.
