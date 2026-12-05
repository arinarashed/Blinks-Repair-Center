package com.blinks.repair;

import javafx.scene.control.Alert;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;

import java.awt.Desktop;
import java.io.File;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.Date;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public class ReportService {

    public static void exportTicketInvoice(int ticketNumber) {
        Map<String, Object> params = new HashMap<>();
        params.put("TICKET_ID", ticketNumber);
        runReport("TicketInvoice.jrxml", params, "Blinks_Invoice_" + ticketNumber + ".pdf");
    }

    public static void exportRevenueReport(LocalDate fromDate, LocalDate toDate) {
        Map<String, Object> params = new HashMap<>();
        params.put("FROM_DATE", fromDate != null ? Date.valueOf(fromDate) : Date.valueOf(LocalDate.now().minusMonths(1)));
        params.put("TO_DATE", toDate != null ? Date.valueOf(toDate) : Date.valueOf(LocalDate.now()));
        runReport("RevenueReport.jrxml", params, "Blinks_Revenue_Report.pdf");
    }

    public static void exportLowStockReport(int threshold) {
        Map<String, Object> params = new HashMap<>();
        params.put("STOCK_THRESHOLD", threshold);
        runReport("LowStockReport.jrxml", params, "Blinks_Low_Stock_Report.pdf");
    }

    public static void exportTechReport(Integer employeeId, LocalDate fromDate, LocalDate toDate) {
        Map<String, Object> params = new HashMap<>();
        params.put("EMPLOYEE_ID", employeeId); // null means All Technicians
        params.put("FROM_DATE", fromDate != null ? Date.valueOf(fromDate) : Date.valueOf(LocalDate.now().minusMonths(1)));
        params.put("TO_DATE", toDate != null ? Date.valueOf(toDate) : Date.valueOf(LocalDate.now()));
        runReport("TechWorkloadReport.jrxml", params, "Blinks_Technician_Report.pdf");
    }

    private static void runReport(String jrxmlFile, Map<String, Object> params, String outputFileName) {
        String resourcePath = "/com/blinks/repair/reports/" + jrxmlFile;
        InputStream stream = ReportService.class.getResourceAsStream(resourcePath);

        if (stream == null) {
            showAlert(Alert.AlertType.INFORMATION, "Report Template Needed",
                    "Template '" + jrxmlFile + "' is not in resources/com/blinks/repair/reports/ yet.\n\n" +
                            "Once your partner adds the Jaspersoft Studio .jrxml file there, this button will automatically generate and open " + outputFileName + "!");
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            JasperReport jasperReport = JasperCompileManager.compileReport(stream);
            params.put("LOGO_STREAM", ReportService.class.getResourceAsStream("/com/blinks/repair/blinks_logo_navy_cropped.png"));
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, params, conn);

            File outFile = new File(System.getProperty("user.home"), outputFileName);
            JasperExportManager.exportReportToPdfFile(jasperPrint, outFile.getAbsolutePath());

            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(outFile);
            } else {
                showAlert(Alert.AlertType.INFORMATION, "PDF Saved", "Saved report to:\n" + outFile.getAbsolutePath());
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Report Error", "Could not generate report:\n" + e.getMessage());
        }
    }

    private static void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}