package com.digitalequb;

import com.digitalequb.controller.WelcomeController;
import com.digitalequb.util.FxmlLoaderUtil;
import com.digitalequb.util.UiStyles;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        FxmlLoaderUtil.FxmlLoadResult<WelcomeController> result =
                FxmlLoaderUtil.loadWithController("/fxml/welcome.fxml", WelcomeController.class);

        result.controller().setStage(primaryStage);

        primaryStage.setTitle("Digital Equb - Welcome");
        Scene scene = new Scene(result.root(), 1100, 720);
        UiStyles.applyWelcome(scene);
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
//mvn clean compile
//mvn javafx:run