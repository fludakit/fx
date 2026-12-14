package io.github.fludakit.fx.cdi.fxml;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class SharedGreeting {

    public String text() {
        return "hello";
    }
}
