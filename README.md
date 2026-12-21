# FluDa FX

[![Build](https://github.com/fludakit/fx/actions/workflows/build.yml/badge.svg)](https://github.com/fludakit/fx/actions/workflows/build.yml)

CDI integration for JavaFX views managed by [FxWeaver](https://github.com/rgielen/javafx-weaver). `javafx-weaver` already ships a Spring module (`SpringFxWeaver`). This project is the CDI counterpart: FXML controllers are CDI beans.

## Modules

- `fluda-fx-core`: builds an `FxWeaver` from a controller factory, with no CDI container.
- `fluda-fx-cdi`: `CdiApplication`, an application-scoped `CdiFxWeaver` bean, and the `@StageReady` qualifier for the primary stage.

## Usage

Declare `CdiApplication` as the Maven main class. It starts JavaFX, starts the CDI container, fires the primary stage, shows the stage once a scene is installed, and shuts the container down:

```xml
<plugin>
    <groupId>org.openjfx</groupId>
    <artifactId>javafx-maven-plugin</artifactId>
    <configuration>
        <mainClass>io.github.fludakit.fx.cdi.CdiApplication</mainClass>
    </configuration>
</plugin>
```

Put a CDI SE implementation such as `org.jboss.weld.se:weld-se-core` on the runtime classpath, and add `META-INF/beans.xml` to the application archive.

The application names its view in a `@StageReady` observer. `CdiApplication` does not take a controller class or a view property. Call `loadView` with the controller:

```java
@ApplicationScoped
public class PrimaryStageInitializer {

    @Inject
    FxWeaver fxWeaver;

    public void onReady(@Observes @StageReady Stage stage) {
        stage.setTitle("FluDa FX");
        Parent root = fxWeaver.loadView(HelloController.class);
        stage.setScene(new Scene(root, 420, 240));
    }
}
```

`HelloController` is the FXML controller. `CdiApplication` shows the stage after that observer returns and the scene is set. An observer may still call `stage.show()` itself.

A custom `Application` can replace `CdiApplication`. Keep `META-INF/beans.xml`, and keep naming the view in the `@StageReady` observer. The custom class launches JavaFX from `main`, starts Weld in `init` with `new Weld()` and `weld.initialize()`, fires the primary stage with `StageReady` in `start`, shows the stage when a scene is set, and calls `weld.shutdown()` in `stop`. See [getting started](https://fludakit.github.io/fx/getting-started/) for that lifecycle.

Inject `FxWeaver`. Controllers are created with `Instance.select(controllerType)`:

```java
import net.rgielen.fxweaver.core.FxWeaver;
import jakarta.inject.Inject;

@Inject
FxWeaver fxWeaver;

Parent root = fxWeaver.loadView(MainController.class);
```

Mark the controller as a CDI bean. `@Dependent` is the scope that matches how often FXML asks for a new controller. `@FxmlView` names the FXML file. With no value, `loadView` loads `MainController.fxml` from the controller's package:

```java
@Dependent
@FxmlView
public class MainController {
    @Inject
    GreetingService greeting;
}
```

See the [FX documentation](https://fludakit.github.io/fx/getting-started/) for the main class, the `@StageReady` observer, controller injection, and a custom `Application`. [FXML views](https://fludakit.github.io/fx/fxml-view/) describes `@FxmlView` and how `loadView` finds the FXML file.

## Building

```bash
./mvnw clean install
```

## Documentation

See the [reference documentation site](https://fludakit.github.io/fx/getting-started/) for the CDI setup and the stage-ready event. [FXML views](https://fludakit.github.io/fx/fxml-view/) covers `@FxmlView`.

## Contributing

Contributions are welcome — issues, pull requests, and feature suggestions are all encouraged. See [CONTRIBUTING.md](CONTRIBUTING.md) for how to build the project and submit changes.
