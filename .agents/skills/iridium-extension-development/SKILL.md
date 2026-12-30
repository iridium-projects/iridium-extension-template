---
name: iridium-extension-development
description: >-
  Guides authoring Iridium extensions using the io.iridium4j.extension Gradle plugin,
  compile-time annotation processors, BeanContributors, ServiceLoader SPIs, and
  @Internal visibility rules. Use whenever implementing, configuring, or testing
  code in this Iridium extension repository.
---

# Iridium Extension Development

An Iridium **extension** is an optional library module that adds routes, beans,
configuration, middleware, events, or compile-time code generation without
occupying a mutually exclusive component slot. Consuming apps opt in with:

```kotlin
dependencies {
    implementation("io.iridium4j:<artifact-name>")
}
```

The `io.iridium4j` app plugin reads `META-INF/iridium/extension.properties`
at compile time, adds the module at runtime, and (by default) mirrors it onto
`annotationProcessor`.

## Gradle Setup (`io.iridium4j.extension`)

Plugins in [build.gradle.kts](../../../build.gradle.kts):

- `io.iridium4j.extension` — writes `META-INF/iridium/extension.properties` via
  `generateIridiumDescriptor` (output: `build/generated/iridium-descriptor`).
  **Never hand-edit the generated descriptor.**
- `iridium.java` — Java 25 toolchain, UTF-8, `-parameters`, Lombok on main and
  test compile/processor paths, and automatic
  `-Airidium.codegen.module=${project.group}:${project.path}:${project.name}`
  (also added by `io.iridium4j.extension`) so generated registrars are
  disambiguated per module.
- `iridium.publish` — group `io.iridium4j`, `-PreleaseVersion` override,
  `sourcesJar`, and `pushLocal` alias for `publishToMavenLocal`.
- `iridium.test` — JUnit Jupiter, Mockito, JaCoCo XML reports, root `covered`
  task writing `img/coverage.json`.
- `iridium.settings` (in [settings.gradle.kts](../../../settings.gradle.kts)) —
  provides `iridiumLibs` version catalog, sets `repositoriesMode` convention
  (`PREFER_SETTINGS`), defers fallback repository registration to
  `settingsEvaluated`, and scopes `mavenLocal()` to `io.iridium4j` / `iridium`
  (plus optional `-Piridium.local.groups=...`) unless `-Piridium.local=false`
  or `CI=true`. (`pluginManagement` `mavenLocal()` in `settings.gradle.kts` is
  similarly scoped to `io.iridium4j` / `iridium`.)

Dependencies auto-wired by `io.iridium4j.extension`:
- `api`: `iridium-platform`, `iridium-core`, `iridium-event`, `iridium-config`, `iridium-log`, `iridium-web`, `iridium-serialization`, `iridium-validation` (plus slot-specific modules from `requires`).
- `compileOnly` & `testCompileOnly`: `iridium-codegen`.
- `annotationProcessor` & `testAnnotationProcessor`: `iridium-codegen` + framework processors + `iridiumExtension.processors` (and self-mirrors the extension project onto `testAnnotationProcessor` with `-Airidium.codegen.scope=test` when `mirrorProcessor = true`).

### `iridiumExtension { ... }` DSL

```kotlin
iridiumExtension {
    // requires.add("<slot>")               // dynamically activates a default component provider for that slot
    mirrorProcessor.set(true)               // default: true (mirrors JAR onto app annotationProcessor)
    runtime.set(true)                       // default: true
    processors.add("group:artifact")        // extra APTs propagated to consuming apps
}
```

**Pitfall:** Extra annotation processors needed by consuming apps (for example,
`org.babyfish.jimmer:jimmer-apt`) **must** be added via
`iridiumExtension.processors`. A plain `annotationProcessor(...)` dependency in
this build is invisible to the app plugin.

## Integration Patterns

1. **Standard beans, dynamic routes, conditions, config, events (preferred):** Use `@Component`, `@DefaultBean` (for overridable default implementations), `@Bean`, `@RestController("${my.ext.path:/ext}")` + `@RequiresProperty(...)` (see [TemplateExtensionController.java](../../../src/main/java/io/iridium4j/extension/TemplateExtensionController.java) and [TemplateExtensionConfig.java](../../../src/main/java/io/iridium4j/extension/TemplateExtensionConfig.java)), `@ConfigurationProperties` (with `@Default`, `@Nullable`, and compact-constructor invariants), and `@Subscribe` (`StartupEvent` / `ShutdownEvent` from `io.iridium4j.event`). Inject config records and collaborators through constructors — do **not** call `ConfigLookup` / `Config.*` manually, do **not** write static `(..., config)` helpers, and do **not** add `config == null` fallback checks. Declarative controllers with `${...}` paths and `@RequiresProperty` replace manual `WebRegistrar` boilerplate. Generated `BeanRegistrar`/`WebRegistrar` entries live in module-disambiguated packages (`-Airidium.codegen.module`) and are merged into consuming apps' fat JARs via `mergeServiceFiles()`.
2. **Lifecycle & SPI implementations:** Prefer `@Component` (optionally `@DefaultBean`) with constructor DI for `ApplicationLifecycle`, `@HealthIndicator` with constructor DI for `HealthIndicatorHandler`, `@Interceptor` for `MethodInterceptor`, and `@Middleware(priority = ...)` with constructor DI for `MiddlewareHandler`. Mark public extension contracts with `@Spi` (`io.iridium4j.core.annotation.Spi`). Reserve `@ServiceProvider` / `META-INF/services/<contract>` for true `ServiceLoader` SPIs (processors, contributors, standalone fallbacks with a public no-arg constructor); never list a `@Component` class without a no-arg constructor in `META-INF/services/*`.
3. **Compile-time processors & contributors:** Prefer `AggregatingProcessor` (multi-round registrars/providers) or `IsolatingTypeProcessor` (per-type generators) over raw `Processor`, annotate with `@ServiceProvider` (**NOT** `@Service`), resolve composed stereotypes and `@AliasFor` via `MergedAnnotations`, use `Reifiable` / `Literals.reify(...)` and `Expr.template(...)` / `Block.template(...)` for clean code emission, and generate `public final` + deterministic `@Generated(author = ...)` code using `SourceWriter` / `Registrar` with `Elements.generatedPackage(processing, ...)` or `Elements.generatedPackageForType(...)` + `Elements.generatedNamePrefix(...)`. Test processors in-process with `CompilationTester`.
   See [codegen-and-spi.md](./references/codegen-and-spi.md).

**Pitfall:** `ServiceProcessor` explicitly skips classes whose FQCN starts with
`io.iridium4j.codegen.`. Keep processors and contributors in your own
package under `io.iridium4j.*`.

## Invariants & Conventions

- **`@Internal` vs `@Spi`:** `InternalUsageProcessor` warns on references to `@Internal` framework types from packages outside `io.iridium4j.*`. Mark public extension contracts meant for third-party authors with `@Spi` (`io.iridium4j.core.annotation.Spi`).
- **Target constructor rule:** Every `@Register` bean (`@Component`,
  `@RestController`, etc.) wires its sole constructor automatically, or the
  constructor annotated with `@Inject` (`io.iridium4j.core.component.Inject`)
  when declaring multiple constructors.
- **Error handling:** Use `Result<T, E>` (`Ok`, `Err`, `Unit`) for expected
  caller-handled errors; throw exceptions for programming/startup errors.
- **Formatting (`.editorconfig`):** UTF-8, LF, 2-space indent for Java, max
  line length 160.
- **ArchUnit:** Add an `ArchitectureTest` in `src/test/java/...` forbidding
  `org.junit..` and `org.mockito..` dependencies in production code.

## Commands & Verification

```bash
./gradlew test       # Run unit tests
./gradlew build      # Compile, test, and assemble JAR + generated descriptor
./gradlew pushLocal  # Publish to Maven Local for testing in an app
```

Verify outputs after building:
- `build/generated/iridium-descriptor/META-INF/iridium/extension.properties`
- `build/classes/java/main/META-INF/services/`
- `build/classes/java/main/META-INF/gradle/incremental.annotation.processors`
  (when shipping an annotation processor)
