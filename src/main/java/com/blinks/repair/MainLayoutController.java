package com.blinks.repair;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class MainLayoutController {

    @FXML private Button btnDashboard, btnTickets, btnCustomers, btnParts, btnTechnicians, btnReports, btnLogout;
    @FXML private ImageView imgDashboard, imgTickets, imgCustomers, imgParts, imgTechnicians, imgReports;
    @FXML private StackPane contentArea;

    @FXML
    public void initialize() {
        applyRolePermissions();
        showDashboard();
    }

    @FXML private void showDashboard()   { loadView("DashboardView.fxml", btnDashboard, imgDashboard, "icon_dashboard"); }
    @FXML private void showTickets()     { loadView("TicketsView.fxml", btnTickets, imgTickets, "icon_tickets"); }
    @FXML private void showCustomers()   { loadView("CustomersDevicesView.fxml", btnCustomers, imgCustomers, "icon_customers"); }
    @FXML private void showParts()       { loadView("SparePartsView.fxml", btnParts, imgParts, "icon_parts"); }
    @FXML private void showTechnicians() { loadView("TechniciansView.fxml", btnTechnicians, imgTechnicians, "icon_technicians"); }
    @FXML private void showReports()     { loadView("ReportsView.fxml", btnReports, imgReports, "icon_reports"); }

    private void loadView(String fxmlFile, Button activeBtn, ImageView activeImg, String iconBase) {
        setActiveNav(activeBtn, activeImg, iconBase);
        try {
            Parent view = FXMLLoader.load(getClass().getResource(fxmlFile));
            contentArea.getChildren().setAll(view);
        } catch (Exception e) {
            // Safe placeholder until we wire each page's controller next
            Label msg = new Label(fxmlFile.replace(".fxml", "") + " — ready to connect controller");
            msg.setStyle("-fx-font-size: 16px; -fx-text-fill: #0E4166; -fx-font-weight: bold;");
            contentArea.getChildren().setAll(msg);
        }
    }

    private void setActiveNav(Button activeBtn, ImageView activeImg, String activeIconBase) {
        Button[] buttons = { btnDashboard, btnTickets, btnCustomers, btnParts, btnTechnicians, btnReports };
        for (Button b : buttons) {
            if (b != null) b.getStyleClass().remove("nav-button-active");
        }
        if (activeBtn != null && !activeBtn.getStyleClass().contains("nav-button-active")) {
            activeBtn.getStyleClass().add("nav-button-active");
        }

        // Reset all icons to light version
        setIcon(imgDashboard, "icon_dashboard.png");
        setIcon(imgTickets, "icon_tickets.png");
        setIcon(imgCustomers, "icon_customers.png");
        setIcon(imgParts, "icon_parts.png");
        setIcon(imgTechnicians, "icon_technicians.png");
        setIcon(imgReports, "icon_reports.png");

        // Switch only the active icon to dark-navy version
        setIcon(activeImg, activeIconBase + "_dark.png");
    }

    private void setIcon(ImageView imgView, String fileName) {
        if (imgView == null) return;
        java.net.URL url = getClass().getResource(fileName);
        if (url != null) {
            imgView.setImage(new Image(url.toExternalForm()));
        }
    }

    @FXML
    private void handleLogout() {
        UserSession.clear();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("LoginView_Blinks.fxml"));
            Scene scene = new Scene(loader.load(), 840, 500);
            scene.getStylesheets().add(getClass().getResource("blinks_theme.css").toExternalForm());
            Stage stage = (Stage) btnLogout.getScene().getWindow();
            stage.setTitle("Blinks Technology — Repair Center Login");
            stage.setResizable(false);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void applyRolePermissions() {
        boolean isTech = "Technician".equalsIgnoreCase(UserSession.role);
        // Technicians cannot view staff salaries or shop financial reports
        btnTechnicians.setVisible(!isTech);
        btnTechnicians.setManaged(!isTech);
        btnReports.setVisible(!isTech);
        btnReports.setManaged(!isTech);
    }
}