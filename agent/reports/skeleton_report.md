# Skeleton report

One section per job, newest last. Written by `agent/run.py`.

## token (92 ids), 2026-12-05T23:28:51+00:00

- **Writer:** PASS after 1 attempt(s), $0.13, 62 s
- **Reviewer:** PASS after 1 attempt(s), $0.07, 24 s

### Writer summary

The `token` skeleton is written, and it compiles with `./mvnw -B -q compile`. All 92 `go: <id>` markers appear exactly once and none are duplicated. I didn't run the other checks.

**Files** (in `translated/src/main/java/goruby/token/`):
- `Type.java` is an `enum Type` holding all 77 constants in Go's `iota` order, including the `*_beg` and `*_end` sentinels. It also has `toString`, `isLiteral`, `isOperator`, `isAssignOperator` and `isKeyword`.
- `Token.java` is `record Token(Type type, String literal, int pos)` with the four `is*` methods.
- `Tokens.java` holds the package-level code: `tokens`, `keywords`, `init`, `lookupIdent` and `newToken`.

Every body throws `UnsupportedOperationException("TODO: <id>")`. The `Tokens` static initializer is meant to fail on class load, since Go's `init` and the `tokens` array need logic. The first failure is `TODO: token.tokens`, and it surfaces as `ExceptionInInitializerError`.

**Conventions:** I added a "Skeleton conventions" section to `CONVENTIONS.md`. It covers:
- package and directory layout
- the marker format
- the stub message
- naming, including `String()` → `toString()`
- `iota` constants → enum
- structs → record
- package-level utility classes
- `init` called from a static block
- primitive type mappings

**Unsure about:**
- **Enum for `Type`:** Go's `Type` is an `int`, so an out-of-range value such as `token(99)` can't exist as an enum. The `String()` fallback for that case is therefore unreachable.
- **Unexported constants:** Java can't hide enum constants, so `literal_beg` and the other lowercase sentinels are public.
- **`Token` as a record:** it is immutable, while Go's struct fields are mutable. If later code mutates tokens, the rule says to switch to a class.
- **`.gitkeep` files:** I left the existing ones in `src/main/java` and `src/test/java` alone.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -10,3 +10,15 @@
   - compile: `./mvnw -B -q compile`
   - test: `./mvnw -B test` (JUnit XML in `target/surefire-reports/TEST-*.xml`)
   - clean: `./mvnw -B -q clean`
+
+## Skeleton conventions
+
+- Package `foo` -> Java package `goruby.foo`, dir `src/main/java/goruby/foo/`. One file per Go type (named after it); package-level funcs/vars go in a final utility class named after the package, pluralised (`token` -> `Tokens`), private constructor.
+- Markers: `// go: <id>` on its own line directly above the declaration (enum constants, fields, methods included). Ids with no direct counterpart (e.g. `init`) get the marker where the code naturally lives, plus a note.
+- Stubs: every body is `throw new UnsupportedOperationException("TODO: <id>");` (exact message).
+- Names: exported funcs/methods -> lowerCamelCase (`LookupIdent` -> `lookupIdent`, `IsLiteral` -> `isLiteral`); Go `String()` -> `toString()`; types keep their name; struct fields -> lowerCamelCase. Go identifiers clashing with Java keywords get a trailing `_`.
+- Go `const` blocks of a named integer type with `iota` -> one Java `enum` of the same name, in declaration order (ordinal == Go value, first = zero value). Sentinel/unexported constants stay as enum constants with the exact Go name (Java cannot hide enum constants). Ordering comparisons use `ordinal()`. Reason: type safety, equality and map keys for free. Other consts: `public static final` with literal values.
+- Structs -> `record` (value equality like comparable Go structs, copy semantics via immutability). If a struct is mutated or not comparable, use a final class with public fields lowerCamelCase, `equals`/`hashCode` only when Go would allow `==`.
+- Unexported package-level vars/funcs -> package-private `static`.
+- Package-level `var` needing logic: `static final` initialised by a private helper that throws the TODO for that id. `init()` -> package-private `static void init()` throwing TODO, called from a `static {}` block of the utility class (runs at class load, the Java analog of package load); vars assigned in init are non-final and declared after the initialised ones.
+- Go `int` -> `int`, `string` -> `String`, `bool` -> `boolean`, `[...]T` -> `T[]`, `map` -> `java.util.Map`.

```

### Reviewer findings

Findings: none

I compared `Type.java`, `Token.java` and `Tokens.java` with `token.go`.

- **Names, order and visibility:** The 77 constants are in Go's `iota` order, so ordinals match Go's values. Names are correct, and the stubs use the exact `TODO: <id>` message.
- **Load-time code:** Go's `tokens` array and `init` both run logic when the package loads. In `Tokens`, the static initializer fails with `TODO: token.tokens`, so nothing silently does nothing.
- **Token as a record:** I grepped the original for assignments to `Type`, `Literal` and `Pos`. The only match is `parser/error.go:103`, which is a variable declaration. So an immutable record loses nothing, and its value equality matches Go's `==` on structs.
- **Out-of-range `Type`:** An enum can't hold a value like `token(99)`. That `String()` fallback case is unreachable, which is acceptable.
- **Build:** `./mvnw -B -q compile` passes.

Conventions changed: no

### CONVENTIONS.md changes by the reviewer

```diff
(no changes)
```

## ast (266 ids), 2026-12-05T23:32:26+00:00

- **Writer:** PASS after 2 attempt(s), $0.34, 148 s
- **Reviewer:** PASS after 1 attempt(s), $0.20, 65 s

### Writer summary

I fixed the markers. My generator had stripped the trailing underscores from `Keyword__FILE__` when it built the ids, so all seven markers came out as `Keyword__FILE`. They now read `ast.Keyword__FILE__` and match the ids in the list.

I re-ran the compile and it passes. There are 266 unique markers, which matches the id list, and none are duplicated. I didn't run the check script itself.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -22,3 +22,13 @@
 - Unexported package-level vars/funcs -> package-private `static`.
 - Package-level `var` needing logic: `static final` initialised by a private helper that throws the TODO for that id. `init()` -> package-private `static void init()` throwing TODO, called from a `static {}` block of the utility class (runs at class load, the Java analog of package load); vars assigned in init are non-final and declared after the initialised ones.
 - Go `int` -> `int`, `string` -> `String`, `bool` -> `boolean`, `[...]T` -> `T[]`, `map` -> `java.util.Map`.
+- Structs used through pointers (`&T{}`, mutated by later code, compared by `==` as pointers) -> `final class`, public lowerCamelCase fields, implicit no-arg constructor, NO `equals`/`hashCode` (identity, like Go pointer equality and map keys). Fields start at the Go zero value: `Token` -> `new Token(Type.ILLEGAL, "", 0)`, string -> `""`, slice -> empty `ArrayList`, map -> empty `LinkedHashMap`, pointer/interface -> `null`. Reason: parser sets fields after creation. (Refines the record rule above: records only for value-compared structs.)
+- Go field/param names that are Java keywords get a trailing `_` (`Default` -> `default_`).
+- Go type names clashing with a `java.lang` class get a trailing `_` (`Boolean` -> `Boolean_`); the `go:` marker keeps the Go name.
+- Unexported types -> package-private with the first letter capitalised (`literal` -> `Literal`, `inspector` -> `Inspector`); marker keeps the Go name. Unexported fields -> package-private; unexported interface methods stay public (Java interfaces) with the same lowerCamel name.
+- Interface -> `interface`; embedded interface -> `extends`. A Go method required by an interface gets `@Override`.
+- Named slice type with methods -> `final class X extends ArrayList<E>`. Named func type with methods -> `record X(Function<..> f)`; without methods -> `@FunctionalInterface` with one method named `apply`.
+- `(T, bool)` results -> `Optional<T>`. `<-chan T` results -> `Stream<T>`. `*list.List` -> `LinkedList<T>`. `reflect.Value` / `interface{}` -> `Object`. `variadic ...T` -> `T...`. `int64` -> `long`.
+- `error` result: functions doing I/O (taking `io.Writer`/`Reader`, files, stdout) -> `void`/value + `throws java.io.IOException`; any other error -> unchecked `IllegalStateException`, nothing declared.
+- Go stdlib types with no Java counterpart that are only stored -> empty stub class in `goruby.go<pkg>` (`go/token.File` -> `goruby.gotoken.File`).
+- Package-level funcs of a package with an interface-method clash: `String()` -> `toString()`; `Pos`/`End`/`TokenLiteral` -> `pos`/`end`/`tokenLiteral`.

```

### Reviewer findings

Findings:
- The conventions had two overlapping struct rules. One said "structs -> record" and a later one said "pointer structs -> class". A later agent would have had to guess which applied. -> I merged them into one rule. A struct used only by value, never changed after creation, and compared with `==` becomes a `record`, as `Token` does. Any struct used through pointers becomes a `final class`. A separate bullet now covers the zero values of class fields.
- A convention bullet about "package-level funcs with an interface-method clash" was confusing and repeated the general naming rule (`String()` -> `toString()`, `Pos` -> `pos`). -> I removed it.
- Four methods were mis-indented with 8 spaces: `isNegated`, `isConstant`, `mustEvaluateRight` and `isControlExpression`. -> I fixed the indentation.
- Almost every `ast` file had unused imports (`Token`, `Type`, `ArrayList`, `LinkedHashMap`, `Map`, `List`), which a Java developer would find odd. -> I removed the unused ones.
- Everything else matches the original and the `token` package:
  - Pointer-used nodes are identity-compared classes.
  - `Boolean` is `Boolean_`, `default` is `default_`, and the unexported `literal` and `inspector` are package-private.
  - `ExpressionList` extends `ArrayList`, and the function types (`VisitorFunc`, `FieldFilter`, `Inspector`) follow the func-type rule.
  - Field zero values are correct.
  - The `Keyword__FILE__` markers are right.
  - Compile passes. All 266 `ast` markers appear exactly once.

Conventions changed: yes. I merged the two struct rules (`record` for value-only structs, `final class` for pointer-used structs), split out a class-field zero-value rule, and removed the redundant clash bullet.

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -18,11 +18,11 @@
 - Stubs: every body is `throw new UnsupportedOperationException("TODO: <id>");` (exact message).
 - Names: exported funcs/methods -> lowerCamelCase (`LookupIdent` -> `lookupIdent`, `IsLiteral` -> `isLiteral`); Go `String()` -> `toString()`; types keep their name; struct fields -> lowerCamelCase. Go identifiers clashing with Java keywords get a trailing `_`.
 - Go `const` blocks of a named integer type with `iota` -> one Java `enum` of the same name, in declaration order (ordinal == Go value, first = zero value). Sentinel/unexported constants stay as enum constants with the exact Go name (Java cannot hide enum constants). Ordering comparisons use `ordinal()`. Reason: type safety, equality and map keys for free. Other consts: `public static final` with literal values.
-- Structs -> `record` (value equality like comparable Go structs, copy semantics via immutability). If a struct is mutated or not comparable, use a final class with public fields lowerCamelCase, `equals`/`hashCode` only when Go would allow `==`.
+- Structs: a struct only ever used by value (copied, compared with `==`, never modified after construction, e.g. `token.Token`) -> `record` (value equality, immutable). A struct used through pointers (`&T{}`, `*T` receivers/fields, fields set after creation, or compared as pointer) -> `final class`, public lowerCamelCase fields, implicit no-arg constructor, NO `equals`/`hashCode` (identity, like Go pointer equality and map keys). If unsure, check the Go code for `&T{}` / pointer receivers: any pointer use means class.
 - Unexported package-level vars/funcs -> package-private `static`.
 - Package-level `var` needing logic: `static final` initialised by a private helper that throws the TODO for that id. `init()` -> package-private `static void init()` throwing TODO, called from a `static {}` block of the utility class (runs at class load, the Java analog of package load); vars assigned in init are non-final and declared after the initialised ones.
 - Go `int` -> `int`, `string` -> `String`, `bool` -> `boolean`, `[...]T` -> `T[]`, `map` -> `java.util.Map`.
-- Structs used through pointers (`&T{}`, mutated by later code, compared by `==` as pointers) -> `final class`, public lowerCamelCase fields, implicit no-arg constructor, NO `equals`/`hashCode` (identity, like Go pointer equality and map keys). Fields start at the Go zero value: `Token` -> `new Token(Type.ILLEGAL, "", 0)`, string -> `""`, slice -> empty `ArrayList`, map -> empty `LinkedHashMap`, pointer/interface -> `null`. Reason: parser sets fields after creation. (Refines the record rule above: records only for value-compared structs.)
+- Class fields start at the Go zero value: struct value -> `new Token(Type.ILLEGAL, "", 0)` (the record's zero), string -> `""`, number -> `0`, bool -> `false`, slice -> empty `ArrayList`, map -> empty `LinkedHashMap`, pointer/interface -> `null`. Reason: parser sets fields after creation.
 - Go field/param names that are Java keywords get a trailing `_` (`Default` -> `default_`).
 - Go type names clashing with a `java.lang` class get a trailing `_` (`Boolean` -> `Boolean_`); the `go:` marker keeps the Go name.
 - Unexported types -> package-private with the first letter capitalised (`literal` -> `Literal`, `inspector` -> `Inspector`); marker keeps the Go name. Unexported fields -> package-private; unexported interface methods stay public (Java interfaces) with the same lowerCamel name.
@@ -31,4 +31,3 @@
 - `(T, bool)` results -> `Optional<T>`. `<-chan T` results -> `Stream<T>`. `*list.List` -> `LinkedList<T>`. `reflect.Value` / `interface{}` -> `Object`. `variadic ...T` -> `T...`. `int64` -> `long`.
 - `error` result: functions doing I/O (taking `io.Writer`/`Reader`, files, stdout) -> `void`/value + `throws java.io.IOException`; any other error -> unchecked `IllegalStateException`, nothing declared.
 - Go stdlib types with no Java counterpart that are only stored -> empty stub class in `goruby.go<pkg>` (`go/token.File` -> `goruby.gotoken.File`).
-- Package-level funcs of a package with an interface-method clash: `String()` -> `toString()`; `Pos`/`End`/`TokenLiteral` -> `pos`/`end`/`tokenLiteral`.

```

## lexer (27 ids), 2026-12-05T23:33:51+00:00

- **Writer:** PASS after 1 attempt(s), $0.10, 41 s
- **Reviewer:** PASS after 1 attempt(s), $0.09, 42 s

### Writer summary

The `lexer` skeleton is written and `./mvnw -B -q compile` passes. I did not run a separate check that each of the 27 ids has exactly one `go:` marker.

**Files** (in `src/main/java/goruby/lexer/`):
- `StateFn.java` is a `@FunctionalInterface` with `StateFn apply(Lexer l)`.
- `Lexer.java` is a `final class`. The fields start at their Go zero values: `lastToken` is `new Token(Type.ILLEGAL, "", 0)`, and `state` and `tokens` are `null`. Every method is a stub that throws `TODO: lexer.Lexer.<Name>`.
- `Lexers.java` holds the package-level declarations. `eof = -1` and `operatorCharacters` have their literal values. `lexStartFn` is initialised to `Lexers::startLexer`. `new_` and all the state functions and `is*` helpers are stubs that throw their TODO.

**Conventions added** to `CONVENTIONS.md`:
- `rune` maps to `int`.
- A `chan T` field maps to `ArrayDeque<T>`.
- Exported package-level vars become `public static` lowerCamelCase fields, and a var set from a plain function reference uses a method reference.
- `New` maps to `new_`, because `new` is a Java keyword.
- Variadic `...interface{}` maps to `Object...`.

**Unsure about:**
- **`Lexer` as a class:** I made it a class rather than a record because it uses `*Lexer` pointers and mutable fields, as the existing rule says.
- **Channel behaviour:** a plain `ArrayDeque` drops the buffer-of-2 size and `close` behaviour of the Go channel. Both will have to be handled when `NextToken` and `emit` are translated.
- **Initial `state`:** the Go `New` sets `state` to `startLexer`. In the skeleton `state` is `null` and `New` throws, so setting it is left to the translation step.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -31,3 +31,8 @@
 - `(T, bool)` results -> `Optional<T>`. `<-chan T` results -> `Stream<T>`. `*list.List` -> `LinkedList<T>`. `reflect.Value` / `interface{}` -> `Object`. `variadic ...T` -> `T...`. `int64` -> `long`.
 - `error` result: functions doing I/O (taking `io.Writer`/`Reader`, files, stdout) -> `void`/value + `throws java.io.IOException`; any other error -> unchecked `IllegalStateException`, nothing declared.
 - Go stdlib types with no Java counterpart that are only stored -> empty stub class in `goruby.go<pkg>` (`go/token.File` -> `goruby.gotoken.File`).
+- Go `rune` -> `int` (code point; `eof = -1` stays valid); char literals `'x'` -> `'x'` in int context. `%c` in format strings works with an `int` argument in `String.format`.
+- `chan T` field/var -> `java.util.ArrayDeque<T>` (single-threaded use; nil chan -> `null`). Channel semantics (buffering, close) are handled when the logic is translated.
+- Exported package-level `var` -> `public static` non-final field, lowerCamelCase (`LexStartFn` -> `lexStartFn`); unexported consts/vars keep their exact Go name, package-private. A var initialised with a plain function reference is set to a method reference (`Lexers::startLexer`), no TODO needed since the function itself throws.
+- Go `New` (Java keyword clash `new`) -> `new_` in the utility class, like any keyword clash.
+- Variadic `...interface{}` -> `Object...`.

```

### Reviewer findings

Findings:
- **Channel rule:** The rule said channel "buffering, close" is "handled when the logic is translated". That is a "decide later" rule, and `NextToken` depends on `close` (it panics with "No items left" once the channel is closed and empty). -> I made it firm:
  - A closed channel gets a `boolean <name>Closed` field next to the deque.
  - Buffer size is ignored.
  - `ch <- v` becomes `addLast`.
  - A non-blocking receive (`select` with `default`) becomes a `poll`-style check.
  - I added the `tokensClosed` field to `Lexer`.
- **Missing panic rule:** `NextToken` uses `panic`, and the conventions had no mapping for it. -> I added one: `panic(x)` becomes `throw new IllegalStateException(message)`.
- **Missing string-offset rule:** The conventions didn't say what Go byte offsets mean in Java. The lexer slices and decodes by byte, and `Token.pos` comes from those offsets. -> I added a firm rule: offsets are Java `String` char indexes. `utf8.DecodeRuneInString` becomes `codePointAt`, and the width comes from `Character.charCount`. This differs from Go only for non-ASCII input. It is an accepted deviation, and I documented it.
- **Marker placement:** In `Lexers.java`, the `// go:` markers for `lexStartFn` and `new_` sat above their Javadoc. In `token` the marker sits directly above the declaration. -> I moved them under the Javadoc.
- **Left as is, because it matches the original and earlier decisions:**
  - `rune` is `int`, and `eof` is -1.
  - `StateFn` is a `@FunctionalInterface` with `apply`.
  - `Lexer` is a final class with zero-value fields: a nil `state` and `tokens`, and `lastToken` set to an `ILLEGAL` token.
  - `lexStartFn` is `public static` and set to a method reference. Its initializer is a pure assignment and the function it points to throws TODO, so there is no silent gap.
  - `new_` sits in `Lexers`.
  - Compile passes. All 27 markers appear exactly once.

Conventions changed: yes. I made the `chan` rule firm with a `<name>Closed` flag, added the `panic` rule, and added the string-offset rule.

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -32,7 +32,9 @@
 - `error` result: functions doing I/O (taking `io.Writer`/`Reader`, files, stdout) -> `void`/value + `throws java.io.IOException`; any other error -> unchecked `IllegalStateException`, nothing declared.
 - Go stdlib types with no Java counterpart that are only stored -> empty stub class in `goruby.go<pkg>` (`go/token.File` -> `goruby.gotoken.File`).
 - Go `rune` -> `int` (code point; `eof = -1` stays valid); char literals `'x'` -> `'x'` in int context. `%c` in format strings works with an `int` argument in `String.format`.
-- `chan T` field/var -> `java.util.ArrayDeque<T>` (single-threaded use; nil chan -> `null`). Channel semantics (buffering, close) are handled when the logic is translated.
+- `chan T` field/var -> `java.util.ArrayDeque<T>` (single-threaded use; nil chan -> `null`) plus, for every channel that is `close`d, a `boolean <name>Closed` field/var next to it (zero value `false`). Buffer size is ignored (unbounded); `ch <- v` -> `addLast`, `close(ch)` -> set the flag, a receive from an empty deque with the flag set is the Go `ok == false` case, `select` with `default` -> `poll`-style non-blocking check.
 - Exported package-level `var` -> `public static` non-final field, lowerCamelCase (`LexStartFn` -> `lexStartFn`); unexported consts/vars keep their exact Go name, package-private. A var initialised with a plain function reference is set to a method reference (`Lexers::startLexer`), no TODO needed since the function itself throws.
 - Go `New` (Java keyword clash `new`) -> `new_` in the utility class, like any keyword clash.
 - Variadic `...interface{}` -> `Object...`.
+- Go `panic(x)` -> `throw new IllegalStateException(<message>)` (message = the `error`/string text); `recover` is translated when found, `try/catch` of that same exception type.
+- Go `string` indexing, slicing and `len` (UTF-8 byte offsets) -> Java `String` UTF-16 index/`length()`/`substring`; positions, widths and offsets are Java char indexes everywhere. Decoding a rune at an offset (`utf8.DecodeRuneInString`) -> `codePointAt`, its width -> `Character.charCount`. Identical for ASCII input; this is the one accepted deviation.

```

## parser (120 ids), 2026-12-05T23:36:36+00:00

- **Writer:** PASS after 1 attempt(s), $0.31, 112 s
- **Reviewer:** PASS after 1 attempt(s), $0.15, 50 s

### Writer summary

I wrote the `parser` skeleton in `translated/src/main/java/goruby/parser/`. `./mvnw -B -q compile` passes, and there are exactly 120 `go:` markers with no duplicates.

**Files written**
- `Parsers.java` holds the package-level functions and variables:
  - the constants `precLowest` to `precHighest` and the `precedences` map;
  - the token lists and `parseModes`;
  - the `NewErrors`, `IsEOF*` and `Parse*` functions, plus `trace`, `un` and `precedenceForToken`.
- `Parser.java` is the package-private parser class, with all its fields at their zero values and every method stubbed.
- `Errors.java`, `UnexpectedTokenError.java`, `Tokens.java`, `Mode.java`, `PrefixParseFn.java` and `InfixParseFn.java`.
- Two new Go standard-library stubs in `gotoken`: `FileSet.java` and `Position.java`.

Every body throws `UnsupportedOperationException("TODO: <id>")`. The tables that are plain literals are filled in with their real values.

**Conventions added** (appended to `CONVENTIONS.md`)
- Types that implement Go's `error` become `RuntimeException` subclasses, with `Error()` mapped to `getMessage()`.
- `var _ I = ...` checks and the blank `_` const get a marker plus a note and no field.
- Bit-flag integer types become a `record X(int bits)`.
- `(A, B, bool)` results become `Optional<Map.Entry<A, B>>`, and `[]error` becomes `List<Throwable>`.
- `(T, error)` becomes `T` with an exception thrown.
- There is a rule for the standard-library stubs, and one for unexported types whose name is a lowercase package word (`parser` becomes `Parser`).
- Plain `int` iota constants become `static final int`.

**Things to know**
- `integerLiteralReplacer` is a `static final` that throws its TODO, as the existing convention says. Since it throws in the static initializer, loading `Parsers` fails with `ExceptionInInitializerError` until that var is translated. That is the correct fail-loudly behaviour, but the first logic step should translate it first.
- `ParseFile` and `ParseExprFrom` declare `throws IOException`, because `readSource` can read files and streams. `ParseExpr` declares nothing, since it only passes bytes.
- The `go/token` stubs `File`, `FileSet` and `Position` have no methods yet. The logic steps will have to add the ones they use.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -38,3 +38,10 @@
 - Variadic `...interface{}` -> `Object...`.
 - Go `panic(x)` -> `throw new IllegalStateException(<message>)` (message = the `error`/string text); `recover` is translated when found, `try/catch` of that same exception type.
 - Go `string` indexing, slicing and `len` (UTF-8 byte offsets) -> Java `String` UTF-16 index/`length()`/`substring`; positions, widths and offsets are Java char indexes everywhere. Decoding a rune at an offset (`utf8.DecodeRuneInString`) -> `codePointAt`, its width -> `Character.charCount`. Identical for ASCII input; this is the one accepted deviation.
+- Go `error` types (struct/slice implementing `error`) -> `final class X extends RuntimeException`; `Error()` -> `@Override getMessage()` (marker keeps `X.Error`). Reason: unchecked errors per the `error` rule, usable with throw/catch. `errors.Cause`/`WithStack` -> `getCause()`/plain exception.
+- `var _ I = &T{}` compile-time interface checks: marker comment in the utility class with a one-line note, no field (Java's `implements`/`extends` enforces it). A blank `_` const in an iota block: same, marker + note, iota values keep Go numbering (`_`=0).
+- Named integer type used as a bit-flag set (`1 << iota`, combined with `|`, `0` valid) -> `record X(int bits)` with the constants as `public static final X` inside the record, exact Go names; zero value `new X(0)`. (Enum is only for exclusive iota values.)
+- Plain int consts (named `int` iota block) -> `static final int` in the utility class with the computed values, exact Go names. Package vars that are literal maps/slices -> filled with `Map.ofEntries`/`List.of`; `strings.NewReplacer` etc. -> TODO helper.
+- Return `(T, error)` -> `T`, error thrown (unchecked, or `IOException` for I/O). `(A, B, bool)` -> `Optional<Map.Entry<A,B>>` (use `AbstractMap.SimpleEntry` if null keys possible). `[]error` -> `List<Throwable>`. `gotoken.Pos` -> `int`. `interface{}` source args -> `Object`. `[]byte` -> `byte[]`.
+- Go std types only stored/passed (`go/token.FileSet`, `Position`) -> empty-ish stub classes in `goruby.gotoken` with lowerCamel public fields.
+- Unexported struct type whose name is a lowercase package name word (`parser`) -> `Parser` (package-private); its exported methods are package-private too when the type is unexported. `defer un(trace(..))` -> `try { } finally { un(..) }`.

```

### Reviewer findings

Findings:
- **Class name clash:** Go's unexported `tokens` type became `goruby.parser.Tokens`. The `token` package's utility class is `goruby.token.Tokens`. `Parser.nextToken` calls `token.NewToken`, so a later agent could hit the clash and rename something or guess. -> I added a firm rule to the conventions. Both names stay as the existing rules give them. Inside the clashing package, the foreign class is referred to by its fully qualified name, for example `goruby.token.Tokens.newToken(..)`.
- **Inline class name:** `Parsers.parseFile` used the inline name `goruby.ast.Program`. -> I replaced it with an import.
- **Left as is, because it matches the original and earlier decisions:**
  - `Errors` and `UnexpectedTokenError` extend `RuntimeException`, and `Error()` maps to `getMessage()`.
  - The `var _ error = ...` checks and the blank `_` const have markers with notes and no fields. `precLowest` is 1, as `_ = 0` requires.
  - `Mode` is a bit-flag `record(int bits)`, and zero is `new Mode(0)`.
  - The literal tables are filled in with real values. The Go map literal can't hold duplicate keys, so `Map.ofEntries` and `Map.of` won't throw at load.
  - `integerLiteralReplacer` throws its TODO at load. This is the loud failure the rules require, like `token.tokens`.
  - The `gotoken` stubs follow the stub rule, and the `throws IOException` choices follow the I/O error rule.
  - Compile passes. All 120 markers appear exactly once.

Conventions changed: yes. I added one rule on simple-name clashes between packages.

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -45,3 +45,4 @@
 - Return `(T, error)` -> `T`, error thrown (unchecked, or `IOException` for I/O). `(A, B, bool)` -> `Optional<Map.Entry<A,B>>` (use `AbstractMap.SimpleEntry` if null keys possible). `[]error` -> `List<Throwable>`. `gotoken.Pos` -> `int`. `interface{}` source args -> `Object`. `[]byte` -> `byte[]`.
 - Go std types only stored/passed (`go/token.FileSet`, `Position`) -> empty-ish stub classes in `goruby.gotoken` with lowerCamel public fields.
 - Unexported struct type whose name is a lowercase package name word (`parser`) -> `Parser` (package-private); its exported methods are package-private too when the type is unexported. `defer un(trace(..))` -> `try { } finally { un(..) }`.
+- Simple-name clash between a class of the current package and a class of another package (e.g. `goruby.parser.Tokens` from Go `tokens` vs the utility class `goruby.token.Tokens`): keep both names as the rules give them; inside the clashing package refer to the foreign one by its fully qualified name (`goruby.token.Tokens.newToken(..)`), never rename the Go-derived class.

```

## object (447 ids), 2026-12-05T23:42:28+00:00

- **Writer:** PASS after 1 attempt(s), $0.83, 283 s
- **Reviewer:** PASS after 1 attempt(s), $0.22, 66 s

### Writer summary

The `object` skeleton is written and compiles with `./mvnw -B -q compile`. There are exactly 447 distinct `// go: object.*` markers, one for each id in your list. I didn't run anything beyond the compile and the marker count.

**Files**
- All 60 files are in `translated/src/main/java/goruby/object/`.
- They are generated by a script I kept in `/tmp/gen`, outside `translated/`.
- `Objects.java` is the utility class. It holds all package-level vars and funcs, the 16 `init` functions, and the nested `MethodFn`, `Builder` and `ExtractBlockFromArgsResult` types.
- Every id with logic throws `UnsupportedOperationException("TODO: <id>")`.
- Vars that are plain empty maps or simple `new X()` literals get real values. Vars that need logic use a helper that throws the TODO.
- `static {}` calls all the `init…()` methods in Go file-name order.

**Conventions added**
- I appended rules to `CONVENTIONS.md` for:
  - name collisions within a package;
  - `Type` as a string record;
  - the `visibility` marker;
  - embedded fields with delegation;
  - unnamed function types;
  - multi-value returns;
  - several `init()` functions;
  - the Go `reflect` type-name issue.
- The "Build and layout" section is untouched.

**Open points**
- **Early failure:** `Objects` has no TODO-free path to load. Its static vars use throwing helpers and its `static {}` block calls `init…()`. The first touch of `Objects` therefore fails with `ExceptionInInitializerError`, and the `TODO: …` message sits in its cause. That follows the existing convention and the "fail loudly" principle, but it will surface early in the translated tests.
- **Delegation methods:** Promoted methods from embedded fields (for example `Class_.get` delegating to `environment`) are real one-line delegations with no marker. They are decided by the frame, so I didn't make them TODOs. Say if you want them to throw instead.
- **Clashing names:** The Go pair `exception` and `Exception` becomes `Exception__` and `Exception_`. The unexported `environment` becomes `Environment_`, and `objects` becomes `Objects_`. The conventions record this.
- **Missing vs nil:** `Optional` can't tell a stored `nil` from a missing key in `Environment.get` and `Hash.get`.
- **Go type names:** The error messages use Go's reflected type names, for example `NewWrongArgumentTypeError`. Java class names like `Integer_` differ from them, so the translator has to hard-code the Go names.
- **Existing rules:** None of the existing rules broke principles 2–4.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -46,3 +46,20 @@
 - Go std types only stored/passed (`go/token.FileSet`, `Position`) -> empty-ish stub classes in `goruby.gotoken` with lowerCamel public fields.
 - Unexported struct type whose name is a lowercase package name word (`parser`) -> `Parser` (package-private); its exported methods are package-private too when the type is unexported. `defer un(trace(..))` -> `try { } finally { un(..) }`.
 - Simple-name clash between a class of the current package and a class of another package (e.g. `goruby.parser.Tokens` from Go `tokens` vs the utility class `goruby.token.Tokens`): keep both names as the rules give them; inside the clashing package refer to the foreign one by its fully qualified name (`goruby.token.Tokens.newToken(..)`), never rename the Go-derived class.
+- Type-name collisions inside one package (found in `object`): after applying the other rules, if two Go types map to the same Java name (exported `Exception` vs unexported `exception`, `environment` vs `Environment`, `objects` vs utility class `Objects`), the **unexported** one gets extra trailing `_` (`Exception__`, `Environment_`, `Objects_`). Exported types keep the `java.lang` rule first (`Exception` -> `Exception_`). Reason: exported names are the public API.
+- Unexported func/method whose lowerCamel name equals an exported one with the same parameter types (`Clone`/`clone`, both no-arg) -> the unexported one gets trailing `_` (`clone_`). With different parameter lists (`NewClass`/`newClass`) Java overloads are kept.
+- Go `Class()` -> `class_()` (keyword clash); Go `New` method -> `new_`; Go field named like a Java keyword -> `class_`, `default_`.
+- Named string type with consts (`type Type string`) -> `record X(String value)` with consts as `public static final X` inside it (two consts may share a value; record equality keeps Go `==`), `toString()` returns the value (that is how it prints). Zero value `new X("")`.
+- Named int type with `iota` consts used only as an enum plus a hidden base type (`type visibility int; type MethodVisibility visibility`): the base type gets only a marker + note above the enum.
+- Unexported plain-data struct used by value as a map key (`hashKey`, `hashPair`) -> `record` (rule above), `uint64` -> `long` (bit pattern kept).
+- Embedded struct fields: embedded interface/struct `T` -> field named `t` (lowerCamel of the type name) holding it. If the Go type thereby satisfies an interface through promoted methods, the Java class also `implements` that interface and gets plain one-line delegating methods (no marker, no TODO: they are method promotion, decided by the frame). Explicitly declared Go methods override the promotion and are TODO stubs.
+- Embedded `Environment` is never nil-checked; delegation to a null field throws NPE like Go's nil panic.
+- Unnamed func types (`func(RubyClassObject, ...RubyObject) (RubyObject, error)`) -> `@FunctionalInterface` nested in the utility class, named after its role (`Objects.Builder`, `Objects.MethodFn`), single method `apply`. Fits `java.util.function` -> use it (`BiFunction` for the eval func).
+- Var initialised with a func literal -> a lambda whose body is the `TODO: <id>` throw (fails when called, not at load).
+- Return values: `(A, B)` non-error pairs -> `Map.Entry<A,B>`; 3+ values (not `(A,B,bool)` with a meaningful value on false) -> nested `record <Func>Result(..)` in the utility class. `(T, bool)` -> `Optional<T>` (a stored Go `nil` cannot be told from missing; accepted).
+- Exported all-caps vars (`TRUE`, `NIL`) keep their name (`public static`, non-final); unexported vars are `static final`, even when the Go var is later mutated through a pointer.
+- Several `init()` in one package: `static void init<FileStemCamel>()` (`initBasicObject`), all called from one `static {}` block in Go file-name order; the marker id is `init#<file>:<line>`. A single `init` stays `init`.
+- Go composite literal with non-zero fields as a plain value (`&Boolean{Value: true}`) -> private helper in the utility class that sets the fields (classes keep the implicit no-arg constructor).
+- Go `_ int` "uniqueness" padding fields -> dropped (Java objects have identity).
+- Go error-returning `Send`-style funcs raise Ruby errors as values of Go `error`; here those error types are `RuntimeException` subclasses that also implement `RubyObject`, thrown unchecked.
+- Messages that use `reflect.TypeOf(x).Elem().Name()` (Go struct name) must use the Go name, not Java's `getSimpleName()` (differs for `_` suffixes): hard-code the Go name mapping when translated.

```

### Reviewer findings

Findings:
- **`Hash` visibility:** In Go, `hashMap` and `init` are unexported, but in Java they were `public`. This broke the earlier rule that unexported fields and methods are package-private. -> I made `Hash.hashMap` and `Hash.init()` package-private. Nothing else used them, and compile still passes.
- **Left as is, because it matches the original and earlier decisions:**
  - **Type and marker decisions:**
    - `Type` is a string `record`. `CLASS_INSTANCE_OBJ` equals `CLASS_OBJ`, as in Go.
    - `MethodVisibility` is an enum, and the hidden `visibility` base type has a marker plus a note.
    - `HashKey` is a value `record` with a `long` for the `uint64`.
    - The 16 `init#file:line` ids are called from one static block, in file-name order.
  - **Naming:**
    - Name clashes follow the rules: `Boolean_`, `Integer_`, `String_`, `Object_`, `Module_`, `Class_`, `Exception_` and `Exception__`, `Environment_`, `Objects_`, `CallContext_`, `MethodSet_`, `EnvEntryInfo_`.
    - `clone_()` is the unexported clone.
  - **Embedded fields:** They are plain one-line delegations with no marker. These are method promotion, which the frame decides, and the rule already says so. Explicit Go methods stay TODO stubs. `Environment.get` and `Hash.get` return `Optional`, and the rule already accepts that a stored nil can't be told from a missing key.
  - **Initialisation:**
    - Vars that need logic use throwing helpers, and the func-literal vars are lambdas that throw. So `Objects` fails loudly at load, as `token` and `parser` do.
    - Plain empty-map vars and `mainObj` have real values.
  - **Build checks:** Compile passes. All 447 markers appear exactly once.

Conventions changed: no. The `Hash` fix applies the existing "unexported -> package-private" rule.

### CONVENTIONS.md changes by the reviewer

```diff
(no changes)
```

## evaluator (43 ids), 2026-12-05T23:44:16+00:00

- **Writer:** PASS after 1 attempt(s), $0.16, 71 s
- **Reviewer:** PASS after 1 attempt(s), $0.09, 32 s

### Writer summary

Wrapping up: the `evaluator` skeleton compiles and has 43 unique markers. I just appended the new rules to `CONVENTIONS.md`.

**Files** (all in `translated/src/main/java/goruby/evaluator/`):
- `StackError.java`: error type that extends `RuntimeException`.
- `CallContext.java`: embeds `goruby.object.CallContext`. `env()` and `receiver()` are one-line delegates, and `eval` is a TODO stub.
- `RubyObjects.java`: extends `ArrayList<RubyObject>` and implements `RubyObject`.
- `Runtime_.java`, `_Runtime.java`, `ExecutionContext.java`, `Frame.java` (a record).
- `Evaluators.java`: holds all the package-level functions, including the public `eval` and `isError`.

Every body throws `UnsupportedOperationException("TODO: <id>")`. I only ran the compile check, not any tests.

**Conventions added:**
- Unexported types that clash with `java.lang` get a trailing `_` (`Runtime_`).
- Leading-underscore types keep the underscore (`_Runtime`).
- An unexported struct with the same name as a foreign type uses the foreign one fully qualified.
- `error` results become `RuntimeException`, and `error` parameters become `Throwable`.
- `Cause()` overrides `getCause()`.
- Small by-value structs with a zero value become records.

**Unsure about:**
- `StackError.getCause()` stubs out the `Throwable` method, so any code that calls `getCause()` on it will hit the TODO.
- The stub `gotoken.File` has no `name()` or `position()` methods yet. The later translation step will need to add them.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -63,3 +63,8 @@
 - Go `_ int` "uniqueness" padding fields -> dropped (Java objects have identity).
 - Go error-returning `Send`-style funcs raise Ruby errors as values of Go `error`; here those error types are `RuntimeException` subclasses that also implement `RubyObject`, thrown unchecked.
 - Messages that use `reflect.TypeOf(x).Elem().Name()` (Go struct name) must use the Go name, not Java's `getSimpleName()` (differs for `_` suffixes): hard-code the Go name mapping when translated.
+- Unexported type whose capitalised name clashes with a `java.lang` class -> trailing `_` (`runtime` -> `Runtime_`). Unexported type with a leading underscore (`_runtime`) keeps the underscore and capitalises the next letter (`_Runtime`); reason: avoids a collision with `Runtime_` while staying recognisable.
+- Unexported type with the same simple name as an imported foreign type (`evaluator.callContext` vs `object.CallContext`): keep `CallContext` in its own package and refer to the foreign one fully qualified (as above). An unexported struct embedding an interface and used as that interface implements it, with one-line delegating methods for the promoted ones.
+- Go `error` result where the value is an error object returned/wrapped (`wrapStack`) -> returns `RuntimeException`; `error` params -> `Throwable`. A Go `error` type's `Cause()` -> overrides `getCause()`.
+- Small by-value struct with a zero value used in a field (`frame`) -> `record`; the field's zero is `new Frame("", new Position())`.
+- Exported func that is a Go name like `Eval`/`IsError` -> `eval`/`isError` in `Evaluators` (still `public`); unexported ones are package-private `static`.

```

### Reviewer findings

Findings: none

- **Frame and class shapes:** `Frame` is a `record` with a zero value, which follows the by-value struct rule. `StackError` extends `RuntimeException`, and `RubyObjects` extends `ArrayList` and implements `RubyObject`, as the named-slice rule says. `CallContext` embeds the `object` one with one-line delegates for the promoted methods, and `eval` is a TODO stub.
- **Names and errors:**
  - `Runtime_` and `_Runtime` follow the new clash rules. They are consistent with the `object` package and compile fine.
  - The `error` mappings agree with the earlier rules: `wrapStack` returns `RuntimeException`, and `addStackFrame` has no declared error.
- **Silent gaps:** There are no package-level vars or init code in this package. Every body throws `TODO: <id>`.
- **`getCause()` risk:** `StackError.getCause()` throws its TODO, so anything that calls it will hit the TODO. That includes `printStackTrace`. It is a correct translation of Go's `Cause()`, and the stub is meant to fail until it is translated. I left it.
- **Missing `File` methods:** The `gotoken.File` stub still lacks `name()` and `position()`. The stub rule already says later steps add the methods they use.
- **Build checks:** Compile passes. All 43 markers appear exactly once.

Conventions changed: no

### CONVENTIONS.md changes by the reviewer

```diff
(no changes)
```

## interpreter (4 ids), 2026-12-05T23:45:40+00:00

- **Writer:** PASS after 1 attempt(s), $0.07, 41 s
- **Reviewer:** PASS after 1 attempt(s), $0.06, 38 s

### Writer summary

I wrote the `interpreter` skeleton. `./mvnw -B -q compile` ran clean. I did not run the marker-uniqueness check itself.

**Files** (all in `src/main/java/goruby/interpreter/`):
- `Interpreter.java` is the interface, with `RubyObject interpret(String filename, Object input) throws IOException`. It carries the marker `go: interpreter.Interpreter`.
- `Interpreter_.java` is the package-private `final class Interpreter_ implements Interpreter`. It has the `Environment environment = null` field and the `interpret` stub, with the markers `go: interpreter.interpreter` and `go: interpreter.interpreter.Interpret`.
- `Interpreters.java` is the utility class, with `public static Interpreter new_()` and the marker `go: interpreter.New`.

Every body throws `UnsupportedOperationException("TODO: <id>")`.

**Conventions added** to `CONVENTIONS.md`:
- `Interpret` is an I/O function, because it ends in `Parsers.parseFile`, which throws `IOException`. So `throws IOException` is declared on both the interface method and the implementation.
- The unexported `interpreter` type becomes `Interpreter_`. It would otherwise collide with the exported `Interpreter`, and the existing collision rule gives the unexported type the extra `_`.

**Unsure about:**
- Go's `Interpret` returns a syntax error as a value, which would normally be unchecked. I declared `IOException` anyway, because `parseFile` already throws it.
- Go's `New` logs and carries on when `os.Getwd` fails. That is logic for the translation step.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -68,3 +68,5 @@
 - Go `error` result where the value is an error object returned/wrapped (`wrapStack`) -> returns `RuntimeException`; `error` params -> `Throwable`. A Go `error` type's `Cause()` -> overrides `getCause()`.
 - Small by-value struct with a zero value used in a field (`frame`) -> `record`; the field's zero is `new Frame("", new Position())`.
 - Exported func that is a Go name like `Eval`/`IsError` -> `eval`/`isError` in `Evaluators` (still `public`); unexported ones are package-private `static`.
+- Go func taking `filename string, input interface{}` that ends in a parser reading files/readers (`Interpret`) is I/O: `throws java.io.IOException` (propagated from `Parsers.parseFile`), also on the interface method. Reason: the error rule for I/O.
+- Unexported type `interpreter` implementing exported interface `Interpreter` -> `Interpreter_` (collision rule: the unexported one gets `_`); the type's default field values follow the zero-value rule (`environment` interface -> `null`).

```

### Reviewer findings

Findings:
- **Marker placement:** In `Interpreter.java` and `Interpreters.java`, the `// go:` marker sat above the Javadoc. Earlier packages (`token`, `lexer`, `parser`) put the Javadoc first, so the marker sits directly above the declaration. -> I swapped the order in both files.
- **Left as is:**
  - `Interpreter` is an interface. `Interpreter_` is the unexported implementation, per the collision rule. Its `environment` field starts at `null`, the Go zero value.
  - `new_()` sits in the `Interpreters` utility class, like `Lexers.new_`.
  - `interpret` declares `throws IOException`, which matches the I/O rule because it ends in `parseFile`.
  - All four bodies throw `TODO: <id>`.
  - Compile passes, and each of the 4 markers appears exactly once.

Conventions changed: no

### CONVENTIONS.md changes by the reviewer

```diff
(no changes)
```

## . (5 ids), 2026-12-05T23:47:04+00:00

- **Writer:** PASS after 1 attempt(s), $0.06, 38 s
- **Reviewer:** PASS after 1 attempt(s), $0.06, 41 s

### Writer summary

I wrote the skeleton for the `main` package. `./mvnw -B -q compile` passes. I did not run the program.

**Files written** (in `translated/src/main/java/goruby/main/`):
- `MultiString.java` is a package-private `final class MultiString extends ArrayList<String>`. It holds `toString()` for `String` and `set(String)` for `Set`. Both stubs throw `TODO: <id>`.
- `Mains.java` is the utility class. It holds `static final MultiString onelineScripts = new MultiString()` and `public static void main(String[] args)`. `main` is a stub that throws `TODO: ..main`.

All five ids have exactly one `go:` marker.

**Conventions added** to `CONVENTIONS.md`:
- `package main` maps to `goruby.main` with the utility class `Mains`. Go `main()` becomes Java's `main(String[])`.
- An unexported var of a named slice type is a `static final` field initialised to an empty instance.
- The pointer-receiver `Set(string) error`, used as a `flag.Value` hook, becomes `void set(String)`.

**Unsure about:**
- `main` declares no `throws IOException`. The real `main` reads a file and calls `Interpret`, which per the existing rule throws `IOException`. The translation step can add `throws IOException`, or catch it to mirror Go's error printing.
- The Go code uses `flag`, `log` and `errors.Cause`, which have no stubs yet. They are only needed once `main` is translated, so I left them out.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -70,3 +70,4 @@
 - Exported func that is a Go name like `Eval`/`IsError` -> `eval`/`isError` in `Evaluators` (still `public`); unexported ones are package-private `static`.
 - Go func taking `filename string, input interface{}` that ends in a parser reading files/readers (`Interpret`) is I/O: `throws java.io.IOException` (propagated from `Parsers.parseFile`), also on the interface method. Reason: the error rule for I/O.
 - Unexported type `interpreter` implementing exported interface `Interpreter` -> `Interpreter_` (collision rule: the unexported one gets `_`); the type's default field values follow the zero-value rule (`environment` interface -> `null`).
+- `package main` -> Java package `goruby.main`, utility class `Mains`; Go `main()` -> `public static void main(String[] args)` (Java entry point). Unexported var of a named slice type -> `static final` initialised with `new X()` (the empty zero value). A pointer-receiver `Set(string) error` that is only a `flag.Value` hook -> package-private `void set(String)` (error is unchecked/not declared per the error rule).

```

### Reviewer findings

Findings:
- **`main` signature:** The Go `main` reads the program file and calls `Interpret`, which throws `IOException`. By the existing I/O rule it should declare `throws IOException`. The writer left that to the translation step, which would leave a later agent to guess. -> I added `throws java.io.IOException` to `Mains.main` and recorded it as a firm convention.
- **Left as is:**
  - `MultiString` extends `ArrayList<String>`, per the named-slice rule.
  - `onelineScripts` is a `static final` empty instance, which is the zero value. Go's `Set` appends to the receiver in place, and Java's `ArrayList` does too.
  - `set(String)` returns `void`, because the `error` result is never non-nil.
  - The `go: ..*` ids each have exactly one marker, and all bodies throw `TODO: <id>`.
  - Compile passes.

Conventions changed: yes. I added one rule: the Java `main` entry point declares `throws java.io.IOException` when the Go `main` does I/O.

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -71,3 +71,4 @@
 - Go func taking `filename string, input interface{}` that ends in a parser reading files/readers (`Interpret`) is I/O: `throws java.io.IOException` (propagated from `Parsers.parseFile`), also on the interface method. Reason: the error rule for I/O.
 - Unexported type `interpreter` implementing exported interface `Interpreter` -> `Interpreter_` (collision rule: the unexported one gets `_`); the type's default field values follow the zero-value rule (`environment` interface -> `null`).
 - `package main` -> Java package `goruby.main`, utility class `Mains`; Go `main()` -> `public static void main(String[] args)` (Java entry point). Unexported var of a named slice type -> `static final` initialised with `new X()` (the empty zero value). A pointer-receiver `Set(string) error` that is only a `flag.Value` hook -> package-private `void set(String)` (error is unchecked/not declared per the error rule).
+- Go `main()` does I/O (reads files, calls `Interpret`), so by the I/O rule the Java entry point is declared `public static void main(String[] args) throws java.io.IOException`.

```

## repl (16 ids), 2026-12-05T23:48:23+00:00

- **Writer:** PASS after 1 attempt(s), $0.11, 51 s
- **Reviewer:** PASS after 1 attempt(s), $0.05, 23 s

### Writer summary

I wrote the `repl` skeleton in `translated/src/main/java/goruby/repl/`. `./mvnw -B -q compile` passes. I didn't count the markers. I only checked that the stub counts per file look right, so the "each id exactly once" rule is unchecked.

**Files**
- `Input`, `Prompt` and `Repl` are interfaces.
- `PromptFunc` is a record, `PromptFunc(Consumer<String> f) implements Prompt`.
- `Repl_` is the unexported `repl` struct, with fields `input`, `output`, `prompt` and `interpreter`.
- `BufferedInterpreter` holds `interpreter` (null), `buffer` (`""`) and `linecount` (0), plus the three methods.
- `Prompt_` is the unexported `prompt` struct, with `counter` and `prompt()`.
- `Repls` is the utility class. It holds `new_`, `isEOFError(Throwable)` and `promptTemplate = "girb:%03d> "`.

Every `go: <id>` marker for the 16 ids sits above its declaration. Every method and function body throws `TODO: <id>`. `promptTemplate` is a plain literal, so it has its real value.

**Conventions added** to `CONVENTIONS.md`:
- `io.Writer` becomes `java.io.Writer`, and functions that write to it declare `throws IOException`.
- A `Readline()` that signals `io.EOF` returns `null` at end of input, like `BufferedReader.readLine`. Other errors are `IOException`.
- An unexported type that clashes with an exported one in the same package gets a trailing `_` (`Repl_`, `Prompt_`).
- An exported function type with a method that satisfies an interface becomes a record that implements it. `func(string)` maps to `Consumer<String>`.

**Unsure about**
- The `null`-at-EOF rule for `Input.readline` is my own choice. `Optional<String>` would also fit the existing `(T, bool)` rule, but `null` is the usual Java idiom for line readers.
- `BufferedInterpreter.interpretLine` declares `throws IOException`. It writes to the `Writer`, and `Interpreter.interpret` already throws `IOException`.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -72,3 +72,6 @@
 - Unexported type `interpreter` implementing exported interface `Interpreter` -> `Interpreter_` (collision rule: the unexported one gets `_`); the type's default field values follow the zero-value rule (`environment` interface -> `null`).
 - `package main` -> Java package `goruby.main`, utility class `Mains`; Go `main()` -> `public static void main(String[] args)` (Java entry point). Unexported var of a named slice type -> `static final` initialised with `new X()` (the empty zero value). A pointer-receiver `Set(string) error` that is only a `flag.Value` hook -> package-private `void set(String)` (error is unchecked/not declared per the error rule).
 - Go `main()` does I/O (reads files, calls `Interpret`), so by the I/O rule the Java entry point is declared `public static void main(String[] args) throws java.io.IOException`.
+- `io.Writer` -> `java.io.Writer`; functions writing to it declare `throws java.io.IOException` (I/O rule). A Go `Readline() (string, error)` that signals `io.EOF` -> returns `null` at EOF (like `BufferedReader.readLine`), other errors -> `IOException`. Reason: EOF is an expected end, not an error.
+- Unexported type whose capitalised name clashes with an exported type of the same package (`repl` vs `Repl`, `prompt` vs `Prompt`) -> trailing `_` on the unexported one (`Repl_`, `Prompt_`), same as the collision rule. Go `Start()` -> `start()`. Unexported method/func with a different name from the type keeps lowerCamel (`prompt.prompt` -> `prompt()`).
+- Exported named func type with a method satisfying an interface (`PromptFunc`) -> `record PromptFunc(Consumer<String> f) implements Prompt`; `func(string)` -> `Consumer<String>`.

```

### Reviewer findings

Findings: none

- **Shapes and zero values:** The `Input`, `Prompt` and `Repl` interfaces and the `PromptFunc` record follow the earlier decisions for interfaces and exported func types with methods. `Repl_`, `Prompt_` and `BufferedInterpreter` are classes with Go zero values: `null`, `""` and `0`. `promptTemplate` is a real literal.
- **Collision rule:** `Repl_` and `Prompt_` follow it.
- **I/O and EOF handling:**
  - `start` and `interpretLine` declare `IOException` because they read from `Input` and write to a `Writer`, as the I/O rule says.
  - `Input.readline()` returns `null` at EOF, and other errors are `IOException`. This is a firm rule, and it is consistent with `(T, error)` becoming `T` with a thrown error. EOF is an expected end, so `Optional` isn't needed.
- **Build checks:**
  - Every body throws `TODO: <id>`.
  - Compile passes.
  - All 16 markers appear exactly once.

Conventions changed: no

### CONVENTIONS.md changes by the reviewer

```diff
(no changes)
```

## cmd/girb (10 ids), 2026-12-05T23:50:09+00:00

- **Writer:** PASS after 1 attempt(s), $0.11, 56 s
- **Reviewer:** PASS after 1 attempt(s), $0.08, 45 s

### Writer summary

The `cmd/girb` skeleton is written and `./mvnw -B -q compile` passes. I didn't write tests.

**Files** (under `translated/src/main/java/goruby/`):
- `cmd/girb/Girbs.java` holds `noecho`, `noprompt`, `main`, `startRepl` and `discardPrompt`. Both vars are `false`, and every body throws `TODO: <id>`.
- `cmd/girb/IgnoreInterrupt.java` is `ignoreInterrupt`. It holds the embedded readline instance in an `instance` field. It extends `Writer` and implements `Input` and `Prompt`, with one-line delegating methods for the promoted ones. `Readline` (Java `readline()`) is a TODO stub.
- `cmd/girb/RawMode.java` is `rawMode`, with `stdinFd`, `state`, and TODO stubs for `enter` and `exit`.
- `readline/Instance.java`, `Config.java` and `State.java` are minimal stubs of the third-party `readline` library. They hold only what this package uses and have no markers.

**Conventions added to `CONVENTIONS.md`:**
- A second `package main` such as `cmd/<name>` maps to `goruby.cmd.<name>`, with a utility class named `<Name>s`.
- Third-party libraries get a stub package with only the members needed. Their functions become static methods, and their sentinel errors become nested exception classes.
- A struct that embeds a third-party pointer type follows the same embedding pattern as before, and method values used as callbacks become `Runnable`.

**Unsure about:**
- The existing rule "`package main` → `goruby.main`" would have clashed with `Mains`, so I put this package in its own `goruby.cmd.girb`.
- `IgnoreInterrupt` has no `equals` or `hashCode`, so it compares by identity like a Go pointer.
- The Go `readline.ErrInterrupt` check will be translated as catching the stub's `Instance.InterruptException`. That stub is my guess at the library's shape.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -75,3 +75,6 @@
 - `io.Writer` -> `java.io.Writer`; functions writing to it declare `throws java.io.IOException` (I/O rule). A Go `Readline() (string, error)` that signals `io.EOF` -> returns `null` at EOF (like `BufferedReader.readLine`), other errors -> `IOException`. Reason: EOF is an expected end, not an error.
 - Unexported type whose capitalised name clashes with an exported type of the same package (`repl` vs `Repl`, `prompt` vs `Prompt`) -> trailing `_` on the unexported one (`Repl_`, `Prompt_`), same as the collision rule. Go `Start()` -> `start()`. Unexported method/func with a different name from the type keeps lowerCamel (`prompt.prompt` -> `prompt()`).
 - Exported named func type with a method satisfying an interface (`PromptFunc`) -> `record PromptFunc(Consumer<String> f) implements Prompt`; `func(string)` -> `Consumer<String>`.
+- `cmd/<name>` (a second `package main`) -> Java package `goruby.cmd.<name>` (avoids clashing with `goruby.main.Mains`), utility class `<Name>s` (`cmd/girb` -> `Girbs`); `main` is `public static void main(String[] args) throws java.io.IOException` as above. Unexported package vars of basic types -> package-private non-final `static` with the zero value.
+- Third-party library used (`readline`) -> stub package `goruby.<lib>` with only the classes/members the translated code needs (bodies throw `TODO: <lib>.<Name>`, no `go:` markers). Go funcs of the lib become static methods on its main class (`readline.NewEx` -> `Instance.newEx`); its sentinel error values become nested exception classes (`ErrInterrupt` -> `Instance.InterruptException`).
+- Struct embedding a third-party pointer type and used as an interface/`io.Writer`: field named after the type (`instance`), class `extends java.io.Writer` for `io.Writer` and delegates promoted methods in one line; method values (`rm.enter`) used as callbacks -> `Runnable`.

```

### Reviewer findings

Findings:
- **Silent no-op in the stub:** The `readline` stub's `Instance.flush()` had an empty body, so it did nothing and failed nothing. The convention says every third-party stub body throws `TODO: <lib>.<Name>`. -> I made it throw `TODO: readline.Instance.Flush`.
- **Left as is:**
  - **Package layout:** `goruby.cmd.girb` with `Girbs` is a sound reading of the second-`main` rule.
  - **Config vars:** `noecho` and `noprompt` are non-final `static` fields at `false`, the Go zero value.
  - **`IgnoreInterrupt`:**
    - It is an identity class that extends `Writer` and implements `Input` and `Prompt`.
    - It has one-line delegates for the promoted methods, and `readline()` is a TODO stub.
  - **Callbacks:** The `rawMode` callbacks are `Runnable`s with no declared error, which fits the error rule.
  - **Build checks:** Every id's body throws its TODO. All 10 markers appear exactly once, and compile passes.

Conventions changed: no

### CONVENTIONS.md changes by the reviewer

```diff
(no changes)
```
