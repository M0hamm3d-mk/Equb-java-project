package com.digitalequb.util;

import javafx.scene.control.Alert;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FileOpenUtil {

    private FileOpenUtil() {}

    public static void openFile(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            showError("No file path available.");
            return;
        }

        Path path = FileUploadUtil.resolveStoredPath(relativePath);
        if (!Files.exists(path)) {
            showError("File not found: " + path);
            return;
        }

        try {
            if (!Desktop.isDesktopSupported()) {
                showError("Desktop is not supported on this system.");
                return;
            }
            Desktop.getDesktop().open(path.toFile());
        } catch (IOException ex) {
            showError("Could not open file: " + ex.getMessage());
        }
    }

    private static void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Open File");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
