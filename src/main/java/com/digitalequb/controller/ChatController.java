package com.digitalequb.controller;

import com.digitalequb.model.ChatMessage;
import com.digitalequb.model.EqubGroup;
import com.digitalequb.service.ChatException;
import com.digitalequb.service.ChatService;
import com.digitalequb.util.FileOpenUtil;
import com.digitalequb.util.FileUploadUtil;
import com.digitalequb.util.SessionManager;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.IOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ChatController {

    private static final Duration REFRESH_INTERVAL = Duration.seconds(3);

    @FXML
    private Label messageLabel;

    @FXML
    private Label chatStatusLabel;

    @FXML
    private ComboBox<EqubGroup> groupCombo;

    @FXML
    private ListView<ChatMessage> messagesList;

    @FXML
    private TextArea messageInput;

    @FXML
    private Label attachmentLabel;

    @FXML
    private Button browseFileButton;

    @FXML
    private Button clearFileButton;

    @FXML
    private Button sendButton;

    @FXML
    private Button refreshButton;

    @FXML
    private Button openAttachmentButton;

    private final ChatService chatService = new ChatService();
    private Timeline refreshTimeline;
    private long lastLoadedGroupId = -1;
    private Path selectedAttachmentFile;
    private String selectedAttachmentOriginalName;

    @FXML
    private void initialize() {
        setupGroupCombo();
        setupMessagesList();
        bindActions();
        loadGroups();
        startAutoRefresh();
    }

    public void shutdown() {
        if (refreshTimeline != null) {
            refreshTimeline.stop();
        }
    }

    private void setupGroupCombo() {
        groupCombo.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(EqubGroup item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getGroupName());
            }
        });
        groupCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(EqubGroup item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getGroupName());
            }
        });
    }

    private void setupMessagesList() {
        messagesList.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(ChatMessage item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                String time = item.getSentAt() != null
                        ? item.getSentAt().format(DateTimeFormatter.ofPattern("HH:mm"))
                        : "";

                long currentUserId = SessionManager.getInstance().getCurrentUser()
                        .map(u -> u.getId())
                        .orElse(-1L);
                boolean mine = item.getSenderId() == currentUserId;
                String prefix = mine ? "You" : item.getSenderDisplayName();

                setText("[" + time + "] " + prefix + ": " + item.getDisplayBody());
                if (item.hasAttachment()) {
                    setStyle((mine ? "-fx-text-fill: #1a5276;" : "-fx-text-fill: #2c3e50;")
                            + " -fx-font-weight: bold; -fx-underline: true;");
                } else {
                    setStyle(mine
                            ? "-fx-text-fill: #1a5276; -fx-font-weight: bold;"
                            : "-fx-text-fill: #2c3e50;");
                }
            }
        });

        messagesList.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                openSelectedMessageAttachment();
            }
        });
    }

    private void bindActions() {
        groupCombo.setOnAction(e -> loadMessages());
        sendButton.setOnAction(e -> handleSend());
        refreshButton.setOnAction(e -> loadMessages());
        browseFileButton.setOnAction(e -> handleBrowseFile());
        clearFileButton.setOnAction(e -> clearSelectedFile());
        openAttachmentButton.setOnAction(e -> openSelectedMessageAttachment());

        messageInput.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && !event.isShiftDown()) {
                event.consume();
                handleSend();
            }
        });
    }

    private void handleBrowseFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select file to share");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Documents and images",
                        "*.jpg", "*.jpeg", "*.png", "*.pdf", "*.doc", "*.docx", "*.txt", "*.zip"),
                new FileChooser.ExtensionFilter("All files", "*.*")
        );
        var file = chooser.showOpenDialog(browseFileButton.getScene().getWindow());
        if (file != null) {
            selectedAttachmentFile = file.toPath();
            selectedAttachmentOriginalName = file.getName();
            attachmentLabel.setText("Attached: " + selectedAttachmentOriginalName);
        }
    }

    private void clearSelectedFile() {
        selectedAttachmentFile = null;
        selectedAttachmentOriginalName = null;
        attachmentLabel.setText("No file attached");
    }

    private void openSelectedMessageAttachment() {
        ChatMessage selected = messagesList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a message with a file attachment.");
            return;
        }
        if (!selected.hasAttachment()) {
            showError("Selected message has no file attachment.");
            return;
        }
        FileOpenUtil.openFile(selected.getAttachmentFilePath());
    }

    private void startAutoRefresh() {
        refreshTimeline = new Timeline(new KeyFrame(REFRESH_INTERVAL, e -> autoRefresh()));
        refreshTimeline.setCycleCount(Timeline.INDEFINITE);
        refreshTimeline.play();
    }

    private void autoRefresh() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        if (selected.getId() != lastLoadedGroupId) {
            return;
        }
        loadMessagesQuietly();
    }

    private void loadGroups() {
        try {
            List<EqubGroup> groups = chatService.getMyChatGroups();
            groupCombo.setItems(FXCollections.observableArrayList(groups));

            if (groups.isEmpty()) {
                chatStatusLabel.setText("Join a group to use chat.");
                showError("You are not a member of any group yet.");
                return;
            }

            groupCombo.getSelectionModel().selectFirst();
            chatStatusLabel.setText("Auto-refresh every 3 seconds — double-click a file message to open");
            loadMessages();
        } catch (ChatException ex) {
            showError(ex.getMessage());
        }
    }

    private void loadMessages() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messagesList.setItems(FXCollections.observableArrayList());
            return;
        }

        try {
            List<ChatMessage> messages = chatService.getGroupMessages(selected.getId());
            messagesList.setItems(FXCollections.observableArrayList(messages));
            lastLoadedGroupId = selected.getId();
            scrollToBottom();
            hideMessage();
        } catch (ChatException ex) {
            showError(ex.getMessage());
        }
    }

    private void loadMessagesQuietly() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        try {
            int previousSize = messagesList.getItems().size();
            List<ChatMessage> messages = chatService.getGroupMessages(selected.getId());
            messagesList.setItems(FXCollections.observableArrayList(messages));
            lastLoadedGroupId = selected.getId();

            if (messages.size() > previousSize) {
                scrollToBottom();
            }
        } catch (ChatException ignored) {
            // silent during background refresh
        }
    }

    private void handleSend() {
        EqubGroup selected = groupCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a group to chat in.");
            return;
        }

        String text = messageInput.getText();
        boolean hasText = text != null && !text.isBlank();
        boolean hasFile = selectedAttachmentFile != null;

        if (!hasText && !hasFile) {
            showError("Type a message or attach a file.");
            return;
        }

        try {
            long userId = SessionManager.getInstance().getCurrentUser()
                    .orElseThrow(() -> new ChatException("You must be logged in."))
                    .getId();

            String storedPath = null;
            String originalName = null;
            if (hasFile) {
                storedPath = FileUploadUtil.save(
                        selectedAttachmentFile,
                        FileUploadUtil.UploadCategory.CHAT_FILE,
                        userId
                );
                originalName = selectedAttachmentOriginalName;
            }

            chatService.sendMessage(
                    selected.getId(),
                    hasText ? text : "",
                    storedPath,
                    originalName
            );

            messageInput.clear();
            clearSelectedFile();
            loadMessages();
            showSuccess(hasFile ? "File shared successfully." : "Message sent.");
        } catch (IOException ex) {
            showError(ex.getMessage());
        } catch (ChatException ex) {
            showError(ex.getMessage());
        }
    }

    private void scrollToBottom() {
        Platform.runLater(() -> {
            if (!messagesList.getItems().isEmpty()) {
                messagesList.scrollTo(messagesList.getItems().size() - 1);
            }
        });
    }

    private void showError(String msg) {
        messageLabel.setText(msg);
        messageLabel.setStyle("-fx-text-fill: #c0392b;");
        messageLabel.setVisible(true);
    }

    private void showSuccess(String msg) {
        messageLabel.setText(msg);
        messageLabel.setStyle("-fx-text-fill: #27ae60;");
        messageLabel.setVisible(true);
    }

    private void hideMessage() {
        messageLabel.setText("");
        messageLabel.setVisible(false);
    }
}
