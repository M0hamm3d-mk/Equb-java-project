package com.digitalequb.controller;

import com.digitalequb.service.AuthException;
import com.digitalequb.service.UserService;
import com.digitalequb.util.FxmlLoaderUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class RegisterController {

    @FXML
    private TextField usernameField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField firstNameField;

    @FXML
    private TextField lastNameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Label errorLabel;

    @FXML
    private Button registerButton;

    @FXML
    private Hyperlink loginLink;

    private Stage stage;
    private final UserService userService = new UserService();

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    @FXML
    private void initialize() {
        hideError();
        registerButton.setOnAction(event -> handleRegister());
        loginLink.setOnAction(event -> openLogin());
    }

    private void handleRegister() {
        hideError();

        if (!passwordField.getText().equals(confirmPasswordField.getText())) {
            showError("Passwords do not match.");
            return;
        }

        try {
            userService.register(
                    usernameField.getText(),
                    emailField.getText(),
                    passwordField.getText(),
                    firstNameField.getText(),
                    lastNameField.getText()
            );

            showMessage("Registration successful. Please login.");
            clearForm();
            openLogin();
        } catch (AuthException ex) {
            showError(ex.getMessage());
        }
    }

    private void openLogin() {
        try {
            FxmlLoaderUtil.FxmlLoadResult<LoginController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/login.fxml", LoginController.class);

            result.controller().setStage(stage);
            stage.setTitle("Digital Equb - Login");
            stage.getScene().setRoot(result.root());
        } catch (Exception ex) {
            showError("Could not open login screen.");
        }
    }

    private void clearForm() {
        usernameField.clear();
        emailField.clear();
        firstNameField.clear();
        lastNameField.clear();
        passwordField.clear();
        confirmPasswordField.clear();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setStyle("-fx-text-fill: red;");
        errorLabel.setVisible(true);
    }

    private void showMessage(String message) {
        errorLabel.setText(message);
        errorLabel.setStyle("-fx-text-fill: green;");
        errorLabel.setVisible(true);
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
    }
}