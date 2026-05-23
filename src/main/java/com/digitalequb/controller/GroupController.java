package com.digitalequb.controller;

import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.GroupMemberView;
import com.digitalequb.service.EqubGroupService;
import com.digitalequb.service.GroupException;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.util.Optional;

public class GroupController {

    @FXML
    private TextField searchField;

    @FXML
    private TextField groupNameField;

    @FXML
    private TextArea descriptionArea;

    @FXML
    private TextField contributionField;

    @FXML
    private TextField maxMembersField;

    @FXML
    private Label messageLabel;

    @FXML
    private Label appAdminBadge;

    @FXML
    private TableView<EqubGroup> groupsTable;

    @FXML
    private TableColumn<EqubGroup, String> colName;

    @FXML
    private TableColumn<EqubGroup, String> colContribution;

    @FXML
    private TableColumn<EqubGroup, String> colMembers;

    @FXML
    private TableColumn<EqubGroup, String> colCreatedBy;

    @FXML
    private TableView<GroupMemberView> membersTable;

    @FXML
    private TableColumn<GroupMemberView, String> colMemberUsername;

    @FXML
    private TableColumn<GroupMemberView, String> colMemberName;

    @FXML
    private TableColumn<GroupMemberView, String> colMemberEmail;

    @FXML
    private TableColumn<GroupMemberView, String> colMemberRole;

    @FXML
    private Button createButton;

    @FXML
    private Button refreshButton;

    @FXML
    private Button searchButton;

    @FXML
    private Button joinButton;

    @FXML
    private Button viewMembersButton;

    @FXML
    private Button updateGroupButton;

    @FXML
    private Button deleteGroupButton;

    @FXML
    private Button removeMemberButton;

    private final EqubGroupService groupService = new EqubGroupService();
    @FXML
    private void initialize() {
        setupGroupsTable();
        setupMembersTable();
        bindActions();
        setupAppAdminBadge();
        loadAllGroups();
        updateManageButtons();
    }

    private void setupAppAdminBadge() {
        try {
            boolean appAdmin = groupService.isCurrentUserAppAdmin();
            appAdminBadge.setVisible(appAdmin);
            appAdminBadge.setManaged(appAdmin);
            if (appAdmin) {
                appAdminBadge.setText("App Admin — full control over all groups");
            }
        } catch (GroupException ex) {
            appAdminBadge.setVisible(false);
            appAdminBadge.setManaged(false);
        }
    }

    private void setupGroupsTable() {
        colName.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getGroupName()));
        colContribution.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getContributionAmount().toPlainString()));
        colMembers.setCellValueFactory(data -> {
            EqubGroup g = data.getValue();
            return new SimpleStringProperty(g.getCurrentMembers() + " / " + g.getMaxMembers());
        });
        colCreatedBy.setCellValueFactory(data ->
                new SimpleStringProperty(String.valueOf(data.getValue().getCreatedBy())));
    }

    private void setupMembersTable() {
        colMemberUsername.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getUsername()));
        colMemberName.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getFullName()));
        colMemberEmail.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getEmail()));
        colMemberRole.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getRoleDisplayName()));
    }

    private void bindActions() {
        createButton.setVisible(false);
        createButton.setManaged(false);
        refreshButton.setOnAction(e -> loadAllGroups());
        searchButton.setOnAction(e -> handleSearch());
        joinButton.setOnAction(e -> handleRequestToJoin());
        viewMembersButton.setOnAction(e -> handleViewMembers());
        updateGroupButton.setOnAction(e -> handleUpdateGroup());
        deleteGroupButton.setOnAction(e -> handleDeleteGroup());
        removeMemberButton.setOnAction(e -> handleRemoveMember());

        groupsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            membersTable.setItems(FXCollections.observableArrayList());
            if (newVal != null) {
                fillFormFromGroup(newVal);
            }
            updateManageButtons();
            updateJoinRequestButton();
        });
    }

    private void updateManageButtons() {
        EqubGroup selected = groupsTable.getSelectionModel().getSelectedItem();
        boolean canManage = false;

        if (selected != null) {
            try {
                canManage = groupService.canManageGroup(selected.getId());
            } catch (GroupException ignored) {
                canManage = false;
            }
        }

        updateGroupButton.setVisible(canManage);
        updateGroupButton.setManaged(canManage);
        deleteGroupButton.setVisible(canManage);
        deleteGroupButton.setManaged(canManage);
        removeMemberButton.setVisible(canManage);
        removeMemberButton.setManaged(canManage);
    }

    private void updateJoinRequestButton() {
        EqubGroup selected = groupsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            joinButton.setVisible(false);
            joinButton.setManaged(false);
            return;
        }

        try {
            boolean isMember = groupService.isCurrentUserMember(selected.getId());
            if (isMember) {
                joinButton.setVisible(false);
                joinButton.setManaged(false);
            } else {
                joinButton.setVisible(true);
                joinButton.setManaged(true);
                joinButton.setText("Request to Join");
            }
        } catch (GroupException ex) {
            joinButton.setVisible(false);
            joinButton.setManaged(false);
        }
    }

    private void fillFormFromGroup(EqubGroup group) {
        groupNameField.setText(group.getGroupName());
        descriptionArea.setText(group.getDescription());
        contributionField.setText(group.getContributionAmount().toPlainString());
        maxMembersField.setText(String.valueOf(group.getMaxMembers()));
    }

    private void handleUpdateGroup() {
        EqubGroup selected = groupsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a group to update.");
            return;
        }

        try {
            BigDecimal amount = new BigDecimal(contributionField.getText().trim());
            int maxMembers = Integer.parseInt(maxMembersField.getText().trim());

            groupService.updateGroup(
                    selected.getId(),
                    groupNameField.getText(),
                    descriptionArea.getText(),
                    amount,
                    maxMembers
            );

            showSuccess("Group updated successfully.");
            loadAllGroups();
        } catch (NumberFormatException ex) {
            showError("Contribution and max members must be valid numbers.");
        } catch (GroupException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleDeleteGroup() {
        EqubGroup selected = groupsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a group to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Group");
        confirm.setHeaderText("Delete \"" + selected.getGroupName() + "\"?");
        confirm.setContentText("This will remove the group and all memberships.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            groupService.deleteGroup(selected.getId());
            showSuccess("Group deleted successfully.");
            clearCreateForm();
            membersTable.setItems(FXCollections.observableArrayList());
            loadAllGroups();
            updateManageButtons();
            updateJoinRequestButton();
        } catch (GroupException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleRemoveMember() {
        EqubGroup selectedGroup = groupsTable.getSelectionModel().getSelectedItem();
        GroupMemberView selectedMember = membersTable.getSelectionModel().getSelectedItem();

        if (selectedGroup == null) {
            showError("Please select a group.");
            return;
        }
        if (selectedMember == null) {
            showError("Please select a member to remove.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Remove Member");
        confirm.setHeaderText("Remove " + selectedMember.getUsername() + "?");
        confirm.setContentText("They will be removed from group \"" + selectedGroup.getGroupName() + "\".");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            groupService.removeMember(selectedGroup.getId(), selectedMember.getUserId());
            showSuccess("Member removed successfully.");
            membersTable.setItems(FXCollections.observableArrayList(
                    groupService.getGroupMembers(selectedGroup.getId())
            ));
            loadAllGroups();
        } catch (GroupException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleSearch() {
        try {
            groupsTable.setItems(FXCollections.observableArrayList(
                    groupService.searchGroups(searchField.getText())
            ));
            showSuccess("Search completed.");
        } catch (GroupException ex) {
            showError(ex.getMessage());
        }
    }

    private void loadAllGroups() {
        try {
            groupsTable.setItems(FXCollections.observableArrayList(groupService.getAllGroups()));
            hideMessage();
            updateJoinRequestButton();
        } catch (GroupException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleRequestToJoin() {
        EqubGroup selected = groupsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a group.");
            return;
        }

        try {
            if (groupService.isCurrentUserMember(selected.getId())) {
                showError("You are already a member of this group.");
                updateJoinRequestButton();
                return;
            }

            showError("Open Join Requests from the sidebar, upload your National ID, and send a request for: "
                    + selected.getGroupName());
        } catch (GroupException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleViewMembers() {
        EqubGroup selected = groupsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a group to view members.");
            return;
        }

        try {
            membersTable.setItems(FXCollections.observableArrayList(
                    groupService.getGroupMembers(selected.getId())
            ));
            showSuccess("Members loaded for: " + selected.getGroupName());
        } catch (GroupException ex) {
            showError(ex.getMessage());
        }
    }

    private void clearCreateForm() {
        groupNameField.clear();
        descriptionArea.clear();
        contributionField.clear();
        maxMembersField.clear();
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