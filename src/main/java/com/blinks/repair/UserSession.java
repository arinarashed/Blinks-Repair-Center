package com.blinks.repair;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;

public class UserSession {
    public static void hideButtons(Node anyNode, String... exactTexts) {
        Platform.runLater(() -> {
            if (anyNode == null || anyNode.getScene() == null) return;
            for (Node n : anyNode.getScene().getRoot().lookupAll(".button")) {
                if (n instanceof Button) {
                    Button btn = (Button) n;
                    if (btn.getText() != null) {
                        for (String target : exactTexts) {
                            if (btn.getText().trim().equalsIgnoreCase(target)) {
                                btn.setVisible(false);
                                btn.setManaged(false);
                            }
                        }
                    }
                }
            }
        });
    }

    public static void hideCardOfButton(Node anyNode, String exactButtonText) {
        Platform.runLater(() -> {
            if (anyNode == null || anyNode.getScene() == null) return;
            for (Node n : anyNode.getScene().getRoot().lookupAll(".button")) {
                if (n instanceof Button) {
                    Button btn = (Button) n;
                    if (btn.getText() != null && btn.getText().trim().equalsIgnoreCase(exactButtonText)) {
                        Parent card = btn.getParent();
                        if (card != null) {
                            card.setVisible(false);
                            card.setManaged(false);
                        }
                    }
                }
            }
        });
    }

    public static int userId;
    public static Integer employeeId;
    public static String username = "admin";
    public static String fullName = "Blinks Manager";
    public static String role = "Admin";

    public static void clear() {
        userId = 0;
        employeeId = null;
        username = "";
        fullName = "";
        role = "";
    }

    public static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // 1. Branded Help & Troubleshooting Guide (Keeps Blinks Logo Header)
    public static void showHelpDialog() {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Blinks Repair Center — Help & Guide");
        stage.setResizable(false);

        VBox root = new VBox();
        root.setStyle("-fx-background-color: #F4F7FA;");

        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: linear-gradient(from 0% 100% to 100% 0%, #072238, #0E4166); -fx-padding: 16 22;");
        Label title = new Label("Help & Troubleshooting Guide");
        title.setStyle("-fx-text-fill: #FFFFFF; -fx-font-size: 15.5px; -fx-font-weight: bold;");
        header.getChildren().addAll(loadIcon("blinks_logo_white_cropped.png", 90, 26), title);

        Region goldBar = new Region();
        goldBar.setPrefHeight(3.5);
        goldBar.getStyleClass().add("gold-accent-bar");

        VBox cards = new VBox(10);
        cards.setPadding(new Insets(14, 20, 14, 20));
        cards.getChildren().addAll(
                helpCard("icon_customers_dark.png", "Role Permissions",
                        "• Admin: Full access to all screens, staff salaries, and all PDF reports.\n" +
                                "• Supervisor: Manages tickets & parts and views reports for their supervisees.\n" +
                                "• Technician: Creates & updates repair tickets, customers, and spare parts."),
                helpCard("icon_tickets_dark.png", "How to Create a New Repair",
                        "1. Add new customers & their device first in 'Customers & Devices'.\n" +
                                "2. Click '+ New Repair Ticket' on Dashboard or Repair Tickets.\n" +
                                "3. Select the ticket to attach Spare Parts & click 'Print Invoice PDF'."),
                helpCard("icon_parts_dark.png", "Common Issues & Quick Fixes",
                        "• Customer missing in dropdown? Add them in 'Customers & Devices' first.\n" +
                                "• 'Insufficient stock!' error? Restock the part in 'Spare Parts'.\n" +
                                "• Forgot password? Click 'Forgot Password?' on Login."),
                helpCard("icon_technicians_dark.png", "Need Further Help?",
                        "Call the Blinks Technology Shop Admin: 0599-123-456\n" +
                                "Location: Rafidia, Nablus  •  blinks.ps")
        );

        ScrollPane scroll = new ScrollPane(cards);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(360);
        scroll.setStyle("-fx-background: #F4F7FA; -fx-background-color: #F4F7FA; -fx-border-color: transparent;");

        Button btnClose = new Button("Got It");
        btnClose.getStyleClass().add("btn-primary");
        btnClose.setOnAction(e -> stage.close());

        HBox footer = modalFooter(btnClose);
        root.getChildren().addAll(header, goldBar, scroll, footer);
        showStyledScene(stage, root, 540);
    }

    // 2. Clean Alert Modal (Info / Warning / Error)
    public static void showAlert(Alert.AlertType type, String title, String msg) {
        if (msg != null) {
            msg = msg.split("\\r?\\n")[0].replaceFirst("^ERROR:\\s*", "");
        }
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(title);
        stage.setResizable(false);

        String icon = type == Alert.AlertType.ERROR ? "icon_parts_dark.png"
                : type == Alert.AlertType.WARNING ? "icon_tickets_dark.png"
                : "icon_dashboard_dark.png";
        String badgeBg = type == Alert.AlertType.ERROR ? "#FEE2E2"
                : type == Alert.AlertType.WARNING ? "#FEF3C7"
                : "#E8EFF6";

        Label body = new Label(msg);
        body.setWrapText(true);
        body.setMinHeight(Region.USE_PREF_SIZE);
        body.setStyle("-fx-text-fill: #475569; -fx-font-size: 13px;");

        VBox content = new VBox(12, modalTitleRow(icon, badgeBg, title), body);
        content.setPadding(new Insets(22, 24, 20, 24));
        content.setStyle("-fx-background-color: #FFFFFF;");

        Button btnOk = new Button("OK");
        btnOk.getStyleClass().add("btn-primary");
        btnOk.setOnAction(e -> stage.close());

        VBox root = new VBox(content, modalFooter(btnOk));
        root.setStyle("-fx-background-color: #FFFFFF;");
        showStyledScene(stage, root, 410);
    }

    // 3. Clean Confirmation Modal (e.g., Delete Ticket)
    public static boolean showConfirm(String title, String msg) {
        final boolean[] confirmed = {false};
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(title);
        stage.setResizable(false);

        Label body = new Label(msg);
        body.setWrapText(true);
        body.setMinHeight(Region.USE_PREF_SIZE);
        body.setStyle("-fx-text-fill: #475569; -fx-font-size: 13px;");

        VBox content = new VBox(12, modalTitleRow("icon_tickets_dark.png", "#FEE2E2", title), body);
        content.setPadding(new Insets(22, 24, 20, 24));
        content.setStyle("-fx-background-color: #FFFFFF;");

        Button btnCancel = new Button("Cancel");
        btnCancel.getStyleClass().add("btn-secondary");
        btnCancel.setOnAction(e -> stage.close());

        Button btnYes = new Button("Delete");
        btnYes.getStyleClass().add("btn-danger");
        btnYes.setOnAction(e -> { confirmed[0] = true; stage.close(); });

        VBox root = new VBox(content, modalFooter(btnCancel, btnYes));
        root.setStyle("-fx-background-color: #FFFFFF;");
        showStyledScene(stage, root, 420);
        return confirmed[0];
    }

    // 4. Clean Input Modal (Used for Forgot Password)
    public static Optional<String> showInputDialog(String title, String subtitle, String prompt, boolean maskInput) {
        final String[] result = {null};
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(title);
        stage.setResizable(false);

        Label lbl = new Label(subtitle);
        lbl.setWrapText(true);
        lbl.setMinHeight(Region.USE_PREF_SIZE);
        lbl.setStyle("-fx-text-fill: #475569; -fx-font-size: 13px;");

        TextInputControl input = maskInput ? new PasswordField() : new TextField();
        input.setPromptText(prompt);
        input.getStyleClass().add("login-input");

        VBox content = new VBox(12, modalTitleRow("icon_customers_dark.png", "#E8EFF6", title), lbl, input);
        content.setPadding(new Insets(22, 24, 20, 24));
        content.setStyle("-fx-background-color: #FFFFFF;");

        Button btnCancel = new Button("Cancel");
        btnCancel.getStyleClass().add("btn-secondary");
        btnCancel.setOnAction(e -> stage.close());

        Button btnOk = new Button("Continue");
        btnOk.getStyleClass().add("btn-primary");
        btnOk.setOnAction(e -> { result[0] = input.getText(); stage.close(); });

        VBox root = new VBox(content, modalFooter(btnCancel, btnOk));
        root.setStyle("-fx-background-color: #FFFFFF;");
        showStyledScene(stage, root, 410);
        return Optional.ofNullable(result[0]);
    }

    private static HBox modalTitleRow(String iconName, String badgeColor, String titleText) {
        StackPane badge = new StackPane(loadIcon(iconName, 18, 18));
        badge.setPrefSize(36, 36);
        badge.setMinSize(36, 36);
        badge.setStyle("-fx-background-color: " + badgeColor + "; -fx-background-radius: 18;");

        Label title = new Label(titleText);
        title.setStyle("-fx-text-fill: #0A2E4A; -fx-font-size: 16px; -fx-font-weight: bold;");

        HBox row = new HBox(12, badge, title);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static HBox modalFooter(Button... buttons) {
        HBox footer = new HBox(10, buttons);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0 transparent transparent transparent; -fx-padding: 12 20;");
        return footer;
    }

    private static void showStyledScene(Stage stage, VBox root, double width) {
        Scene scene = new Scene(root);
        scene.getStylesheets().add(UserSession.class.getResource("blinks_theme.css").toExternalForm());
        stage.setScene(scene);
        stage.setWidth(width);
        stage.sizeToScene();
        stage.showAndWait();
    }

    private static VBox helpCard(String iconName, String heading, String body) {
        VBox card = new VBox(6);
        card.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 12; -fx-padding: 12 14; -fx-border-color: #DCE6F0; -fx-border-radius: 12;");

        Label titleLabel = new Label(heading);
        titleLabel.setStyle("-fx-text-fill: #0E4166; -fx-font-size: 13.5px; -fx-font-weight: bold;");

        HBox titleRow = new HBox(8, loadIcon(iconName, 18, 18), titleLabel);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label text = new Label(body);
        text.setWrapText(true);
        text.setMinHeight(Region.USE_PREF_SIZE);
        text.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px;");

        card.getChildren().addAll(titleRow, text);
        return card;
    }

    private static ImageView loadIcon(String fileName, double w, double h) {
        ImageView iv = new ImageView();
        iv.setFitWidth(w);
        iv.setFitHeight(h);
        iv.setPreserveRatio(true);
        java.net.URL url = UserSession.class.getResource(fileName);
        if (url != null) iv.setImage(new Image(url.toExternalForm()));
        return iv;
    }
}