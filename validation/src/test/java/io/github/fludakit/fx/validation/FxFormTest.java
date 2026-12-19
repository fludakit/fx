package io.github.fludakit.fx.validation;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.hibernate.validator.cdi.ValidationExtension;
import org.jboss.weld.junit5.WeldInitiator;
import org.jboss.weld.junit5.WeldJunit5Extension;
import org.jboss.weld.junit5.WeldSetup;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.LocalDate;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Form binding, focus-loss indicators, and remote field checks.
 */
@ExtendWith(WeldJunit5Extension.class)
class FxFormTest {

    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");

    static {
        Locale.setDefault(Locale.ENGLISH);
    }

    @WeldSetup
    WeldInitiator setup = WeldInitiator.from(WeldInitiator.createWeld()
                    .addBeanClasses(FxValidator.class)
                    .addExtension(new ValidationExtension()))
            .build();

    @Inject
    FxValidator forms;

    @BeforeAll
    static void startToolkit() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
            assertTrue(started.await(10, java.util.concurrent.TimeUnit.SECONDS), "JavaFX toolkit did not start");
        } catch (IllegalStateException alreadyStarted) {
            // The toolkit is already running in this JVM.
        }
        CountDownLatch configured = new CountDownLatch(1);
        Platform.runLater(() -> {
            Platform.setImplicitExit(false);
            configured.countDown();
        });
        assertTrue(configured.await(10, java.util.concurrent.TimeUnit.SECONDS),
                "JavaFX toolkit did not stay running");
    }

    @Test
    void bindsNodeIdsAndWritesTheModel() throws Exception {
        onFx(() -> {
            Person person = new Person();
            TextField name = new TextField("Ada");
            name.setId("name");
            VBox root = new VBox(name);

            FxForm form = forms.bind(person, root);
            ValidationResult result = form.validate();

            assertTrue(result.isValid());
            assertEquals("Ada", person.getName());
            form.close();
        });
    }

    @Test
    void assemblesTheFormInCode() throws Exception {
        onFx(() -> {
            Person person = new Person();
            person.setEmail("");
            TextField name = new TextField("Ada");
            TextField email = new TextField("");

            FxForm form = forms.form(person);
            form.bind("name", name);
            form.bind("email", email);
            ValidationResult result = form.validate();

            assertFalse(result.isValid());
            assertEquals("Ada", person.getName());
            assertEquals("", person.getEmail());
            assertTrue(email.getPseudoClassStates().contains(INVALID));
            assertFalse(name.getPseudoClassStates().contains(INVALID));
            assertTrue(result.errors().get("email").stream().anyMatch(message -> message.contains("blank")));
            form.close();
        });
    }

    @Test
    void showsAnIndicatorOnlyAfterTheControlLosesFocus() throws Exception {
        onFx(() -> {
            Person person = new Person();
            TextField name = new TextField();
            TextField email = new TextField("ada@example.com");
            VBox root = new VBox(name, email);
            Stage stage = show(root);
            try {
                FxForm form = forms.form(person);
                form.bind("name", name);
                form.bind("email", email);

                name.requestFocus();
                pulse();
                assertTrue(name.isFocused());
                name.setText("");
                assertFalse(name.getPseudoClassStates().contains(INVALID));
                assertNull(name.getTooltip());

                email.requestFocus();
                pulse();
                assertTrue(email.isFocused());
                assertFalse(name.isFocused());
                assertTrue(name.getPseudoClassStates().contains(INVALID));
                assertTrue(name.getTooltip().getText().contains("blank"));

                name.requestFocus();
                pulse();
                name.setText("Ada");
                email.requestFocus();
                pulse();
                assertFalse(name.getPseudoClassStates().contains(INVALID));
                assertNull(name.getTooltip());
                form.close();
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void runsARemoteCheckWhenTheFieldLosesFocus() throws Exception {
        onFx(() -> {
            Person person = new Person();
            TextField name = new TextField("Ada");
            TextField email = new TextField("ada@example.com");
            VBox root = new VBox(name, email);
            Stage stage = show(root);
            AtomicInteger calls = new AtomicInteger();
            try {
                FxForm form = forms.form(person);
                form.bind("name", name);
                form.bind("email", email);
                form.remote("name", value -> {
                    calls.incrementAndGet();
                    return "taken".equals(value) ? "name is taken" : null;
                });

                name.requestFocus();
                pulse();
                name.setText("taken");
                assertEquals(0, calls.get());
                assertFalse(name.getPseudoClassStates().contains(INVALID));

                email.requestFocus();
                pulse();
                assertEquals(1, calls.get());
                assertEquals("taken", person.getName());
                assertTrue(name.getPseudoClassStates().contains(INVALID));
                assertEquals("name is taken", name.getTooltip().getText());

                ValidationResult result = form.validate();
                assertFalse(result.isValid());
                assertTrue(result.errors().get("name").contains("name is taken"));
                form.close();
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void convertsTextFieldValues() throws Exception {
        onFx(() -> {
            Profile profile = new Profile();
            TextField age = new TextField("42");
            TextField birthday = new TextField("2026-12-15");
            FxForm form = forms.form(profile);
            form.bind("age", age);
            form.bind("birthday", birthday);

            ValidationResult result = form.validate();

            assertTrue(result.isValid());
            assertEquals(42, profile.getAge());
            assertEquals(LocalDate.of(2026, 12, 15), profile.getBirthday());

            age.setText("nope");
            result = form.validate();
            assertFalse(result.isValid());
            assertEquals(42, profile.getAge());
            assertTrue(result.errors().get("age").contains("must be a number"));
            form.close();
        });
    }

    @Test
    void leavesAPrimitiveWhenTheControlValueIsNull() throws Exception {
        onFx(() -> {
            Profile profile = new Profile();
            profile.setAge(20);
            profile.setBirthday(LocalDate.of(2026, 12, 15));
            profile.setLevel(3);
            ChoiceBox<Integer> level = new ChoiceBox<>();
            FxForm form = forms.form(profile);
            form.bind("level", level);

            ValidationResult result = form.validate();

            assertTrue(result.isValid());
            assertEquals(3, profile.getLevel());
            form.close();
        });
    }

    @Test
    void writesANestedPath() throws Exception {
        onFx(() -> {
            Order order = new Order();
            order.setAddress(new Address());
            TextField city = new TextField("Oslo");
            FxForm form = forms.form(order);
            form.bind("address.city", city);

            ValidationResult result = form.validate();

            assertTrue(result.isValid());
            assertEquals("Oslo", order.getAddress().getCity());
            assertFalse(city.getPseudoClassStates().contains(INVALID));

            city.setText("");
            result = form.validate();
            assertFalse(result.isValid());
            assertTrue(city.getPseudoClassStates().contains(INVALID));
            form.close();
        });
    }

    @Test
    void bindsAJavaFxPropertyBothWays() throws Exception {
        onFx(() -> {
            NameModel model = new NameModel();
            model.setName("Ada");
            TextField name = new TextField();
            FxForm form = forms.form(model);
            form.bind("name", name);

            assertEquals("Ada", name.getText());
            name.setText("Grace");
            assertEquals("Grace", model.getName());
            assertTrue(form.validate().isValid());
            form.close();
        });
    }

    @Test
    void formRequiresTheJavaFxThread() {
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> forms.form(new Person()));
        assertTrue(exception.getMessage().contains("JavaFX"));
    }

    @Test
    void proxyConstructorCannotCreateAForm() {
        FxValidator created = new FxValidator();
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> created.form(new Object()));
        assertEquals("CDI client proxy", exception.getMessage());
    }

    private static Stage show(VBox root) {
        Stage stage = new Stage();
        stage.setScene(new Scene(root, 280, 140));
        stage.show();
        pulse();
        return stage;
    }

    private static void pulse() {
        // Focus changes are delivered on the JavaFX thread before the next call returns.
    }

    private static void onFx(ThrowingRunnable action) throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable throwable) {
                failure.set(throwable);
            } finally {
                done.countDown();
            }
        });
        if (!done.await(10, java.util.concurrent.TimeUnit.SECONDS)) {
            fail("JavaFX task timed out");
        }
        Throwable thrown = failure.get();
        if (thrown instanceof Exception exception) {
            throw exception;
        }
        if (thrown instanceof Error error) {
            throw error;
        }
        if (thrown != null) {
            throw new RuntimeException(thrown);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    public static class Person {

        @NotBlank
        private String name;

        @NotBlank
        private String email = "ada@example.com";

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    public static class Profile {

        @Min(18)
        private int age;

        private int level;

        @NotNull
        private LocalDate birthday;

        public int getAge() {
            return age;
        }

        public void setAge(int age) {
            this.age = age;
        }

        public int getLevel() {
            return level;
        }

        public void setLevel(int level) {
            this.level = level;
        }

        public LocalDate getBirthday() {
            return birthday;
        }

        public void setBirthday(LocalDate birthday) {
            this.birthday = birthday;
        }
    }

    public static class Address {

        @NotBlank
        private String city;

        public String getCity() {
            return city;
        }

        public void setCity(String city) {
            this.city = city;
        }
    }

    public static class Order {

        @Valid
        @NotNull
        private Address address;

        public Address getAddress() {
            return address;
        }

        public void setAddress(Address address) {
            this.address = address;
        }
    }

    public static class NameModel {

        @NotBlank
        private final StringProperty name = new SimpleStringProperty("");

        public String getName() {
            return name.get();
        }

        public void setName(String value) {
            name.set(value);
        }

        public StringProperty nameProperty() {
            return name;
        }
    }
}
