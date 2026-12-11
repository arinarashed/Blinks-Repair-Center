package com.blinks.repair;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;

public class RegisterController {

    @FXML private ComboBox<StaffChoice> cmbEmployee;
    @FXML private ComboBox<String> cmbRole;
    @FXML private PasswordField txtShopPin;
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private PasswordField txtConfirmPassword;
    @FXML private Label lblStatus;

    private static final String SHOP_PIN = "2026";

    @FXML
    public void initialize() {
        cmbRole.setItems(FXCollections.observableArrayList("Technician", "Supervisor", "Admin"));
        cmbRole.setValue("Technician");
        txtShopPin.setDisable(true);

        cmbRole.setOnAction(e -> {
            boolean needsPin = !"Technician".equals(cmbRole.getValue());
            txtShopPin.setDisable(!needsPin);
            if (!needsPin) txtShopPin.clear();
        });

        loadStaffProfiles();
    }

    private void loadStaffProfiles() {
        ObservableList<StaffChoice> list = FXCollections.observableArrayList();
        list.add(new StaffChoice(null, "Shop Manager (Not a Technician)"));

        String sql = "SELECT employee_id, first_name || ' ' || last_name AS full_name, specialization " +
                "FROM repair_shop.technician ORDER BY first_name";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new StaffChoice(
                        rs.getInt("employee_id"),
                        rs.getString("full_name") + " (" + rs.getString("specialization") + ")"
                ));
            }
            cmbEmployee.setItems(list);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleRegister() {
        StaffChoice staff = cmbEmployee.getValue();
        String role = cmbRole.getValue();
        String user = txtUsername.getText().trim().toLowerCase();
        String pass = txtPassword.getText();
        String confirm = txtConfirmPassword.getText();

        if (staff == null || user.isEmpty() || pass.isEmpty()) {
            lblStatus.setText("Please select a profile, username, and password.");
            return;
        }
        if (pass.length() < 4) {
            lblStatus.setText("Password must be at least 4 characters.");
            return;
        }
        if (!pass.equals(confirm)) {
            lblStatus.setText("Passwords do not match.");
            return;
        }
        if (!"Technician".equals(role) && !SHOP_PIN.equals(txtShopPin.getText().trim())) {
            lblStatus.setText("Shop Authorization PIN is required for Admin or Supervisor accounts.");
            return;
        }
        if ("Supervisor".equals(role) && staff.employeeId == null) {
            lblStatus.setText("A Supervisor account must be linked to a Technician profile.");
            return;
        }

        String fullName = staff.employeeId == null ? "Blinks Manager" : staff.label.split(" \\(")[0];
        String sql = "INSERT INTO repair_shop.app_user (employee_id, username, password_hash, full_name, role) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (staff.employeeId != null) {
                ps.setInt(1, staff.employeeId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, user);
            ps.setString(3, UserSession.sha256(pass));
            ps.setString(4, fullName);
            ps.setString(5, role);
            ps.executeUpdate();

            UserSession.showAlert(Alert.AlertType.INFORMATION, "Account Created", "Account '" + user + "' (" + role + ") is ready! You can now sign in.");

            handleBackToLogin();
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "";
            if (msg.contains("app_user_username_key")) {
                lblStatus.setText("That username is already taken.");
            } else if (msg.contains("app_user_employee_id_key")) {
                lblStatus.setText("This technician already has an account.");
            } else {
                lblStatus.setText("Could not create account: " + msg.split("\\r?\\n")[0]);
            }
        }
    }

    @FXML
    private void handleBackToLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("LoginView_Blinks.fxml"));
            Scene scene = new Scene(loader.load(), 840, 500);
            scene.getStylesheets().add(getClass().getResource("blinks_theme.css").toExternalForm());
            Stage stage = (Stage) txtUsername.getScene().getWindow();
            stage.setTitle("Blinks Technology — Repair Center Login");
            stage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static class StaffChoice {
        final Integer employeeId;
        final String label;
        public StaffChoice(Integer employeeId, String label) {
            this.employeeId = employeeId;
            this.label = label;
        }
        @Override public String toString() { return label; }
    }
}