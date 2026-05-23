package com.digitalequb;

import com.digitalequb.controller.LoginController;
import com.digitalequb.util.FxmlLoaderUtil;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        FxmlLoaderUtil.FxmlLoadResult<LoginController> result =
                FxmlLoaderUtil.loadWithController("/fxml/login.fxml", LoginController.class);

        result.controller().setStage(primaryStage);

        primaryStage.setTitle("Digital Equb - Login");
        primaryStage.setScene(new Scene(result.root(), 520, 480));
        primaryStage.setMinWidth(480);
        primaryStage.setMinHeight(420);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
//mvn clean compile
//mvn javafx:run