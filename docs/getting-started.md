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

Place `HelloController.fxml` next to `HelloController`, or set the location on `@FxmlView`.

## Shutdown

`CdiFxWeaver` does not call `Platform.exit()` when the CDI container destroys it. `FxWeaver.shutdown()` does, and calling it from a disposer runs during `Application.stop()`, which is already leaving the toolkit. `CdiApplication.stop()` closes the CDI container and lets JavaFX exit on its own.

## Building

```bash
git clone https://github.com/fludakit/fx.git
cd fx
./mvnw clean install
```

The tests use Weld. `CdiApplicationTest` starts the JavaFX toolkit, fires a primary stage, and checks that the container shuts down. The other CDI tests check controller injection with `FxWeaver.getBean`.

## Next steps

The [fx example](https://github.com/fludakit/examples/tree/main/fx) is a small Weld SE application. It names its view with `loadView(HelloController.class)` in the `@StageReady` observer. A ControlFX form names its view the same way, with `loadView(PersonController.class)`.
