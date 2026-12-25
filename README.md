# iridium-extension-template

Template for an Iridium extension. Copy this repository, rename the project, then write Java.

```kotlin
plugins {
    id("io.iridium4j.extension")
}
```

That pulls in the Iridium BOM, core, web, config, log, and the annotation processors. Extra processors for apps that depend on this module:

```kotlin
iridiumExtension {
    processors.add("org.babyfish.jimmer:jimmer-apt")
}
```

Apps opt in with a normal dependency:

```kotlin
dependencies {
    implementation("io.iridium4j:iridium-extension-template")
}
```

The app plugin reads `META-INF/iridium/extension.properties` at compile time and mirrors this module onto `annotationProcessor`.
