package io.github.fludakit.fx.validation;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.util.Subscription;
import org.hibernate.validator.cdi.ValidationExtension;
import org.jboss.weld.junit5.WeldInitiator;
import org.jboss.weld.junit5.WeldJunit5Extension;
import org.jboss.weld.junit5.WeldSetup;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import jakarta.inject.Inject;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Weld and JavaFX coverage for {@link FxValidator}.
 */
@ExtendWith(WeldJunit5Extension.class)
class FxValidatorTest {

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
        } catch (IllegalStateException alreadyStarted) {
            return;
        }
        assertTrue(started.await(10, java.util.concurrent.TimeUnit.SECONDS), "JavaFX toolkit did not start");
    }

    @Test
    void copiesTextIntoAPlainPropertyAndDecoratesViolations() throws Exception {
        onFx(() -> {
            Person person = new Person();
            TextField name = new TextField("a");
            PersonController controller = new PersonController();
            controller.name = name;

            ValidationResult result = forms.validate(person, controller);

            assertFalse(result.isValid());
            assertEquals("a", person.getName());
            assertTrue(result.unmapped().isEmpty());
            assertTrue(name.getPseudoClassStates().contains(INVALID));
            assertNotNull(name.getTooltip());
            assertTrue(name.getTooltip().getText().contains("blank") || name.getTooltip().getText().contains("3"));

            name.setText("");
            result = forms.validate(person, controller);
            assertFalse(result.isValid());
            assertTrue(name.getTooltip().getText().contains("blank"));
            assertTrue(name.getTooltip().getText().contains("3"));

            name.setText("Ada");
            result = forms.validate(person, controller);
            assertTrue(result.isValid());
            assertEquals("Ada", person.getName());
            assertFalse(name.getPseudoClassStates().contains(INVALID));
            assertNull(name.getTooltip());
        });
    }

    @Test
    void leavesJavaFxPropertiesToExistingBindings() throws Exception {
        onFx(() -> {
            NameModel model = new NameModel();
            TextField name = new TextField("Ada");
            NameController controller = new NameController();
            controller.name = name;

            ValidationResult result = forms.validate(model, controller);

            assertFalse(result.isValid());
            assertNull(model.getName());
            assertTrue(name.getPseudoClassStates().contains(INVALID));

            model.setName("Ada");
            result = forms.validate(model, controller);
            assertTrue(result.isValid());
            assertFalse(name.getPseudoClassStates().contains(INVALID));
        });
    }

    @Test
    void matchesValidatesAnnotation() throws Exception {
        onFx(() -> {
            Person person = new Person();
            TextField nameField = new TextField();
            RenamedController controller = new RenamedController();
            controller.nameField = nameField;

            ValidationResult result = forms.validate(person, controller);

            assertFalse(result.isValid());
            assertTrue(nameField.getPseudoClassStates().contains(INVALID));
            assertEquals("", person.getName());
        });
    }

    @Test
    void showsClassLevelMessagesOnFormErrorsLabel() throws Exception {
        onFx(() -> {
            Confirmed confirmed = new Confirmed();
            TextField name = new TextField("Ada");
            TextField confirm = new TextField("Bob");
            Label errors = new Label("placeholder");
            ConfirmedController controller = new ConfirmedController();
            controller.name = name;
            controller.confirm = confirm;
            controller.errors = errors;

            ValidationResult result = forms.validate(confirmed, controller);

            assertFalse(result.isValid());
            assertEquals("names differ", errors.getText());
            assertTrue(result.unmapped().isEmpty());
            assertFalse(name.getPseudoClassStates().contains(INVALID));

            confirm.setText("Ada");
            result = forms.validate(confirmed, controller);
            assertTrue(result.isValid());
            assertEquals("", errors.getText());
        });
    }

    @Test
    void reportsViolationsWithNoMatchingNode() throws Exception {
        onFx(() -> {
            Account account = new Account();
            TextField name = new TextField("Ada");
            AccountController controller = new AccountController();
            controller.name = name;

            ValidationResult result = forms.validate(account, controller);

            assertFalse(result.isValid());
            assertEquals(1, result.unmapped().size());
            assertEquals("email", result.unmapped().iterator().next().getPropertyPath().toString());
            assertFalse(name.getPseudoClassStates().contains(INVALID));
            assertTrue(result.violations().stream()
                    .anyMatch(violation -> violation.getPropertyPath().toString().equals("email")));
        });
    }

    @Test
    void restoresThePreviousTooltip() throws Exception {
        onFx(() -> {
            Person person = new Person();
            TextField name = new TextField();
            Tooltip hint = new Tooltip("hint");
            name.setTooltip(hint);
            PersonController controller = new PersonController();
            controller.name = name;

            forms.validate(person, controller);
            assertTrue(name.getPseudoClassStates().contains(INVALID));
            assertTrue(name.getTooltip().getText().contains("blank"));

            name.setText("Ada");
            forms.validate(person, controller);
            assertFalse(name.getPseudoClassStates().contains(INVALID));
            assertSame(hint, name.getTooltip());
        });
    }

    @Test
    void watchClearsThePseudoClassWhenTheValueBecomesValid() throws Exception {
        onFx(() -> {
            Person person = new Person();
            TextField name = new TextField();
            PersonController controller = new PersonController();
            controller.name = name;

            Subscription subscription = forms.watch(person, controller);

            assertTrue(name.getPseudoClassStates().contains(INVALID));
            name.setText("Ada");
            assertFalse(name.getPseudoClassStates().contains(INVALID));
            assertEquals("Ada", person.getName());

            subscription.unsubscribe();
            name.setText("");
            assertFalse(name.getPseudoClassStates().contains(INVALID));
            assertEquals("Ada", person.getName());
        });
    }

    @Test
    void decoratesUnsupportedNodesWithoutListening() throws Exception {
        onFx(() -> {
            Person person = new Person();
            Label name = new Label();
            LabelController controller = new LabelController();
            controller.name = name;

            Subscription subscription = forms.watch(person, controller);

            assertTrue(name.getPseudoClassStates().contains(INVALID));
            subscription.unsubscribe();
        });
    }

    @Test
    void copiesSupportedControls() throws Exception {
        onFx(() -> {
            Profile profile = new Profile();
            ProfileController controller = new ProfileController();
            controller.notes = new TextArea("notes");
            controller.city = new ComboBox<>();
            controller.city.setValue("Oslo");
            controller.birthday = new DatePicker(LocalDate.of(2026, 12, 15));
            controller.level = new ChoiceBox<>();
            controller.level.setValue("pro");
            controller.accepted = new CheckBox();
            controller.accepted.setSelected(true);
            controller.member = new RadioButton();
            controller.member.setSelected(true);
            controller.count = new Slider();
            controller.count.setValue(12.9);
            controller.rank = new Spinner<>();
            controller.rank.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10, 4));

            ValidationResult result = forms.validate(profile, controller);

            assertTrue(result.isValid());
            assertEquals("notes", profile.getNotes());
            assertEquals("Oslo", profile.getCity());
            assertEquals(LocalDate.of(2026, 12, 15), profile.getBirthday());
            assertEquals("pro", profile.getLevel());
            assertTrue(profile.isAccepted());
            assertTrue(profile.isMember());
            assertEquals(12, profile.getCount());
            assertEquals(4, profile.getRank());
        });
    }

    @Test
    void validatesSliderAndCheckBox() throws Exception {
        onFx(() -> {
            Limits limits = new Limits();
            LimitsController controller = new LimitsController();
            controller.count = new Slider();
            controller.count.setValue(10);
            controller.accepted = new CheckBox();

            ValidationResult result = forms.validate(limits, controller);

            assertFalse(result.isValid());
            assertEquals(10, limits.getCount());
            assertFalse(limits.isAccepted());
            assertTrue(controller.count.getPseudoClassStates().contains(INVALID));
            assertTrue(controller.accepted.getPseudoClassStates().contains(INVALID));

            controller.count.setValue(60);
            controller.accepted.setSelected(true);
            result = forms.validate(limits, controller);
            assertTrue(result.isValid());
            assertEquals(60, limits.getCount());
            assertFalse(controller.count.getPseudoClassStates().contains(INVALID));
            assertFalse(controller.accepted.getPseudoClassStates().contains(INVALID));
        });
    }

    @Test
    void installsTheStylesheetWhenTheNodeJoinsAScene() throws Exception {
        onFx(() -> {
            TextField name = new TextField();
            PersonController controller = new PersonController();
            controller.name = name;

            forms.validate(new Person(), controller);
            Scene scene = new Scene(new Group(name));

            assertTrue(scene.getStylesheets().stream().anyMatch(sheet -> sheet.contains("fluda-validation.css")));
        });
    }

    @Test
    void readsFxmlFieldsDeclaredOnASuperclass() throws Exception {
        onFx(() -> {
            Person person = new Person();
            TextField name = new TextField("Ada");
            ChildController controller = new ChildController();
            controller.setName(name);

            assertTrue(forms.validate(person, controller).isValid());
            assertEquals("Ada", person.getName());
        });
    }

    @Test
    void rejectsANullFxmlField() throws Exception {
        onFx(() -> {
            IllegalStateException exception = assertThrows(IllegalStateException.class,
                    () -> forms.validate(new Person(), new PersonController()));
            assertTrue(exception.getMessage().contains("name"));
        });
    }

    @Test
    void rejectsFormErrorsThatAreNotLabels() throws Exception {
        onFx(() -> {
            BadErrors controller = new BadErrors();
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> forms.validate(new Person(), controller));
            assertTrue(exception.getMessage().contains("Label"));
        });
    }

    @Test
    void validateRequiresTheJavaFxThread() {
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> forms.validate(new Object(), new Object()));
        assertTrue(exception.getMessage().contains("JavaFX"));
    }

    @Test
    void proxyConstructorCannotValidate() {
        FxValidator created = new FxValidator();
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> created.validate(new Object(), new Object()));
        assertEquals("CDI client proxy", exception.getMessage());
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
        @Size(min = 3)
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    public static class PersonController {

        @FXML
        private TextField name;
    }

    public static class NameModel {

        @NotBlank
        private final StringProperty name = new SimpleStringProperty();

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

    public static class NameController {

        @FXML
        private TextField name;
    }

    public static class RenamedController {

        @FXML
        @Validates("name")
        private TextField nameField;
    }

    @DifferentNames
    public static class Confirmed {

        @NotBlank
        private String name;

        private String confirm;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getConfirm() {
            return confirm;
        }

        public void setConfirm(String confirm) {
            this.confirm = confirm;
        }
    }

    public static class ConfirmedController {

        @FXML
        private TextField name;

        @FXML
        private TextField confirm;

        @FormErrors
        private Label errors;
    }

    public static class Account {

        @NotBlank
        private String name;

        @NotBlank
        private String email;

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

    public static class AccountController {

        @FXML
        private TextField name;
    }

    public static class LabelController {

        @FXML
        @Validates("name")
        private Label name;
    }

    public static class Profile {

        private String notes;
        private String city;
        private LocalDate birthday;
        private String level;
        private boolean accepted;
        private boolean member;
        private int count;
        private Integer rank;

        public String getNotes() {
            return notes;
        }

        public void setNotes(String notes) {
            this.notes = notes;
        }

        public String getCity() {
            return city;
        }

        public void setCity(String city) {
            this.city = city;
        }

        public LocalDate getBirthday() {
            return birthday;
        }

        public void setBirthday(LocalDate birthday) {
            this.birthday = birthday;
        }

        public String getLevel() {
            return level;
        }

        public void setLevel(String level) {
            this.level = level;
        }

        public boolean isAccepted() {
            return accepted;
        }

        public void setAccepted(boolean accepted) {
            this.accepted = accepted;
        }

        public boolean isMember() {
            return member;
        }

        public void setMember(boolean member) {
            this.member = member;
        }

        public int getCount() {
            return count;
        }

        public void setCount(int count) {
            this.count = count;
        }

        public Integer getRank() {
            return rank;
        }

        public void setRank(Integer rank) {
            this.rank = rank;
        }
    }

    public static class ProfileController {

        @FXML
        private TextArea notes;

        @FXML
        private ComboBox<String> city;

        @FXML
        private DatePicker birthday;

        @FXML
        private ChoiceBox<String> level;

        @FXML
        private CheckBox accepted;

        @FXML
        private RadioButton member;

        @FXML
        private Slider count;

        @FXML
        private Spinner<Integer> rank;
    }

    public static class Limits {

        @Min(50)
        private int count;

        @AssertTrue
        private boolean accepted;

        public int getCount() {
            return count;
        }

        public void setCount(int count) {
            this.count = count;
        }

        public boolean isAccepted() {
            return accepted;
        }

        public void setAccepted(boolean accepted) {
            this.accepted = accepted;
        }
    }

    public static class LimitsController {

        @FXML
        private Slider count;

        @FXML
        private CheckBox accepted;
    }

    public static class BaseController {

        @FXML
        private TextField name;

        void setName(TextField name) {
            this.name = name;
        }
    }

    public static class ChildController extends BaseController {
    }

    public static class BadErrors {

        @FormErrors
        private TextField errors = new TextField();
    }

    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @Constraint(validatedBy = DifferentNames.Checker.class)
    public @interface DifferentNames {

        String message() default "names differ";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};

        class Checker implements ConstraintValidator<DifferentNames, Confirmed> {

            @Override
            public boolean isValid(Confirmed value, ConstraintValidatorContext context) {
                if (value == null) {
                    return true;
                }
                return Objects.equals(value.getName(), value.getConfirm());
            }
        }
    }
}
