# Skeleton report

One section per job, newest last. Written by `agent/run.py`.

## token (92 ids), 2026-12-02T21:02:25+00:00

- **Writer:** PASS after 1 attempt(s), $0.17, 80 s
- **Reviewer:** PASS after 1 attempt(s), $0.12, 43 s

### Writer summary

Compile and marker checks passed: 92 markers, no duplicates. I'm wrapping up with the summary now.

**Files written** (in `translated/src/main/java/token/`):
- `TokenPackage.java` holds the package-level declarations:
  - All constants, built as `PREV + 1` iota chains so they stay compile-time constants.
  - `tokens`, filled with its real string values.
  - `keywords`, which stays `null` like Go's nil map.
  - The `init` static block.
  - `lookupIdent` and `newToken`.
- `Type.java` is the named `int` type. It has static methods `string`, `isLiteral`, `isOperator`, `isAssignOperator` and `isKeyword`.
- `Token.java` is a `record Token(int type, String literal, int pos)` with the four `isX()` methods.

**Behaviour of the frame**
- Every piece of logic throws `new Error("TODO: <id>")`.
- `init` throws `Error` rather than a `RuntimeException`, so Java doesn't wrap it in `ExceptionInInitializerError` and the message stays exact. Loading `TokenPackage` therefore fails with `TODO: token.init` until `init` is translated, so `lookupIdent` and anything reading `tokens` or `keywords` fails with that message first. The constants are inlined by the compiler, so they stay usable.
- `Token.toString` calls `Type.string`, so it also fails loudly for now. It mirrors Go's `%v` output.

**Conventions added** to `CONVENTIONS.md`: package layout, the `<Pkg>Package` holder class, naming, visibility, named scalar types, iota constants, structs as records, constructor functions, package vars, `init`, and TODO bodies.

**Unsure about**
- `Type` as a plain `int` plus a utility class is less object-oriented than an enum. I chose it to keep Go's zero value, arithmetic (`i++`), slice and map use, and out-of-range values that print as `token(n)`.
- In `tokens`, unset entries are `null` where Go has `""`. The translation step must treat `null` as `""`. This is written into the conventions.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -14,3 +14,19 @@
   - Compile: `./mvnw -B -q compile`
   - Test: `./mvnw -B test`
 - `build.json` holds these commands for the pipeline. `.gitattributes` keeps `mvnw` with LF line endings.
+
+## Skeleton conventions
+
+- **Java package** = Go package name (`token` → `package token;`), under `src/main/java/<pkg>/`.
+- **Package-level declarations** (consts, vars, funcs, init) go in one `final` class `<Pkg>Package` (e.g. `TokenPackage`) with a private constructor; one file per Go package-level holder, other types get their own file named after the type.
+- **Marker**: `// go: <id>` on the line directly above each declaration (methods, fields, constants, static blocks included).
+- **Names**: exported Go funcs/methods/fields → lowerCamelCase (`LookupIdent` → `lookupIdent`, `String` → `string`, so no clash with `toString`); exported Go consts keep their name if already UPPER_CASE; unexported consts → UPPER_SNAKE (`literal_beg` → `LITERAL_BEG`). Go identifiers that are Java keywords/reserved get a trailing `_`.
+- **Visibility**: exported → `public`; unexported → package-private (Go package scope = Java package scope).
+- **Named scalar type** (`type T int`): use the primitive (`int`) everywhere; the Go type becomes a `final` utility class `T` with private constructor, its methods become `public static` methods taking the value as first parameter `(int tok)`. Reason: arbitrary values, arithmetic, zero value 0 and use as slice/map elements stay identical to Go.
+- **iota constants**: `static final int` written as `PREV + 1` chains starting at `0`, so they stay compile-time constants and keep Go's values and order.
+- **Struct** (value type): Java `record` with lowerCamelCase components in field order; gives value equality, hashing (map keys) and copy-by-value. Use a mutable class with explicit copy only if Go code assigns to the struct's fields. The record overrides `toString` to mirror Go's `%v` (`{f1 f2 ...}`, using `T.string` for fields of types with a String method).
+- **Constructor funcs** (`NewX`) → `public static` method `newX` on the package class.
+- **Package vars**: `static` non-final field with the Go zero value (nil map/slice → `null`); literal values filled in directly (via a private static builder when it needs indexed assignment). Go `[...]string{K: v}` → `String[]` sized max-index+1, unset entries `null` (Go: `""`; the translator of readers must treat `null` as `""`).
+- **Go `init()`**: private static method `init()` in the package class that throws `new Error("TODO: <pkg>.init")`, invoked from a `static { init(); }` block placed after all field declarations. `Error` (not `RuntimeException`) so Java does not wrap it in `ExceptionInInitializerError` and the message stays exact.
+- **TODO bodies**: `throw new Error("TODO: <id>");` — nothing else in the body.
+- **Return/bool/string**: `bool` → `boolean`, `string` → `String`, `int` → `int`.

```

### Reviewer findings

Findings:
- Unset entries in `tokens` were `null`, but Go's zero value is `""`. The convention also pushed the fix onto later readers. -> `buildTokens` now fills the array with `""` first. The array rule now says unset elements get the element type's zero value.
- `tokens` was `static final`, but the "Package vars" rule says non-final. -> Made it non-final to match the rule, which also keeps it consistent with `keywords`.
- The naming rules didn't cover exported consts that aren't already UPPER_CASE, package vars, or unexported funcs, fields and types. -> Added firm rules. All consts go to UPPER_SNAKE, package vars to lowerCamelCase, unexported funcs, methods and fields keep their Go name, and types keep their name.
- The named-type rule only mentioned `int`. -> It now covers any named bool, number or string type, using the matching Java primitive or `String`.
- `Type` as a plain `int` plus a static utility class, the iota `PREV + 1` chains, the `Token` record and its `%v`-style `toString`, the `init` static block throwing `Error`, and the TODO bodies are fine -> left as is. Compile passes, and there are 92 markers (5 + 81 + 6), each once.

Conventions changed: yes. Changed rules: Names (consts, vars, unexported members), Named scalar type, and Package vars (zero-fill of arrays).

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -20,13 +20,13 @@
 - **Java package** = Go package name (`token` → `package token;`), under `src/main/java/<pkg>/`.
 - **Package-level declarations** (consts, vars, funcs, init) go in one `final` class `<Pkg>Package` (e.g. `TokenPackage`) with a private constructor; one file per Go package-level holder, other types get their own file named after the type.
 - **Marker**: `// go: <id>` on the line directly above each declaration (methods, fields, constants, static blocks included).
-- **Names**: exported Go funcs/methods/fields → lowerCamelCase (`LookupIdent` → `lookupIdent`, `String` → `string`, so no clash with `toString`); exported Go consts keep their name if already UPPER_CASE; unexported consts → UPPER_SNAKE (`literal_beg` → `LITERAL_BEG`). Go identifiers that are Java keywords/reserved get a trailing `_`.
+- **Names**: exported Go funcs/methods/fields → lowerCamelCase (`LookupIdent` → `lookupIdent`, `String` → `string`, so no clash with `toString`); all Go consts (exported or not) → UPPER_SNAKE (`literal_beg` → `LITERAL_BEG`, `MaxDepth` → `MAX_DEPTH`; names already UPPER_CASE stay unchanged); package vars → lowerCamelCase; unexported funcs/methods/fields keep their Go name; types keep their name. Go identifiers that are Java keywords/reserved get a trailing `_`.
 - **Visibility**: exported → `public`; unexported → package-private (Go package scope = Java package scope).
-- **Named scalar type** (`type T int`): use the primitive (`int`) everywhere; the Go type becomes a `final` utility class `T` with private constructor, its methods become `public static` methods taking the value as first parameter `(int tok)`. Reason: arbitrary values, arithmetic, zero value 0 and use as slice/map elements stay identical to Go.
+- **Named scalar type** (`type T int`, or any other named bool/number/string type): use the primitive (`int`, `String`, …) everywhere; the Go type becomes a `final` utility class `T` with private constructor, its methods become `public static` methods taking the value as first parameter `(int tok)`. Reason: arbitrary values, arithmetic, zero value 0 and use as slice/map elements stay identical to Go.
 - **iota constants**: `static final int` written as `PREV + 1` chains starting at `0`, so they stay compile-time constants and keep Go's values and order.
 - **Struct** (value type): Java `record` with lowerCamelCase components in field order; gives value equality, hashing (map keys) and copy-by-value. Use a mutable class with explicit copy only if Go code assigns to the struct's fields. The record overrides `toString` to mirror Go's `%v` (`{f1 f2 ...}`, using `T.string` for fields of types with a String method).
 - **Constructor funcs** (`NewX`) → `public static` method `newX` on the package class.
-- **Package vars**: `static` non-final field with the Go zero value (nil map/slice → `null`); literal values filled in directly (via a private static builder when it needs indexed assignment). Go `[...]string{K: v}` → `String[]` sized max-index+1, unset entries `null` (Go: `""`; the translator of readers must treat `null` as `""`).
+- **Package vars**: `static` non-final field with the Go zero value (nil map/slice → `null`); literal values filled in directly (via a private static builder when it needs indexed assignment). Go `[...]string{K: v}` → `String[]` sized max-index+1, unset entries are filled with the element's zero value (`""` for strings, `0`, `false`; reference elements stay `null`), so readers never see `null` where Go has a zero value.
 - **Go `init()`**: private static method `init()` in the package class that throws `new Error("TODO: <pkg>.init")`, invoked from a `static { init(); }` block placed after all field declarations. `Error` (not `RuntimeException`) so Java does not wrap it in `ExceptionInInitializerError` and the message stays exact.
 - **TODO bodies**: `throw new Error("TODO: <id>");` — nothing else in the body.
 - **Return/bool/string**: `bool` → `boolean`, `string` → `String`, `int` → `int`.

```

## ast (266 ids), 2026-12-02T21:06:07+00:00

- **Writer:** PASS after 1 attempt(s), $0.36, 146 s
- **Reviewer:** PASS after 1 attempt(s), $0.33, 75 s

### Writer summary

The `ast` skeleton is written and `./mvnw -B -q compile` passes. There are exactly 266 distinct `go: ast.*` markers, which matches the id count, and `uniq -d` found no duplicates. I did not diff the marker names against the id list itself, and I wrote no tests.

**Files written** (in `translated/src/main/java/`):
- **`ast/`:** 5 interfaces, namely `Node`, `Statement`, `Expression`, package-private `literal` and `Visitor`.
- **`ast/` node classes:** 35 of them, covering `Program`, `Identifier`, `FunctionLiteral`, `HashLiteral` and the rest, and `ExpressionList`.
- **`ast/` function types:** `FieldFilter`, `VisitorFunc` and the package-private `inspector`.
- **`ast/AstPackage.java`:** every package-level function.
- **`go/token/File.java`:** an empty stub for Go's `go/token.File`, which `Program` needs. It has no marker.
- **Bodies:** every body is `throw new Error("TODO: <id>");`. `toString()` just returns `string()`.

**Conventions added to `CONVENTIONS.md`:**
- **Pointer structs:** these become mutable `final` classes with identity equality. The existing "struct → record" rule would give them value equality, which breaks `Contains` and map keys that rely on pointer identity. Struct-value fields start at the Go zero value, such as `new Token(0, "", 0)`.
- **Interfaces:** their methods must be public in Java. That makes `statementNode`, `expressionNode` and `literalNode` public.
- **Names:** a type that clashes with `java.lang` gets a trailing `_`, so `Boolean` becomes `Boolean_` and `Default` becomes `default_`. A blank `_` parameter becomes `ignored`.
- **Collections and results:** slices map to `List`, maps to `Map`, and a named slice with methods extends `ArrayList`. `(T, bool)` becomes `Optional<T>`, and a sole `error` result becomes `void` with an unchecked exception.
- **Function types:** a named func type becomes either a functional interface or a wrapper class.
- **Channels:** `<-chan T` becomes `Iterator<T>`.
- **Stdlib types:** these map to Java equivalents, or to a stub under `go.<path>`.

**Things I'm unsure about:**
- **Channel rule:** `<-chan` as `Iterator` is only a skeleton choice. `WalkEmit` runs a goroutine, so the real version will need a producer thread behind that iterator.
- **`reflect.Value` and `Fprint`/`Print`:** `reflect.Value` is mapped to `Object`, and `Fprint` and `Print` have no real equivalent of Go's `ast.Fprint`.
- **Marker methods:** `expressionNode` and the like are empty in Go. I gave them the `TODO` body anyway, to follow principle 2.
- **Existing conventions:** none of them conflicted with this package.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -30,3 +30,18 @@
 - **Go `init()`**: private static method `init()` in the package class that throws `new Error("TODO: <pkg>.init")`, invoked from a `static { init(); }` block placed after all field declarations. `Error` (not `RuntimeException`) so Java does not wrap it in `ExceptionInInitializerError` and the message stays exact.
 - **TODO bodies**: `throw new Error("TODO: <id>");` — nothing else in the body.
 - **Return/bool/string**: `bool` → `boolean`, `string` → `String`, `int` → `int`.
+
+### Added by package `ast`
+
+- **Pointer structs** (Go uses `*T`, nodes are shared, mutated, compared by identity): `public final class` with public mutable fields in lowerCamelCase (unexported field → package-private), **no** `equals`/`hashCode` (identity, like Go pointer equality and pointer map keys). Reason: records would give value equality and immutability. Fields of struct-value type start at the Go zero value (`new Token(0, "", 0)`), strings `""`, numbers `0`, bool `false`; pointer/interface/slice/map fields stay `null`. Default no-arg constructor only.
+- **`String()` on a type** → `string()`; additionally `toString()` returns `string()` (Go's fmt calls `String`).
+- **Interfaces**: Java `interface`, methods lowerCamelCase; unexported interface → package-private interface; unexported methods that satisfy an interface stay Go-named but must be `public` (Java interface methods are public). Embedded interface → `extends`. Interface methods get no marker (no id); implementing methods do.
+- **Type names clashing with `java.lang`** (`Boolean`, `String`, `Object`, …) get a trailing `_` (`Boolean_`); the marker keeps the Go id. Same trailing `_` for keyword-named fields/params (`Default` → `default_`).
+- **Blank param `_`** → `ignored`.
+- **Slices** → `java.util.List<T>`; nil slice → `null`. **Maps** → `java.util.Map<K,V>`; nil → `null`. Variadic `...T` → `T...`. `interface{}` → `Object`. `[]*T` → `List<T>`.
+- **Named slice type with methods** → `final` class extending `ArrayList<Elem>` implementing the interfaces.
+- **Named func type**: without methods → `@FunctionalInterface` interface with single method `invoke`; with methods → `final` class wrapping the function in field `f` (type from `java.util.function`: `Function`, `Predicate`, …), constructor takes `f`. Anonymous `func(Node) bool` params → `Predicate<Node>`.
+- **Multiple results**: `(T, bool)` comma-ok → `Optional<T>`; sole `error` result → `void`, failure thrown as unchecked exception.
+- **Channels**: receive-only `<-chan T` → `java.util.Iterator<T>` (end of iteration = closed channel; `null` elements allowed).
+- **Go stdlib types** → Java stdlib counterpart when one exists (`io.Writer` → `java.io.Writer`, `*list.List` → `LinkedList`, `reflect.Value` → `Object`); otherwise an empty stub class in Java package `go.<import path with dots>` (`go/token.File` → `go.token.File`), with no marker.
+- **Non-literal empty methods** (marker methods like `expressionNode() {}`) still get the `TODO` body.

```

### Reviewer findings

Compile passes, and there are 358 distinct markers (92 for `token`, 266 for `ast`) with no duplicates.

```
Findings:
- The pointer-struct rule said "Go uses *T", which a later agent would have to guess at when Go uses a struct both ways. -> Made it firm. A struct is a pointer struct if `&T{…}`, `new(T)` or `*T` appears anywhere in the Go source. Otherwise it is a value struct and becomes a record. `Token` stays a record, since the Go source never takes its address. All `ast` nodes stay mutable identity classes.
- The named-func-type rule said "type from java.util.function: Function, Predicate, …", which doesn't say what to do when nothing fits, for example with 3 or more arguments. -> Added the fallback: use a `java.util.function` type when one matches the signature, otherwise a `@FunctionalInterface` with a single `invoke` method.
- The channel rule covered only `<-chan T`. -> Send-only and bidirectional channels now map to `BlockingQueue<T>`.
- The "Non-literal empty methods" heading in the conventions was confusing next to the `literal` interface. -> Renamed it "Empty methods". The rule itself is unchanged.
- Left as is, because it matches the original or follows my earlier rules:
  - Public marker methods (`statementNode` and similar) are forced by Java interfaces.
  - Lowercase type names (`literal`, `inspector`) follow "types keep their name".
  - `ExpressionList` extends `ArrayList`.
  - `VisitorFunc` and `inspector` wrap their function in a field `f`.
  - Zero values for struct-value fields, and `null` for nil pointers, interfaces, slices and maps.
  - Optional for comma-ok results.
  - `void` for a sole error result.
  - The unmarked `go.token.File` stub.
Conventions changed: yes. Changed rules: pointer structs (choice criterion), named func type (fallback), channels (send and bidirectional), and the "Empty methods" heading.
```

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -33,15 +33,15 @@
 
 ### Added by package `ast`
 
-- **Pointer structs** (Go uses `*T`, nodes are shared, mutated, compared by identity): `public final class` with public mutable fields in lowerCamelCase (unexported field → package-private), **no** `equals`/`hashCode` (identity, like Go pointer equality and pointer map keys). Reason: records would give value equality and immutability. Fields of struct-value type start at the Go zero value (`new Token(0, "", 0)`), strings `""`, numbers `0`, bool `false`; pointer/interface/slice/map fields stay `null`. Default no-arg constructor only.
+- **Pointer structs** (rule for choosing: a Go struct is a *pointer struct* if `&T{…}`, `new(T)` or `*T` appears anywhere in the Go source; otherwise it is a value struct and follows the record rule above): `public final class` with public mutable fields in lowerCamelCase (unexported field → package-private), **no** `equals`/`hashCode` (identity, like Go pointer equality and pointer map keys). Reason: records would give value equality and immutability. Fields of struct-value type start at the Go zero value (`new Token(0, "", 0)`), strings `""`, numbers `0`, bool `false`; pointer/interface/slice/map fields stay `null`. Default no-arg constructor only.
 - **`String()` on a type** → `string()`; additionally `toString()` returns `string()` (Go's fmt calls `String`).
 - **Interfaces**: Java `interface`, methods lowerCamelCase; unexported interface → package-private interface; unexported methods that satisfy an interface stay Go-named but must be `public` (Java interface methods are public). Embedded interface → `extends`. Interface methods get no marker (no id); implementing methods do.
 - **Type names clashing with `java.lang`** (`Boolean`, `String`, `Object`, …) get a trailing `_` (`Boolean_`); the marker keeps the Go id. Same trailing `_` for keyword-named fields/params (`Default` → `default_`).
 - **Blank param `_`** → `ignored`.
 - **Slices** → `java.util.List<T>`; nil slice → `null`. **Maps** → `java.util.Map<K,V>`; nil → `null`. Variadic `...T` → `T...`. `interface{}` → `Object`. `[]*T` → `List<T>`.
 - **Named slice type with methods** → `final` class extending `ArrayList<Elem>` implementing the interfaces.
-- **Named func type**: without methods → `@FunctionalInterface` interface with single method `invoke`; with methods → `final` class wrapping the function in field `f` (type from `java.util.function`: `Function`, `Predicate`, …), constructor takes `f`. Anonymous `func(Node) bool` params → `Predicate<Node>`.
+- **Named func type**: without methods → `@FunctionalInterface` interface with single method `invoke`; with methods → `final` class wrapping the function in field `f` (type from `java.util.function`: `Function`, `BiFunction`, `Predicate`, `BiPredicate`, `Supplier`, `Consumer`, … when one matches the signature; otherwise a `@FunctionalInterface` with single method `invoke`), constructor takes `f`. Anonymous `func(Node) bool` params → `Predicate<Node>`.
 - **Multiple results**: `(T, bool)` comma-ok → `Optional<T>`; sole `error` result → `void`, failure thrown as unchecked exception.
-- **Channels**: receive-only `<-chan T` → `java.util.Iterator<T>` (end of iteration = closed channel; `null` elements allowed).
+- **Channels**: receive-only `<-chan T` → `java.util.Iterator<T>` (end of iteration = closed channel; `null` elements allowed); send-only or bidirectional chan T → `java.util.concurrent.BlockingQueue<T>`.
 - **Go stdlib types** → Java stdlib counterpart when one exists (`io.Writer` → `java.io.Writer`, `*list.List` → `LinkedList`, `reflect.Value` → `Object`); otherwise an empty stub class in Java package `go.<import path with dots>` (`go/token.File` → `go.token.File`), with no marker.
-- **Non-literal empty methods** (marker methods like `expressionNode() {}`) still get the `TODO` body.
+- **Empty methods** (marker methods like `expressionNode() {}`) still get the `TODO` body.

```

## lexer (27 ids), 2026-12-02T21:07:42+00:00

- **Writer:** PASS after 1 attempt(s), $0.13, 57 s
- **Reviewer:** PASS after 1 attempt(s), $0.42, 35 s

### Writer summary

The `lexer` skeleton is written and `./mvnw -B -q compile` passes. All 27 ids have a `// go: <id>` marker. I did not run a separate check that each marker appears exactly once.

**Files** (in `translated/src/main/java/lexer/`):
- `LexerPackage.java` holds:
  - the constants `EOF = -1` and `OPERATOR_CHARACTERS`;
  - `lexStartFn`, set to the method reference `LexerPackage::startLexer`;
  - `new_`, `startLexer`, the lex state functions, `commentLexer` and the `isX` helpers.
- `Lexer.java` is a final class with the seven Go fields at their zero values. Its methods are `nextToken`, `hasNext`, `emit`, `next`, `ignore`, `backup`, `peek` and `errorf`.
- `StateFn.java` is a `@FunctionalInterface` with a single method `invoke`.

Every function and method body is `throw new Error("TODO: <id>")`.

**Conventions added** (new "Added by package `lexer`" section in `translated/CONVENTIONS.md`):
- `rune` maps to `int`.
- A Go function named `New` becomes `new_` on the package class.
- A package var holding a function becomes a static field initialised with a method reference.
- Unexported consts are package-private.
- A buffered channel becomes a `BlockingQueue` field that stays `null` until `make` is translated.
- Printf-style variadics become `(String format, Object... args)`.
- A struct-typed field in a pointer struct is initialised inline to its zero value.

**Unsure about:**
- `Lexer` is a mutable class because `&Lexer{}` appears in the source. Its `tokens` field is `null` until `new_` is translated, which matches Go's nil channel.
- `LexStartFn` is a method reference, so nothing runs when the class loads. If you read "plain literal" strictly, you could leave it `null` instead. I kept the reference because a `null` start function would fail silently.
- The existing rules were enough; none conflicted with principles 2–4.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -45,3 +45,14 @@
 - **Channels**: receive-only `<-chan T` → `java.util.Iterator<T>` (end of iteration = closed channel; `null` elements allowed); send-only or bidirectional chan T → `java.util.concurrent.BlockingQueue<T>`.
 - **Go stdlib types** → Java stdlib counterpart when one exists (`io.Writer` → `java.io.Writer`, `*list.List` → `LinkedList`, `reflect.Value` → `Object`); otherwise an empty stub class in Java package `go.<import path with dots>` (`go/token.File` → `go.token.File`), with no marker.
 - **Empty methods** (marker methods like `expressionNode() {}`) still get the `TODO` body.
+
+### Added by package `lexer`
+
+- **`rune`** → `int` (code point; keeps `-1` sentinels like `eof` and arithmetic); `byte` → `byte`. Reason: Java `char` is 16-bit and unsigned.
+- **Go func named like a Java keyword** (`New`): keep the lowerCamel rule and append `_` (`new_`) — it is not `newLexer`, so every package's `New` is uniformly `new_` on its package class.
+- **Package var holding a function** (`var X = f`): static non-final field of the matching functional interface, initialised with a method reference `Pkg::f` (no logic runs).
+- **Unexported consts** → package-private `static final` in the package class.
+- **Buffered `chan T`** (bidirectional) → `BlockingQueue<T>` field, `null` until `make` is translated (Go nil channel); `make(chan T, n)` → `new ArrayBlockingQueue<>(n)` (capacity 0 → `SynchronousQueue`).
+- **Struct-typed unexported field with a zero value** in a pointer struct: initialised inline (e.g. `new Token(0, "", 0)`).
+- **Named func type without methods** whose param is a pointer struct: `@FunctionalInterface` with `invoke` (as in the `ast` rule), public if exported.
+- **Printf-style funcs** (`errorf(format, args ...interface{})`) → `(String format, Object... args)`.

```

### Reviewer findings

Compile passes, and all 27 `lexer` markers appear exactly once.

```
Findings:
- Nothing in the conventions said how Go strings and byte offsets map to Java. The lexer slices `input[start:pos]`, decodes runes and stores positions in tokens, so a later agent would have had to guess. -> Added a firm rule. `string` is always `String`. `len`, slicing and positions count UTF-16 chars rather than UTF-8 bytes. `utf8.DecodeRuneInString` becomes `codePointAt`, with width `Character.charCount`. This is a documented deviation from Go for non-ASCII input.
- Three of the writer's rules repeated rules that already existed or were too narrow to reuse. These were "unexported consts are package-private" (already in Visibility), "struct-typed field with a zero value" (already in the ast pointer-struct rule), and "named func type whose param is a pointer struct" (already in the ast func-type rule). -> Removed them.
- The channel rule said "Buffered chan", which left unbuffered channels unclear and overlapped my earlier channel rule. -> Merged it into one rule. `chan T` maps to `BlockingQueue`, the receive-only form follows the ast rule, and the field stays `null` until `make` is translated.
- Left as is: `Lexer` as a mutable class (`&Lexer{}` appears in the source), the `rune` → `int` rule, `New` → `new_`, `lexStartFn` as a method reference (nothing runs at load time), `StateFn` as a functional interface, and the Printf-style varargs rule.
Conventions changed: yes. Changed rules: removed 3 duplicate or narrow rules, merged the channel rule, and added "Go strings and byte offsets".
```

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -51,8 +51,6 @@
 - **`rune`** → `int` (code point; keeps `-1` sentinels like `eof` and arithmetic); `byte` → `byte`. Reason: Java `char` is 16-bit and unsigned.
 - **Go func named like a Java keyword** (`New`): keep the lowerCamel rule and append `_` (`new_`) — it is not `newLexer`, so every package's `New` is uniformly `new_` on its package class.
 - **Package var holding a function** (`var X = f`): static non-final field of the matching functional interface, initialised with a method reference `Pkg::f` (no logic runs).
-- **Unexported consts** → package-private `static final` in the package class.
-- **Buffered `chan T`** (bidirectional) → `BlockingQueue<T>` field, `null` until `make` is translated (Go nil channel); `make(chan T, n)` → `new ArrayBlockingQueue<>(n)` (capacity 0 → `SynchronousQueue`).
-- **Struct-typed unexported field with a zero value** in a pointer struct: initialised inline (e.g. `new Token(0, "", 0)`).
-- **Named func type without methods** whose param is a pointer struct: `@FunctionalInterface` with `invoke` (as in the `ast` rule), public if exported.
+- **Channel `chan T`** (see ast rule for the receive-only form; send-only or bidirectional → `BlockingQueue<T>`) as a field: `null` until `make` is translated (Go nil channel); `make(chan T, n)` → `new ArrayBlockingQueue<>(n)` (capacity 0 → `SynchronousQueue`).
 - **Printf-style funcs** (`errorf(format, args ...interface{})`) → `(String format, Object... args)`.
+- **Go strings and byte offsets**: `string` is always `String`. `len(s)`, `s[i:j]`, indices and positions derived from them (e.g. token `Pos`) count UTF-16 chars, not UTF-8 bytes; decoding a rune (`utf8.DecodeRuneInString`) → `s.codePointAt(i)` with width `Character.charCount(cp)`. This is the one accepted deviation from Go for non-ASCII input; do not invent per-case byte handling.

```

## parser (120 ids), 2026-12-02T21:11:04+00:00

- **Writer:** PASS after 1 attempt(s), $0.30, 111 s
- **Reviewer:** PASS after 1 attempt(s), $0.55, 89 s

### Writer summary

The `parser` skeleton is written. `./mvnw -B -q compile` succeeds, and all 120 ids appear exactly once as `// go: <id>` markers.

**Files** (all under `translated/src/main/java/`):
- `parser/ParserPackage.java` holds the package-level declarations. These are the two blank vars, `newErrors`, `isEOFError`, `isEOFInsteadOfNewlineError`, `readSource`, the Mode flags, `parseModes`, `parseFile`, `parseExprFrom`, `parseExpr`, the `PREC_*` constants, `precedences`, `tokensNotPossibleInCallArgs`, `defaultExpressionTerminators`, `integerLiteralReplacer`, `trace`, `un` and `precedenceForToken`.
- `parser/parser.java` holds the parser struct as a mutable class, with all its methods as TODO stubs.
- `parser/Errors.java`, `parser/unexpectedTokenError.java`, `parser/tokens.java`, `parser/Mode.java`, `parser/prefixParseFn.java` and `parser/infixParseFn.java` hold the remaining types.
- `go/token/FileSet.java` and `go/token/Position.java` are new stubs, with no markers.

**Conventions added** to `CONVENTIONS.md` under "Added by package `parser`":
- Blank `_` package vars and consts become fields named `_blank<line>`. The `iota` chain starts from the blank const.
- `error` as a value becomes `Throwable`. Error types extend `RuntimeException` and have an `error()` method.
- `(T, error)` results become `T`, with failures thrown. `(A, B, bool)` becomes `Optional<Map.Entry<A, B>>`.
- Unsigned ints map to signed ones.
- `gotoken.Pos` becomes `int`.
- Third-party packages get no stub unless a signature needs the type.
- Literal package maps and lists become immutable.
- Unexported types with exported methods have public methods.

**Unsure about:**
- **`integerLiteralReplacer`:** I made it a `null` `UnaryOperator<String>`. Its original value is a `strings.NewReplacer` call, which needs logic, so the translation step will have to fill it in.
- **`unexpectedTokenError.Pos`:** I gave it the stub `go.token.Position`. The real behaviour (`IsValid`, `String`) will have to be added to that stub later.
- **`precedences` and `parseModes`:** I made both immutable literals. Neither is mutated in the Go source.

I didn't run anything beyond the compile check.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -54,3 +54,16 @@
 - **Channel `chan T`** (see ast rule for the receive-only form; send-only or bidirectional → `BlockingQueue<T>`) as a field: `null` until `make` is translated (Go nil channel); `make(chan T, n)` → `new ArrayBlockingQueue<>(n)` (capacity 0 → `SynchronousQueue`).
 - **Printf-style funcs** (`errorf(format, args ...interface{})`) → `(String format, Object... args)`.
 - **Go strings and byte offsets**: `string` is always `String`. `len(s)`, `s[i:j]`, indices and positions derived from them (e.g. token `Pos`) count UTF-16 chars, not UTF-8 bytes; decoding a rune (`utf8.DecodeRuneInString`) → `s.codePointAt(i)` with width `Character.charCount(cp)`. This is the one accepted deviation from Go for non-ASCII input; do not invent per-case byte handling.
+
+### Added by package `parser`
+
+- **Blank `_` package var/const**: private static field `_blank<line>` (Go source line), zero value (`null`/`0`); for `_ int = iota` it is `0` and starts the `PREV + 1` chain. Reason: Java has no blank identifier, the marker needs a field.
+- **`error` as a value** (field, param, slice element, variadic) → `Throwable`; **a type implementing `error`** → `final class … extends RuntimeException` with `error()` method (Go `Error`) and `toString()` returning `error()`. Reason: unchecked, identity semantics like Go error pointers.
+- **`(T, error)` results** → `T`; failure thrown as unchecked exception (extends the ast rule for sole `error`). **`(A, B, bool)`** → `Optional<Map.Entry<A, B>>`.
+- **Unsigned ints** (`uint`, `uint32`) → signed `int` (`uint64` → `long`); the named type still becomes a utility class (`Mode`), flag consts `1 << iota` → `1 << 0`, `1 << 1`, … . Reason: same width, no unsigned type in Java.
+- **`go/token.Pos`** → `int`; `go/token.Position`, `FileSet`, `File` → stub classes in `go.token`.
+- **Third-party packages** (`github.com/pkg/errors`): no stub unless a signature needs the type; calls are inside TODO bodies.
+- **Go `[]byte`** → `byte[]`; `src interface{}` → `Object`.
+- **Literal package maps/slices** → immutable `Map.of`/`Map.ofEntries`/`List.of` (never mutated in the Go source); otherwise a mutable field with a TODO builder.
+- **Unexported type with exported methods** (`parser.ParseProgram`) → type package-private, methods `public`, lowerCamelCase (`parseProgram`, `errors()`).
+- **Package vars of unknown func/regexp type** (`strings.NewReplacer`) → `null` of the closest functional type (`UnaryOperator<String>`).

```

### Reviewer findings

Compile passes, and all 120 `parser` markers appear exactly once.

```
Findings:
- `integerLiteralReplacer` (`strings.NewReplacer(...)`) runs code when the package loads. The skeleton left it `null`, so that code silently did nothing and a later use would have failed with an NPE instead of a TODO. -> It now initialises through a private `buildIntegerLiteralReplacer()` that throws `Error("TODO: parser.integerLiteralReplacer")`. Loading `ParserPackage` fails loudly, the same way `token.init` does.
- The writer's rule "package vars of unknown func/regexp type → null" encoded exactly that silent gap. -> Replaced it with a firm rule. A package var whose initializer runs logic gets a `build<VarName>()` method that throws its TODO.
- The conventions said nothing about Go map reads on a missing key, which return the zero value. `precedences[t]` is such a read, and a Java `Map` would return `null` and NPE on unboxing. -> Added a rule that `m[k]` is translated with `getOrDefault(k, zero)`.
- Left as is, because they match the original or follow my earlier rules:
  - The blank `var _ error = &X{}` fields stay `null`. They are compile-time assertions with no runtime effect.
  - The iota chain starting at `_blank17`.
  - The `Mode` utility class with `int` flags.
  - `tokens` as an `ArrayList` subclass.
  - Error types as `RuntimeException` with `error()` and `toString()`.
  - Empty stubs for `go.token.FileSet` and `Position`.
  - Immutable literal maps and lists, since the Go source never mutates them.
  - The parser struct as a pointer-struct class.
Conventions changed: yes. Changed rules: package vars that run logic (replaced the "unknown func/regexp type → null" rule) and a new rule for map index with a missing key.
```

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -66,4 +66,5 @@
 - **Go `[]byte`** → `byte[]`; `src interface{}` → `Object`.
 - **Literal package maps/slices** → immutable `Map.of`/`Map.ofEntries`/`List.of` (never mutated in the Go source); otherwise a mutable field with a TODO builder.
 - **Unexported type with exported methods** (`parser.ParseProgram`) → type package-private, methods `public`, lowerCamelCase (`parseProgram`, `errors()`).
-- **Package vars of unknown func/regexp type** (`strings.NewReplacer`) → `null` of the closest functional type (`UnaryOperator<String>`).
+- **Package var whose initializer runs logic** (a function/method call such as `strings.NewReplacer(...)`, `make` with computed size, …; not a literal): the field is initialised by a private static method `build<VarName>()` whose body is `throw new Error("TODO: <id>")`, so loading the package class fails loudly (like `init`, as an `Error`). Field type = closest Java type (`UnaryOperator<String>` for a replacer). The var's marker stays on the field.
+- **Map index `m[k]`** on a missing key yields the zero value of the element type in Go: translate as `getOrDefault(k, zero)`, never a bare `get` that can return `null` (and unbox-NPE).

```

## object (447 ids), 2026-12-02T21:20:46+00:00

- **Writer:** PASS after 1 attempt(s), $1.30, 496 s
- **Reviewer:** PASS after 1 attempt(s), $0.77, 81 s

### Writer summary

The `object` skeleton is in `translated/src/main/java/object/` (about 65 files), and `./mvnw -B -q compile` passes. All 447 ids appear exactly once as `// go: <id>` markers. I checked this against the id set I rebuilt from the Go source with `go/ast`, and found no duplicate markers.

Loading `ObjectPackage` fails with `Error: TODO: object.arrayMethods`, which is the first package var that needs logic. I confirmed this with a small test class outside `translated/`.

**Files**
- `ObjectPackage.java` holds all consts, vars, funcs and the 16 `init`s.
- Every other type has its own file: interfaces, pointer-struct classes, the `hashKey` and `hashPair` records, and the 13 exception classes (`extends RuntimeException implements RubyObject, exception`).
- Small helpers: the `BuilderFunc` and `MethodFunc` functional interfaces, and the `extractBlockFromArgsResult` and `separateDefaultParamsResult` records.
- Every body is `throw new Error("TODO: <id>")`. The exceptions are the package-var initialisers, the one-line forwarders described below, and a few real values: the empty-map vars, `NIL` and `mainObj`.

**Conventions added to `CONVENTIONS.md`**
- Name collisions get a trailing `_`, on the unexported side: keywords (`class_`), exported/unexported pairs (`newClass` vs `newClass_`), and types that differ only in case (`environment_`, `callContext_`, `methodSet_`, `envEntryInfo_`).
- All-caps names such as `TRUE` and `NIL` stay unchanged.
- Several `init`s become `init_<file stem>()`, each with its full id in the TODO message, called from one `static {}` block.
- Package-var fields follow the real Go initialisation order, which I computed with `go/types` `InitOrder`.
- Rules for var initialiser kinds, embedded fields (promoted methods become real one-line forwarders), blank struct fields (omitted), and `error`-embedding interfaces.
- Results that callers read even when `ok` is false use a `<func>Result` record; function types with no `java.util.function` match get named functional interfaces.

**Unsure or deviating**
- **Forwarders:** the forwarders for promoted methods are real code, not TODOs. This follows principle 3, since they decide which interfaces a type satisfies.
- **Existing rules bent:**
  - The parser rule `(A, B, bool)` → `Optional<Entry>` would drop the values Go returns when `ok` is false, so I used the `Result` record instead.
  - The `init` rule's message `TODO: <pkg>.init` doesn't fit several inits per package, so I used the full id.
- **`Optional` can't hold null:** `Optional` for comma-ok results cannot hold a stored `nil`. `EnvStat` also loses the non-nil placeholder Go returns when nothing is found, but `kernelExtend` would crash on it either way.
- **`Clone` overrides `Object.clone`:** `Environment.clone()` overrides `Object.clone()` in the implementing classes. It compiles, but you may prefer a different name.
- **Struct literals:** I treated struct literals with fields (for example `TRUE = &Boolean{Value: true}`) as logic, so they go through `build…()` rather than a plain initialiser.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -68,3 +68,21 @@
 - **Unexported type with exported methods** (`parser.ParseProgram`) → type package-private, methods `public`, lowerCamelCase (`parseProgram`, `errors()`).
 - **Package var whose initializer runs logic** (a function/method call such as `strings.NewReplacer(...)`, `make` with computed size, …; not a literal): the field is initialised by a private static method `build<VarName>()` whose body is `throw new Error("TODO: <id>")`, so loading the package class fails loudly (like `init`, as an `Error`). Field type = closest Java type (`UnaryOperator<String>` for a replacer). The var's marker stays on the field.
 - **Map index `m[k]`** on a missing key yields the zero value of the element type in Go: translate as `getOrDefault(k, zero)`, never a bare `get` that can return `null` (and unbox-NPE).
+
+### Added by package `object`
+
+- **Name collisions get a trailing `_`**, applied to the *unexported* side: (a) Java keyword (`class` → `class_`, method `Class()` → `class_()`, param `class` → `class_`); (b) exported name lowerCamel-ed equals an unexported name in the same scope (`NewClass`→`newClass`, unexported `newClass`→`newClass_`; `Clone`→`clone`, unexported `clone`→`clone_`); (c) two types/files differing only in case (`environment` vs `Environment` → `environment_`, also `callContext_`, `methodSet_`, `envEntryInfo_`; Maven/Windows need case-distinct files). Reason: one mechanical rule, Java overloading is not used to separate Go names. Type clashes with `java.lang` (`String`, `Object`, `Integer`, `Boolean`, `Exception`, `Module`) → `String_`, … as in `ast`.
+- **All-caps identifiers** (`TRUE`, `NIL`) keep their name for vars/funcs too (the lowerCamel rule applies only to mixed-case names).
+- **Several `init()`**: private static method `init_<file stem>()` (`init_basic_object`), body `throw new Error("TODO: <id>")` with the full id (`object.init#object/array.go:16`); the single `static {}` block calls them in Go order (file name order, then source order). Supersedes the `TODO: <pkg>.init` text for such packages.
+- **Package var order = Go initialization order** (dependency-sorted over the whole package, computed with `go/types` `Info.InitOrder`), not source order; fields are declared in that order so Java static init matches. Consts come first.
+- **Var initialiser kinds**: empty map/slice literal → `new HashMap<>()` (mutable; Go maps stay mutable); `&T{}` of a field-less struct → `new T()`; func literal → lambda throwing `TODO: <id>`; anything else (calls, struct literals with fields, populated maps handed to mutating code) → `build<VarName>()` throwing `TODO: <id>`.
+- **Embedded field** (`struct { Environment; … }`): public field named lowerCamel of the type (`environment`, `rubyObject`), and the Java class `implements` the same interfaces Go's method set satisfies. Promoted methods that are not shadowed are real one-line forwarders to the field (no marker, no TODO: they are decided by the frame, and type switches/instanceof depend on them). Shadowed ones are the type's own marked methods.
+- **Blank `_` struct field** (uniqueness padding): omitted; a comment says so. Java objects are always distinct.
+- **Struct choice** continues the `ast` rule; `hashKey`, `hashPair` are value structs → package-private records (`hashKey(String type, long value)`; `uint64` → `long`, printed unsigned).
+- **Go interface embedding `error`**: the Java interface declares `String error()`. Types implementing `error` *and* another interface (exceptions here) `extends RuntimeException implements RubyObject, exception`, `toString()` returns `error()`.
+- **Interface methods with comma-ok** (`Get(k) (v, bool)`) → `Optional<V>` (also `EnvStat`). A `nil` stored value cannot be told from absent — accepted.
+- **Multiple results the caller reads even when `ok` is false, or two plain values** (`extractBlockFromArgs`, `separateDefaultParams`): package-private record `<funcName>Result` with components `v0, v1, …` in order (named Go results keep their names). Reason: Optional would drop the values Go returns on failure.
+- **Anonymous func types without a `java.util.function` match** (variadic, …): package-private `@FunctionalInterface` named by role + `Func` (`BuilderFunc`, `MethodFunc`), single method `invoke`; reuse one interface per distinct signature. Matching ones use `BiFunction` etc.
+- **Go `New` method** (`RubyClass.New`) → `new_` (as the func rule); `Error()` → `error()`; `Class()` → `class_()`.
+- **Dependent-package types** are referenced fully qualified (`ast.Node`, `ast.BlockStatement`, `ast.FunctionParameter`) — `object.FunctionParameter` shares the name with `ast.FunctionParameter`, so no imports of them.
+- **Go `%p` / pointer identity**: pointer structs keep Java identity (`==`, no `equals`/`hashCode`); `value == obj` on interfaces → `==`.

```

### Reviewer findings

Compile passes, and all 447 `object` markers appear exactly once.

```
Findings:
- `TRUE` and `FALSE` (`&Boolean{Value: true}`) were built through a method that threw TODO, but they are plain data. A Java developer would expect them to be real singletons, like the `token.tokens` table, and `kernel`/`boolean` code that compares against them would fail at load for no reason. -> `buildTRUE()` and `buildFALSE()` now construct the objects with `value` set. The "var initialiser kinds" rule now says a struct literal whose field values are all literals or constants is built with real data. Calls, other vars and populated maps still throw TODO.
- Left as is, because they match the original or follow my earlier rules:
  - `Type` as `String` constants, plus the utility-class shell.
  - `MethodVisibility` as `int` with the iota chain.
  - The name-collision rules with a trailing `_` on the unexported side.
  - `init_<file>()` with the full id, which extends my `init` rule.
  - Package vars declared in Go's initialisation order.
  - `hashKey` as a record.
  - Pointer-struct exception classes.
  - Promoted-method forwarders. They are the frame's own decision about which interfaces a type satisfies, so I accept them as the only non-TODO logic.
  - The `<func>Result` record for results the caller reads when `ok` is false. It is compatible with my parser rule, because that rule covers only the pure comma-ok case.
  - `Optional` for comma-ok interface methods, which cannot tell a stored `nil` from absent. This was already accepted, and Go stores `NIL` objects, not Go `nil`.
- `Environment.clone()` overrides `java.lang.Object.clone`. It compiles and keeps the exported-versus-unexported rule consistent (`clone` and `clone_`) -> left as is. Renaming it would force an awkward `clone__`.
Conventions changed: yes. Changed rule: the var initialiser kinds (a struct literal with all-constant fields is built with real data).
```

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -75,7 +75,7 @@
 - **All-caps identifiers** (`TRUE`, `NIL`) keep their name for vars/funcs too (the lowerCamel rule applies only to mixed-case names).
 - **Several `init()`**: private static method `init_<file stem>()` (`init_basic_object`), body `throw new Error("TODO: <id>")` with the full id (`object.init#object/array.go:16`); the single `static {}` block calls them in Go order (file name order, then source order). Supersedes the `TODO: <pkg>.init` text for such packages.
 - **Package var order = Go initialization order** (dependency-sorted over the whole package, computed with `go/types` `Info.InitOrder`), not source order; fields are declared in that order so Java static init matches. Consts come first.
-- **Var initialiser kinds**: empty map/slice literal → `new HashMap<>()` (mutable; Go maps stay mutable); `&T{}` of a field-less struct → `new T()`; func literal → lambda throwing `TODO: <id>`; anything else (calls, struct literals with fields, populated maps handed to mutating code) → `build<VarName>()` throwing `TODO: <id>`.
+- **Var initialiser kinds**: empty map/slice literal → `new HashMap<>()` (mutable; Go maps stay mutable); `&T{}` of a field-less struct → `new T()`; func literal → lambda throwing `TODO: <id>`; struct literal whose field values are all literals/constants (`&Boolean{Value: true}`) → `build<VarName>()` that really constructs it and sets the fields (data, like the `token.tokens` table); anything else (calls, field values that are other vars/calls, populated maps handed to mutating code) → `build<VarName>()` throwing `TODO: <id>`.
 - **Embedded field** (`struct { Environment; … }`): public field named lowerCamel of the type (`environment`, `rubyObject`), and the Java class `implements` the same interfaces Go's method set satisfies. Promoted methods that are not shadowed are real one-line forwarders to the field (no marker, no TODO: they are decided by the frame, and type switches/instanceof depend on them). Shadowed ones are the type's own marked methods.
 - **Blank `_` struct field** (uniqueness padding): omitted; a comment says so. Java objects are always distinct.
 - **Struct choice** continues the `ast` rule; `hashKey`, `hashPair` are value structs → package-private records (`hashKey(String type, long value)`; `uint64` → `long`, printed unsigned).

```

## evaluator (43 ids), 2026-12-02T21:22:50+00:00

- **Writer:** PASS after 1 attempt(s), $0.19, 84 s
- **Reviewer:** PASS after 1 attempt(s), $0.86, 34 s

### Writer summary

The `evaluator` skeleton is written. Maven compiles it cleanly, and all 43 ids appear once as `go: evaluator.*` markers with no duplicates.

**Files** (in `translated/src/main/java/evaluator/`):
- `EvaluatorPackage.java` holds all 22 package-level functions: `eval` and `isError` are public, the rest are package-private. Every body is `throw new Error("TODO: <id>")`.
- `stackError`, `callContext`, `rubyObjects`, `runtime`, `_runtime`, `executionContext` and `frame` each get their own file.

**Choices:**
- `stackError` extends `RuntimeException` and has `error()`, `cause()` and a `toString()` that returns `error()`. This follows the existing rule for error types.
- `callContext` embeds `object.CallContext`, so it has a public field of that type. It forwards `env()` and `receiver()` to the field, and `eval` is a TODO.
- `rubyObjects` extends `ArrayList<object.RubyObject>` and implements `object.RubyObject`.
- `frame` is a record whose `toString()` returns `string()`. `executionContext.frame` starts as `new frame("", new go.token.Position())`, the zero value.
- `addStackFrame` returns `void` and throws on failure. `wrapStack` and `handleException` take and return `Throwable` where Go has `error`.

**Conventions:** I added an "Added by package `evaluator`" section to `CONVENTIONS.md`. It covers `_`-prefixed type names, `String`-method records, embedded interfaces in pointer structs, named slices implementing interfaces, and the public/package-private split for functions.

**Unsure about:**
- The `object.inspectable` interface is package-private but extended by the public `RubyObject`. It compiled when `evaluator` implemented it, so I left it alone.
- I haven't checked the `go.token.Position` stub, which has no value equality. It is fine for now, but later steps may need it to behave like Go's struct.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -86,3 +86,14 @@
 - **Go `New` method** (`RubyClass.New`) → `new_` (as the func rule); `Error()` → `error()`; `Class()` → `class_()`.
 - **Dependent-package types** are referenced fully qualified (`ast.Node`, `ast.BlockStatement`, `ast.FunctionParameter`) — `object.FunctionParameter` shares the name with `ast.FunctionParameter`, so no imports of them.
 - **Go `%p` / pointer identity**: pointer structs keep Java identity (`==`, no `equals`/`hashCode`); `value == obj` on interfaces → `==`.
+
+### Added by package `evaluator`
+
+- **Unexported Go interface/types with underscore-leading names** (`_runtime`) keep the Go name as the Java class name (`_runtime.java`); the interface `runtime` is package-private and its exported `String()` is `string()`.
+- **Value struct with a `String` method** (`frame`): record whose `toString()` returns `string()` (the `String` method wins over the `{f1 f2}` default).
+- **Struct-typed field zero value** (record field in a class): initialise inline with the record's zero (`new frame("", new go.token.Position())`).
+- **Embedded interface in a pointer struct** (`callContext` embeds `object.CallContext`): same as the `object` embedded-field rule — public field named lowerCamel of the type, forwarders for unshadowed methods, class `implements` the interface; the field may share the class's name.
+- **Named slice type implementing an interface** (`rubyObjects`): `final class … extends ArrayList<Elem> implements Iface`; `object.Type` result → `String`, `Class()` → `class_()`.
+- **Methods returning only `error`** (`addStackFrame`) → `void`, failure thrown (as in `ast`).
+- **Package funcs of an exported-API package**: exported → `public static` lowerCamel (`Eval` → `eval`, `IsError` → `isError`); unexported → package-private `static`, all in `EvaluatorPackage`.
+- **Go `error` result `(T, error)` of unexported pointer-struct constructors returning `error`** (`wrapStack`) → `Throwable`.

```

### Reviewer findings

Compile passes, and all 43 `evaluator` markers appear exactly once.

```
Findings:
- The writer's "Added by package `evaluator`" section repeated or narrowed rules that already exist. These were the struct-field zero value, sole-`error` → `void`, named slice implementing an interface, public/package-private function split, and "`(T, error)` of unexported constructors". The last one was also confusing, since `wrapStack` simply follows the `error` → `Throwable` rule. -> Removed them and added a pointer to the earlier rules. I kept three rules: leading-underscore names are kept as is (`_runtime`), a value struct with `String` gets `toString()` → `string()`, and an embedded interface in a pointer struct follows the `object` embedded-field rule.
- Left as is, because they match the original or follow my earlier rules:
  - `stackError` as an error class with `error()`, plus `cause()`.
  - `frame` as a record, and `executionContext.frame` starting at its zero value.
  - `callContext` as a pointer struct with a public embedded field and real forwarders for `env` and `receiver`.
  - `rubyObjects` extending `ArrayList` and implementing `RubyObject`.
  - `Eval` and `IsError` as public static methods on `EvaluatorPackage`.
  - The empty `go.token.Position` stub, which was already accepted. Its value-equality gap only matters once `frame` equality is used, and the evaluator code doesn't compare frames.
Conventions changed: yes. The evaluator section is trimmed to the three non-duplicate rules.
```

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -89,11 +89,7 @@
 
 ### Added by package `evaluator`
 
-- **Unexported Go interface/types with underscore-leading names** (`_runtime`) keep the Go name as the Java class name (`_runtime.java`); the interface `runtime` is package-private and its exported `String()` is `string()`.
+- **Identifiers with a leading underscore** (`_runtime`) are valid Java names and are kept unchanged (only a bare `_` is replaced, see the blank-identifier rules).
 - **Value struct with a `String` method** (`frame`): record whose `toString()` returns `string()` (the `String` method wins over the `{f1 f2}` default).
-- **Struct-typed field zero value** (record field in a class): initialise inline with the record's zero (`new frame("", new go.token.Position())`).
-- **Embedded interface in a pointer struct** (`callContext` embeds `object.CallContext`): same as the `object` embedded-field rule — public field named lowerCamel of the type, forwarders for unshadowed methods, class `implements` the interface; the field may share the class's name.
-- **Named slice type implementing an interface** (`rubyObjects`): `final class … extends ArrayList<Elem> implements Iface`; `object.Type` result → `String`, `Class()` → `class_()`.
-- **Methods returning only `error`** (`addStackFrame`) → `void`, failure thrown (as in `ast`).
-- **Package funcs of an exported-API package**: exported → `public static` lowerCamel (`Eval` → `eval`, `IsError` → `isError`); unexported → package-private `static`, all in `EvaluatorPackage`.
-- **Go `error` result `(T, error)` of unexported pointer-struct constructors returning `error`** (`wrapStack`) → `Throwable`.
+- **Embedded interface in a pointer struct** (`callContext` embeds `object.CallContext`): same as the `object` embedded-field rule; the field may share the class's name.
+- Everything else in this package is covered by the earlier rules (pointer structs, `error` types, named slices implementing interfaces, sole-`error` results → `void`, exported/unexported function visibility).

```

## interpreter (4 ids), 2026-12-02T21:24:04+00:00

- **Writer:** PASS after 1 attempt(s), $0.09, 44 s
- **Reviewer:** PASS after 1 attempt(s), $0.91, 25 s

### Writer summary

I wrote the Java skeleton for the `interpreter` package, and `./mvnw -B -q compile` passes. Each of the 4 ids has its `go:` marker once, and every body throws `TODO: <id>`.

**Files written** (under `translated/src/main/java/interpreter/`):
- `Interpreter.java` is the public interface with `object.RubyObject interpret(String filename, Object input)`. The Go `error` result is thrown as an unchecked exception, as the conventions say.
- `InterpreterPackage.java` has `new_()`, which returns `Interpreter`.
- `interpreter_.java` is a package-private class implementing `Interpreter`. It has an `object.Environment environment` field and a public `interpret` method.

**Conventions added** (in `translated/CONVENTIONS.md`):
- Two rules under "Added by package `interpreter`".
- An unexported type that differs from an exported one only in case gets a trailing `_` (`interpreter_`). This is the existing `object` collision rule, now applied to this case.
- An unexported struct field of interface type keeps its Go name and is package-private. It stays `null` until set.

Nothing was unclear in the existing rules. The `environment` field has no marker because it has no id in the list.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -93,3 +93,8 @@
 - **Value struct with a `String` method** (`frame`): record whose `toString()` returns `string()` (the `String` method wins over the `{f1 f2}` default).
 - **Embedded interface in a pointer struct** (`callContext` embeds `object.CallContext`): same as the `object` embedded-field rule; the field may share the class's name.
 - Everything else in this package is covered by the earlier rules (pointer structs, `error` types, named slices implementing interfaces, sole-`error` results → `void`, exported/unexported function visibility).
+
+### Added by package `interpreter`
+
+- **Unexported type differing from an exported one only in case** (`Interpreter` / `interpreter`): the unexported gets `_` (`interpreter_`), per the `object` collision rule; the file is `interpreter_.java`. Reason: case-distinct file names.
+- **Unexported struct field of interface type** (`environment object.Environment`): package-private field, Go name, `null` until set (Go nil); no marker when the id list has none.

```

### Reviewer findings

Compile passes, and all 4 `interpreter` markers appear exactly once.

```
Findings:
- The new "Added by package `interpreter`" section only repeated earlier rules. The case-only type clash (`interpreter` → `interpreter_`) is already rule (c) of the `object` collision rules. The nil-valued interface field is already covered by the pointer-struct rule. -> Removed the section so the conventions have no duplicates.
- Left as is, because it matches the original or follows my earlier rules:
  - `Interpreter` as a public interface whose method `interpret(String, Object)` returns `RubyObject`, with the Go `error` result thrown as an unchecked exception.
  - `new_()` for Go's `New`.
  - `interpreter_` as a package-private pointer-struct class with the `environment` field left `null`, like Go's nil.
  - No marker on the interface method or the field, since they have no ids.
  - Every body throws `TODO: <id>`.
Conventions changed: yes. Removed the two redundant `interpreter` rules.
```

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -93,8 +93,3 @@
 - **Value struct with a `String` method** (`frame`): record whose `toString()` returns `string()` (the `String` method wins over the `{f1 f2}` default).
 - **Embedded interface in a pointer struct** (`callContext` embeds `object.CallContext`): same as the `object` embedded-field rule; the field may share the class's name.
 - Everything else in this package is covered by the earlier rules (pointer structs, `error` types, named slices implementing interfaces, sole-`error` results → `void`, exported/unexported function visibility).
-
-### Added by package `interpreter`
-
-- **Unexported type differing from an exported one only in case** (`Interpreter` / `interpreter`): the unexported gets `_` (`interpreter_`), per the `object` collision rule; the file is `interpreter_.java`. Reason: case-distinct file names.
-- **Unexported struct field of interface type** (`environment object.Environment`): package-private field, Go name, `null` until set (Go nil); no marker when the id list has none.

```

## . (5 ids), 2026-12-02T21:25:39+00:00

- **Writer:** PASS after 1 attempt(s), $0.09, 56 s
- **Reviewer:** PASS after 1 attempt(s), $0.98, 34 s

### Writer summary

I wrote the skeleton for the root `main` package, and `./mvnw -B -q compile` passes. All five ids have a marker and a body that throws `TODO: <id>`, except the `onelineScripts` field. It starts as an empty `multiString` and has no TODO, because Go's `&onelineScripts` is always valid.

**Files** (under `translated/src/main/java/main/`):
- `multiString.java` holds the `multiString` type and its `String` and `Set` methods.
  - It is a package-private `final class multiString extends ArrayList<String>`, following the existing named-slice rule.
  - `string()` is the Go `String`, and `toString()` returns `string()`.
  - `set(String)` returns `void`, following the sole-`error` rule.
- `MainPackage.java` holds the `onelineScripts` field and `main`.
  - `onelineScripts` is a static `multiString`.
  - `main` is `public static void main(String[] args)`.

**Conventions added:** I appended an "Added by package `main`" section to `CONVENTIONS.md` with four rules.
- `func main()` maps to `public static void main(String[] args)` on `MainPackage`.
- The root Go package is the Java package `main`, and its ids are written `..name`.
- A package var of a named slice type with pointer-receiver methods starts as a non-null empty instance.
- A pointer-receiver mutator on such a type mutates the instance itself.

**Unsure about:**
- **Rule clash:** I found no conflict with the existing rules, but "package vars start at the zero value" clashes with `onelineScripts` needing a real instance. I resolved it with the new non-null rule above.
- **`flag` and `errors` stubs:** I added none, because the `flag` and `pkg/errors` calls only appear inside the TODO `main`. When `main` is translated, it will need a decision on how to handle `flag`.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -93,3 +93,10 @@
 - **Value struct with a `String` method** (`frame`): record whose `toString()` returns `string()` (the `String` method wins over the `{f1 f2}` default).
 - **Embedded interface in a pointer struct** (`callContext` embeds `object.CallContext`): same as the `object` embedded-field rule; the field may share the class's name.
 - Everything else in this package is covered by the earlier rules (pointer structs, `error` types, named slices implementing interfaces, sole-`error` results → `void`, exported/unexported function visibility).
+
+### Added by package `main`
+
+- **`func main()`** → `public static void main(String[] args)` on `MainPackage`; the Go command-line args come from `args` (what `flag.Args()`/`os.Args[1:]` read). Reason: the Java entry point signature.
+- **Go `main` package** is Java package `main`; an id of the root package is written `..name` (marker `// go: ..name`).
+- **Package var of a named slice type with pointer-receiver methods** (`var v multiString`, used as `&v`): non-null empty instance (`new multiString()`) instead of `null`, since Go's `&v` is always valid and `append` on it works. Reason: the pointer `&v` has no Java counterpart, the object itself is the pointer.
+- **Pointer-receiver method `Set(s) error`** on such a slice type mutates the instance itself (`this.add`); sole `error` → `void`.

```

### Reviewer findings

Compile passes, and all 5 root-package markers appear exactly once.

```
Findings:
- The writer's rule for `onelineScripts` was worded for this one case (a package var of a named slice type used as `&v`). It also contradicted the general zero-value rule ("nil slice → null"), and a later agent would have had to guess whether it applies to fields or locals. -> Rewrote it as a firm general rule. The zero value of any named slice type with methods, whether a var, field or local, is a non-null empty instance, because Go methods work on a nil slice and `&v` is always valid. Plain `[]T` stays `null`/`List`. The mutator rule is now general too: a pointer-receiver method on a named slice type mutates the instance itself and returns `void` for a sole `error`.
- Left as is, because they match the original or follow my earlier rules:
  - `multiString` as an `ArrayList<String>` subclass with `string()` and `toString()`.
  - `main` as `public static void main(String[] args)` on `MainPackage`.
  - Root-package ids written as `..name`, with the Java package `main`.
  - `onelineScripts` as a real empty instance, with no TODO because nothing runs.
  - Every body throws `TODO: <id>`.
  - No `flag` or `errors` stubs, since their calls sit inside the TODO `main`.
Conventions changed: yes. Changed rules: zero value of a named slice type with methods, and the pointer-receiver mutator on it. Both were generalised.
```

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -98,5 +98,5 @@
 
 - **`func main()`** → `public static void main(String[] args)` on `MainPackage`; the Go command-line args come from `args` (what `flag.Args()`/`os.Args[1:]` read). Reason: the Java entry point signature.
 - **Go `main` package** is Java package `main`; an id of the root package is written `..name` (marker `// go: ..name`).
-- **Package var of a named slice type with pointer-receiver methods** (`var v multiString`, used as `&v`): non-null empty instance (`new multiString()`) instead of `null`, since Go's `&v` is always valid and `append` on it works. Reason: the pointer `&v` has no Java counterpart, the object itself is the pointer.
-- **Pointer-receiver method `Set(s) error`** on such a slice type mutates the instance itself (`this.add`); sole `error` → `void`.
+- **Zero value of a named slice type with methods** (package var, struct field, local): a non-null empty instance (`new multiString()`), not `null`, because Go methods work on a nil slice and `&v` of such a var is always valid; the instance itself plays the pointer. Plain slices (`[]T`) stay `null`/`List` as before. This is the exception to the "nil slice → `null`" rule.
+- **Pointer-receiver method on a named slice type** (`func (m *multiString) Set`) mutates the instance itself (`this.add(...)`, `this.clear()`); the Java method returns `void` where Go has a sole `error` result.

```

## repl (16 ids), 2026-12-02T21:29:08+00:00

- **Writer:** PASS after 1 attempt(s), $0.13, 83 s
- **Reviewer:** PASS after 1 attempt(s), $1.09, 116 s

### Writer summary

The `repl` skeleton is written and `./mvnw -B -q compile` passes. I didn't run a marker-uniqueness check, but each of the 16 ids has one `// go: <id>` marker. Every body throws `TODO: <id>`.

**Files written** (all in `translated/src/main/java/repl/`):
- `Input.java`
- `Prompt.java`
- `PromptFunc.java`
- `Repl.java`
- `repl_.java`
- `bufferedInterpreter.java`
- `prompt_.java`
- `ReplPackage.java`, which holds `promptTemplate` (`PROMPT_TEMPLATE = "girb:%03d> "`), `new_` and `isEOFError`.

**Conventions added** to `translated/CONVENTIONS.md`, under "Added by package `repl`":
- `io.EOF` is a `java.io.UncheckedIOException` whose cause is an `EOFException`. A Go `(string, error)` reader such as `Input.readline` returns `String` and throws it.
- A named func type with methods that satisfies an interface (`PromptFunc`) implements that interface, and its method is the marked override.
- The unexported types `repl` and `prompt` differ from `Repl` and `Prompt` only by case, so they become `repl_` and `prompt_`. This follows the existing `object` rule.

**Unsure about:**
- The io.EOF rule is new, because the existing conventions don't cover EOF. Returning `null` at end of input would be the other common Java choice. I picked the exception so EOF stays distinct from real errors. Change the rule if you prefer `null`.
- The `repl_` and `bufferedInterpreter` fields named `interpreter` share a name with the Java package `interpreter`. It compiles, because the qualified type `interpreter.Interpreter` is only read as a type name. A later step that writes `interpreter.X` in an expression inside those classes would hit the field instead.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -100,3 +100,9 @@
 - **Go `main` package** is Java package `main`; an id of the root package is written `..name` (marker `// go: ..name`).
 - **Zero value of a named slice type with methods** (package var, struct field, local): a non-null empty instance (`new multiString()`), not `null`, because Go methods work on a nil slice and `&v` of such a var is always valid; the instance itself plays the pointer. Plain slices (`[]T`) stay `null`/`List` as before. This is the exception to the "nil slice → `null`" rule.
 - **Pointer-receiver method on a named slice type** (`func (m *multiString) Set`) mutates the instance itself (`this.add(...)`, `this.clear()`); the Java method returns `void` where Go has a sole `error` result.
+
+### Added by package `repl`
+
+- **`io.EOF`** → `java.io.UncheckedIOException` whose cause is a `java.io.EOFException`; a Go `(string, error)` reader method stays `String` and throws it. Callers compare with `err == io.EOF` by checking that cause. Reason: keeps the unchecked `(T, error)` rule and keeps EOF distinguishable from other errors.
+- **Named func type with methods that satisfies an interface** (`PromptFunc`) → the wrapper class from the `ast` rule additionally `implements` that interface; the method is the marked override.
+- **Unexported type whose name differs from an exported one only by case** (`repl`/`Repl`, `prompt`/`Prompt`) → trailing `_` (`repl_`, `prompt_`), as in the `object` rule (c); methods and fields keep their Go names.

```

### Reviewer findings

Compile passes, and all 16 `repl` markers appear exactly once.

```
Findings:
- The fields named `interpreter` in `repl_` and `bufferedInterpreter` match the Java package `interpreter`. In a method body, `interpreter.InterpreterPackage.new_()` would resolve to the field and fail to compile. The writer noted this but left it to a later step. -> Added a firm rule: project classes from another package are used in bodies only through an `import`, never as a package-qualified expression. Qualified names in type positions are fine, so the current skeleton is unchanged.
- `PromptFunc.f` was package-private, but `ast.VisitorFunc.f` was `public`, so the same wrapper-class rule produced different visibility. -> Made `VisitorFunc.f` package-private. The field comes from the wrapper rule and is not part of the Go API, and nothing outside `ast` uses it.
- The repl section's third rule (`repl` → `repl_`, `prompt` → `prompt_`) only repeated `object` rule (c) for names that differ only by case. -> Removed it.
- Left as is, because they match the original or follow my earlier rules:
  - `io.EOF` as an `UncheckedIOException` caused by an `EOFException`. It follows the "(T, error) → T, thrown" rule and keeps EOF distinct from other errors. `null` would hide the difference.
  - `PromptFunc` as a wrapper class that implements `Prompt`.
  - `Repl.start()` as `void`.
  - `PROMPT_TEMPLATE`, where Go's `%03d` works unchanged in `String.format`.
  - `new_` for Go's `New`.
Conventions changed: yes. Changed rules: a new cross-package access rule, and the duplicate case-collision rule removed. `ast.VisitorFunc.f` was also made package-private to match.
```

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -105,4 +105,4 @@
 
 - **`io.EOF`** → `java.io.UncheckedIOException` whose cause is a `java.io.EOFException`; a Go `(string, error)` reader method stays `String` and throws it. Callers compare with `err == io.EOF` by checking that cause. Reason: keeps the unchecked `(T, error)` rule and keeps EOF distinguishable from other errors.
 - **Named func type with methods that satisfies an interface** (`PromptFunc`) → the wrapper class from the `ast` rule additionally `implements` that interface; the method is the marked override.
-- **Unexported type whose name differs from an exported one only by case** (`repl`/`Repl`, `prompt`/`Prompt`) → trailing `_` (`repl_`, `prompt_`), as in the `object` rule (c); methods and fields keep their Go names.
+- **Cross-package access in code**: a project class from another Java package is referenced in method bodies only through an `import` of the class (`import interpreter.InterpreterPackage;` then `InterpreterPackage.new_()`), never as a package-qualified expression (`interpreter.InterpreterPackage.new_()`). Reason: a field, parameter or local named like a Go package (`interpreter`, `object`, `token`) obscures the package name in Java expressions. Qualified names in type positions (field/parameter types) are fine.

```

## cmd/girb (10 ids), 2026-12-02T21:31:41+00:00

- **Writer:** PASS after 1 attempt(s), $0.13, 83 s
- **Reviewer:** PASS after 1 attempt(s), $1.18, 63 s

### Writer summary

The skeleton for `cmd/girb` is written, and `./mvnw -B -q compile` passes. I didn't run a marker check for the 10 ids. Each declaration carries its `// go: cmd/girb.<name>` marker once.

**Files written** (under `translated/src/main/java/`):
- `cmd/girb/GirbPackage.java` holds `noecho` and `noprompt` as `static boolean = false`, plus `main(String[] args)`, `startRepl()` and `discardPrompt(String ignored)`. The functions throw `Error("TODO: cmd/girb.<name>")`.
- `cmd/girb/ignoreInterrupt.java` is a class that extends `java.io.Writer` and implements `repl.Input` and `repl.Prompt`.
  - It has an `instance` field for the embedded `*readline.Instance`.
  - `Readline` becomes `readline()`, which throws a TODO error.
  - `setPrompt`, `write`, `flush` and `close` are forwarders to the `instance` field, with no markers.
- `cmd/girb/rawMode.java` is a pointer struct with `stdinFd` and `state`, and its `enter()` and `exit()` methods throw TODO errors. Both are `void`, because the Go versions return only an `error`.
- `go/github/com/goruby/readline/Instance.java` and `State.java` are stubs for the third-party readline library. The stub `Instance` methods throw `Error("TODO: stub …")`.

**Conventions added** to `CONVENTIONS.md`, under "Added by package `cmd/girb`":
- A nested Go package gets a Java package from its import path (`cmd.girb`).
- An embedded pointer to a stub type uses an `instance` field and one-line forwarders.
- Third-party stubs go under `go.<import path with dots>`.
- Method values need no frame rule.
- Unexported methods with a sole `error` result return `void`.

**Unsure about:**
- The existing "`main` package → Java package `main`" rule would have put this package in the same Java package as the root package's `MainPackage`. I used `cmd.girb` with class `GirbPackage` instead, and I recorded that as a new rule.
- `ignoreInterrupt` extends `java.io.Writer` so it can be passed as the `io.Writer` output. That is a judgment call, and a later step may want a different shape.

### CONVENTIONS.md changes by the writer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -106,3 +106,11 @@
 - **`io.EOF`** → `java.io.UncheckedIOException` whose cause is a `java.io.EOFException`; a Go `(string, error)` reader method stays `String` and throws it. Callers compare with `err == io.EOF` by checking that cause. Reason: keeps the unchecked `(T, error)` rule and keeps EOF distinguishable from other errors.
 - **Named func type with methods that satisfies an interface** (`PromptFunc`) → the wrapper class from the `ast` rule additionally `implements` that interface; the method is the marked override.
 - **Cross-package access in code**: a project class from another Java package is referenced in method bodies only through an `import` of the class (`import interpreter.InterpreterPackage;` then `InterpreterPackage.new_()`), never as a package-qualified expression (`interpreter.InterpreterPackage.new_()`). Reason: a field, parameter or local named like a Go package (`interpreter`, `object`, `token`) obscures the package name in Java expressions. Qualified names in type positions (field/parameter types) are fine.
+
+### Added by package `cmd/girb`
+
+- **Java package for a nested Go package** = import path with `/` → `.` (`cmd/girb` → `package cmd.girb;`, class `GirbPackage`). Reason: a second Go `main` package would clash with the root package's Java package `main`. Markers keep the full id (`// go: cmd/girb.main`).
+- **Embedded pointer to a stub type** (`*readline.Instance`): field `instance` as in the `object` embedded rule; the class `implements` the Java interfaces matching its Go method set, and if it is used as `io.Writer` it `extends java.io.Writer`. Promoted methods are one-line forwarders to the field (no marker).
+- **Third-party stubs** (`github.com/goruby/readline`): classes in `go.<import path with dots>` (`go.github.com.goruby.readline.Instance`) with only the methods the frame's forwarders need; their bodies throw `new Error("TODO: stub <Type>.<Method>")`, no marker.
+- **Method values** (`rm.enter` stored as func) need no frame rule: the Java method is a normal instance method, referenced as `rm::enter` later.
+- **Sole-`error` result on unexported methods** → `void` (same as exported).

```

### Reviewer findings

Compile passes, and all 10 `cmd/girb` markers appear exactly once.

```
Findings:
- The rules for the Java package of a Go package contradicted each other. "Go `main` package is Java package `main`" would put `cmd/girb` (also a Go `main` package) into the same Java package as the root `MainPackage`. The writer patched this with a separate "nested package" rule. -> Replaced both with one firm rule. The Java package is the path relative to the module root with `/` turned into `.` (`token` → `token`, `cmd/girb` → `cmd.girb`). The root package is `main`. The class is named after the last path element, and markers keep each id's own spelling.
- The embedded `*readline.Instance` is an exported Go field (`Instance`), but its Java field `instance` was package-private. My `object` embedded-field rule makes it public. -> Made it public.
- The writer's rules for "method values" and "sole-error on unexported methods" are not rules. The first says nothing is needed, and the second repeats the `ast` rule. The embedded-pointer rule repeated my `object` rule. -> Removed all three. I kept the third-party stub rule, and added a short firm rule for a type used as `io.Writer`: it extends `java.io.Writer`, with forwarders or TODO bodies.
- Left as is, because it matches the original or follows my earlier rules:
  - `noecho` and `noprompt` as static booleans (zero value `false`).
  - `startRepl` returning `int`, and `main` as `public static void main`.
  - `discardPrompt(String ignored)`, using the blank-parameter rule.
  - `rawMode` as a pointer-struct class with `stdinFd` and `state`, with TODO methods that return `void` for a sole `error`.
  - The unmarked `readline` stubs.
  - `ignoreInterrupt`'s real forwarders to `instance`, which decide the interfaces it satisfies.
Conventions changed: yes. Changed rules: the Java package of a Go package (unified), plus the `cmd/girb` section trimmed to the stub rule and a new `io.Writer` rule.
```

### CONVENTIONS.md changes by the reviewer

```diff
--- CONVENTIONS.md before
+++ CONVENTIONS.md after
@@ -97,7 +97,7 @@
 ### Added by package `main`
 
 - **`func main()`** → `public static void main(String[] args)` on `MainPackage`; the Go command-line args come from `args` (what `flag.Args()`/`os.Args[1:]` read). Reason: the Java entry point signature.
-- **Go `main` package** is Java package `main`; an id of the root package is written `..name` (marker `// go: ..name`).
+- **Java package of a Go package** = its path relative to the module root with `/` → `.` (`token` → `token`, `cmd/girb` → `cmd.girb`, class `GirbPackage` named after the last path element); the root Go `main` package is Java package `main`. Marker ids keep the id's own spelling (`// go: ..name` for the root package, `// go: cmd/girb.main` for nested ones).
 - **Zero value of a named slice type with methods** (package var, struct field, local): a non-null empty instance (`new multiString()`), not `null`, because Go methods work on a nil slice and `&v` of such a var is always valid; the instance itself plays the pointer. Plain slices (`[]T`) stay `null`/`List` as before. This is the exception to the "nil slice → `null`" rule.
 - **Pointer-receiver method on a named slice type** (`func (m *multiString) Set`) mutates the instance itself (`this.add(...)`, `this.clear()`); the Java method returns `void` where Go has a sole `error` result.
 
@@ -109,8 +109,5 @@
 
 ### Added by package `cmd/girb`
 
-- **Java package for a nested Go package** = import path with `/` → `.` (`cmd/girb` → `package cmd.girb;`, class `GirbPackage`). Reason: a second Go `main` package would clash with the root package's Java package `main`. Markers keep the full id (`// go: cmd/girb.main`).
-- **Embedded pointer to a stub type** (`*readline.Instance`): field `instance` as in the `object` embedded rule; the class `implements` the Java interfaces matching its Go method set, and if it is used as `io.Writer` it `extends java.io.Writer`. Promoted methods are one-line forwarders to the field (no marker).
 - **Third-party stubs** (`github.com/goruby/readline`): classes in `go.<import path with dots>` (`go.github.com.goruby.readline.Instance`) with only the methods the frame's forwarders need; their bodies throw `new Error("TODO: stub <Type>.<Method>")`, no marker.
-- **Method values** (`rm.enter` stored as func) need no frame rule: the Java method is a normal instance method, referenced as `rm::enter` later.
-- **Sole-`error` result on unexported methods** → `void` (same as exported).
+- **A type used as `io.Writer`** (here via an embedded writer) `extends java.io.Writer` and implements `write(char[], int, int)`, `flush()`, `close()` (forwarders when promoted from an embedded field, otherwise TODO bodies).

```
