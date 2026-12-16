package io.github.fludakit.fx.validation;

import javafx.beans.value.ObservableValue;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextInputControl;

import java.util.Optional;

/**
 * Reads and observes the controls {@link FxValidator} knows how to copy from.
 */
final class ControlValues {

    private ControlValues() {
    }

    static Read read(Node node) {
        if (node instanceof TextInputControl text) {
            return Read.supported(text.getText());
        }
        if (node instanceof ComboBoxBase<?> combo) {
            return Read.supported(combo.getValue());
        }
        if (node instanceof ChoiceBox<?> choice) {
            return Read.supported(choice.getValue());
        }
        if (node instanceof CheckBox check) {
            return Read.supported(check.isSelected());
        }
        if (node instanceof RadioButton radio) {
            return Read.supported(radio.isSelected());
        }
        if (node instanceof Slider slider) {
            return Read.supported(slider.getValue());
        }
        if (node instanceof Spinner<?> spinner) {
            return Read.supported(spinner.getValue());
        }
        return Read.unsupported();
    }

    static Optional<ObservableValue<?>> observable(Node node) {
        if (node instanceof TextInputControl text) {
            return Optional.of(text.textProperty());
        }
        if (node instanceof ComboBoxBase<?> combo) {
            return Optional.of(combo.valueProperty());
        }
        if (node instanceof ChoiceBox<?> choice) {
            return Optional.of(choice.valueProperty());
        }
        if (node instanceof CheckBox check) {
            return Optional.of(check.selectedProperty());
        }
        if (node instanceof RadioButton radio) {
            return Optional.of(radio.selectedProperty());
        }
        if (node instanceof Slider slider) {
            return Optional.of(slider.valueProperty());
        }
        if (node instanceof Spinner<?> spinner) {
            return Optional.of(spinner.valueProperty());
        }
        return Optional.empty();
    }

    record Read(boolean supported, Object value) {

        static Read supported(Object value) {
            return new Read(true, value);
        }

        static Read unsupported() {
            return new Read(false, null);
        }
    }
}
