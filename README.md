# compile-command-annotations

[![Maven Central](https://img.shields.io/maven-central/v/io.github.nicoulaj/compile-command-annotations)](https://central.sonatype.com/artifact/io.github.nicoulaj/compile-command-annotations)
[![build](https://github.com/nicoulaj/compile-command-annotations/actions/workflows/build.yml/badge.svg)](https://github.com/nicoulaj/compile-command-annotations/actions/workflows/build.yml)
[![Coverage](https://codecov.io/gh/nicoulaj/compile-command-annotations/branch/master/graph/badge.svg)](https://codecov.io/gh/nicoulaj/compile-command-annotations)

**Generates a configuration file for the HotSpot JVM JIT compiler from annotations in the source code.**

```java
@Inline
public void method01() {
}
```

The documentation is at <https://nicoulaj.github.io/compile-command-annotations>.

```xml
<dependency>
  <groupId>io.github.nicoulaj</groupId>
  <artifactId>compile-command-annotations</artifactId>
  <version>2.0.0</version>
  <scope>provided</scope>
</dependency>
```

Requires Java 8 or later. Since Java 23, the annotation processor must be
[enabled explicitly](https://nicoulaj.github.io/compile-command-annotations/usage.html).

- [Migrating from version 1](https://nicoulaj.github.io/compile-command-annotations/migrating-to-version-2.html)
- [Release notes](https://github.com/nicoulaj/compile-command-annotations/releases)
- [Contributing](CONTRIBUTING.md)
