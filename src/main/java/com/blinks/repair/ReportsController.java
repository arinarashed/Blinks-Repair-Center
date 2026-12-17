package com.blinks.repair;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;

public class ReportsController {

    @FXML private DatePicker dpFromDate;
    @FXML private DatePicker dpToDate;
    @FXML private ComboBox<ChoiceItem> cmbReportTicket;
    @FXML private TextField txtStockThreshold;
    @FXML private ComboBox<ChoiceItem> cmbReportTech;
    @FXML private BarChart<String, Number> chartRepairsByDevice;

    @FXML
    public void initialize() {
        dpFromDate.setValue(LocalDate.now().minusMonths(1));
        dpToDate.setValue(LocalDate.now());
        txtStockThreshold.setText("5");

        loadTicketsDropdown();
        loadTechniciansDropdown();
        loadRepairsByDeviceChart();
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            UserSession.hideCardOfButton(chartRepairsByDevice, "Generate Revenue Report");
        }

    }

    private void loadTicketsDropdown() {
        ObservableList<ChoiceItem> list = FXCollections.observableArrayList();
        String sql = "SELECT rt.ticket_number, '#' || rt.ticket_number || ' — ' || d.brand || ' ' || d.model AS label " +
                "FROM repair_ticket rt JOIN device d ON rt.serial_number = d.serial_number " +
                "ORDER BY rt.ticket_number DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ChoiceItem(rs.getInt("ticket_number"), rs.getString("label")));
            }
            cmbReportTicket.setItems(list);
            if (!list.isEmpty()) cmbReportTicket.setValue(list.get(0));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadTechniciansDropdown() {
        ObservableList<ChoiceItem> list = FXCollections.observableArrayList();
        boolean isSupervisor = "Supervisor".equalsIgnoreCase(UserSession.role) && UserSession.employeeId != null;

        if (!isSupervisor) {
            list.add(new ChoiceItem(null, "All Technicians"));
        }

        String sql = isSupervisor
                ? "SELECT employee_id, first_name || ' ' || last_name AS label FROM repair_shop.technician WHERE supervisor_id = ? OR employee_id = ? ORDER BY first_name"
                : "SELECT employee_id, first_name || ' ' || last_name AS label FROM repair_shop.technician ORDER BY first_name";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (isSupervisor) {
                ps.setInt(1, UserSession.employeeId);
                ps.setInt(2, UserSession.employeeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ChoiceItem(rs.getInt("employee_id"), rs.getString("label")));
                }
            }
            cmbReportTech.setItems(list);
            if (!list.isEmpty()) cmbReportTech.setValue(list.get(0));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadRepairsByDeviceChart() {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Tickets");

        String sql = "SELECT d.device_type, COUNT(*) AS ticket_count " +
                "FROM repair_ticket rt JOIN device d ON rt.serial_number = d.serial_number " +
                "GROUP BY d.device_type ORDER BY ticket_count DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                series.getData().add(new XYChart.Data<>(rs.getString("device_type"), rs.getInt("ticket_count")));
            }
            chartRepairsByDevice.getData().clear();
            chartRepairsByDevice.getData().add(series);
            for (XYChart.Data<String, Number> d : series.getData()) {
                if (d.getNode() != null) {
                    d.getNode().setStyle("-fx-bar-fill: #0E4166; -fx-background-color: #0E4166; -fx-background-radius: 6 6 0 0;");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleGenerateInvoice() {
        ChoiceItem ticket = cmbReportTicket.getValue();
        if (ticket == null || ticket.id == null) {
            showAlert("Select a ticket first.");
            return;
        }
        ReportService.exportTicketInvoice(ticket.id);
    }

    @FXML
    private void handleGenerateRevenueReport() {
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            showAlert("Only Admins can generate the store Revenue Report.");
            return;
        }

        ReportService.exportRevenueReport(dpFromDate.getValue(), dpToDate.getValue());
    }

    @FXML
    private void handleGenerateLowStockReport() {
        int threshold = 5;
        try {
            threshold = Integer.parseInt(txtStockThreshold.getText().trim());
        } catch (NumberFormatException ignored) {}
        ReportService.exportLowStockReport(threshold);
    }

    @FXML
    private void handleGenerateTechReport() {
        ChoiceItem tech = cmbReportTech.getValue();
        Integer empId = (tech != null) ? tech.id : null;
        ReportService.exportTechReport(empId, dpFromDate.getValue(), dpToDate.getValue());
    }

    private void showAlert(String msg) {
        UserSession.showAlert(Alert.AlertType.WARNING, "Reports", msg);
    }

    public static class ChoiceItem {
        final Integer id;
        final String label;
        public ChoiceItem(Integer id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label; }
    }
}