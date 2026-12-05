package com.blinks.repair;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import java.util.prefs.Preferences;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private CheckBox rememberMeCheckBox;
    @FXML private Label errorLabel;

    private static final String ADMIN_USER = "admin";
    private static final String RECOVERY_PIN = "2026";
    private final Preferences prefs = Preferences.userNodeForPackage(LoginController.class);

    @FXML
    public void initialize() {
        if (errorLabel != null) {
            errorLabel.setText("");
        }
        String savedUser = prefs.get("saved_username", "");
        String savedPassEncoded = prefs.get("saved_password", "");

        if (!savedUser.isEmpty() && usernameField != null && passwordField != null && rememberMeCheckBox != null) {
            usernameField.setText(savedUser);
            if (!savedPassEncoded.isEmpty()) {
                passwordField.setText(decode(savedPassEncoded));
            }
            rememberMeCheckBox.setSelected(true);
        }
    }

    @FXML
    private void handleLogin() {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText();
        String activePassword = decode(prefs.get("admin_password", encode("blinks2026")));

        if (user.equals(ADMIN_USER) && pass.equals(activePassword)) {
            if (rememberMeCheckBox != null && rememberMeCheckBox.isSelected()) {
                prefs.put("saved_username", user);
                prefs.put("saved_password", encode(pass));
            } else {
                prefs.remove("saved_username");
                prefs.remove("saved_password");
            }
            openMainLayout();
        } else if (errorLabel != null) {
            errorLabel.setText("Invalid username or password. Please try again.");
        }
    }

    @FXML
    private void handleForgotPassword() {
        TextInputDialog pinDialog = new TextInputDialog();
        pinDialog.setTitle("Reset Password");
        pinDialog.setHeaderText("Blinks Technology — Identity Verification");
        pinDialog.setContentText("Enter Shop Recovery PIN:");

        Optional<String> pinResult = pinDialog.showAndWait();
        if (!pinResult.isPresent()) return;

        if (!pinResult.get().trim().equals(RECOVERY_PIN)) {
            showAlert(Alert.AlertType.ERROR, "Reset Failed", "Incorrect Recovery PIN.");
            return;
        }

        TextInputDialog newPassDialog = new TextInputDialog();
        newPassDialog.setTitle("Reset Password");
        newPassDialog.setHeaderText("Choose a New Password");
        newPassDialog.setContentText("New Password (min 4 characters):");

        Optional<String> newPassResult = newPassDialog.showAndWait();
        if (!newPassResult.isPresent()) return;

        String newPass = newPassResult.get().trim();
        if (newPass.length() < 4) {
            showAlert(Alert.AlertType.WARNING, "Too Short", "Password must be at least 4 characters.");
            return;
        }

        prefs.put("admin_password", encode(newPass));
        if (rememberMeCheckBox != null && rememberMeCheckBox.isSelected()) {
            prefs.put("saved_password", encode(newPass));
        }
        showAlert(Alert.AlertType.INFORMATION, "Password Updated", "Your password has been reset. You can now sign in with your new password.");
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
                errorLabel.setText("Error loading main layout.");
            }
        }
    }

    private String encode(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private String decode(String encoded) {
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}