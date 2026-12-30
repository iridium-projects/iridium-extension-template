# Codegen & SPI Reference

Quick reference for authoring Iridium annotation processors and contributors in
an extension (`io.iridium4j.codegen`).

## Annotations

### `@ServiceProvider` (`io.iridium4j.codegen.ServiceProvider`)

Generates `META-INF/services/<contract>` and (for processors)
`META-INF/gradle/incremental.annotation.processors`. Do **not** use `@Service`
(deprecated/removed name from older docs).

| Member | Default | Purpose |
| --- | --- | --- |
| `value()` | `{}` | Explicit service contracts. When empty, infers interfaces/superclasses (stopping at `Object` and `Processor`) and adds `javax.annotation.processing.Processor` for processors. |
| `before()` | `{}` | Ordering hint read by `BeanProcessor` for `BeanContributor`s. |
| `after()` | `{}` | Ordering hint read by `BeanProcessor` for `BeanContributor`s. |
| `isolating()` | `false` | `true` -> `ISOLATING`, `false` -> `AGGREGATING` incremental metadata. |

`ServiceProcessor` skips classes starting with `io.iridium4j.codegen.`.

### `@Register` (`io.iridium4j.codegen.Register`)

Meta-annotation (`RetentionPolicy.RUNTIME`) on stereotype annotations:
- `value()` (default `""`): explicit bean name (targetable via `@AliasFor`).
- `suffix()` (default `""`): appends suffix to constructed type name (`new <Type><suffix>()`).
- `inherited()` (default `false`): when `true`, concrete classes implementing an annotated interface or extending an annotated superclass are auto-registered.
- `generatedSubpackage()` (default `""`): optional subpackage for generated suffix implementations.

### `@AliasFor` (`io.iridium4j.codegen.AliasFor`)

Declares same-annotation or composed meta-annotation attribute forwarding (`annotation()`, `attribute()`, `value()`), resolved transparently by `MergedAnnotations`.

### `@Generated` (`io.iridium4j.codegen.Generated`)

Applied automatically by `SourceWriter.generatedClass(...)` / `SourceWriter.writeJava(processing, ...)`. Omits `date` by default for deterministic build caching (pass `-Airidium.codegen.timestamps=true` to emit timestamps). Causes `InternalUsageProcessor` to skip generated files.

## Processor & Contributor SPIs

- **`AggregatingProcessor`** (`io.iridium4j.codegen.AggregatingProcessor`): multi-round base with `collect(Processing)`, `write(Processing)`, `markProcessed(...)`, `addOrigin(...)`, and `originsArray()`.
- **`IsolatingTypeProcessor`** (`io.iridium4j.codegen.IsolatingTypeProcessor`): per-type base overriding `triggerAnnotation()`, optional `supportedKinds()`, and `processType(Processing, TypeElement, MergedAnnotation)`.
- **`Processor`** (`io.iridium4j.codegen.Processor`): extends `AbstractProcessor`, exposes `elements`, `types`, `filer`, `messager`, `options`, and cached `injection` (`InjectionModel`). `process(...)` is `final` and always returns `false`.
- **`Processing`**: record of `(types, elements, messager, filer, round, options, injection)` with `option(name)` for reading `-Akey=value` compiler options (`-Airidium.codegen.scope`, `-Airidium.codegen.module`, `-Airidium.codegen.timestamps`).
- **`ApplicationLifecycle`** (`io.iridium4j.core.lifecycle`): optional
  `priority()` (default `0`), `start()`, `stop()`, `reload()`, `keepAlive()`
  (default `false`). Register via `@ServiceProvider` or as a `BeanPool` bean
  (bean pool takes precedence for the same concrete class). Started/reloaded in
  ascending priority order and stopped in reverse order.
- **`BeanContributor`**: `void contribute(BeanRegistration)` — discovered via
  `ServiceLoader`. Use `@ServiceProvider(before = BeanContributor.class)` to run
  before ordinary `@Register` beans.
- **`BeanRegistration`**:
  - `types(ann, kind)` / `methods(ann)` / `beanName(type)`
  - `claim(el, name)` / `claimed(name)` / `error(el, msg)`
  - `register(origin, name, type, factory)` / `registerClaimed(...)` /
    `register(type)` — emits lazy `pool.register(name, Type.class, () -> factory)`
    (which rejects duplicate bean names at runtime) and records bean-graph
    metadata (prefer over raw `put(name, expr)`).
  - `registerSynthetic(origin, name, type, factory)` (`Class<?>` or `TypeRef`) —
    claims `name`, emits lazy `pool.registerIfAbsent(name, Type.class, () -> factory)`
    so multiple compiled modules can emit the same synthetic framework bean
    safely without runtime collisions, and records kind `"synthetic"` in bean
    graph metadata.
  - `args(executable)` — runs `ArgumentBinder`s first, then maps `List<T>` ->
    `pool.all(T.class)`, `Optional<T>` -> `pool.find(T.class)`, else
    `pool.get(T.class)`.
  - `construct(type)` / `resolveConstructor(type)` / `findConstructor(type)` —
    selects target constructor through `ConstructorResolver` providers (sole
    constructor or `@Inject` constructor when multiple exist).
  - `requireOwner(method, annotationName)` — ensures enclosing type is registered.
  - `onReady(expr)` — registers post-initialization hook.
  - `nest(configure)` / `pool()`
- **`ConstructorResolver`**: `Optional<Resolution> resolve(TypeElement)`
- **`ArgumentBinder`**: `Optional<Expr> bind(VariableElement, Processing)`
- **`BeanGenerationListener`**: `void onGenerated(BeanGenerationContext)`

### `BeanPool` Duplicate Rejection (`io.iridium4j.core.bean.BeanPool`)

- `pool.register(name, type, factory)` throws `IllegalStateException` if any
  bean is already registered under `name` (except in inspection mode via
  `BeanPool.inspect(classLoader)`).
- `pool.registerIfAbsent(name, type, factory)` is a no-op when the exact same
  `Class` is already registered under `name`, and throws `IllegalStateException`
  when a different `Class` occupies `name`.
- `pool.putBuiltIn(name, instance)` rejects an existing user bean whose type is
  incompatible with the built-in instance.

## Source Generation Helpers

- **`SourceWriter`** (`codegen.write`): `generatedClass`, `nested`, `writeJava(processing, pkg, name, author, configure, origins...)`, `writeRecord(...)`, `writeInterface(...)`, `writeService(filer, service, implFqcn, origins...)`
- **`Registrar`** (`codegen.write`): `of(...)`, `pool()`, `secondParameter()`, `register(...)`, `registerDefault(...)`, `registerConditional(...)`, `registerIfAbsent(...)`, `put(...)`, `onReady(...)`, `line(Expr)`, `add(Stmt)`, `nest(...)`, `empty()`, `write(processing, pkg, origins...)`
- **`Body`** (`codegen.write`): `add(...)`, `nest(...)`, `statements()`, `nested()`
- **`Blocks`** (`codegen.code`): `expr`, `ret`, `declare`, `declareVar`, `assign`, `ifThen`, `tryCatch`, `block`, `addAll`
- **`Exprs`** (`codegen.code`): `name`, `param`, `lit`, `template(format, args...)` (`$$`, `$T`, `$S`, `$N`, `$L`), `classLit`, `invokeStatic`, `invoke`, `new_`, `concat`, `lambda`, `methodRef`, `select`, `staticField`
- **`Literals` & `Reifiable`** (`codegen.code`): `Literals.reify(Object)` emits Forgery expressions for primitives, strings, enums, classes, collections, `Optional`, and compile-time `Reifiable` adapters (`Expr toExpr()`).
- **`MergedAnnotations` & `MergedAnnotation`** (`codegen.model`): `from(processing, element[, SearchStrategy])`, `isPresent`, `get`, `all`, `allWithMeta`, `metaSource()`, `string`/`strings`, `integer`/`bool`, `enumValue`, `typeMirrors`, `nested`/`nestedList`.
- **`Types`** (`codegen.code`): `of(...)`, `raw(...)`, `parameterized(...)`, `list(...)`, `optional(...)`, `wildcardExtends(...)`
- **`Names`** (`codegen.code`): unique counter-suffixed identifiers
- **`Elements`** (`codegen.model`): `CODEGEN_SCOPE_OPTION`, `CODEGEN_MODULE_OPTION`, `CODEGEN_TIMESTAMPS_OPTION`, `includeTimestamps`, `rootPackage()`, `packageOf`, `generatedPackage`, `generatedPackageForType`, `generatedNamePrefix`, `allTypes`, `typesWithAnnotation`, `decapitalize`, `rootTypes`, `annotatedTypes`, `annotatedMethods`, `constructors`, `constructor`
- **`Mirrors`** (`codegen.model`): cycle-safe transitive `meta`, `inheritedMeta`, `withMeta`, `hasMeta`, `of`, `all`, `qualified`, `member`, `memberValue`, `string`, `bool`
- **`Diagnostics`** (`codegen.model`): `error(...)`, `warning(...)`

## Processor Testing (`CompilationTester`)

Prefer in-process compilation tests using `io.iridium4j.codegen.test.CompilationTester` and `CompilationResult` (`assertSucceeded()`, `assertFailed()`, `assertErrorContaining(...)`, `assertWarningContaining(...)`, `findGeneratedSource(...)`, `readGeneratedSourceByName(...)`, `loadServices(...)`, `loadClass(...)`).
