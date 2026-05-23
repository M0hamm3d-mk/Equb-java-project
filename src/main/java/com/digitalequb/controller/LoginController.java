package com.digitalequb.controller;

import com.digitalequb.service.AuthException;
import com.digitalequb.service.UserService;
import com.digitalequb.util.FxmlLoaderUtil;
import com.digitalequb.util.SceneNavigator;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label errorLabel;

    @FXML
    private Button loginButton;

    @FXML
    private Hyperlink registerLink;

    private Stage stage;
    private final UserService userService = new UserService();

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    @FXML
    private void initialize() {
        hideError();
        loginButton.setOnAction(event -> handleLogin());
        registerLink.setOnAction(event -> openRegister());
    }

    private void handleLogin() {
        hideError();
        try {
            userService.login(usernameField.getText(), passwordField.getText());
            passwordField.clear();
            SceneNavigator.openDashboard(stage);
        } catch (AuthException ex) {
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError("Could not open dashboard.");
        }
    }

    private void openRegister() {
        try {
            FxmlLoaderUtil.FxmlLoadResult<RegisterController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/register.fxml", RegisterController.class);

            result.controller().setStage(stage);
            stage.setTitle("Digital Equb - Register");
            stage.getScene().setRoot(result.root());
        } catch (Exception ex) {
            showError("Could not open registration screen.");
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setStyle("-fx-text-fill: red;");
        errorLabel.setVisible(true);
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
    }
}