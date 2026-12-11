package com.blinks.repair;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Base64;
import java.util.Optional;
import java.util.prefs.Preferences;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private CheckBox rememberMeCheckBox;
    @FXML private Label errorLabel;

    private static final String RECOVERY_PIN = "2026";
    private final Preferences prefs = Preferences.userNodeForPackage(LoginController.class);

    @FXML
    public void initialize() {
        if (errorLabel != null) errorLabel.setText("");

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
        String user = usernameField.getText().trim().toLowerCase();
        String pass = passwordField.getText();

        if (user.isEmpty() || pass.isEmpty()) {
            errorLabel.setText("Please enter your username and password.");
            return;
        }

        String sql = "SELECT user_id, employee_id, username, full_name, role " +
                "FROM repair_shop.app_user WHERE LOWER(username) = ? AND password_hash = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user);
            ps.setString(2, UserSession.sha256(pass));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    UserSession.userId = rs.getInt("user_id");
                    int emp = rs.getInt("employee_id");
                    UserSession.employeeId = rs.wasNull() ? null : emp;
                    UserSession.username = rs.getString("username");
                    UserSession.fullName = rs.getString("full_name");
                    UserSession.role = rs.getString("role");

                    if (rememberMeCheckBox != null && rememberMeCheckBox.isSelected()) {
                        prefs.put("saved_username", user);
                        prefs.put("saved_password", encode(pass));
                    } else {
                        prefs.remove("saved_username");
                        prefs.remove("saved_password");
                    }
                    openMainLayout();
                } else {
                    errorLabel.setText("Invalid username or password. Please try again.");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            errorLabel.setText("Database connection error. Check PostgreSQL.");
        }
    }

    @FXML
    private void handleForgotPassword() {
        String user = usernameField.getText().trim().toLowerCase();
        if (user.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Enter Username", "Type your username in the box first, then click Forgot Password.");
            return;
        }

        Optional<String> pinRes = UserSession.showInputDialog("Reset Password", "Resetting password for: " + user, "Enter Shop Recovery PIN", true);
        if (!pinRes.isPresent() || !pinRes.get().trim().equals(RECOVERY_PIN)) {
            if (pinRes.isPresent()) showAlert(Alert.AlertType.ERROR, "Reset Failed", "Incorrect Recovery PIN.");
            return;
        }

        Optional<String> passRes = UserSession.showInputDialog("New Password", "Choose a New Password", "Min 4 characters", true);
        if (!passRes.isPresent()) return;

        String newPass = passRes.get().trim();
        if (newPass.length() < 4) {
            showAlert(Alert.AlertType.WARNING, "Too Short", "Password must be at least 4 characters.");
            return;
        }

        String sql = "UPDATE repair_shop.app_user SET password_hash = ? WHERE LOWER(username) = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, UserSession.sha256(newPass));
            ps.setString(2, user);
            int updated = ps.executeUpdate();
            if (updated > 0) {
                if (rememberMeCheckBox != null && rememberMeCheckBox.isSelected()) {
                    prefs.put("saved_password", encode(newPass));
                }
                showAlert(Alert.AlertType.INFORMATION, "Password Updated", "Password updated in database! You can now sign in.");
            } else {
                showAlert(Alert.AlertType.ERROR, "Not Found", "No account found with username '" + user + "'.");
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
    }

    @FXML
    private void handleOpenRegister() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("RegisterView.fxml"));
            Scene scene = new Scene(loader.load(), 840, 550);
            scene.getStylesheets().add(getClass().getResource("blinks_theme.css").toExternalForm());
            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setTitle("Blinks Technology — Create Account");
            stage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleOpenHelp() {
        UserSession.showHelpDialog();
    }

    private void openMainLayout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("MainLayout_Blinks.fxml"));
            Scene scene = new Scene(loader.load(), 1200, 750);
            scene.getStylesheets().add(getClass().getResource("blinks_theme.css").toExternalForm());
            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setTitle("Blinks Technology — Repair Center (" + UserSession.fullName + " • " + UserSession.role + ")");
            stage.setResizable(true);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
            if (errorLabel != null) errorLabel.setText("Error loading main layout.");
        }
    }

    private String encode(String text) { return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8)); }
    private String decode(String encoded) { return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8); }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        UserSession.showAlert(type, title, msg);
    }
}