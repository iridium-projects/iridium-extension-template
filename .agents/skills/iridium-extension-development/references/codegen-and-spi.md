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

Meta-annotation on stereotype annotations:
- `suffix()` (default `""`): appends suffix to constructed type name (`new <Type><suffix>()`).
- `inherited()` (default `false`): when `true`, concrete classes implementing
  an annotated interface or extending an annotated superclass are auto-registered.

### `@Generated` (`io.iridium4j.codegen.Generated`)

Applied automatically by `SourceWriter.generatedClass(...)` with
`author = "Iridium"`. Causes `InternalUsageProcessor` to skip generated files.

## Processor & Contributor SPIs

- **`Processor`** (`io.iridium4j.codegen.Processor`): extends
  `AbstractProcessor`, exposes protected `elements`, `types`, `filer`,
  `messager`. Override `getSupportedAnnotationTypes()`, `process(Processing)`,
  and optionally `finish(Processing)`. `process(...)` is `final` and always
  returns `false`.
- **`Processing`**: record of `(types, elements, messager, filer, round)`.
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
    and records bean-graph metadata (prefer over raw `put(name, expr)`).
  - `args(executable)` — runs `ArgumentBinder`s first, then maps `List<T>` ->
    `pool.all(T.class)`, `Optional<T>` -> `pool.find(T.class)`, else
    `pool.get(T.class)`.
  - `construct(type)` / `resolveConstructor(type)` — selects target constructor
    through `ConstructorResolver` providers (sole constructor or `@Inject`
    constructor when multiple exist).
  - `requireOwner(method, annotationName)` — ensures enclosing type is registered.
  - `onReady(expr)` — registers post-initialization hook.
  - `nest(configure)` / `pool()`
- **`ConstructorResolver`**: `Optional<Resolution> resolve(TypeElement)`
- **`ArgumentBinder`**: `Optional<Expr> bind(VariableElement, Processing)`
- **`BeanGenerationListener`**: `void onGenerated(BeanGenerationContext)`

## Source Generation Helpers

- **`SourceWriter`** (`codegen.write`): `generatedClass`, `nested`,
  `writeJava(filer, pkg, name, configure, origins...)`,
  `writeService(filer, service, implFqcn, origins...)`
- **`Registrar`** (`codegen.write`): `of(name, implemented, paramType, paramName)`,
  `pool()`, `register(...)`, `put(...)`, `onReady(...)`, `line(...)`,
  `nest(...)`, `empty()`, `write(filer, pkg, origins...)`
- **`Body`** (`codegen.write`): `add(...)`, `nest(...)`, `statements()`, `nested()`
- **`Blocks`** (`codegen.code`): `expr`, `ret`, `declare`, `declareVar`,
  `assign`, `ifThen`, `tryCatch`, `block`, `addAll`
- **`Exprs`** (`codegen.code`): `name`, `param`, `lit`, `classLit`,
  `invokeStatic`, `invoke`, `new_`, `concat`, `lambda`, `methodRef`, `select`,
  `staticField`
- **`Types`** (`codegen.code`): `of(...)`, `raw(...)`, `parameterized(...)`,
  `list(...)`, `optional(...)`, `wildcardExtends(...)`
- **`Names`** (`codegen.code`): unique counter-suffixed identifiers
- **`Elements`** (`codegen.model`): `rootPackage()`, `packageOf`,
  `generatedPackage(elements, origins[, sub])`, `decapitalize`, `rootTypes`,
  `annotatedTypes`, `annotatedMethods`, `constructors`, `constructor`
- **`Mirrors`** (`codegen.model`): `meta`, `inheritedMeta`, `withMeta`,
  `hasMeta`, `of`, `all`, `qualified`, `member`, `memberValue`, `string`, `bool`
- **`Diagnostics`** (`codegen.model`): `error(...)`, `warning(...)`

## Processor Unit Testing

Mock `ProcessingEnvironment`, `Filer` (returning a `JavaFileObject` backed by a
`StringWriter` and `FileObject` backed by `StringWriter`), `Elements`, `Types`,
and `RoundEnvironment` with Mockito, then assert against the captured generated
Java source string.
