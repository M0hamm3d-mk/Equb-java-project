package com.digitalequb.controller;

import com.digitalequb.util.FxmlLoaderUtil;
import com.digitalequb.util.SceneNavigator;
import com.digitalequb.util.UiStyles;
import com.digitalequb.util.WelcomeImageUrls;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Landing / welcome screen — navigation only; no business logic.
 */
public class WelcomeController {

    @FXML private ScrollPane mainScroll;
    @FXML private ImageView heroBackgroundImage;
    @FXML private ImageView aboutImage;
    @FXML private ImageView galleryCoffeeImage;
    @FXML private ImageView galleryCultureImage;
    @FXML private ImageView galleryCommunityImage;
    @FXML private ImageView gallerySkylineImage;
    @FXML private VBox heroContent;

    @FXML private Button topLoginButton;
    @FXML private Button topRegisterButton;
    @FXML private Button heroLoginButton;
    @FXML private Button heroRegisterButton;
    private Stage stage;

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    @FXML
    private void initialize() {
        wireNavigation(topLoginButton);
        wireNavigation(heroLoginButton);
        wireNavigation(topRegisterButton, true);
        wireNavigation(heroRegisterButton, true);

        loadImages();
        playHeroEntrance();
        playFeatureCardStagger();
    }

    private void wireNavigation(Button button) {
        wireNavigation(button, false);
    }

    private void wireNavigation(Button button, boolean register) {
        button.setOnAction(event -> {
            if (register) {
                openRegister();
            } else {
                openLogin();
            }
        });
    }

    private void loadImages() {
        loadImageAsync(heroBackgroundImage, WelcomeImageUrls.HERO_BANNER);
        loadImageAsync(aboutImage, WelcomeImageUrls.ABOUT_COMMUNITY);
        loadImageAsync(galleryCoffeeImage, WelcomeImageUrls.GALLERY_COFFEE);
        loadImageAsync(galleryCultureImage, WelcomeImageUrls.GALLERY_CULTURE);
        loadImageAsync(galleryCommunityImage, WelcomeImageUrls.GALLERY_COMMUNITY);
        loadImageAsync(gallerySkylineImage, WelcomeImageUrls.GALLERY_SKYLINE);
    }

    private void loadImageAsync(ImageView view, String url) {
        Thread loader = new Thread(() -> {
            try {
                Image image = new Image(url, true);
                image.errorProperty().addListener((obs, wasError, isError) -> {
                    if (Boolean.TRUE.equals(isError)) {
                        Platform.runLater(() -> view.setStyle("-fx-background-color: #2A2A2D;"));
                    }
                });
                Platform.runLater(() -> {
                    if (!image.isError()) {
                        view.setImage(image);
                    }
                });
            } catch (Exception ignored) {
                // Placeholder background from CSS remains if network unavailable
            }
        }, "welcome-image-loader");
        loader.setDaemon(true);
        loader.start();
    }

    private void playHeroEntrance() {
        heroContent.setOpacity(0);
        heroContent.setTranslateY(24);

        FadeTransition fade = new FadeTransition(Duration.millis(900), heroContent);
        fade.setFromValue(0);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(Duration.millis(900), heroContent);
        slide.setFromY(24);
        slide.setToY(0);

        ParallelTransition entrance = new ParallelTransition(fade, slide);
        entrance.play();
    }

    private void playFeatureCardStagger() {
        // Subtle fade-in for feature cards when page loads
        Platform.runLater(() -> {
            if (mainScroll.getContent() == null) {
                return;
            }
            mainScroll.lookupAll(".feature-card").forEach(node -> {
                if (node instanceof VBox card) {
                    card.setOpacity(0);
                    FadeTransition ft = new FadeTransition(Duration.millis(600), card);
                    ft.setFromValue(0);
                    ft.setToValue(1);
                    ft.setDelay(Duration.millis(200 + card.hashCode() % 400));
                    ft.play();
                }
            });
        });
    }

    private void openLogin() {
        try {
            SceneNavigator.openLogin(stage);
        } catch (Exception ex) {
            // Navigation failure — user can retry
        }
    }

    private void openRegister() {
        try {
            FxmlLoaderUtil.FxmlLoadResult<RegisterController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/register.fxml", RegisterController.class);
            result.controller().setStage(stage);
            stage.setTitle("Digital Equb - Register");
            stage.getScene().setRoot(result.root());
            UiStyles.applyAuth(stage.getScene());
        } catch (Exception ignored) {
        }
    }
}
