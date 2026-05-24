package com.digitalequb.util;

import com.digitalequb.controller.AdminDashboardController;
import com.digitalequb.controller.LoginController;
import com.digitalequb.controller.MemberDashboardController;
import com.digitalequb.controller.WelcomeController;
import com.digitalequb.model.Role;
import com.digitalequb.model.User;
import com.digitalequb.service.UserService;
import javafx.stage.Stage;

public final class SceneNavigator {

    private static final UserService userService = new UserService();

    private SceneNavigator() {
    }

    public static void openDashboard(Stage stage) throws Exception {
        User user = SessionManager.getInstance()
                .getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("No logged-in user."));

        if (user.getRole() == Role.ADMIN) {
            FxmlLoaderUtil.FxmlLoadResult<AdminDashboardController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/admin-dashboard.fxml", AdminDashboardController.class);
            result.controller().setStage(stage);
            stage.setTitle("Digital Equb - Admin Dashboard");
            stage.getScene().setRoot(result.root());
            UiStyles.applyDashboard(stage.getScene());
        } else {
            FxmlLoaderUtil.FxmlLoadResult<MemberDashboardController> result =
                    FxmlLoaderUtil.loadWithController("/fxml/member-dashboard.fxml", MemberDashboardController.class);
            result.controller().setStage(stage);
            stage.setTitle("Digital Equb - Member Dashboard");
            stage.getScene().setRoot(result.root());
            UiStyles.applyDashboard(stage.getScene());
        }
    }

    public static void openWelcome(Stage stage) throws Exception {
        userService.logout();

        FxmlLoaderUtil.FxmlLoadResult<WelcomeController> result =
                FxmlLoaderUtil.loadWithController("/fxml/welcome.fxml", WelcomeController.class);

        result.controller().setStage(stage);
        stage.setTitle("Digital Equb - Welcome");
        stage.getScene().setRoot(result.root());
        UiStyles.applyWelcome(stage.getScene());
    }

    public static void openLogin(Stage stage) throws Exception {
        userService.logout();

        FxmlLoaderUtil.FxmlLoadResult<LoginController> result =
                FxmlLoaderUtil.loadWithController("/fxml/login.fxml", LoginController.class);

        result.controller().setStage(stage);
        stage.setTitle("Digital Equb - Login");
        stage.getScene().setRoot(result.root());
        UiStyles.applyAuth(stage.getScene());
    }
}