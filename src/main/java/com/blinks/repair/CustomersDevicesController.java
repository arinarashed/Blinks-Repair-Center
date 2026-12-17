package com.blinks.repair;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.*;

public class CustomersDevicesController {

    // ===== Customers UI =====
    @FXML private TextField txtSearchCustomer;
    @FXML private TableView<Customer> tblCustomers;
    @FXML private TableColumn<Customer, Number> colCustId;
    @FXML private TableColumn<Customer, String> colCustFirst;
    @FXML private TableColumn<Customer, String> colCustLast;
    @FXML private TableColumn<Customer, String> colCustPhone;
    @FXML private TableColumn<Customer, String> colCustEmail;

    @FXML private TextField txtCustFirstName;
    @FXML private TextField txtCustLastName;
    @FXML private TextField txtCustPhone;
    @FXML private TextField txtCustEmail;

    // ===== Devices UI =====
    @FXML private Label lblSelectedCustomer;
    @FXML private TableView<Device> tblDevices;
    @FXML private TableColumn<Device, String> colDevSerial;
    @FXML private TableColumn<Device, String> colDevType;
    @FXML private TableColumn<Device, String> colDevBrand;
    @FXML private TableColumn<Device, String> colDevModel;

    @FXML private TextField txtSerialNumber;
    @FXML private ComboBox<String> cmbDeviceType;
    @FXML private TextField txtBrand;
    @FXML private TextField txtModel;

    private final ObservableList<Customer> customersList = FXCollections.observableArrayList();
    private final ObservableList<Device> devicesList = FXCollections.observableArrayList();

    private Customer selectedCustomer = null;
    private Device selectedDevice = null;

    @FXML
    public void initialize() {
        // ربط أعمدة جدول الزبائن
        colCustId.setCellValueFactory(data -> data.getValue().idProperty());
        colCustFirst.setCellValueFactory(data -> data.getValue().firstNameProperty());
        colCustLast.setCellValueFactory(data -> data.getValue().lastNameProperty());
        colCustPhone.setCellValueFactory(data -> data.getValue().phoneProperty());
        colCustEmail.setCellValueFactory(data -> data.getValue().emailProperty());
        tblCustomers.setItems(customersList);

        // ربط أعمدة جدول الأجهزة
        colDevSerial.setCellValueFactory(data -> data.getValue().serialNumberProperty());
        colDevType.setCellValueFactory(data -> data.getValue().deviceTypeProperty());
        colDevBrand.setCellValueFactory(data -> data.getValue().brandProperty());
        colDevModel.setCellValueFactory(data -> data.getValue().modelProperty());
        tblDevices.setItems(devicesList);

        // تعبئة أنواع الأجهزة
        cmbDeviceType.setItems(FXCollections.observableArrayList(
                "Smartphone", "Laptop", "Tablet", "Desktop", "Console"
        ));


        // تحميل الزبائن عند فتح الصفحة
        loadCustomers("");

        // البحث المباشر عند الكتابة في خانة البحث
        txtSearchCustomer.textProperty().addListener((obs, oldVal, newVal) -> {
            loadCustomers(newVal == null ? "" : newVal.trim());
        });

        // عند اختيار زبون من الجدول
        tblCustomers.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            selectedCustomer = newSel;
            if (newSel != null) {
                txtCustFirstName.setText(newSel.getFirstName());
                txtCustLastName.setText(newSel.getLastName());
                txtCustPhone.setText(newSel.getPhone());
                txtCustEmail.setText(newSel.getEmail());
                lblSelectedCustomer.setText("Devices for: " + newSel.getFirstName() + " " + newSel.getLastName());
                loadDevicesForCustomer(newSel.getId());
            } else {
                lblSelectedCustomer.setText("Devices for Selected Customer");
                devicesList.clear();
            }
            clearDeviceFields();
        });

        // عند اختيار جهاز من الجدول
        tblDevices.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            selectedDevice = newSel;
            if (newSel != null) {
                txtSerialNumber.setText(newSel.getSerialNumber());
                cmbDeviceType.setValue(newSel.getDeviceType());
                txtBrand.setText(newSel.getBrand());
                txtModel.setText(newSel.getModel());
            }
        });
        if ("Supervisor".equalsIgnoreCase(UserSession.role)) {
            UserSession.hideButtons(tblCustomers, "Delete");
        } else if ("Technician".equalsIgnoreCase(UserSession.role)) {
            UserSession.hideButtons(tblCustomers, "Update", "Delete");
        }

    }

    // ==================== CUSTOMERS LOGIC ====================
    private void loadCustomers(String search) {
        customersList.clear();
        String sql = "SELECT customer_id, first_name, last_name, phone, email " +
                "FROM customer " +
                "WHERE LOWER(first_name) LIKE ? OR LOWER(last_name) LIKE ? OR LOWER(phone) LIKE ? " +
                "ORDER BY customer_id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String pattern = "%" + search.toLowerCase() + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                customersList.add(new Customer(
                        rs.getInt("customer_id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("phone"),
                        rs.getString("email")
                ));
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load customers:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleAddCustomer() {
        String first = txtCustFirstName.getText().trim();
        String last = txtCustLastName.getText().trim();
        String phone = txtCustPhone.getText().trim();
        String email = txtCustEmail.getText().trim();

        if (first.isEmpty() || last.isEmpty() || phone.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "First Name, Last Name, and Phone are required.");
            return;
        }

        String sql = "INSERT INTO customer (first_name, last_name, phone, email) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, first);
            ps.setString(2, last);
            ps.setString(3, phone);
            ps.setString(4, email.isEmpty() ? null : email);
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Customer added successfully!");
            handleClearCustomer();
            loadCustomers(txtSearchCustomer.getText().trim());
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to add customer:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleUpdateCustomer() {
        if ("Technician".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins and Supervisors can edit records.");
            return;
        }

        if (selectedCustomer == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a customer to update.");
            return;
        }
        String first = txtCustFirstName.getText().trim();
        String last = txtCustLastName.getText().trim();
        String phone = txtCustPhone.getText().trim();
        String email = txtCustEmail.getText().trim();

        if (first.isEmpty() || last.isEmpty() || phone.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "First Name, Last Name, and Phone are required.");
            return;
        }

        String sql = "UPDATE customer SET first_name = ?, last_name = ?, phone = ?, email = ? WHERE customer_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, first);
            ps.setString(2, last);
            ps.setString(3, phone);
            ps.setString(4, email.isEmpty() ? null : email);
            ps.setInt(5, selectedCustomer.getId());
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Customer updated successfully!");
            loadCustomers(txtSearchCustomer.getText().trim());
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to update customer:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleDeleteCustomer() {
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins can delete customers or devices.");
            return;
        }

        if (selectedCustomer == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a customer to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete customer " + selectedCustomer.getFirstName() + " " + selectedCustomer.getLastName() + "?",
                ButtonType.YES, ButtonType.NO);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        String sql = "DELETE FROM customer WHERE customer_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, selectedCustomer.getId());
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Customer deleted successfully!");
            handleClearCustomer();
            loadCustomers(txtSearchCustomer.getText().trim());
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Cannot delete customer (may have linked devices/tickets):\n" + e.getMessage());
        }
    }

    @FXML
    private void handleClearCustomer() {
        txtCustFirstName.clear();
        txtCustLastName.clear();
        txtCustPhone.clear();
        txtCustEmail.clear();
        tblCustomers.getSelectionModel().clearSelection();
        selectedCustomer = null;
        lblSelectedCustomer.setText("Devices for Selected Customer");
        devicesList.clear();
        clearDeviceFields();
    }

    // ==================== DEVICES LOGIC ====================
    private void loadDevicesForCustomer(int customerId) {
        devicesList.clear();
        String sql = "SELECT serial_number, device_type, brand, model, customer_id " +
                "FROM device WHERE customer_id = ? ORDER BY serial_number";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                devicesList.add(new Device(
                        rs.getString("serial_number"),
                        rs.getString("device_type"),
                        rs.getString("brand"),
                        rs.getString("model"),
                        rs.getInt("customer_id")
                ));
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load devices:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleAddDevice() {
        if (selectedCustomer == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a customer first.");
            return;
        }
        String serial = txtSerialNumber.getText().trim();
        String type = cmbDeviceType.getValue();
        String brand = txtBrand.getText().trim();
        String model = txtModel.getText().trim();

        if (serial.isEmpty() || type == null || brand.isEmpty() || model.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "All device fields are required.");
            return;
        }

        String sql = "INSERT INTO device (serial_number, device_type, brand, model, customer_id) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, serial);
            ps.setString(2, type);
            ps.setString(3, brand);
            ps.setString(4, model);
            ps.setInt(5, selectedCustomer.getId());
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Device added successfully!");
            clearDeviceFields();
            loadDevicesForCustomer(selectedCustomer.getId());
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to add device:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleUpdateDevice() {
        if ("Technician".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins and Supervisors can edit records.");
            return;
        }

        if (selectedDevice == null || selectedCustomer == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a device to update.");
            return;
        }
        String newSerial = txtSerialNumber.getText().trim();
        String type = cmbDeviceType.getValue();
        String brand = txtBrand.getText().trim();
        String model = txtModel.getText().trim();

        if (newSerial.isEmpty() || type == null || brand.isEmpty() || model.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "All device fields are required.");
            return;
        }

        String sql = "UPDATE device SET serial_number = ?, device_type = ?, brand = ?, model = ? WHERE serial_number = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newSerial);
            ps.setString(2, type);
            ps.setString(3, brand);
            ps.setString(4, model);
            ps.setString(5, selectedDevice.getSerialNumber());
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Device updated successfully!");
            clearDeviceFields();
            loadDevicesForCustomer(selectedCustomer.getId());
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to update device:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleDeleteDevice() {
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins can delete customers or devices.");
            return;
        }

        if (selectedDevice == null || selectedCustomer == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a device to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete device " + selectedDevice.getSerialNumber() + "?",
                ButtonType.YES, ButtonType.NO);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        String sql = "DELETE FROM device WHERE serial_number = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, selectedDevice.getSerialNumber());
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Device deleted successfully!");
            clearDeviceFields();
            loadDevicesForCustomer(selectedCustomer.getId());
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Cannot delete device (may have linked tickets):\n" + e.getMessage());
        }
    }

    private void clearDeviceFields() {
        txtSerialNumber.clear();
        cmbDeviceType.setValue(null);
        txtBrand.clear();
        txtModel.clear();
        tblDevices.getSelectionModel().clearSelection();
        selectedDevice = null;
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // ==================== MODEL CLASSES ====================
    public static class Customer {
        private final SimpleIntegerProperty id;
        private final SimpleStringProperty firstName;
        private final SimpleStringProperty lastName;
        private final SimpleStringProperty phone;
        private final SimpleStringProperty email;

        public Customer(int id, String firstName, String lastName, String phone, String email) {
            this.id = new SimpleIntegerProperty(id);
            this.firstName = new SimpleStringProperty(firstName);
            this.lastName = new SimpleStringProperty(lastName);
            this.phone = new SimpleStringProperty(phone);
            this.email = new SimpleStringProperty(email == null ? "" : email);
        }

        public int getId() { return id.get(); }
        public SimpleIntegerProperty idProperty() { return id; }
        public String getFirstName() { return firstName.get(); }
        public SimpleStringProperty firstNameProperty() { return firstName; }
        public String getLastName() { return lastName.get(); }
        public SimpleStringProperty lastNameProperty() { return lastName; }
        public String getPhone() { return phone.get(); }
        public SimpleStringProperty phoneProperty() { return phone; }
        public String getEmail() { return email.get(); }
        public SimpleStringProperty emailProperty() { return email; }
    }

    public static class Device {
        private final SimpleStringProperty serialNumber;
        private final SimpleStringProperty deviceType;
        private final SimpleStringProperty brand;
        private final SimpleStringProperty model;
        private final SimpleIntegerProperty customerId;

        public Device(String serialNumber, String deviceType, String brand, String model, int customerId) {
            this.serialNumber = new SimpleStringProperty(serialNumber);
            this.deviceType = new SimpleStringProperty(deviceType);
            this.brand = new SimpleStringProperty(brand);
            this.model = new SimpleStringProperty(model);
            this.customerId = new SimpleIntegerProperty(customerId);
        }

        public String getSerialNumber() { return serialNumber.get(); }
        public SimpleStringProperty serialNumberProperty() { return serialNumber; }
        public String getDeviceType() { return deviceType.get(); }
        public SimpleStringProperty deviceTypeProperty() { return deviceType; }
        public String getBrand() { return brand.get(); }
        public SimpleStringProperty brandProperty() { return brand; }
        public String getModel() { return model.get(); }
        public SimpleStringProperty modelProperty() { return model; }
        public int getCustomerId() { return customerId.get(); }
    }
}