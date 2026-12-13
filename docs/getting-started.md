# Getting Started

This guide covers adding FluDa Feature to your project.

## Requirements

- JDK 21 or later.
- Maven 3.9+ (or use the included wrapper `./mvnw`).

## Adding dependencies

Add the core module to your project:

```xml
<dependency>
    <groupId>io.github.fludakit</groupId>
    <artifactId>fluda-feature-core</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

TODO: Replace `fluda-feature-core` and the version with your module's actual artifact and version.

All modules are published with the same version. Replace the snapshot version shown above with the release version used by your application.

## Building

Clone the repository and build everything:

```bash
git clone https://github.com/fludakit/feature.git
cd feature
./mvnw clean install
```

## Next steps

Explore the source code in the `core/` submodule and add more submodules (e.g., `cdi`, `config`) as needed.
