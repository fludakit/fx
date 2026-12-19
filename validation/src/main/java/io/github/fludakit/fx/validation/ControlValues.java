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

import java.time.LocalDate;
import java.util.Optional;

/**
 * Reads, writes, and observes the controls a form can bind.
 */
final class ControlValues {

    private ControlValues() {
    }

    static boolean supported(Node node) {
        return read(node).supported();
    }

    static Read read(Node node) {
        if (node instanceof TextInputControl text) {
            return Read.supported(text.getText());
        }
        if (node instanceof ComboBoxBase<?> combo) {
            Object value = combo.getValue();
            if (combo instanceof javafx.scene.control.ComboBox<?> box && box.isEditable() && value == null) {
                String typed = box.getEditor().getText();
                if (typed != null && !typed.isEmpty()) {
                    return Read.supported(typed);
                }
            }
            return Read.supported(value);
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

    static void write(Node node, Object value) {
        if (node instanceof TextInputControl text) {
            text.setText(value == null ? "" : String.valueOf(value));
            return;
        }
        if (node instanceof javafx.scene.control.DatePicker picker) {
            picker.setValue(value instanceof LocalDate date ? date : null);
            return;
        }
        if (node instanceof ComboBoxBase<?> combo) {
            ((ComboBoxBase) combo).setValue(value);
            return;
        }
        if (node instanceof ChoiceBox<?> choice) {
            ((ChoiceBox) choice).setValue(value);
            return;
        }
        if (node instanceof CheckBox check) {
            check.setSelected(Boolean.TRUE.equals(value));
            return;
        }
        if (node instanceof RadioButton radio) {
            radio.setSelected(Boolean.TRUE.equals(value));
            return;
        }
        if (node instanceof Slider slider && value instanceof Number number) {
            slider.setValue(number.doubleValue());
            return;
        }
        if (node instanceof Spinner<?> spinner && spinner.getValueFactory() != null) {
            ((Spinner) spinner).getValueFactory().setValue(value);
        }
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
