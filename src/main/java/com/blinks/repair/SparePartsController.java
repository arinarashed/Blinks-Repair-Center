package com.blinks.repair;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.*;

public class SparePartsController {

    @FXML private TextField txtSearchPart;
    @FXML private CheckBox chkLowStockOnly;

    @FXML private TableView<SparePart> tblSpareParts;
    @FXML private TableColumn<SparePart, Number> colPartId;
    @FXML private TableColumn<SparePart, String> colPartName;
    @FXML private TableColumn<SparePart, Number> colUnitPrice;
    @FXML private TableColumn<SparePart, Number> colStockQty;

    @FXML private TextField txtPartName;
    @FXML private TextField txtUnitPrice;
    @FXML private TextField txtStockQty;

    private final ObservableList<SparePart> partsList = FXCollections.observableArrayList();
    private SparePart selectedPart = null;

    @FXML
    public void initialize() {
        colPartId.setCellValueFactory(data -> data.getValue().idProperty());
        colPartName.setCellValueFactory(data -> data.getValue().nameProperty());
        colUnitPrice.setCellValueFactory(data -> data.getValue().unitPriceProperty());
        colStockQty.setCellValueFactory(data -> data.getValue().stockQtyProperty());
        tblSpareParts.setItems(partsList);

        loadParts();

        txtSearchPart.textProperty().addListener((obs, oldVal, newVal) -> loadParts());

        tblSpareParts.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            selectedPart = newSel;
            if (newSel != null) {
                txtPartName.setText(newSel.getName());
                txtUnitPrice.setText(String.valueOf(newSel.getUnitPrice()));
                txtStockQty.setText(String.valueOf(newSel.getStockQty()));
            }
        });
        if ("Supervisor".equalsIgnoreCase(UserSession.role)) {
            txtPartName.setDisable(true);
            txtUnitPrice.setDisable(true);
            txtStockQty.setDisable(true);
            UserSession.hideButtons(tblSpareParts, "Add Part", "Update", "Delete");
        } else if ("Technician".equalsIgnoreCase(UserSession.role)) {
            txtPartName.setDisable(true);
            txtUnitPrice.setDisable(true);
            txtStockQty.setDisable(true);
            UserSession.hideButtons(tblSpareParts, "Add Part", "Update", "Restock (+5)", "Delete");
        }

    }

    @FXML
    private void handleFilterParts() {
        loadParts();
    }

    private void loadParts() {
        partsList.clear();
        String search = txtSearchPart.getText() == null ? "" : txtSearchPart.getText().trim().toLowerCase();
        boolean lowStockOnly = chkLowStockOnly.isSelected();

        String sql = "SELECT part_id, part_name, unit_price, stock_quantity FROM spare_part " +
                "WHERE LOWER(part_name) LIKE ?" +
                (lowStockOnly ? " AND stock_quantity < 5" : "") +
                " ORDER BY part_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + search + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                partsList.add(new SparePart(
                        rs.getInt("part_id"),
                        rs.getString("part_name"),
                        rs.getDouble("unit_price"),
                        rs.getInt("stock_quantity")
                ));
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load spare parts:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleAddPart() {
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins can add, edit, or delete spare parts.");
            return;
        }
        String name = txtPartName.getText().trim();
        Double price = parsePrice(txtUnitPrice.getText().trim());
        Integer qty = parseQty(txtStockQty.getText().trim());

        if (name.isEmpty() || price == null || qty == null) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Please enter a valid Part Name, Unit Price, and Stock Quantity.");
            return;
        }

        String sql = "INSERT INTO spare_part (part_name, unit_price, stock_quantity) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setDouble(2, price);
            ps.setInt(3, qty);
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Spare part added successfully!");
            clearFields();
            loadParts();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to add spare part:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleUpdatePart() {
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins can add, edit, or delete spare parts.");
            return;
        }
        if (selectedPart == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a spare part to update.");
            return;
        }

        String name = txtPartName.getText().trim();
        Double price = parsePrice(txtUnitPrice.getText().trim());
        Integer qty = parseQty(txtStockQty.getText().trim());

        if (name.isEmpty() || price == null || qty == null) {
            showAlert(Alert.AlertType.WARNING, "Validation", "Please enter a valid Part Name, Unit Price, and Stock Quantity.");
            return;
        }

        String sql = "UPDATE spare_part SET part_name = ?, unit_price = ?, stock_quantity = ? WHERE part_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setDouble(2, price);
            ps.setInt(3, qty);
            ps.setInt(4, selectedPart.getId());
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Spare part updated successfully!");
            clearFields();
            loadParts();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to update spare part:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleRestockPart() {
        if ("Technician".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins and Supervisors can restock parts.");
            return;
        }
        if (selectedPart == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a spare part to restock.");
            return;
        }

        String sql = "UPDATE spare_part SET stock_quantity = stock_quantity + 5 WHERE part_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, selectedPart.getId());
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Restocked", "Added +5 to " + selectedPart.getName() + "!");
            clearFields();
            loadParts();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to restock spare part:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleDeletePart() {
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins can add, edit, or delete spare parts.");
            return;
        }
        if (selectedPart == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a spare part to delete.");
            return;
        }

        if (!UserSession.showConfirm("Delete Spare Part", "Delete spare part \"" + selectedPart.getName() + "\"?")) return;

        String sql = "DELETE FROM spare_part WHERE part_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, selectedPart.getId());
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Spare part deleted successfully!");
            clearFields();
            loadParts();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Cannot delete spare part (may be used in repair tickets):\n" + e.getMessage());
        }
    }

    private Double parsePrice(String text) {
        try {
            double val = Double.parseDouble(text);
            return val >= 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseQty(String text) {
        try {
            int val = Integer.parseInt(text);
            return val >= 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void clearFields() {
        txtPartName.clear();
        txtUnitPrice.clear();
        txtStockQty.clear();
        tblSpareParts.getSelectionModel().clearSelection();
        selectedPart = null;
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        UserSession.showAlert(type, title, content);
    }

    // ==================== MODEL CLASS ====================
    public static class SparePart {
        private final SimpleIntegerProperty id;
        private final SimpleStringProperty name;
        private final SimpleDoubleProperty unitPrice;
        private final SimpleIntegerProperty stockQty;

        public SparePart(int id, String name, double unitPrice, int stockQty) {
            this.id = new SimpleIntegerProperty(id);
            this.name = new SimpleStringProperty(name);
            this.unitPrice = new SimpleDoubleProperty(unitPrice);
            this.stockQty = new SimpleIntegerProperty(stockQty);
        }

        public int getId() { return id.get(); }
        public SimpleIntegerProperty idProperty() { return id; }
        public String getName() { return name.get(); }
        public SimpleStringProperty nameProperty() { return name; }
        public double getUnitPrice() { return unitPrice.get(); }
        public SimpleDoubleProperty unitPriceProperty() { return unitPrice; }
        public int getStockQty() { return stockQty.get(); }
        public SimpleIntegerProperty stockQtyProperty() { return stockQty; }
    }
}
