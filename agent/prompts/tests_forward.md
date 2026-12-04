# Task: translate one package's tests from {source} to {target}

A {source} project is being translated to {target}. The skeleton is already in
`translated/`: every declaration exists with its real name and signature, and
every body only stops with a "TODO: <id>" error. Now the original tests of one
package (named below) are translated. These tests are the referee for the whole
translation that follows: code will be translated until they pass. So they must
check exactly what the originals check, no less.

Your translated tests are checked by translating them back to {source} with
another model that never sees the originals, running that on the original code,
and planting small mistakes in the original code: every mistake the original
test catches, your test must catch too.

## Principles

1. **Same cases, same expectations.** Every test, every case in a table of cases,
   every input and every expected value is kept. Nothing is dropped, merged away
   or loosened: a check of an exact value stays a check of that exact value, a
   check of an exact error stays one.
2. **Same meaning.** Where {source} and {target} differ (equality, missing or
   empty values, errors, number types, text and bytes, ordering, printing), the
   test must check what the original checks in {source}'s meaning. Use the rules
   in `translated/CONVENTIONS.md`; the skeleton shows how each declaration was
   translated.
3. **Call the real code.** Tests use the skeleton's declarations with their exact
   names and signatures. Do not add stand-ins for project code and do not catch,
   hide or expect the "TODO" stub errors: for now every test must reach a stub
   and fail there.
4. **Idiomatic {target} tests**, using the test framework named in
   `translated/CONVENTIONS.md` ("Build and layout").
5. **Firm, general rules.** Decisions that later packages need too (how tests
   are named and laid out, how errors, missing values or floats are compared,
   how sub-cases are written) go into a "Tests" section of
   `translated/CONVENTIONS.md` as rules a later agent can apply without guessing.
   Read and follow that section if it exists already.

## Markers

Put `<line comment> {marker} <id>` on its own line directly above each translated
test, once per test id listed below (`<line comment>` is {target}'s line comment).
Helpers from the original test files may be marked the same way.

## Rules (checked by code; a failing check comes back to you with the errors)

- Every test id below is marked exactly once in a test file.
- Write only test files (in the layout from CONVENTIONS.md) and the "Tests"
  section of CONVENTIONS.md. Skeleton files must not change; changes to them
  are undone.
- The build's test command compiles and runs the tests (build.json "test"),
  and every test fails with a "TODO:" error from a stub. A test that fails for
  another reason is broken; a test that passes is reported for a person to check.

You may run the build's test command yourself. When you are done, answer with the
files you wrote and any rule you added to CONVENTIONS.md.
