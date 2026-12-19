# FluDa FX

[![Build](https://github.com/fludakit/fx/actions/workflows/build.yml/badge.svg)](https://github.com/fludakit/fx/actions/workflows/build.yml)

CDI integration for JavaFX views managed by [FxWeaver](https://github.com/rgielen/javafx-weaver). `javafx-weaver` already ships a Spring module (`SpringFxWeaver`). This project is the CDI counterpart: FXML controllers are CDI beans.

## Modules

- `fluda-fx-core`: builds an `FxWeaver` from a controller factory, with no CDI container.
- `fluda-fx-cdi`: an application-scoped `CdiFxWeaver` bean and the `@StageReady` qualifier for the primary stage.
- `fluda-fx-validation`: binds a model to form controls and shows validation errors when a control loses focus.

## Usage

Add the CDI module and inject `FxWeaver`. Controllers are created with `Instance.select(controllerType)`:

```java
import net.rgielen.fxweaver.core.FxWeaver;
import jakarta.inject.Inject;

@Inject
FxWeaver fxWeaver;

Parent root = fxWeaver.loadView(MainController.class);
```

Mark the controller as a CDI bean. `@FxmlView` names the FXML file attached to that controller.

```java
@Dependent
@FxmlView
public class MainController {
    @Inject
    GreetingService greeting;
}
```

`@Dependent` matches FXML: each `loadView` call can create a new controller. A normal scope such as
`@ApplicationScoped` keeps one shared controller.

`@FxmlView` with no value loads `MainController.fxml` from the same package.
`@FxmlView("view.fxml")` loads that file from the controller's package.
`@FxmlView("/somedir/view.fxml")` loads that classpath path.

See the [FX documentation](https://fludakit.github.io/fx/getting-started/) for booting Weld from `Application` and observing `@StageReady`.

## Building

```bash
./mvnw clean install
```

## Documentation

See the [reference documentation site](https://fludakit.github.io/fx/getting-started/) for the CDI setup and the stage-ready event.

## Contributing

Contributions are welcome — issues, pull requests, and feature suggestions are all encouraged. See [CONTRIBUTING.md](CONTRIBUTING.md) for how to build the project and submit changes.
