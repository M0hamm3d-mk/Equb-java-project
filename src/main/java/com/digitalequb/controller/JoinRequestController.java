package com.digitalequb.controller;

import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.JoinRequest;
import com.digitalequb.model.Notification;
import com.digitalequb.service.JoinRequestException;
import com.digitalequb.service.JoinRequestService;
import com.digitalequb.util.FileOpenUtil;
import com.digitalequb.util.FileUploadUtil;
import com.digitalequb.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class JoinRequestController {

    @FXML
    private Label messageLabel;

    @FXML
    private Label notificationBadge;

    @FXML
    private ComboBox<EqubGroup> availableGroupsCombo;

    @FXML
    private Label nationalIdLabel;

    @FXML
    private Button browseNationalIdButton;

    @FXML
    private Button sendRequestButton;

    @FXML
    private Button refreshButton;

    @FXML
    private Button markReadButton;

    @FXML
    private VBox adminPanel;

    @FXML
    private TableView<JoinRequest> myRequestsTable;

    @FXML
    private TableColumn<JoinRequest, String> colMyGroup;

    @FXML
    private TableColumn<JoinRequest, String> colMyStatus;

    @FXML
    private TableColumn<JoinRequest, String> colMyDate;

    @FXML
    private TableColumn<JoinRequest, String> colMyReview;

    @FXML
    private TableView<JoinRequest> pendingTable;

    @FXML
    private TableColumn<JoinRequest, String> colPendingUser;

    @FXML
    private TableColumn<JoinRequest, String> colPendingGroup;

    @FXML
    private TableColumn<JoinRequest, String> colPendingDate;

    @FXML
    private TableColumn<JoinRequest, String> colPendingHasId;

    @FXML
    private Button openNationalIdButton;

    @FXML
    private Button approveButton;

    @FXML
    private Button rejectButton;

    @FXML
    private TableView<Notification> notificationsTable;

    @FXML
    private TableColumn<Notification, String> colNotifMessage;

    @FXML
    private TableColumn<Notification, String> colNotifDate;

    private final JoinRequestService joinRequestService = new JoinRequestService();
    private Path selectedNationalIdFile;

    @FXML
    private void initialize() {
        setupTables();
        bindActions();
        loadData();
    }

    private void setupTables() {
        colMyGroup.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getGroupName()));
        colMyStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().name()));
        colMyDate.setCellValueFactory(d -> new SimpleStringProperty(formatDate(d.getValue().getRequestDate())));
        colMyReview.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getAdminReviewMessage() != null ? d.getValue().getAdminReviewMessage() : ""));

        colPendingUser.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUserFullName()));
        colPendingGroup.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getGroupName()));
        colPendingDate.setCellValueFactory(d -> new SimpleStringProperty(formatDate(d.getValue().getRequestDate())));
        colPendingHasId.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getNationalIdFilePath() != null && !d.getValue().getNationalIdFilePath().isBlank()
                        ? "Yes" : "No"));

        colNotifMessage.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMessage()));
        colNotifDate.setCellValueFactory(d -> new SimpleStringProperty(formatDate(d.getValue().getCreatedAt())));
    }

    private void bindActions() {
        browseNationalIdButton.setOnAction(e -> handleBrowseNationalId());
        sendRequestButton.setOnAction(e -> handleSendRequest());
        refreshButton.setOnAction(e -> loadData());
        markReadButton.setOnAction(e -> handleMarkRead());
        openNationalIdButton.setOnAction(e -> handleOpenNationalId());
        approveButton.setOnAction(e -> handleApprove());
        rejectButton.setOnAction(e -> handleReject());
    }

    private void loadData() {
        hideMessage();
        String errorMessage = null;

        try {
            availableGroupsCombo.setItems(FXCollections.observableArrayList(
                    joinRequestService.getGroupsAvailableToJoin()));
            setupGroupCombo();
        } catch (JoinRequestException ex) {
            errorMessage = ex.getMessage();
        }

        try {
            myRequestsTable.setItems(FXCollections.observableArrayList(joinRequestService.getMyRequests()));
        } catch (JoinRequestException ex) {
            myRequestsTable.setItems(FXCollections.observableArrayList());
            errorMessage = ex.getMessage();
        }

        try {
            boolean canManage = joinRequestService.canManageJoinRequests();
            adminPanel.setVisible(canManage);
            adminPanel.setManaged(canManage);

            if (canManage) {
                pendingTable.setItems(FXCollections.observableArrayList(
                        joinRequestService.getPendingRequestsForAdmin()));
            } else {
                pendingTable.setItems(FXCollections.observableArrayList());
            }
        } catch (JoinRequestException ex) {
            adminPanel.setVisible(false);
            adminPanel.setManaged(false);
            pendingTable.setItems(FXCollections.observableArrayList());
            errorMessage = ex.getMessage();
        }

        try {
            notificationsTable.setItems(FXCollections.observableArrayList(
                    joinRequestService.getMyNotifications()));
            int unread = joinRequestService.getUnreadNotificationCount();
            notificationBadge.setText("Unread notifications: " + unread);
        } catch (JoinRequestException ex) {
            notificationsTable.setItems(FXCollections.observableArrayList());
            notificationBadge.setText("Unread notifications: 0");
            errorMessage = ex.getMessage();
        }

        if (errorMessage != null) {
            showError(errorMessage);
        } else {
            hideMessage();
        }
    }

    private void setupGroupCombo() {
        availableGroupsCombo.setCellFactory(p -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(EqubGroup item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getGroupName());
            }
        });
        availableGroupsCombo.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(EqubGroup item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getGroupName());
            }
        });
    }

    private void handleBrowseNationalId() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select National ID Document");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images and PDF", "*.jpg", "*.jpeg", "*.png", "*.pdf")
        );
        var file = chooser.showOpenDialog(browseNationalIdButton.getScene().getWindow());
        if (file != null) {
            selectedNationalIdFile = file.toPath();
            nationalIdLabel.setText(file.getName());
        }
    }

    private void handleSendRequest() {
        EqubGroup group = availableGroupsCombo.getSelectionModel().getSelectedItem();
        if (group == null) {
            showError("Select a group first.");
            return;
        }
        if (selectedNationalIdFile == null) {
            showError("Please upload your National ID document.");
            return;
        }

        try {
            long userId = SessionManager.getInstance().getCurrentUser()
                    .orElseThrow(() -> new JoinRequestException("You must be logged in."))
                    .getId();

            String storedPath = FileUploadUtil.save(
                    selectedNationalIdFile,
                    FileUploadUtil.UploadCategory.NATIONAL_ID,
                    userId
            );

            joinRequestService.sendJoinRequest(group.getId(), storedPath);
            showSuccess("Join request sent with National ID. Wait for Group Admin approval.");
            selectedNationalIdFile = null;
            nationalIdLabel.setText("No ID file");
            loadData();
        } catch (IOException ex) {
            showError(ex.getMessage());
        } catch (JoinRequestException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleOpenNationalId() {
        JoinRequest selected = pendingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a pending request.");
            return;
        }
        FileOpenUtil.openFile(selected.getNationalIdFilePath());
    }

    private void handleApprove() {
        JoinRequest selected = pendingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a pending request.");
            return;
        }
        Optional<String> review = promptReviewMessage("Approval message (optional)");
        try {
            joinRequestService.approveRequest(selected.getId(), review.orElse(null));
            showSuccess("Request approved. User added to group.");
            loadData();
        } catch (JoinRequestException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleReject() {
        JoinRequest selected = pendingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a pending request.");
            return;
        }
        Optional<String> review = promptReviewMessage("Rejection reason (optional)");
        try {
            joinRequestService.rejectRequest(selected.getId(), review.orElse(null));
            showSuccess("Request rejected.");
            loadData();
        } catch (JoinRequestException ex) {
            showError(ex.getMessage());
        }
    }

    private Optional<String> promptReviewMessage(String prompt) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Review Message");
        dialog.setHeaderText(null);
        dialog.setContentText(prompt);
        return dialog.showAndWait();
    }

    private void handleMarkRead() {
        try {
            joinRequestService.markNotificationsRead();
            showSuccess("Notifications marked as read.");
            loadData();
        } catch (JoinRequestException ex) {
            showError(ex.getMessage());
        }
    }

    private String formatDate(LocalDateTime dt) {
        return dt == null ? "" : dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    private void showError(String msg) {
        messageLabel.setText(msg);
        messageLabel.setStyle("-fx-text-fill: red;");
        messageLabel.setVisible(true);
    }

    private void showSuccess(String msg) {
        messageLabel.setText(msg);
        messageLabel.setStyle("-fx-text-fill: green;");
        messageLabel.setVisible(true);
    }

    private void hideMessage() {
        messageLabel.setText("");
        messageLabel.setVisible(false);
    }
}
