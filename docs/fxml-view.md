# FXML views

`@FxmlView` (`net.rgielen.fxweaver.core.FxmlView`) names the FXML file that belongs to a controller. `FxWeaver.loadView` reads that annotation, loads the file, and weaves the controller into the view.

`fluda-fx-cdi` brings in `javafx-weaver-core`, which defines `@FxmlView` and `FxWeaver`.

## Annotate the controller

Put `@FxmlView` on the controller class. The annotation targets a type and is read at runtime. Its `value` names the FXML resource. The default value is the empty string.

In a CDI application the same class is a CDI bean. `@Dependent` matches FXML loading: each `loadView` call can create a new controller, while application-scoped collaborators are shared.

```java
package com.example;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import net.rgielen.fxweaver.core.FxmlView;

@Dependent
@FxmlView
public class HelloController {

    private final GreetingService greeting;

    @FXML
    private Label message;

    @Inject
    public HelloController(GreetingService greeting) {
        this.greeting = greeting;
    }

    @FXML
    void initialize() {
        message.setText(greeting.text());
    }
}
```

CDI constructs the controller and injects constructor dependencies. FXML then injects `@FXML` fields and calls `initialize()`. A field such as `message` is still unset when the constructor runs.

Name the controller in the FXML with `fx:controller`:

```xml
<StackPane xmlns="http://javafx.com/javafx" xmlns:fx="http://javafx.com/fxml"
           fx:controller="com.example.HelloController">
    <Label fx:id="message"/>
</StackPane>
```

`FXMLLoader` creates that controller through the weaver's controller factory.

## Resolve the FXML location

`FxWeaver.loadView(Class)` builds a resource name from the controller class, then loads that name with `Class.getResource` on the same class.

When `@FxmlView` has no value, or an empty value, the name is the simple class name plus `.fxml`. `loadView` uses that same name when the class has no `@FxmlView`.

A relative value is resolved from the controller's package. A value that starts with `/` is resolved from the classpath root.

| Annotation | Resource loaded for `com.example.HelloController` |
|---|---|
| `@FxmlView` | `/com/example/HelloController.fxml` |
| `@FxmlView("hello.fxml")` | `/com/example/hello.fxml` |
| `@FxmlView("views/hello.fxml")` | `/com/example/views/hello.fxml` |
| `@FxmlView("/views/hello.fxml")` | `/views/hello.fxml` |

In a Maven project, put the file on the classpath. For `@FxmlView` on `com.example.HelloController`, that is `src/main/resources/com/example/HelloController.fxml`.

```java
@Dependent
@FxmlView("views/hello.fxml")
public class HelloController {
}
```

That declaration loads `/com/example/views/hello.fxml`.

## Load the view

Pass the controller class to `loadView`. FxWeaver loads the FXML named by `@FxmlView`, and `FXMLLoader` obtains the controller from the weaver's controller factory. The method returns the root node.

```java
Parent root = fxWeaver.loadView(HelloController.class);
stage.setScene(new Scene(root, 420, 240));
```

With `fluda-fx-cdi`, that factory is `CdiControllerFactory`. It returns `Instance.select(controllerClass).get()`, so the controller is the CDI bean of the type named by `fx:controller`, with its injected collaborators.

`loadView(Class, String)` loads the FXML resource named by the second argument. The name follows the same `Class.getResource` rules.

When the FXML resource is missing, `loadView` returns `null`. A failure while reading the file raises `FxLoadException`.

`loadController(HelloController.class)` loads the same FXML and returns the controller instance.
