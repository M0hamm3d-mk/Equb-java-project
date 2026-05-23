package com.digitalequb.controller;

import com.digitalequb.model.User;
import com.digitalequb.util.FxmlLoaderUtil;
import com.digitalequb.util.SceneNavigator;
import com.digitalequb.util.SessionManager;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;

public abstract class BaseDashboardController {

    @FXML
    private Label headerLabel;

    @FXML
    private Label userIdLabel;

    @FXML
    private Label userNameLabel;

    @FXML
    private Label userEmailLabel;

    @FXML
    private Label userRoleLabel;

    @FXML
    private StackPane contentArea;

    @FXML
    private Button navDashboard;

    @FXML
    private Button navGroups;

    @FXML
    private Button navPayments;

    @FXML
    private Button navRounds;

    @FXML
    private Button navRequests;

    @FXML
    private Button navGroupCreation;

    @FXML
    private Button navChat;

    @FXML
    private Button navProfile;

    @FXML
    private Button navLogout;

    private Stage stage;

    protected abstract String getDashboardHeader();

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    @FXML
    private void initialize() {
        headerLabel.setText(getDashboardHeader());
        bindUserInfo();
        setupNavigation();
        showDashboardHome();
    }

    private void bindUserInfo() {
        SessionManager session = SessionManager.getInstance();

        if (!session.isLoggedIn()) {
            redirectToLogin();
            return;
        }

        User user = session.getCurrentUser().orElse(null);
        if (user == null) {
            redirectToLogin();
            return;
        }

        userIdLabel.setText("ID: " + user.getId());
        userEmailLabel.setText(user.getEmail());
        userRoleLabel.setText("Role: " + user.getRole().name());

        String usernameLine = "(@" + user.getUsername() + ")";
        if (user.getCreatedAt() != null) {
            String created = user.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            usernameLine += "  |  Joined: " + created;
        }
        userNameLabel.setText(user.getFirstName() + " " + user.getLastName() + "  " + usernameLine);
    }

    private void setupNavigation() {
        navDashboard.setOnAction(e -> showDashboardHome());
        navGroups.setOnAction(e -> showGroups());
        navPayments.setOnAction(e -> showPayments());
        navRounds.setOnAction(e -> showRounds());
        navRequests.setOnAction(e -> showJoinRequests());
        navGroupCreation.setOnAction(e -> showGroupCreationRequests());
        navChat.setOnAction(e -> showPlaceholder("Chat"));
        navProfile.setOnAction(e -> showPlaceholder("Profile"));
        navLogout.setOnAction(e -> handleLogout());
    }

    private void showDashboardHome() {
        User user = SessionManager.getInstance().getCurrentUser().orElse(null);
        String welcomeName = user != null ? user.getFirstName() : "User";

        Label title = new Label("Welcome, " + welcomeName + "!");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        Label subtitle = new Label(getDashboardHeader() + " - select a menu item from the sidebar.");
        subtitle.setStyle("-fx-font-size: 14px; -fx-text-fill: #555;");

        VBox box = new VBox(10, title, subtitle);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(20));
        box.setMaxWidth(700);

        contentArea.getChildren().setAll(box);
    }

    private void showGroups() {
        try {
            FxmlLoaderUtil.FxmlLoadResult<GroupController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/groups.fxml", GroupController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Groups module.");
        }
    }

    private void showPayments() {
        try {
            FxmlLoaderUtil.FxmlLoadResult<PaymentController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/payments.fxml", PaymentController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Payments module.");
        }
    }

    private void showRounds() {
        try {
            FxmlLoaderUtil.FxmlLoadResult<RoundController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/rounds.fxml", RoundController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Rounds module.");
        }
    }

    private void showJoinRequests() {
        try {
            FxmlLoaderUtil.FxmlLoadResult<JoinRequestController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/join-requests.fxml", JoinRequestController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Join Requests module.");
        }
    }

    private void showGroupCreationRequests() {
        try {
            FxmlLoaderUtil.FxmlLoadResult<GroupCreationRequestController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/group-creation-requests.fxml",
                            GroupCreationRequestController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Group Creation Requests module.");
        }
    }

    private void showPlaceholder(String sectionName) {
        Label title = new Label(sectionName);
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        Label message = new Label(sectionName + " module will be implemented in the next phase.");
        message.setStyle("-fx-font-size: 14px; -fx-text-fill: #666;");

        VBox box = new VBox(8, title, message);
        box.setAlignment(Pos.TOP_LEFT);
        box.setPadding(new Insets(20));
        box.setMaxWidth(700);

        contentArea.getChildren().setAll(box);
    }

    private void handleLogout() {
        try {
            SceneNavigator.openLogin(stage);
        } catch (Exception ex) {
            showPlaceholder("Logout failed. Please restart the application.");
        }
    }

    private void redirectToLogin() {
        try {
            SceneNavigator.openLogin(stage);
        } catch (Exception ignored) {
            // no-op
        }
    }
}