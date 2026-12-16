# Contributing

Thanks for your interest in contributing to **FluDa FX**!

This document describes how to set up the project, make changes, and submit them for review.

## Ways to contribute

- **Report bugs** or **request features** by opening a [GitHub issue](https://github.com/fludakit/fx/issues).
- **Fix bugs or add features** by opening a pull request (see below).

## Prerequisites

- JDK 25. JavaFX 25 does not run on an older JDK.
- Maven 3.9+ (or use the included wrapper `./mvnw`).

## Building

Clone the repository and build everything:

```bash
git clone https://github.com/fludakit/fx.git
cd fx
./mvnw clean install
```

## Project structure

```
.
├── core/                   # fluda-fx-core — FxWeaver factory, no CDI
├── cdi/                    # fluda-fx-cdi — CDI producer for FxWeaver and @StageReady
└── validation/             # fluda-fx-validation — form validation and FXML error decoration
```

## Code style

Formatting is driven by the committed [`.editorconfig`](.editorconfig) (IntelliJ IDEA settings):

- 4-space indentation, 120-column maximum line width, CRLF line endings.
- No wildcard imports — one class per import.
- Import layout: project classes, then `java.**` / `javax.**` / `jakarta.**`, then static imports.

Use IntelliJ IDEA's **Reformat Code** action (which reads `.editorconfig`) before committing, so formatting changes are kept out of functional diffs.

## Testing

Run the unit tests:

```bash
./mvnw test
```

The CDI tests use Weld JUnit and do not open a JavaFX window. They call `FxWeaver.getBean` so controller injection can be checked without starting the toolkit.

The validation tests start the JavaFX toolkit. On a machine without a display, run them under Xvfb. The GitHub Actions build does that.

## Commits and pull requests

- Follow [Conventional Commits](https://www.conventionalcommits.org/): `feat:`, `fix:`, `docs:`,
  `chore:`, `ci:`, `refactor:` (see the existing git history for examples).
- Keep each pull request to a single logical change, and reference any related issue.
- Add or update tests and documentation alongside the change.

## Related repositories

- [fludakit/jdbc-client](https://github.com/fludakit/jdbc-client) — Fluent JDBC client for Jakarta EE / CDI.
- [fludakit/examples](https://github.com/fludakit/examples) — Runnable example applications.
- [fludakit/bom](https://github.com/fludakit/bom) — Bill of Materials for FluDa modules.
- [fludakit/fludakit.github.io](https://github.com/fludakit/fludakit.github.io) — Reference documentation site.
- [rgielen/javafx-weaver](https://github.com/rgielen/javafx-weaver) — FxWeaver core and the Spring module this CDI integration corresponds to.

## License

All contributions are licensed under the [Apache License, Version 2.0](LICENSE). By contributing you
agree that your contributions are licensed under the same terms.
