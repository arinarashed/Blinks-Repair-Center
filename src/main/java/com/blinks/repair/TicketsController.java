package com.blinks.repair;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.time.LocalDate;

public class TicketsController {

    @FXML private TextField txtSearchTicket;
    @FXML private ComboBox<String> cmbFilterStatus;

    @FXML private TableView<TicketRow> tblTickets;
    @FXML private TableColumn<TicketRow, String> colTicketNo;
    @FXML private TableColumn<TicketRow, String> colSerialNo;
    @FXML private TableColumn<TicketRow, String> colTechnician;
    @FXML private TableColumn<TicketRow, String> colStatus;
    @FXML private TableColumn<TicketRow, String> colEstCost;

    @FXML private ComboBox<ChoiceItem> cmbDevice;
    @FXML private ComboBox<ChoiceItem> cmbTechnician;
    @FXML private ComboBox<String> cmbStatus;
    @FXML private DatePicker dpCompletionDate;
    @FXML private TextField txtEstimatedCost;
    @FXML private TextField txtLaborCost;
    @FXML private TextArea txtIssueDescription;

    @FXML private TableView<PartUsedRow> tblTicketParts;
    @FXML private TableColumn<PartUsedRow, String> colPartName;
    @FXML private TableColumn<PartUsedRow, String> colPartQty;
    @FXML private TableColumn<PartUsedRow, String> colPartPrice;
    @FXML private ComboBox<PartChoice> cmbSparePart;
    @FXML private TextField txtPartQty;
    @FXML private Label lblTotalCost;

    private TicketRow selectedTicket = null;

    @FXML
    public void initialize() {
        colTicketNo.setCellValueFactory(c -> new SimpleStringProperty("#" + c.getValue().ticketNo));
        colSerialNo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().serialNo));
        colTechnician.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().techName));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status));
        colEstCost.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f ₪", c.getValue().totalCost)));

        colPartName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().partName));
        colPartQty.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().qty)));
        colPartPrice.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f", c.getValue().unitPrice)));

        cmbFilterStatus.setItems(FXCollections.observableArrayList(
                "All Statuses", "Pending", "In Progress", "Waiting for Parts", "Completed", "Delivered"
        ));
        cmbFilterStatus.setValue("All Statuses");

        cmbStatus.setItems(FXCollections.observableArrayList(
                "Pending", "In Progress", "Waiting for Parts", "Completed", "Delivered"
        ));

        loadDropdowns();
        loadTickets();

        txtSearchTicket.textProperty().addListener((obs, oldVal, newVal) -> loadTickets());
        cmbFilterStatus.setOnAction(e -> loadTickets());

        tblTickets.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            selectedTicket = newSel;
            if (newSel != null) {
                populateTicketForm(newSel);
                loadTicketParts(newSel.ticketNo);
                loadTicketTotal(newSel.ticketNo);
            } else {
                clearForm();
            }
        });
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            UserSession.hideButtons(tblTickets, "Delete");
        }

    }

    private void loadDropdowns() {
        loadDevices();
        loadTechnicians();
        loadSpareParts();
    }

    private void loadDevices() {
        ObservableList<ChoiceItem> list = FXCollections.observableArrayList();
        String sql = "SELECT serial_number, serial_number || ' — ' || brand || ' ' || model AS label FROM device ORDER BY serial_number";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ChoiceItem(rs.getString("serial_number"), rs.getString("label")));
            }
            cmbDevice.setItems(list);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadTechnicians() {
        ObservableList<ChoiceItem> list = FXCollections.observableArrayList();
        String role = UserSession.role != null ? UserSession.role : "";
        boolean isSupervisor = "Supervisor".equalsIgnoreCase(role) && UserSession.employeeId != null;
        boolean isTechnician = "Technician".equalsIgnoreCase(role) && UserSession.employeeId != null;

        String sql = isSupervisor
                ? "SELECT employee_id, first_name || ' ' || last_name AS label FROM technician WHERE employee_id = ? OR supervisor_id = ? ORDER BY first_name"
                : isTechnician
                ? "SELECT employee_id, first_name || ' ' || last_name AS label FROM technician WHERE employee_id = ? ORDER BY first_name"
                : "SELECT employee_id, first_name || ' ' || last_name AS label FROM technician ORDER BY first_name";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (isSupervisor) {
                ps.setInt(1, UserSession.employeeId);
                ps.setInt(2, UserSession.employeeId);
            } else if (isTechnician) {
                ps.setInt(1, UserSession.employeeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ChoiceItem(String.valueOf(rs.getInt("employee_id")), rs.getString("label")));
                }
            }
            cmbTechnician.setItems(list);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadSpareParts() {
        ObservableList<PartChoice> list = FXCollections.observableArrayList();
        String sql = "SELECT part_id, part_name, unit_price, stock_quantity FROM spare_part ORDER BY part_name";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new PartChoice(
                        rs.getInt("part_id"),
                        rs.getString("part_name"),
                        rs.getDouble("unit_price"),
                        rs.getInt("stock_quantity")
                ));
            }
            cmbSparePart.setItems(list);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadTickets() {
        ObservableList<TicketRow> rows = FXCollections.observableArrayList();
        String statusFilter = cmbFilterStatus.getValue() != null ? cmbFilterStatus.getValue() : "All Statuses";
        String search = "%" + (txtSearchTicket.getText() == null ? "" : txtSearchTicket.getText().trim()) + "%";

        String role = UserSession.role != null ? UserSession.role : "";
        boolean isSupervisor = "Supervisor".equalsIgnoreCase(role) && UserSession.employeeId != null;
        boolean isTechnician = "Technician".equalsIgnoreCase(role) && UserSession.employeeId != null;

        String roleFilter = isSupervisor
                ? "AND (rt.employee_id = ? OR t.supervisor_id = ?) "
                : isTechnician
                ? "AND rt.employee_id = ? "
                : "";

        String sql = "SELECT rt.ticket_number, rt.serial_number, rt.employee_id, " +
                "t.first_name || ' ' || t.last_name AS tech_name, " +
                "rt.status, rt.completion_date, rt.estimated_cost, rt.labor_cost, rt.issue_description, " +
                "repair_shop.fn_calculate_ticket_total(rt.ticket_number) AS total_cost " +
                "FROM repair_ticket rt " +
                "JOIN technician t ON rt.employee_id = t.employee_id " +
                "WHERE (? = 'All Statuses' OR rt.status = ?) " +
                "AND (CAST(rt.ticket_number AS TEXT) ILIKE ? OR rt.serial_number ILIKE ? OR t.first_name ILIKE ? OR t.last_name ILIKE ?) " +
                roleFilter +
                "ORDER BY rt.ticket_number DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statusFilter);
            ps.setString(2, statusFilter);
            ps.setString(3, search);
            ps.setString(4, search);
            ps.setString(5, search);
            ps.setString(6, search);
            if (isSupervisor) {
                ps.setInt(7, UserSession.employeeId);
                ps.setInt(8, UserSession.employeeId);
            } else if (isTechnician) {
                ps.setInt(7, UserSession.employeeId);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date compDate = rs.getDate("completion_date");
                    rows.add(new TicketRow(
                            rs.getInt("ticket_number"),
                            rs.getString("serial_number"),
                            rs.getInt("employee_id"),
                            rs.getString("tech_name"),
                            rs.getString("status"),
                            compDate != null ? compDate.toLocalDate() : null,
                            rs.getDouble("estimated_cost"),
                            rs.getDouble("labor_cost"),
                            rs.getString("issue_description"),
                            rs.getDouble("total_cost")
                    ));
                }
            }
            tblTickets.setItems(rows);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void reloadAndKeepSelection(int ticketNo) {
        loadTickets();
        for (TicketRow row : tblTickets.getItems()) {
            if (row.ticketNo == ticketNo) {
                tblTickets.getSelectionModel().select(row);
                break;
            }
        }
    }

    private void populateTicketForm(TicketRow t) {
        selectChoiceById(cmbDevice, t.serialNo);
        selectChoiceById(cmbTechnician, String.valueOf(t.employeeId));
        cmbStatus.setValue(t.status);
        dpCompletionDate.setValue(t.completionDate);
        txtEstimatedCost.setText(String.format("%.2f", t.estCost));
        txtLaborCost.setText(String.format("%.2f", t.laborCost));
        txtIssueDescription.setText(t.issueDesc);
    }

    private void selectChoiceById(ComboBox<ChoiceItem> combo, String id) {
        for (ChoiceItem item : combo.getItems()) {
            if (item.id.equals(id)) {
                combo.setValue(item);
                return;
            }
        }
    }

    private void clearForm() {
        cmbDevice.setValue(null);
        cmbTechnician.setValue(null);
        cmbStatus.setValue(null);
        dpCompletionDate.setValue(null);
        txtEstimatedCost.clear();
        txtLaborCost.clear();
        txtIssueDescription.clear();
        tblTicketParts.getItems().clear();
        lblTotalCost.setText("Total: 0.00 ₪");
    }

    @FXML
    private void handleNewTicket() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("NewTicketDialog.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("blinks_theme.css").toExternalForm());

            Stage dialog = new Stage();
            dialog.setTitle("New Repair Ticket — Blinks Technology");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setResizable(false);
            dialog.setScene(scene);
            dialog.showAndWait();

            NewTicketDialogController ctrl = loader.getController();
            if (ctrl.isTicketCreated()) {
                loadTickets();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSaveTicket() {
        if (selectedTicket == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a ticket from the table first.");
            return;
        }
        ChoiceItem device = cmbDevice.getValue();
        ChoiceItem tech = cmbTechnician.getValue();
        if (device == null || tech == null || cmbStatus.getValue() == null) {
            showAlert(Alert.AlertType.WARNING, "Missing Info", "Device, Technician, and Status are required.");
            return;
        }

        String sql = "UPDATE repair_ticket SET serial_number = ?, employee_id = ?, status = ?, completion_date = ?, " +
                "estimated_cost = ?, labor_cost = ?, issue_description = ? WHERE ticket_number = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, device.id);
            ps.setInt(2, Integer.parseInt(tech.id));
            ps.setString(3, cmbStatus.getValue());
            if (dpCompletionDate.getValue() != null) {
                ps.setDate(4, Date.valueOf(dpCompletionDate.getValue()));
            } else {
                ps.setNull(4, Types.DATE);
            }
            ps.setDouble(5, parseDoubleOrZero(txtEstimatedCost.getText()));
            ps.setDouble(6, parseDoubleOrZero(txtLaborCost.getText()));
            ps.setString(7, txtIssueDescription.getText().trim());
            ps.setInt(8, selectedTicket.ticketNo);
            ps.executeUpdate();

            int ticketId = selectedTicket.ticketNo;
            reloadAndKeepSelection(ticketId);
            showAlert(Alert.AlertType.INFORMATION, "Saved", "Ticket #" + ticketId + " updated successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Save Failed", e.getMessage());
        }
    }

    @FXML
    private void handleDeleteTicket() {
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins can delete repair tickets.");
            return;
        }
        if (selectedTicket == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a ticket to delete.");
            return;
        }
        if (!UserSession.showConfirm("Delete Ticket", "Delete Ticket #" + selectedTicket.ticketNo + "? This will also remove any spare parts attached to it.")) return;

        String sql = "DELETE FROM repair_ticket WHERE ticket_number = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, selectedTicket.ticketNo);
            ps.executeUpdate();
            clearForm();
            loadTickets();
            loadSpareParts();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Delete Failed", e.getMessage());
        }
    }

    private void loadTicketParts(int ticketNo) {
        ObservableList<PartUsedRow> list = FXCollections.observableArrayList();
        String sql = "SELECT tp.part_id, sp.part_name, tp.quantity_used, tp.unit_price_at_time " +
                "FROM ticket_part tp JOIN spare_part sp ON tp.part_id = sp.part_id " +
                "WHERE tp.ticket_number = ? ORDER BY sp.part_name";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ticketNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PartUsedRow(
                            rs.getInt("part_id"),
                            rs.getString("part_name"),
                            rs.getInt("quantity_used"),
                            rs.getDouble("unit_price_at_time")
                    ));
                }
            }
            tblTicketParts.setItems(list);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadTicketTotal(int ticketNo) {
        String sql = "SELECT repair_shop.fn_calculate_ticket_total(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ticketNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    lblTotalCost.setText(String.format("Ticket Total: %.2f ₪", rs.getDouble(1)));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAddPartToTicket() {
        if (selectedTicket == null) {
            showAlert(Alert.AlertType.WARNING, "No Ticket Selected", "Click a ticket on the left first.");
            return;
        }
        PartChoice part = cmbSparePart.getValue();
        if (part == null) {
            showAlert(Alert.AlertType.WARNING, "No Part Selected", "Pick a spare part from the dropdown.");
            return;
        }
        int qty;
        try {
            qty = Integer.parseInt(txtPartQty.getText().trim());
            if (qty <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Invalid Quantity", "Enter a positive whole number for quantity.");
            return;
        }

        String sql = "INSERT INTO ticket_part (ticket_number, part_id, quantity_used, unit_price_at_time) " +
                "VALUES (?, ?, ?, ?) " +
                "ON CONFLICT (ticket_number, part_id) " +
                "DO UPDATE SET quantity_used = ticket_part.quantity_used + EXCLUDED.quantity_used";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, selectedTicket.ticketNo);
            ps.setInt(2, part.partId);
            ps.setInt(3, qty);
            ps.setDouble(4, part.unitPrice);
            ps.executeUpdate();

            int ticketId = selectedTicket.ticketNo;
            loadSpareParts();
            reloadAndKeepSelection(ticketId);
            txtPartQty.setText("1");
        } catch (Exception e) {
            showAlert(Alert.AlertType.WARNING, "Cannot Add Part", e.getMessage());
        }
    }

    @FXML
    private void handleRemovePartFromTicket() {
        if (selectedTicket == null) return;
        PartUsedRow partRow = tblTicketParts.getSelectionModel().getSelectedItem();
        if (partRow == null) {
            showAlert(Alert.AlertType.WARNING, "No Part Selected", "Select a part in the 'Spare Parts Used' table to remove.");
            return;
        }

        String sql = "DELETE FROM ticket_part WHERE ticket_number = ? AND part_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, selectedTicket.ticketNo);
            ps.setInt(2, partRow.partId);
            ps.executeUpdate();

            int ticketId = selectedTicket.ticketNo;
            loadSpareParts();
            reloadAndKeepSelection(ticketId);
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Remove Failed", e.getMessage());
        }
    }

    @FXML
    private void handlePrintInvoice() {
        if (selectedTicket == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a ticket to print its invoice.");
            return;
        }
        ReportService.exportTicketInvoice(selectedTicket.ticketNo);
    }

    private double parseDoubleOrZero(String text) {
        try {
            return text == null || text.trim().isEmpty() ? 0.0 : Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        UserSession.showAlert(type, title, msg);
    }

    public static class TicketRow {
        final int ticketNo, employeeId;
        final String serialNo, techName, status, issueDesc;
        final LocalDate completionDate;
        final double estCost, laborCost, totalCost;

        public TicketRow(int ticketNo, String serialNo, int employeeId, String techName, String status,
                         LocalDate completionDate, double estCost, double laborCost, String issueDesc, double totalCost) {
            this.ticketNo = ticketNo;
            this.serialNo = serialNo;
            this.employeeId = employeeId;
            this.techName = techName;
            this.status = status;
            this.completionDate = completionDate;
            this.estCost = estCost;
            this.laborCost = laborCost;
            this.issueDesc = issueDesc;
            this.totalCost = totalCost;
        }
    }

    public static class PartUsedRow {
        final int partId, qty;
        final String partName;
        final double unitPrice;

        public PartUsedRow(int partId, String partName, int qty, double unitPrice) {
            this.partId = partId;
            this.partName = partName;
            this.qty = qty;
            this.unitPrice = unitPrice;
        }
    }

    public static class ChoiceItem {
        final String id, label;
        public ChoiceItem(String id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label; }
    }

    public static class PartChoice {
        final int partId, stock;
        final String name;
        final double unitPrice;
        public PartChoice(int partId, String name, double unitPrice, int stock) {
            this.partId = partId; this.name = name; this.unitPrice = unitPrice; this.stock = stock;
        }
        @Override public String toString() {
            return name + " (Stock: " + stock + " | " + String.format("%.0f ₪", unitPrice) + ")";
        }
    }
}
