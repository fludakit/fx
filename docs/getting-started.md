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

Start Weld in `init`, fire the primary stage with `@StageReady`, and shut Weld down in `stop`. `Application` is not a CDI bean, so the event is fired through the bean manager:

```java
public class FxExample extends Application {

    private Weld weld;
    private WeldContainer container;

    public static void main(String[] args) {
        launch(args);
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
    }

    @Override
    public void stop() {
        weld.shutdown();
    }
}
```

`fluda-fx-cdi` includes `META-INF/beans.xml`, so Weld discovers `CdiFxWeaver` and `CdiControllerFactory` when the jar is on the classpath. Add `META-INF/beans.xml` to your own archive as well if your application classes use annotated discovery.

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

`@Dependent` makes the controller a CDI bean. Each `loadView` / `getBean` call can create a new
controller, while application-scoped collaborators stay shared. A normal scope such as
`@ApplicationScoped` keeps one controller instance.

`@FxmlView` names the FXML file. The location is read when the view is loaded:

- `@FxmlView` or `@FxmlView("")` loads `HelloController.fxml` from the controller's package.
- `@FxmlView("view.fxml")` loads `view.fxml` from the controller's package.
- `@FxmlView("/somedir/view.fxml")` loads that absolute classpath path.

Observe the primary stage and install the scene:

```java
@ApplicationScoped
public class PrimaryStageInitializer {

    @Inject
    FxWeaver fxWeaver;

    public void onReady(@Observes @StageReady Stage stage) {
        stage.setTitle("FluDa FX");
        stage.setScene(new Scene(fxWeaver.loadView(HelloController.class), 420, 240));
        stage.show();
    }
}
```

Place `HelloController.fxml` next to `HelloController` when the annotation has no value.

## Validating a form

`fluda-fx-validation` paints Jakarta Validation violations on FXML controls. Constraints stay on the model. Hibernate Validator already unwraps JavaFX properties. This module matches each violation to a control and shows it there.

```xml
<dependency>
    <groupId>io.github.fludakit</groupId>
    <artifactId>fluda-fx-validation</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

The artifact brings Hibernate Validator, its CDI extension, and an expression language implementation. Inject `FxValidator` and call it from `initialize()`, after FXML has set the controls. `@PostConstruct` runs before that.

```java
import io.github.fludakit.fx.validation.FxValidator;
import javafx.util.Subscription;

@Inject
FxValidator forms;

private Subscription subscription;

public void initialize() {
    subscription = forms.watch(model, this);
}

public void onSave() {
    if (forms.validate(model, this).isValid()) {
        // save
    }
}
```

An `@FXML` field name matches a bean property of the same name. `@Validates("email")` maps a field such as `emailField` onto `email`. `@FormErrors` marks a `Label` that receives violations whose path is empty, which is where class-level constraints are reported. Any other violation with no matching node is returned from `ValidationResult.unmapped()` and is not painted.

Plain properties are copied from the control through the bean property's public setter. JavaFX properties are left alone, so bind them before `watch` or `validate`. `watch` validates immediately, then again when a supported control changes, and the returned `Subscription` stops those updates. Both methods run on the JavaFX application thread.

Text inputs, combo boxes, date pickers, choice boxes, check boxes, radio buttons, sliders, and spinners are copied and observed. Any other matched node is decorated when `validate` runs, and `watch` does not listen to it.

An invalid node gets the `invalid` pseudo-class and a tooltip with the messages. A tooltip that was already on the node is restored when the value becomes valid. The module adds `fluda-validation.css` to the scene, which sets a border on `.text-field:invalid`, `.text-input:invalid`, and the same pseudo-class for the other supported controls. Override those selectors in the application stylesheet to change the look.

On the module path, open the controller package to `fluda.fx.validation` so the validator can read the `@FXML` fields.

## Shutdown

`CdiFxWeaver` does not call `Platform.exit()` when the CDI container destroys it. `FxWeaver.shutdown()` does, and calling it from a disposer runs during `Application.stop()`, which is already leaving the toolkit. Close Weld from `Application.stop()` and let JavaFX exit on its own.

## Building

```bash
git clone https://github.com/fludakit/fx.git
cd fx
./mvnw clean install
```

The tests use Weld JUnit. They check controller injection with `FxWeaver.getBean` and do not open a window.

## Next steps

The [fx example](https://github.com/fludakit/examples/tree/main/fx) is a small Weld SE application that shows this setup end to end.
