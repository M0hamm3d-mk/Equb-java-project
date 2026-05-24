package com.digitalequb.controller;

import com.digitalequb.model.User;
import com.digitalequb.service.ProfileException;
import com.digitalequb.service.ProfileService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.time.format.DateTimeFormatter;

public class ProfileController {

    @FXML
    private Label messageLabel;

    @FXML
    private Label accountIdLabel;

    @FXML
    private Label accountUsernameLabel;

    @FXML
    private Label accountRoleLabel;

    @FXML
    private Label accountJoinedLabel;

    @FXML
    private TextField usernameField;

    @FXML
    private TextField firstNameField;

    @FXML
    private TextField lastNameField;

    @FXML
    private TextField emailField;

    @FXML
    private PasswordField currentPasswordField;

    @FXML
    private PasswordField newPasswordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Button refreshButton;

    @FXML
    private Button saveProfileButton;

    @FXML
    private Button changePasswordButton;

    private final ProfileService profileService = new ProfileService();

    @FXML
    private void initialize() {
        bindActions();
        loadProfile();
    }

    private void bindActions() {
        refreshButton.setOnAction(e -> loadProfile());
        saveProfileButton.setOnAction(e -> handleSaveProfile());
        changePasswordButton.setOnAction(e -> handleChangePassword());
    }

    private void loadProfile() {
        try {
            User user = profileService.getCurrentUserProfile();
            fillAccountInfo(user);
            fillEditForm(user);
            hideMessage();
        } catch (ProfileException ex) {
            showError(ex.getMessage());
        }
    }

    private void fillAccountInfo(User user) {
        accountIdLabel.setText(String.valueOf(user.getId()));
        accountUsernameLabel.setText(user.getUsername());
        accountRoleLabel.setText(user.getRole().name());
        if (user.getCreatedAt() != null) {
            accountJoinedLabel.setText(user.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        } else {
            accountJoinedLabel.setText("—");
        }
    }

    private void fillEditForm(User user) {
        usernameField.setText(user.getUsername());
        firstNameField.setText(user.getFirstName());
        lastNameField.setText(user.getLastName());
        emailField.setText(user.getEmail());
    }

    private void handleSaveProfile() {
        try {
            profileService.updateProfile(
                    usernameField.getText(),
                    firstNameField.getText(),
                    lastNameField.getText(),
                    emailField.getText()
            );
            loadProfile();
            showSuccess("Profile updated successfully. Sidebar refreshed.");
        } catch (ProfileException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleChangePassword() {
        try {
            profileService.changePassword(
                    currentPasswordField.getText(),
                    newPasswordField.getText(),
                    confirmPasswordField.getText()
            );
            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            showSuccess("Password changed successfully.");
        } catch (ProfileException ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String message) {
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: #c0392b;");
        messageLabel.setVisible(true);
    }

    private void showSuccess(String message) {
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: #27ae60;");
        messageLabel.setVisible(true);
    }

    private void hideMessage() {
        messageLabel.setText("");
        messageLabel.setVisible(false);
    }
}
