# Task: set up the build tool for the translated project

A program is being translated to Java into the folder `translated/`, one
package at a time. Before any code is written, choose the build tool that
suits this project best and add it to `translated/`, so every later step
(skeleton, translation, tests) builds the same way from the start.

## What to do

1. Look at the original project (named below) to see what the translation
   will need: its size and package structure, and that its tests will be
   translated later (they need a test framework such as JUnit).
2. Choose the build tool most suitable for the project and say why in one or
   two sentences.
3. Add it to `translated/` so that it needs **nothing installed globally**:
   use the tool's wrapper (for example the Gradle wrapper `gradlew` or the
   Maven wrapper `mvnw`), committed inside `translated/`, which downloads the
   tool itself. You may download what you need to generate the wrapper; only
   the files inside `translated/` are kept.
4. Target the Java version that `java -version` reports here.
5. Use the standard source layout: code in `src/main/java/`, tests later in
   `src/test/java/`. Do not write any Java code yet.
6. Add `translated/.gitattributes` so wrapper scripts keep Linux line endings
   (`gradlew text eol=lf` or the equivalent), and `translated/.gitignore` for
   the tool's output and cache folders.
7. Write `translated/build.json`, which the pipeline reads to build and test:

   ```json
   {"tool": "<name>", "compile": "<command>", "test": "<command>"}
   ```

   Commands run from inside `translated/` with `sh -c`, for example
   `"./gradlew compileJava --quiet"`. `compile` must succeed on a project with
   no sources yet and also once sources exist.
8. Create `translated/CONVENTIONS.md` with a "Build and layout" section that
   records the tool, the Java version, the layout and the commands. Later
   steps add their own sections to this file.

## Rules (checked by code; a failing check comes back to you with the errors)

- `translated/build.json` exists, is valid JSON and has `tool`, `compile` and
  `test` strings.
- The `compile` command succeeds when run from `translated/`.
- Only write inside `translated/`. Never change `original/` or `agent/`.

When you are done, answer with the tool you chose, why, and the files you
wrote.
