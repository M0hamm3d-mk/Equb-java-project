package com.digitalequb.controller;

import com.digitalequb.model.GroupCreationRequest;
import com.digitalequb.service.GroupCreationRequestException;
import com.digitalequb.service.GroupCreationRequestService;
import com.digitalequb.util.FileOpenUtil;
import com.digitalequb.util.FileUploadUtil;
import com.digitalequb.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class GroupCreationRequestController {

    @FXML
    private Label messageLabel;

    @FXML
    private TextField groupNameField;

    @FXML
    private TextArea descriptionArea;

    @FXML
    private TextField contributionField;

    @FXML
    private TextField maxMembersField;

    @FXML
    private TextArea applicationLetterArea;

    @FXML
    private Label nationalIdLabel;

    @FXML
    private Button browseNationalIdButton;

    @FXML
    private Button submitRequestButton;

    @FXML
    private Button refreshButton;

    @FXML
    private javafx.scene.layout.VBox memberSubmitPanel;

    @FXML
    private javafx.scene.layout.VBox adminReviewPanel;

    @FXML
    private TableView<GroupCreationRequest> myRequestsTable;

    @FXML
    private TableColumn<GroupCreationRequest, String> colMyGroupName;

    @FXML
    private TableColumn<GroupCreationRequest, String> colMyStatus;

    @FXML
    private TableColumn<GroupCreationRequest, String> colMyDate;

    @FXML
    private TableView<GroupCreationRequest> pendingTable;

    @FXML
    private TableColumn<GroupCreationRequest, String> colPendingRequester;

    @FXML
    private TableColumn<GroupCreationRequest, String> colPendingGroupName;

    @FXML
    private TableColumn<GroupCreationRequest, String> colPendingContribution;

    @FXML
    private TableColumn<GroupCreationRequest, String> colPendingDate;

    @FXML
    private Button openNationalIdButton;

    @FXML
    private Button viewLetterButton;

    @FXML
    private Button approveButton;

    @FXML
    private Button rejectButton;

    private final GroupCreationRequestService requestService = new GroupCreationRequestService();
    private Path selectedNationalIdFile;

    @FXML
    private void initialize() {
        setupTables();
        bindActions();
        loadData();
    }

    private void setupTables() {
        colMyGroupName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getGroupName()));
        colMyStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().name()));
        colMyDate.setCellValueFactory(d -> new SimpleStringProperty(formatDate(d.getValue().getCreatedAt())));

        colPendingRequester.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRequesterFullName()));
        colPendingGroupName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getGroupName()));
        colPendingContribution.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getContributionAmount().toPlainString()));
        colPendingDate.setCellValueFactory(d -> new SimpleStringProperty(formatDate(d.getValue().getCreatedAt())));
    }

    private void bindActions() {
        browseNationalIdButton.setOnAction(e -> handleBrowseNationalId());
        submitRequestButton.setOnAction(e -> handleSubmit());
        refreshButton.setOnAction(e -> loadData());
        openNationalIdButton.setOnAction(e -> handleOpenNationalId());
        viewLetterButton.setOnAction(e -> handleViewLetter());
        approveButton.setOnAction(e -> handleApprove());
        rejectButton.setOnAction(e -> handleReject());
    }

    private void loadData() {
        try {
            boolean appAdmin = requestService.isAppAdmin();

            memberSubmitPanel.setVisible(!appAdmin);
            memberSubmitPanel.setManaged(!appAdmin);

            adminReviewPanel.setVisible(appAdmin);
            adminReviewPanel.setManaged(appAdmin);

            myRequestsTable.setItems(FXCollections.observableArrayList(requestService.getMyRequests()));

            if (appAdmin) {
                pendingTable.setItems(FXCollections.observableArrayList(requestService.getPendingForAdmin()));
            }

            hideMessage();
        } catch (GroupCreationRequestException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleBrowseNationalId() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select National ID Document");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images and PDF", "*.jpg", "*.jpeg", "*.png", "*.pdf"),
                new FileChooser.ExtensionFilter("All Files", "*.*")
        );
        var file = chooser.showOpenDialog(browseNationalIdButton.getScene().getWindow());
        if (file != null) {
            selectedNationalIdFile = file.toPath();
            nationalIdLabel.setText(file.getName());
        }
    }

    private void handleSubmit() {
        if (selectedNationalIdFile == null) {
            showError("Please upload your National ID document.");
            return;
        }

        try {
            long userId = SessionManager.getInstance().getCurrentUser()
                    .orElseThrow(() -> new GroupCreationRequestException("You must be logged in."))
                    .getId();

            String storedPath = FileUploadUtil.save(
                    selectedNationalIdFile,
                    FileUploadUtil.UploadCategory.GROUP_REQUEST,
                    userId
            );

            BigDecimal amount = new BigDecimal(contributionField.getText().trim());
            int maxMembers = Integer.parseInt(maxMembersField.getText().trim());

            requestService.submitRequest(
                    groupNameField.getText(),
                    descriptionArea.getText(),
                    amount,
                    maxMembers,
                    applicationLetterArea.getText(),
                    storedPath
            );

            showSuccess("Group creation request submitted. Await System Admin approval.");
            clearSubmitForm();
            loadData();
        } catch (NumberFormatException ex) {
            showError("Contribution and max members must be valid numbers.");
        } catch (IOException ex) {
            showError(ex.getMessage());
        } catch (GroupCreationRequestException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleOpenNationalId() {
        GroupCreationRequest selected = getSelectedPendingOrMy();
        if (selected == null) {
            showError("Select a request first.");
            return;
        }
        FileOpenUtil.openFile(selected.getNationalIdFilePath());
    }

    private void handleViewLetter() {
        GroupCreationRequest selected = getSelectedPendingOrMy();
        if (selected == null) {
            showError("Select a request first.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Application Letter");
        alert.setHeaderText(selected.getGroupName());
        alert.setContentText(selected.getApplicationLetter());
        alert.showAndWait();
    }

    private void handleApprove() {
        GroupCreationRequest selected = pendingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a pending request.");
            return;
        }

        Optional<String> review = promptReviewMessage("Approval message (optional)");
        try {
            requestService.approveRequest(selected.getId(), review.orElse(null));
            showSuccess("Request approved. Equb group created.");
            loadData();
        } catch (GroupCreationRequestException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleReject() {
        GroupCreationRequest selected = pendingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a pending request.");
            return;
        }

        Optional<String> review = promptReviewMessage("Rejection reason (optional)");
        try {
            requestService.rejectRequest(selected.getId(), review.orElse(null));
            showSuccess("Request rejected.");
            loadData();
        } catch (GroupCreationRequestException ex) {
            showError(ex.getMessage());
        }
    }

    private GroupCreationRequest getSelectedPendingOrMy() {
        GroupCreationRequest pending = pendingTable.getSelectionModel().getSelectedItem();
        if (pending != null) {
            return pending;
        }
        return myRequestsTable.getSelectionModel().getSelectedItem();
    }

    private Optional<String> promptReviewMessage(String prompt) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Review Message");
        dialog.setHeaderText(null);
        dialog.setContentText(prompt);
        return dialog.showAndWait();
    }

    private void clearSubmitForm() {
        groupNameField.clear();
        descriptionArea.clear();
        contributionField.clear();
        maxMembersField.clear();
        applicationLetterArea.clear();
        nationalIdLabel.setText("No file selected");
        selectedNationalIdFile = null;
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
