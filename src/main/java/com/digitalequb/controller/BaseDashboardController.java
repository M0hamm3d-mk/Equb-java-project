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
import javafx.scene.layout.FlowPane;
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
    private ChatController activeChatController;
    private Button activeNavButton;

    protected abstract String getDashboardHeader();

    protected abstract boolean isAdminDashboard();

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    @FXML
    private void initialize() {
        headerLabel.setText(getDashboardHeader());
        SessionManager.getInstance().setOnUserProfileUpdated(this::bindUserInfo);
        bindUserInfo();
        setupNavigation();
        setActiveNav(navDashboard);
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
        navDashboard.setOnAction(e -> {
            setActiveNav(navDashboard);
            showDashboardHome();
        });
        navGroups.setOnAction(e -> {
            setActiveNav(navGroups);
            showGroups();
        });
        navPayments.setOnAction(e -> {
            setActiveNav(navPayments);
            showPayments();
        });
        navRounds.setOnAction(e -> {
            setActiveNav(navRounds);
            showRounds();
        });
        navRequests.setOnAction(e -> {
            setActiveNav(navRequests);
            showJoinRequests();
        });
        navGroupCreation.setOnAction(e -> {
            setActiveNav(navGroupCreation);
            showGroupCreationRequests();
        });
        navChat.setOnAction(e -> {
            setActiveNav(navChat);
            showChat();
        });
        navProfile.setOnAction(e -> {
            setActiveNav(navProfile);
            showProfile();
        });
        navLogout.setOnAction(e -> handleLogout());
    }

    private void setActiveNav(Button selected) {
        if (activeNavButton != null) {
            activeNavButton.getStyleClass().remove("nav-btn-active");
        }
        activeNavButton = selected;
        if (!selected.getStyleClass().contains("nav-btn-active")) {
            selected.getStyleClass().add("nav-btn-active");
        }
    }

    private void showDashboardHome() {
        User user = SessionManager.getInstance().getCurrentUser().orElse(null);
        String welcomeName = user != null ? user.getFirstName() : "User";

        Label title = new Label("Welcome, " + welcomeName + "!");
        title.getStyleClass().add("dashboard-home-title");

        Label subtitle = new Label(getDashboardHeader()
                + " — use the sidebar to manage your equb activities.");
        subtitle.getStyleClass().add("dashboard-home-subtitle");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(720);

        FlowPane stats = new FlowPane(16, 16);
        stats.getChildren().addAll(
                statCard("Groups", "View & manage"),
                statCard("Payments", "Track contributions"),
                statCard("Rounds", "Winner selection"),
                statCard(isAdminDashboard() ? "Approvals" : "Requests", "Pending items")
        );

        VBox pendingPanel = new VBox(8);
        pendingPanel.getStyleClass().add("home-panel");
        Label pendingTitle = new Label(isAdminDashboard() ? "Admin quick actions" : "Member quick actions");
        pendingTitle.getStyleClass().add("home-panel-title");
        Label pendingHint = new Label(isAdminDashboard()
                ? "Review join requests, payment proofs, and group creation requests from the sidebar."
                : "Submit payments, request groups, and track join request status from the sidebar.");
        pendingHint.getStyleClass().add("home-panel-hint");
        pendingPanel.getChildren().addAll(pendingTitle, pendingHint);

        VBox box = new VBox(20, title, subtitle, stats, pendingPanel);
        box.setAlignment(Pos.TOP_LEFT);
        box.setMaxWidth(900);

        contentArea.getChildren().setAll(box);
    }

    private VBox statCard(String value, String label) {
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("home-stat-value");
        Label descLabel = new Label(label);
        descLabel.getStyleClass().add("home-stat-label");
        VBox card = new VBox(4, valueLabel, descLabel);
        card.getStyleClass().add("home-stat-card");
        return card;
    }

    private void showGroups() {
        stopActiveChat();
        try {
            FxmlLoaderUtil.FxmlLoadResult<GroupController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/groups.fxml", GroupController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Groups module.");
        }
    }

    private void showPayments() {
        stopActiveChat();
        try {
            FxmlLoaderUtil.FxmlLoadResult<PaymentController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/payments.fxml", PaymentController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Payments module.");
        }
    }

    private void showRounds() {
        stopActiveChat();
        try {
            FxmlLoaderUtil.FxmlLoadResult<RoundController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/rounds.fxml", RoundController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Rounds module.");
        }
    }

    private void showJoinRequests() {
        stopActiveChat();
        try {
            FxmlLoaderUtil.FxmlLoadResult<JoinRequestController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/join-requests.fxml", JoinRequestController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Join Requests module.");
        }
    }

    private void showGroupCreationRequests() {
        stopActiveChat();
        try {
            FxmlLoaderUtil.FxmlLoadResult<GroupCreationRequestController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/group-creation-requests.fxml",
                            GroupCreationRequestController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Group Creation Requests module.");
        }
    }

    private void showChat() {
        stopActiveChat();
        try {
            FxmlLoaderUtil.FxmlLoadResult<ChatController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/chat.fxml", ChatController.class);
            activeChatController = result.controller();
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Chat module.");
        }
    }

    private void showProfile() {
        stopActiveChat();
        try {
            FxmlLoaderUtil.FxmlLoadResult<ProfileController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/profile.fxml", ProfileController.class);
            contentArea.getChildren().setAll(result.root());
        } catch (Exception ex) {
            showPlaceholder("Could not load Profile module.");
        }
    }

    private void stopActiveChat() {
        if (activeChatController != null) {
            activeChatController.shutdown();
            activeChatController = null;
        }
    }

    private void showPlaceholder(String sectionName) {
        stopActiveChat();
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
        stopActiveChat();
        try {
            SceneNavigator.openWelcome(stage);
        } catch (Exception ex) {
            showPlaceholder("Logout failed. Please restart the application.");
        }
    }

    private void redirectToLogin() {
        try {
            SceneNavigator.openWelcome(stage);
        } catch (Exception ignored) {
            // no-op
        }
    }
}