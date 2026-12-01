package com.blinks.repair;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.util.prefs.Preferences;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private CheckBox rememberMeCheckBox;
    @FXML private Label errorLabel;

    private final Preferences prefs = Preferences.userNodeForPackage(LoginController.class);

    @FXML
    public void initialize() {
        if (errorLabel != null) {
            errorLabel.setText("");
        }
        String savedUser = prefs.get("saved_username", "");
        if (!savedUser.isEmpty() && usernameField != null && rememberMeCheckBox != null) {
            usernameField.setText(savedUser);
            rememberMeCheckBox.setSelected(true);
        }
    }

    @FXML
    private void handleLogin() {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText();

        if (user.equals("admin") && pass.equals("blinks2026")) {
            if (rememberMeCheckBox != null && rememberMeCheckBox.isSelected()) {
                prefs.put("saved_username", user);
            } else {
                prefs.remove("saved_username");
            }
            openMainLayout();
        } else if (errorLabel != null) {
            errorLabel.setText("Invalid username or password. Try admin / blinks2026");
        }
    }

    @FXML
    private void handleForgotPassword() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Forgot Password");
        alert.setHeaderText("Blinks Technology Support");
        alert.setContentText("Please contact the shop administrator to reset your password.\nDefault login: admin / blinks2026");
        alert.showAndWait();
    }

    private void openMainLayout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("MainLayout_Blinks.fxml"));
            Scene scene = new Scene(loader.load(), 1200, 750);
            scene.getStylesheets().add(getClass().getResource("blinks_theme.css").toExternalForm());
            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setTitle("Blinks Technology — Repair Center");
            stage.setResizable(true);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
            if (errorLabel != null) {
                errorLabel.setText("Error loading main layout: " + e.getMessage());
            }
        }
    }
}