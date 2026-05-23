package com.digitalequb.controller;

import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.Round;
import com.digitalequb.model.UnpaidMemberView;
import com.digitalequb.service.RoundException;
import com.digitalequb.service.RoundService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.format.DateTimeFormatter;

public class RoundController {

    @FXML
    private Label messageLabel;

    @FXML
    private Label statsLabel;

    @FXML
    private ComboBox<EqubGroup> groupCombo;

    @FXML
    private TextField roundField;

    @FXML
    private Button generateRoundButton;

    @FXML
    private Button selectWinnerButton;

    @FXML
    private Button loadRoundsButton;

    @FXML
    private Button loadEligibleButton;

    @FXML
    private TableView<Round> roundsTable;

    @FXML
    private TableColumn<Round, String> colRoundNumber;

    @FXML
    private TableColumn<Round, String> colWinner;

    @FXML
    private TableColumn<Round, String> colStatus;

    @FXML
    private TableColumn<Round, String> colRoundDate;

    @FXML
    private TableView<UnpaidMemberView> eligibleTable;

    @FXML
    private TableColumn<UnpaidMemberView, String> colEligibleUsername;

    @FXML
    private TableColumn<UnpaidMemberView, String> colEligibleName;

    @FXML
    private TableColumn<UnpaidMemberView, String> colEligibleEmail;

    private final RoundService roundService = new RoundService();

    @FXML
    private void initialize() {
        setupRoundsTable();
        setupEligibleTable();
        bindActions();
        loadGroups();
        updateManageButtons();
    }

    private void setupRoundsTable() {
        colRoundNumber.setCellValueFactory(data ->
                new SimpleStringProperty(String.valueOf(data.getValue().getRoundNumber())));
        colWinner.setCellValueFactory(data -> {
            if (data.getValue().isCompleted()) {
                String name = data.getValue().getWinnerFullName();
                if (name == null || name.isBlank()) {
                    name = data.getValue().getWinnerUsername();
                }
                return new SimpleStringProperty(name);
            }
            return new SimpleStringProperty("—");
        });
        colStatus.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStatusDisplay()));
        colRoundDate.setCellValueFactory(data -> {
            if (data.getValue().getRoundDate() == null) {
                return new SimpleStringProperty("");
            }
            String formatted = data.getValue().getRoundDate()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            return new SimpleStringProperty(formatted);
        });
    }

    private void setupEligibleTable() {
        colEligibleUsername.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getUsername()));
        colEligibleName.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getFullName()));
        colEligibleEmail.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getEmail()));
    }

    private void bindActions() {
        groupCombo.setOnAction(e -> {
            loadRounds();
            updateManageButtons();
        });
        generateRoundButton.setOnAction(e -> handleGenerateRound());
        selectWinnerButton.setOnAction(e -> handleSelectWinner());
        loadRoundsButton.setOnAction(e -> loadRounds());
        loadEligibleButton.setOnAction(e -> handleLoadEligible());
    }

    private void loadGroups() {
        try {
            groupCombo.setItems(FXCollections.observableArrayList(roundService.getMyGroups()));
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
                loadRounds();
            }
        } catch (RoundException ex) {
            showError(ex.getMessage());
        }
    }

    private void updateManageButtons() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        boolean canManage = false;

        if (selected != null) {
            try {
                canManage = roundService.canManageRounds(selected.getId());
            } catch (RoundException ignored) {
                canManage = false;
            }
        }

        generateRoundButton.setVisible(canManage);
        generateRoundButton.setManaged(canManage);
        selectWinnerButton.setVisible(canManage);
        selectWinnerButton.setManaged(canManage);
    }

    private void handleGenerateRound() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a group.");
            return;
        }

        try {
            Round round = roundService.generateNextRound(selected.getId());
            roundField.setText(String.valueOf(round.getRoundNumber()));
            showSuccess("Round " + round.getRoundNumber() + " generated.");
            loadRounds();
        } catch (RoundException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleSelectWinner() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a group.");
            return;
        }

        try {
            int roundNumber = Integer.parseInt(roundField.getText().trim());
            Round round = roundService.selectWinnerRandomly(selected.getId(), roundNumber);

            String winnerName = round.getWinnerFullName() != null && !round.getWinnerFullName().isBlank()
                    ? round.getWinnerFullName()
                    : round.getWinnerUsername();

            showSuccess("Winner for round " + roundNumber + ": " + winnerName);
            loadRounds();
            handleLoadEligible();
        } catch (NumberFormatException ex) {
            showError("Round must be a valid number.");
        } catch (RoundException ex) {
            showError(ex.getMessage());
        }
    }

    private void loadRounds() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        try {
            roundsTable.setItems(FXCollections.observableArrayList(
                    roundService.getRoundsByGroup(selected.getId())
            ));

            int completed = roundService.getCompletedRoundCount(selected.getId());
            statsLabel.setText("Completed rounds: " + completed + " / " + selected.getMaxMembers());
            hideMessage();
        } catch (RoundException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleLoadEligible() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a group.");
            return;
        }

        try {
            int roundNumber = Integer.parseInt(roundField.getText().trim());
            eligibleTable.setItems(FXCollections.observableArrayList(
                    roundService.getEligibleMembers(selected.getId(), roundNumber)
            ));
            showSuccess("Eligible members loaded for round " + roundNumber + ".");
        } catch (NumberFormatException ex) {
            showError("Round must be a valid number.");
        } catch (RoundException ex) {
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