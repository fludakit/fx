package io.github.fludakit.fx.validation;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Control;
import javafx.scene.control.Tooltip;

import java.net.URL;
import java.util.List;

/**
 * Paints and clears the {@code invalid} pseudo-class and the violation tooltip on one node.
 */
final class NodeDecorations {

    static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");

    private static final String PREVIOUS_TOOLTIP = "fluda.fx.validation.previousTooltip";
    private static final String OWNED_TOOLTIP = "fluda.fx.validation.tooltip";
    private static final String STYLE_WATCH = "fluda.fx.validation.styleWatch";
    private static final Object NO_TOOLTIP = new Object();

    private NodeDecorations() {
    }

    static void apply(Node node, List<String> messages) {
        installStylesheet(node);
        if (messages.isEmpty()) {
            clear(node);
            return;
        }
        node.pseudoClassStateChanged(INVALID, true);
        Tooltip owned = ownedTooltip(node);
        owned.setText(String.join("\n", messages));
    }

    private static void clear(Node node) {
        node.pseudoClassStateChanged(INVALID, false);
        Object owned = node.getProperties().remove(OWNED_TOOLTIP);
        if (!(owned instanceof Tooltip tooltip)) {
            return;
        }
        Object previous = node.getProperties().remove(PREVIOUS_TOOLTIP);
        hide(node, tooltip);
        if (previous instanceof Tooltip restored) {
            show(node, restored);
        }
    }

    private static Tooltip ownedTooltip(Node node) {
        Object existing = node.getProperties().get(OWNED_TOOLTIP);
        if (existing instanceof Tooltip tooltip) {
            return tooltip;
        }
        Tooltip current = currentTooltip(node);
        node.getProperties().put(PREVIOUS_TOOLTIP, current == null ? NO_TOOLTIP : current);
        Tooltip owned = new Tooltip();
        node.getProperties().put(OWNED_TOOLTIP, owned);
        show(node, owned);
        return owned;
    }

    private static Tooltip currentTooltip(Node node) {
        if (node instanceof Control control) {
            return control.getTooltip();
        }
        return null;
    }

    private static void show(Node node, Tooltip tooltip) {
        if (node instanceof Control control) {
            control.setTooltip(tooltip);
            return;
        }
        Tooltip.install(node, tooltip);
    }

    private static void hide(Node node, Tooltip tooltip) {
        if (node instanceof Control control) {
            if (control.getTooltip() == tooltip) {
                control.setTooltip(null);
            }
            return;
        }
        Tooltip.uninstall(node, tooltip);
    }

    private static void installStylesheet(Node node) {
        if (node.getProperties().putIfAbsent(STYLE_WATCH, Boolean.TRUE) == null) {
            node.sceneProperty().addListener((obs, previous, scene) -> addSheet(scene));
        }
        addSheet(node.getScene());
    }

    private static void addSheet(Scene scene) {
        if (scene == null) {
            return;
        }
        String sheet = stylesheet();
        if (!scene.getStylesheets().contains(sheet)) {
            scene.getStylesheets().add(sheet);
        }
    }

    private static String stylesheet() {
        URL resource = NodeDecorations.class.getResource("fluda-validation.css");
        if (resource == null) {
            throw new IllegalStateException("fluda-validation.css is missing");
        }
        return resource.toExternalForm();
    }
}
