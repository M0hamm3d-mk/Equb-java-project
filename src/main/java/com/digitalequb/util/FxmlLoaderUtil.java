package com.digitalequb.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

import java.io.IOException;
import java.util.Objects;

public final class FxmlLoaderUtil {

    private FxmlLoaderUtil() {
    }

    public static Parent load(String fxmlPath) throws IOException {
        return loadWithController(fxmlPath, Object.class).root();
    }

    public static <T> FxmlLoadResult<T> loadWithController(String fxmlPath, Class<T> controllerType) throws IOException {
        String resource = fxmlPath.startsWith("/") ? fxmlPath : "/" + fxmlPath;

        FXMLLoader loader = new FXMLLoader(
                Objects.requireNonNull(
                        FxmlLoaderUtil.class.getResource(resource),
                        "FXML not found: " + resource
                )
        );

        Parent root = loader.load();
        T controller = controllerType.cast(loader.getController());
        return new FxmlLoadResult<>(root, controller);
    }

    public record FxmlLoadResult<T>(Parent root, T controller) {
    }
}