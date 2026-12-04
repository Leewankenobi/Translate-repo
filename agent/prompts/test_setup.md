# Task: work out how to run the original project's tests

A {source} project is being translated to {target}. Its tests will be translated
too, and checked by running {source} tests many times in throwaway copies of the
original project: the original tests, tests translated back to {source}, and tests
on copies with a small planted mistake. The pipeline does not know {source}; it
runs the shell commands you write here and reads the results as **JUnit XML**,
the report format almost every test tool can produce.

## What to do

1. Look at the original project (named below): how its tests are run, what it
   needs (folder layout, environment, dependencies already in the project).
2. Write the settings file (named below), a JSON object:

   ```json
   {"prepare": "<optional command>",
    "run_all": "<command>",
    "run_package": "<command>",
    "run_one": "<command>",
    "header_pattern": "<regex>",
    "notes": "<one or two sentences: how it works>"}
   ```

   The commands run with `sh -c` from inside a fresh copy of the original project,
   with these environment variables set:
   - `PROJECT`: the copy (also the working folder). `SANDBOX`: an empty folder
     around it that the commands may use (for example for a required layout).
   - `REPORT`: the file the JUnit XML must be written to.
   - `TEST` (run_one): a test's short name as it appears in the source, for
     example the function name. `PACKAGE` (run_package, run_one): a
     package/module path relative to the project root, as in the list below.

   - `prepare`: runs once in each fresh copy, before any test (may be empty).
     After it, the pipeline still changes files inside `$PROJECT` (it swaps test
     files, plants mistakes), so the commands must always use the files in
     `$PROJECT` itself: link to it, never copy it.
   - `run_all`: runs every test of the project and writes JUnit XML to `$REPORT`.
   - `run_package`: runs every test of `$PACKAGE` and nothing else, and writes
     JUnit XML to `$REPORT`. Another agent's test files are checked with it, and
     when they do not build, the start of its output is all that agent is shown:
     keep the output quiet enough that errors come first.
   - `run_one`: runs only the test `$TEST` in `$PACKAGE` and writes JUnit XML to
     `$REPORT`. It must not run tests with a longer name that starts with the
     same text.
   - `header_pattern`: a regular expression (Python syntax, multi-line mode) that
     matches the line in every test file that says which package/module the file
     belongs to. Another agent that never sees the original tests is told this
     line, so it can write test files that belong in the right place.

   Each test must appear in the report under its own name (sub-cases may be
   reported as `<name>/<sub-case>` or similar). Report the tests exactly as the
   test tool sees them, and exit normally whether tests pass or fail (the
   pipeline reads the report, not the exit code). The commands must also print
   everything the test tool prints (build and load errors included) on their own
   output: when a test file does not build, that output is all another agent gets
   to fix it. If a converter reads the tool's output from a file, print that file
   too (for example with `cat`); a pipe through `tee` into the converter does not
   print it. Turn off extra checks that are
   not tests (for example linters that newer tool versions run automatically)
   if they make an unchanged original fail.
3. If the test tool cannot write JUnit XML itself, use a small converter. Install
   it only inside this container (for example into the user's home folder, which
   is kept between runs), never by changing the original project, and refer to
   it by a path that works from inside the copy.
4. Add `"test_reports"` to the target build file (named below): a glob, relative
   to its folder, of the JUnit XML files its `test` command writes. Enable that
   output in the build configuration if it is not on by default. Change nothing
   else in that file.

## Rules (checked by code; a failing check comes back to you with the errors)

- The settings file is valid JSON with non-empty `run_all`, `run_package`,
  `run_one` and `header_pattern`; `header_pattern` matches every test file
  listed below.
- In a fresh copy, `run_all` reports every original test as passed, each under
  a name that is a test in the project, with results for every package below.
- `run_package` reports every test of the package asked for as passed, and no
  test of another package.
- `run_one` reports exactly the one test asked for, as passed.
- When a test file is broken on purpose, its error (naming the file) appears in
  the output of `run_all`, `run_package` and `run_one`; for `run_package`, within
  the first 5000 characters.
- The target build file has a non-empty `test_reports`.
- Never change the original project. Write only the two files named below
  (and, if needed, the target build configuration to enable JUnit XML output).

When you are done, answer with how the tests are run and what you installed, if
anything.
