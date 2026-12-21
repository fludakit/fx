# Getting Started

This guide covers adding FluDa FX to a JavaFX application and loading FXML controllers as CDI beans.

## Requirements

- JDK 25. JavaFX 25 does not run on an older JDK.
- A CDI runtime for the `cdi` module, such as Weld SE.
- JavaFX 25. The modules manage that version for you.

## Adding dependencies

### CDI integration

Use this dependency when controllers should be CDI beans:

```xml
<dependency>
    <groupId>io.github.fludakit</groupId>
    <artifactId>fluda-fx-cdi</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

`fluda-fx-cdi` brings in `fluda-fx-core` and `javafx-weaver-core`. You still add `javafx-controls` (and `javafx-fxml`, if you want it directly) at the JavaFX version your application runs.

### Core only

`fluda-fx-core` is for an application that already has a controller factory and does not use CDI:

```xml
<dependency>
    <groupId>io.github.fludakit</groupId>
    <artifactId>fluda-fx-core</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

```java
FxWeaver fxWeaver = FxWeavers.create(type -> factory.call(type));
```

`FxWeavers.NO_OP_CLOSE` does not shut down a container. `FxWeaver.shutdown()` still calls `Platform.exit()` after that hook, so call it only when the JavaFX platform should stop.

All modules are published with the same version. Replace the snapshot version shown above with the release version used by your application.

## Booting CDI from JavaFX

Declare `io.github.fludakit.fx.cdi.CdiApplication` as the Maven main class. The application does not subclass `Application` and does not start the container itself.

```xml
<plugin>
    <groupId>org.openjfx</groupId>
    <artifactId>javafx-maven-plugin</artifactId>
    <configuration>
        <mainClass>io.github.fludakit.fx.cdi.CdiApplication</mainClass>
    </configuration>
</plugin>
```

`CdiApplication.main` launches JavaFX. On startup it initializes a CDI SE container, fires the primary `Stage` with `@StageReady`, shows the stage when a scene has been installed, and closes the container from `stop`.

Add a CDI SE implementation on the runtime classpath. The examples use Weld SE:

```xml
<dependency>
    <groupId>org.jboss.weld.se</groupId>
    <artifactId>weld-se-core</artifactId>
</dependency>
```

`fluda-fx-cdi` includes `META-INF/beans.xml`, so Weld discovers `CdiFxWeaver` and `CdiControllerFactory` when the jar is on the classpath. Add `META-INF/beans.xml` to your own archive as well so application controllers and observers are discovered.

There is no controller-class property and no view name on the main class. Name the view in the `@StageReady` observer by passing the controller class to `FxWeaver.loadView`.

## Injecting FxWeaver

```java
@Inject
FxWeaver fxWeaver;
```

The produced bean is a `CdiFxWeaver`. Injecting either type returns that same application-scoped bean. When FxWeaver loads a view, the controller factory calls `Instance.select(controllerClass).get()`.

```java
@Dependent
@FxmlView
public class HelloController {

    private final GreetingService greeting;

    @Inject
    public HelloController(GreetingService greeting) {
        this.greeting = greeting;
    }
}
```

`@Dependent` matches FXML: each `loadView` / `getBean` call can create a new controller, while application-scoped collaborators are shared.

Observe the primary stage, name the controller, and install the scene:

```java
@ApplicationScoped
public class PrimaryStageInitializer {

    @Inject
    FxWeaver fxWeaver;

    public void onReady(@Observes @StageReady Stage stage) {
        stage.setTitle("FluDa FX");
        stage.setScene(new Scene(fxWeaver.loadView(HelloController.class), 420, 240));
    }
}
```

`HelloController` is how this application names its view. `CdiApplication` shows the stage after observers run, once the scene is set. Calling `stage.show()` from the observer is still valid.

### FXML views

`@FxmlView` on the controller tells `loadView` which FXML file to load. Put the annotation on the controller class. `loadView(Class)` builds the resource name from that annotation, then loads the name with `Class.getResource` on the controller class.

When `@FxmlView` has no value, or an empty value, the name is the simple class name plus `.fxml`. `loadView` uses that same name when the class has no `@FxmlView`. A relative value is resolved from the controller package. A value that starts with `/` is resolved from the classpath root.

| Annotation | Resource loaded for `com.example.HelloController` |
|---|---|
| `@FxmlView` | `/com/example/HelloController.fxml` |
| `@FxmlView("hello.fxml")` | `/com/example/hello.fxml` |
| `@FxmlView("views/hello.fxml")` | `/com/example/views/hello.fxml` |
| `@FxmlView("/views/hello.fxml")` | `/views/hello.fxml` |

The example keeps `HelloController.fxml` next to `HelloController`, at `src/main/resources/com/example/HelloController.fxml`. The FXML names that class with `fx:controller`.

```java
@Dependent
@FxmlView("views/hello.fxml")
public class HelloController {
}
```

That declaration loads `/com/example/views/hello.fxml`.

`loadView(HelloController.class)` returns the root node. `FXMLLoader` asks the weaver for the controller. With `fluda-fx-cdi`, CDI creates that bean, so constructor injection runs, then FXML fills `@FXML` fields and calls `initialize()`.

See [FXML views](fxml-view.md) for the CDI controller factory and the `loadView` call.

## Shutdown

`CdiFxWeaver` does not call `Platform.exit()` when the CDI container destroys it. `FxWeaver.shutdown()` does, and calling it from a disposer runs during `Application.stop()`, which is already leaving the toolkit. `CdiApplication.stop()` closes the CDI container and lets JavaFX exit on its own.

## Custom Application

Use a custom `javafx.application.Application` when the application supplies its own JavaFX entry class. `CdiApplication` remains the recommended Maven main class. The custom class starts and shuts down Weld with Weld's own container API, the same `Weld` and `WeldContainer` bootstrap the examples used before `CdiApplication`. Keep `META-INF/beans.xml`. Name the view in a `@StageReady` observer with `fxWeaver.loadView(...)`.

1. From `main`, call `Application.launch` with the custom class. JavaFX constructs that class and calls `init`, `start`, and `stop`.
2. In `init`, create `new Weld()`, call `weld.initialize()`, and keep the `Weld` and the `WeldContainer`.
3. In `start`, fire the primary `Stage` as a CDI event qualified with `StageReady`. Fire it through `BeanManager`, using `StageReady.Literal.INSTANCE`. The `Application` sits outside the container, and the Weld container must already be running.
4. After the observers return, call `stage.show()` when `stage.getScene()` is not null. An observer may still call `stage.show()` itself.
5. In `stop`, call `weld.shutdown()`, and let JavaFX exit on its own. `FxWeaver.shutdown()` calls `Platform.exit()`, and `Application.stop()` is already leaving the toolkit.

Point the Maven main class at the custom class:

```xml
<plugin>
    <groupId>org.openjfx</groupId>
    <artifactId>javafx-maven-plugin</artifactId>
    <configuration>
        <mainClass>com.example.HelloApplication</mainClass>
    </configuration>
</plugin>
```

```java
public class HelloApplication extends Application {

    private Weld weld;
    private WeldContainer container;

    public static void main(String[] args) {
        launch(HelloApplication.class, args);
    }

    @Override
    public void init() {
        weld = new Weld();
        container = weld.initialize();
    }

    @Override
    public void start(Stage stage) {
        container.getBeanManager()
                .getEvent()
                .select(Stage.class, StageReady.Literal.INSTANCE)
                .fire(stage);
        if (stage.getScene() != null) {
            stage.show();
        }
    }

    @Override
    public void stop() {
        if (weld != null) {
            weld.shutdown();
        }
        weld = null;
        container = null;
    }
}
```

The `@StageReady` observer stays the same as the `CdiApplication` setup. If no observer sets a scene, the stage stays hidden.

## Building

```bash
git clone https://github.com/fludakit/fx.git
cd fx
./mvnw clean install
```

The tests use Weld. `CdiApplicationTest` starts the JavaFX toolkit, fires a primary stage, and checks that the container shuts down. The other CDI tests check controller injection with `FxWeaver.getBean`.

## Next steps

The [fx example](https://github.com/fludakit/examples/tree/main/fx) is a small Weld SE application. It names its view with `loadView(HelloController.class)` in the `@StageReady` observer. A ControlFX form names its view the same way, with `loadView(PersonController.class)`. Both controllers are marked `@FxmlView`.

Read [FXML views](fxml-view.md) for `@FxmlView`, how the FXML location is resolved, and loading a CDI controller.
