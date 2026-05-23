package com.digitalequb.controller;

import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.Payment;
import com.digitalequb.model.UnpaidMemberView;
import com.digitalequb.service.PaymentException;
import com.digitalequb.service.PaymentService;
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
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class PaymentController {

    @FXML
    private Label messageLabel;

    @FXML
    private ComboBox<EqubGroup> groupCombo;

    @FXML
    private TextField roundField;

    @FXML
    private TextField amountField;

    @FXML
    private Label screenshotLabel;

    @FXML
    private Button browseScreenshotButton;

    @FXML
    private Button submitPaymentButton;

    @FXML
    private Button loadMyHistoryButton;

    @FXML
    private Button loadGroupHistoryButton;

    @FXML
    private Button loadUnpaidButton;

    @FXML
    private TextField unpaidRoundField;

    @FXML
    private TableView<Payment> historyTable;

    @FXML
    private TableColumn<Payment, String> colHistoryGroup;

    @FXML
    private TableColumn<Payment, String> colHistoryUser;

    @FXML
    private TableColumn<Payment, String> colHistoryRound;

    @FXML
    private TableColumn<Payment, String> colHistoryAmount;

    @FXML
    private TableColumn<Payment, String> colHistoryApproval;

    @FXML
    private TableColumn<Payment, String> colHistoryStatus;

    @FXML
    private TableColumn<Payment, String> colHistoryDate;

    @FXML
    private VBox adminPanel;

    @FXML
    private TableView<Payment> pendingPaymentsTable;

    @FXML
    private TableColumn<Payment, String> colPendingUser;

    @FXML
    private TableColumn<Payment, String> colPendingGroup;

    @FXML
    private TableColumn<Payment, String> colPendingRound;

    @FXML
    private TableColumn<Payment, String> colPendingAmount;

    @FXML
    private TableColumn<Payment, String> colPendingDate;

    @FXML
    private Button openScreenshotButton;

    @FXML
    private Button approvePaymentButton;

    @FXML
    private Button rejectPaymentButton;

    @FXML
    private TableView<UnpaidMemberView> unpaidTable;

    @FXML
    private TableColumn<UnpaidMemberView, String> colUnpaidUsername;

    @FXML
    private TableColumn<UnpaidMemberView, String> colUnpaidName;

    @FXML
    private TableColumn<UnpaidMemberView, String> colUnpaidEmail;

    private final PaymentService paymentService = new PaymentService();
    private Path selectedScreenshotFile;

    @FXML
    private void initialize() {
        setupHistoryTable();
        setupPendingTable();
        setupUnpaidTable();
        bindActions();
        loadGroups();
        loadMyHistory();
        loadAdminPanel();
    }

    private void setupHistoryTable() {
        colHistoryGroup.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getGroupName()));
        colHistoryUser.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getUsername()));
        colHistoryRound.setCellValueFactory(data ->
                new SimpleStringProperty(String.valueOf(data.getValue().getRoundNumber())));
        colHistoryAmount.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getAmount().toPlainString()));
        colHistoryApproval.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getApprovalStatus() != null
                        ? data.getValue().getApprovalStatus().name() : ""));
        colHistoryStatus.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStatus().name()));
        colHistoryDate.setCellValueFactory(data -> {
            if (data.getValue().getPaymentDate() == null) {
                return new SimpleStringProperty("");
            }
            String formatted = data.getValue().getPaymentDate()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            return new SimpleStringProperty(formatted);
        });
    }

    private void setupPendingTable() {
        colPendingUser.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsername()));
        colPendingGroup.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getGroupName()));
        colPendingRound.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getRoundNumber())));
        colPendingAmount.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getAmount().toPlainString()));
        colPendingDate.setCellValueFactory(d -> {
            if (d.getValue().getPaymentDate() == null) {
                return new SimpleStringProperty("");
            }
            return new SimpleStringProperty(d.getValue().getPaymentDate()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        });
    }

    private void setupUnpaidTable() {
        colUnpaidUsername.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getUsername()));
        colUnpaidName.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getFullName()));
        colUnpaidEmail.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getEmail()));
    }

    private void bindActions() {
        groupCombo.setOnAction(e -> fillAmountFromSelectedGroup());
        browseScreenshotButton.setOnAction(e -> handleBrowseScreenshot());
        submitPaymentButton.setOnAction(e -> handleSubmitPayment());
        loadMyHistoryButton.setOnAction(e -> loadMyHistory());
        loadGroupHistoryButton.setOnAction(e -> loadGroupHistory());
        loadUnpaidButton.setOnAction(e -> handleLoadUnpaid());
        openScreenshotButton.setOnAction(e -> handleOpenScreenshot());
        approvePaymentButton.setOnAction(e -> handleApprovePayment());
        rejectPaymentButton.setOnAction(e -> handleRejectPayment());
    }

    private void loadAdminPanel() {
        try {
            boolean canManage = paymentService.canManagePaymentApprovals();
            adminPanel.setVisible(canManage);
            adminPanel.setManaged(canManage);
            if (canManage) {
                pendingPaymentsTable.setItems(FXCollections.observableArrayList(
                        paymentService.getPendingPaymentsForAdmin()));
            }
        } catch (PaymentException ex) {
            showError(ex.getMessage());
        }
    }

    private void loadGroups() {
        try {
            groupCombo.setItems(FXCollections.observableArrayList(paymentService.getMyGroups()));
            groupCombo.setCellFactory(param -> new javafx.scene.control.ListCell<>() {
                @Override
                protected void updateItem(EqubGroup item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getGroupName());
                }
            });
            groupCombo.setButtonCell(new javafx.scene.control.ListCell<>() {
                @Override
                protected void updateItem(EqubGroup item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getGroupName());
                }
            });
            if (!groupCombo.getItems().isEmpty()) {
                groupCombo.getSelectionModel().selectFirst();
                fillAmountFromSelectedGroup();
            }
        } catch (PaymentException ex) {
            showError(ex.getMessage());
        }
    }

    private void fillAmountFromSelectedGroup() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected != null) {
            amountField.setText(selected.getContributionAmount().toPlainString());
        }
    }

    private void handleBrowseScreenshot() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Payment Screenshot");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png")
        );
        var file = chooser.showOpenDialog(browseScreenshotButton.getScene().getWindow());
        if (file != null) {
            selectedScreenshotFile = file.toPath();
            screenshotLabel.setText(file.getName());
        }
    }

    private void handleSubmitPayment() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a group.");
            return;
        }
        if (selectedScreenshotFile == null) {
            showError("Please upload a payment screenshot.");
            return;
        }

        try {
            int round = Integer.parseInt(roundField.getText().trim());
            BigDecimal amount = new BigDecimal(amountField.getText().trim());

            long userId = SessionManager.getInstance().getCurrentUser()
                    .orElseThrow(() -> new PaymentException("You must be logged in."))
                    .getId();

            String storedPath = FileUploadUtil.save(
                    selectedScreenshotFile,
                    FileUploadUtil.UploadCategory.PAYMENT_PROOF,
                    userId
            );

            paymentService.submitPaymentProof(selected.getId(), round, amount, storedPath);
            showSuccess("Payment proof submitted. Await Group Admin approval.");
            selectedScreenshotFile = null;
            screenshotLabel.setText("No file");
            loadMyHistory();
            loadAdminPanel();
        } catch (NumberFormatException ex) {
            showError("Round and amount must be valid numbers.");
        } catch (IOException ex) {
            showError(ex.getMessage());
        } catch (PaymentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleOpenScreenshot() {
        Payment selected = pendingPaymentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a pending payment.");
            return;
        }
        FileOpenUtil.openFile(selected.getScreenshotFilePath());
    }

    private void handleApprovePayment() {
        Payment selected = pendingPaymentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a pending payment.");
            return;
        }
        Optional<String> review = promptReviewMessage("Approval message (optional)");
        try {
            paymentService.approvePayment(selected.getId(), review.orElse(null));
            showSuccess("Payment approved.");
            loadMyHistory();
            loadAdminPanel();
            handleLoadUnpaidIfPossible();
        } catch (PaymentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleRejectPayment() {
        Payment selected = pendingPaymentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a pending payment.");
            return;
        }
        Optional<String> review = promptReviewMessage("Rejection reason (optional)");
        try {
            paymentService.rejectPayment(selected.getId(), review.orElse(null));
            showSuccess("Payment rejected.");
            loadMyHistory();
            loadAdminPanel();
        } catch (PaymentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleLoadUnpaidIfPossible() {
        try {
            if (!unpaidRoundField.getText().isBlank()) {
                handleLoadUnpaid();
            }
        } catch (Exception ignored) {
            // optional refresh
        }
    }

    private Optional<String> promptReviewMessage(String prompt) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Review Message");
        dialog.setHeaderText(null);
        dialog.setContentText(prompt);
        return dialog.showAndWait();
    }

    private void loadMyHistory() {
        try {
            historyTable.setItems(FXCollections.observableArrayList(paymentService.getMyPaymentHistory()));
            hideMessage();
        } catch (PaymentException ex) {
            showError(ex.getMessage());
        }
    }

    private void loadGroupHistory() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a group.");
            return;
        }

        try {
            historyTable.setItems(FXCollections.observableArrayList(
                    paymentService.getGroupPaymentHistory(selected.getId())
            ));
            showSuccess("Group payment history loaded.");
        } catch (PaymentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleLoadUnpaid() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a group.");
            return;
        }

        try {
            int round = Integer.parseInt(unpaidRoundField.getText().trim());
            unpaidTable.setItems(FXCollections.observableArrayList(
                    paymentService.getUnpaidMembers(selected.getId(), round)
            ));
            showSuccess("Unpaid members loaded for round " + round + " (approved payments only).");
        } catch (NumberFormatException ex) {
            showError("Round must be a valid number.");
        } catch (PaymentException ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String message) {
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: red;");
        messageLabel.setVisible(true);
    }

    private void showSuccess(String message) {
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: green;");
        messageLabel.setVisible(true);
    }

    private void hideMessage() {
        messageLabel.setText("");
        messageLabel.setVisible(false);
    }
}
