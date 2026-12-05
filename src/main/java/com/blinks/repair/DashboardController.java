package com.blinks.repair;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class DashboardController {

    @FXML private Label lblPendingCount;
    @FXML private Label lblInProgressCount;
    @FXML private Label lblCompletedCount;
    @FXML private Label lblLowStockCount;

    @FXML private TableView<TicketSummary> tblRecentTickets;
    @FXML private TableColumn<TicketSummary, String> colTicketNo;
    @FXML private TableColumn<TicketSummary, String> colCustomer;
    @FXML private TableColumn<TicketSummary, String> colDevice;
    @FXML private TableColumn<TicketSummary, String> colTechnician;
    @FXML private TableColumn<TicketSummary, String> colStatus;
    @FXML private TableColumn<TicketSummary, String> colEstCost;

    @FXML
    public void initialize() {
        colTicketNo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().ticketNo));
        colCustomer.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().customer));
        colDevice.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().device));
        colTechnician.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().technician));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status));
        colEstCost.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().estCost));

        loadKpis();
        loadRecentTickets();
    }

    private void loadKpis() {
        lblPendingCount.setText(String.valueOf(runCount("SELECT COUNT(*) FROM repair_ticket WHERE status = 'Pending'")));
        lblInProgressCount.setText(String.valueOf(runCount("SELECT COUNT(*) FROM repair_ticket WHERE status = 'In Progress'")));
        lblCompletedCount.setText(String.valueOf(runCount("SELECT COUNT(*) FROM repair_ticket WHERE status IN ('Completed', 'Delivered')")));
        lblLowStockCount.setText(String.valueOf(runCount("SELECT COUNT(*) FROM spare_part WHERE stock_quantity < 5")));
    }

    private int runCount(String sql) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }

    private void loadRecentTickets() {
        ObservableList<TicketSummary> rows = FXCollections.observableArrayList();
        String sql = "SELECT rt.ticket_number, " +
                "c.first_name || ' ' || c.last_name AS customer_name, " +
                "d.brand || ' ' || d.model AS device_name, " +
                "t.first_name || ' ' || t.last_name AS tech_name, " +
                "rt.status, repair_shop.fn_calculate_ticket_total(rt.ticket_number) AS estimated_cost " +
                "FROM repair_ticket rt " +
                "JOIN device d ON rt.serial_number = d.serial_number " +
                "JOIN customer c ON d.customer_id = c.customer_id " +
                "JOIN technician t ON rt.employee_id = t.employee_id " +
                "ORDER BY rt.ticket_number DESC LIMIT 10";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new TicketSummary(
                        "#" + rs.getInt("ticket_number"),
                        rs.getString("customer_name"),
                        rs.getString("device_name"),
                        rs.getString("tech_name"),
                        rs.getString("status"),
                        String.format("%.2f ₪", rs.getDouble("estimated_cost"))
                ));
            }
            tblRecentTickets.setItems(rows);
        } catch (Exception e) {
            e.printStackTrace();
        }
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
                loadKpis();
                loadRecentTickets();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handlePrintSummary() {
        ReportService.exportRevenueReport(null, null);
    }

    public static class TicketSummary {
        final String ticketNo, customer, device, technician, status, estCost;
        public TicketSummary(String ticketNo, String customer, String device, String technician, String status, String estCost) {
            this.ticketNo = ticketNo;
            this.customer = customer;
            this.device = device;
            this.technician = technician;
            this.status = status;
            this.estCost = estCost;
        }
    }
}