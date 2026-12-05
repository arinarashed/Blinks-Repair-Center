package com.blinks.repair;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class NewTicketDialogController {

    @FXML private ComboBox<ChoiceItem> cmbCustomer;
    @FXML private ComboBox<ChoiceItem> cmbDevice;
    @FXML private ComboBox<ChoiceItem> cmbTechnician;
    @FXML private ComboBox<String> cmbStatus;
    @FXML private TextField txtEstimatedCost;
    @FXML private TextField txtLaborCost;
    @FXML private TextArea txtIssueDescription;

    private boolean ticketCreated = false;

    public boolean isTicketCreated() {
        return ticketCreated;
    }

    @FXML
    public void initialize() {
        cmbStatus.setItems(FXCollections.observableArrayList(
                "Pending", "In Progress", "Waiting for Parts", "Completed", "Delivered"
        ));
        cmbStatus.setValue("Pending");
        txtLaborCost.setText("0.00");

        loadCustomers();
        loadTechnicians();

        // When a customer is picked, load only that customer's devices
        cmbCustomer.setOnAction(e -> {
            ChoiceItem selected = cmbCustomer.getValue();
            if (selected != null) {
                loadDevicesForCustomer(Integer.parseInt(selected.id));
            }
        });
    }

    private void loadCustomers() {
        ObservableList<ChoiceItem> list = FXCollections.observableArrayList();
        String sql = "SELECT customer_id, first_name || ' ' || last_name AS full_name FROM customer ORDER BY first_name";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ChoiceItem(String.valueOf(rs.getInt("customer_id")), rs.getString("full_name")));
            }
            cmbCustomer.setItems(list);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadDevicesForCustomer(int customerId) {
        ObservableList<ChoiceItem> list = FXCollections.observableArrayList();
        String sql = "SELECT serial_number, brand || ' ' || model || ' (' || serial_number || ')' AS label " +
                "FROM device WHERE customer_id = ? ORDER BY brand";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ChoiceItem(rs.getString("serial_number"), rs.getString("label")));
                }
            }
            cmbDevice.setItems(list);
            if (!list.isEmpty()) {
                cmbDevice.setValue(list.get(0));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadTechnicians() {
        ObservableList<ChoiceItem> list = FXCollections.observableArrayList();
        String sql = "SELECT employee_id, first_name || ' ' || last_name || ' — ' || specialization AS label " +
                "FROM technician ORDER BY first_name";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ChoiceItem(String.valueOf(rs.getInt("employee_id")), rs.getString("label")));
            }
            cmbTechnician.setItems(list);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleCreateTicket() {
        ChoiceItem device = cmbDevice.getValue();
        ChoiceItem tech = cmbTechnician.getValue();
        String status = cmbStatus.getValue();
        String issue = txtIssueDescription.getText().trim();

        if (device == null || tech == null || issue.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing Info", "Please select a Customer, Device, Technician, and enter an Issue Description.");
            return;
        }

        double estCost = parseDoubleOrZero(txtEstimatedCost.getText());
        double laborCost = parseDoubleOrZero(txtLaborCost.getText());

        String sql = "INSERT INTO repair_ticket (serial_number, employee_id, issue_description, status, estimated_cost, labor_cost) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, device.id);
            ps.setInt(2, Integer.parseInt(tech.id));
            ps.setString(3, issue);
            ps.setString(4, status != null ? status : "Pending");
            ps.setDouble(5, estCost);
            ps.setDouble(6, laborCost);
            ps.executeUpdate();

            ticketCreated = true;
            closeWindow();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Could not create ticket:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private double parseDoubleOrZero(String text) {
        try {
            return text == null || text.trim().isEmpty() ? 0.0 : Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) cmbCustomer.getScene().getWindow();
        stage.close();
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    public static class ChoiceItem {
        public final String id;
        public final String label;

        public ChoiceItem(String id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}