# FX

Part of the [FluDa](https://fludakit.github.io/) toolkit — [module source](https://github.com/fludakit/fx).

FluDa FX connects [FxWeaver](https://github.com/rgielen/javafx-weaver) to CDI. FxWeaver already has a Spring module that builds controllers with `ApplicationContext.getBean`. This project does the same job with `Instance.select(controllerType)`.

The project is organized into two modules:

| Module | Artifact        | Description                                                                 |
|--------|-----------------|-----------------------------------------------------------------------------|
| `core` | `fluda-fx-core` | Builds an `FxWeaver` from a controller factory. It does not require CDI.   |
| `cdi`  | `fluda-fx-cdi`  | Produces an application-scoped `CdiFxWeaver`, registers `@FxmlView` controllers, and supplies the `@StageReady` qualifier. |

Follow this reading order:

- Start with [getting started](getting-started.md) to add the dependency, boot Weld from a JavaFX `Application`, and show the primary stage.

---

[FluDa Toolkit — browse all modules](https://fludakit.github.io/){ .md-button .md-button--primary }
