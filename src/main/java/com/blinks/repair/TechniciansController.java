package com.blinks.repair;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.*;
import java.util.HashSet;
import java.util.Set;

public class TechniciansController {

    @FXML private TextField txtSearchTech;
    @FXML private ComboBox<String> cmbFilterSpec;

    @FXML private TableView<Technician> tblTechnicians;
    @FXML private TableColumn<Technician, Number> colTechId;
    @FXML private TableColumn<Technician, String> colTechName;
    @FXML private TableColumn<Technician, String> colTechSpec;
    @FXML private TableColumn<Technician, String> colTechPhone;
    @FXML private TableColumn<Technician, Number> colTechSalary;
    @FXML private TableColumn<Technician, String> colTechSupervisor;

    @FXML private TextField txtTechFirstName;
    @FXML private TextField txtTechLastName;
    @FXML private TextField txtTechPhone;
    @FXML private TextField txtTechAddress;
    @FXML private TextField txtTechSalary;
    @FXML private ComboBox<String> cmbTechSpecialization;
    @FXML private ComboBox<SupervisorOption> cmbSupervisor;

    private final ObservableList<Technician> techList = FXCollections.observableArrayList();
    private final ObservableList<SupervisorOption> supervisorOptions = FXCollections.observableArrayList();
    private Technician selectedTech = null;

    @FXML
    public void initialize() {
        colTechId.setCellValueFactory(data -> data.getValue().idProperty());
        colTechName.setCellValueFactory(data -> data.getValue().fullNameProperty());
        colTechSpec.setCellValueFactory(data -> data.getValue().specializationProperty());
        colTechPhone.setCellValueFactory(data -> data.getValue().phoneProperty());
        colTechSalary.setCellValueFactory(data -> data.getValue().salaryProperty());
        colTechSupervisor.setCellValueFactory(data -> data.getValue().supervisorNameProperty());
        tblTechnicians.setItems(techList);

        boolean isAdmin = "Admin".equalsIgnoreCase(UserSession.role);
        colTechSalary.setVisible(isAdmin);
        txtTechSalary.setDisable(!isAdmin);
        txtTechFirstName.setDisable(!isAdmin);
        txtTechLastName.setDisable(!isAdmin);
        txtTechPhone.setDisable(!isAdmin);
        txtTechAddress.setDisable(!isAdmin);
        cmbTechSpecialization.setDisable(!isAdmin);
        cmbSupervisor.setDisable(!isAdmin);

        loadSpecializations();
        loadTechnicians();
        loadSupervisorDropdown(null);

        txtSearchTech.textProperty().addListener((obs, oldVal, newVal) -> loadTechnicians());
        cmbFilterSpec.valueProperty().addListener((obs, oldVal, newVal) -> loadTechnicians());

        tblTechnicians.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            selectedTech = newSel;
            if (newSel != null) {
                txtTechFirstName.setText(newSel.getFirstName());
                txtTechLastName.setText(newSel.getLastName());
                txtTechPhone.setText(newSel.getPhone());
                txtTechAddress.setText(newSel.getAddress());
                txtTechSalary.setText(String.valueOf(newSel.getSalary()));
                cmbTechSpecialization.setValue(newSel.getSpecialization());

                loadSupervisorDropdown(newSel.getId());
                selectSupervisorInDropdown(newSel.getSupervisorId());
            } else {
                loadSupervisorDropdown(null);
            }
        });
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            UserSession.hideButtons(tblTechnicians, "Add", "Update", "Delete");
        }

    }

    private void loadSpecializations() {
        String currentFilter = cmbFilterSpec.getValue();
        Set<String> specs = new HashSet<>();
        specs.add("Smartphones");
        specs.add("Laptops");
        specs.add("Tablets");
        specs.add("Consoles");
        specs.add("Motherboards");

        String sql = "SELECT DISTINCT specialization FROM technician WHERE specialization IS NOT NULL AND specialization <> ''";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                specs.add(rs.getString("specialization"));
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load specializations:\n" + e.getMessage());
        }

        ObservableList<String> filterItems = FXCollections.observableArrayList();
        filterItems.add("All Specializations");
        filterItems.addAll(specs);
        cmbFilterSpec.setItems(filterItems);
        cmbFilterSpec.setValue(currentFilter != null && filterItems.contains(currentFilter) ? currentFilter : "All Specializations");

        cmbTechSpecialization.setItems(FXCollections.observableArrayList(specs));
    }

    private void loadTechnicians() {
        techList.clear();
        String search = txtSearchTech.getText() == null ? "" : txtSearchTech.getText().trim().toLowerCase();
        String specFilter = cmbFilterSpec.getValue();
        boolean hasSpecFilter = specFilter != null && !specFilter.equals("All Specializations");
        boolean isSupervisor = "Supervisor".equalsIgnoreCase(UserSession.role) && UserSession.employeeId != null;

        String sql = "SELECT t.employee_id, t.first_name, t.last_name, t.phone, t.address, t.salary, t.specialization, t.supervisor_id, " +
                "CONCAT(s.first_name, ' ', s.last_name) AS supervisor_name " +
                "FROM technician t " +
                "LEFT JOIN technician s ON t.supervisor_id = s.employee_id " +
                "WHERE (LOWER(t.first_name) LIKE ? OR LOWER(t.last_name) LIKE ? OR LOWER(t.phone) LIKE ? OR LOWER(t.specialization) LIKE ?)" +
                (hasSpecFilter ? " AND t.specialization = ?" : "") +
                (isSupervisor ? " AND (t.employee_id = ? OR t.supervisor_id = ?)" : "") +
                " ORDER BY t.employee_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String pattern = "%" + search + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setString(4, pattern);
            if (hasSpecFilter) {
                ps.setString(5, specFilter);
            }
            if (isSupervisor) {
                int idx = hasSpecFilter ? 6 : 5;
                ps.setInt(idx, UserSession.employeeId);
                ps.setInt(idx + 1, UserSession.employeeId);
            }

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int supIdObj = rs.getInt("supervisor_id");
                Integer supervisorId = rs.wasNull() ? null : supIdObj;
                String supervisorName = supervisorId == null ? "None (Senior)" : rs.getString("supervisor_name");

                techList.add(new Technician(
                        rs.getInt("employee_id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("phone"),
                        rs.getString("address"),
                        rs.getDouble("salary"),
                        rs.getString("specialization"),
                        supervisorId,
                        supervisorName
                ));
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load technicians:\n" + e.getMessage());
        }
    }

    private void loadSupervisorDropdown(Integer excludeTechId) {
        supervisorOptions.clear();
        supervisorOptions.add(new SupervisorOption(null, "None (Senior)"));

        String sql = "SELECT employee_id, first_name, last_name FROM technician ORDER BY first_name, last_name";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("employee_id");
                if (excludeTechId != null && id == excludeTechId) {
                    continue;
                }
                String name = rs.getString("first_name") + " " + rs.getString("last_name");
                supervisorOptions.add(new SupervisorOption(id, name));
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load supervisors:\n" + e.getMessage());
        }

        cmbSupervisor.setItems(supervisorOptions);
        cmbSupervisor.setValue(supervisorOptions.get(0));
    }

    private void selectSupervisorInDropdown(Integer supervisorId) {
        for (SupervisorOption opt : supervisorOptions) {
            if ((supervisorId == null && opt.getId() == null) ||
                    (supervisorId != null && supervisorId.equals(opt.getId()))) {
                cmbSupervisor.setValue(opt);
                return;
            }
        }
        cmbSupervisor.setValue(supervisorOptions.get(0));
    }

    @FXML
    private void handleAddTechnician() {
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins can modify technicians.");
            return;
        }
        String first = txtTechFirstName.getText().trim();
        String last = txtTechLastName.getText().trim();
        String phone = txtTechPhone.getText().trim();
        String address = txtTechAddress.getText().trim();
        Double salary = parseSalary(txtTechSalary.getText().trim());
        String spec = cmbTechSpecialization.getEditor().getText().trim();
        if (spec.isEmpty() && cmbTechSpecialization.getValue() != null) {
            spec = cmbTechSpecialization.getValue().trim();
        }
        SupervisorOption supOpt = cmbSupervisor.getValue();
        Integer supervisorId = (supOpt == null) ? null : supOpt.getId();

        if (first.isEmpty() || last.isEmpty() || phone.isEmpty() || spec.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "First Name, Last Name, Phone, and Specialization are required.");
            return;
        }
        if (salary == null) {
            showAlert(Alert.AlertType.WARNING, "Invalid Salary", "Monthly salary must be a positive number greater than 0.");
            return;
        }


        String sql = "INSERT INTO technician (first_name, last_name, phone, address, salary, specialization, supervisor_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, first);
            ps.setString(2, last);
            ps.setString(3, phone);
            ps.setString(4, address.isEmpty() ? null : address);
            ps.setDouble(5, salary);
            ps.setString(6, spec);
            if (supervisorId == null) {
                ps.setNull(7, Types.INTEGER);
            } else {
                ps.setInt(7, supervisorId);
            }
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Technician added successfully!");
            clearFields();
            loadSpecializations();
            loadTechnicians();
            loadSupervisorDropdown(null);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to add technician:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleUpdateTechnician() {
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins can modify technicians.");
            return;
        }
        if (selectedTech == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a technician to update.");
            return;
        }

        String first = txtTechFirstName.getText().trim();
        String last = txtTechLastName.getText().trim();
        String phone = txtTechPhone.getText().trim();
        String address = txtTechAddress.getText().trim();
        Double salary = parseSalary(txtTechSalary.getText().trim());
        String spec = cmbTechSpecialization.getEditor().getText().trim();
        if (spec.isEmpty() && cmbTechSpecialization.getValue() != null) {
            spec = cmbTechSpecialization.getValue().trim();
        }
        SupervisorOption supOpt = cmbSupervisor.getValue();
        Integer supervisorId = (supOpt == null) ? null : supOpt.getId();

        if (supervisorId != null && supervisorId == selectedTech.getId()) {
            showAlert(Alert.AlertType.WARNING, "Invalid Supervisor", "A technician cannot be their own supervisor.");
            return;
        }

        if (first.isEmpty() || last.isEmpty() || phone.isEmpty() || spec.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation", "First Name, Last Name, Phone, and Specialization are required.");
            return;
        }
        if (salary == null) {
            showAlert(Alert.AlertType.WARNING, "Invalid Salary", "Monthly salary must be a positive number greater than 0.");
            return;
        }


        String sql = "UPDATE technician SET first_name = ?, last_name = ?, phone = ?, address = ?, salary = ?, specialization = ?, supervisor_id = ? " +
                "WHERE employee_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, first);
            ps.setString(2, last);
            ps.setString(3, phone);
            ps.setString(4, address.isEmpty() ? null : address);
            ps.setDouble(5, salary);
            ps.setString(6, spec);
            if (supervisorId == null) {
                ps.setNull(7, Types.INTEGER);
            } else {
                ps.setInt(7, supervisorId);
            }
            ps.setInt(8, selectedTech.getId());
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Technician updated successfully!");
            clearFields();
            loadSpecializations();
            loadTechnicians();
            loadSupervisorDropdown(null);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to update technician:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleDeleteTechnician() {
        if (!"Admin".equalsIgnoreCase(UserSession.role)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "Only Admins can modify technicians.");
            return;
        }
        if (selectedTech == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", "Please select a technician to delete.");
            return;
        }

        if (!UserSession.showConfirm("Delete Technician", "Delete technician " + selectedTech.getFullName() + "?")) return;

        String sql = "DELETE FROM technician WHERE employee_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, selectedTech.getId());
            ps.executeUpdate();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Technician deleted successfully!");
            clearFields();
            loadSpecializations();
            loadTechnicians();
            loadSupervisorDropdown(null);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Cannot delete technician (may supervise others or have linked tickets):\n" + e.getMessage());
        }
    }

    private Double parseSalary(String text) {
        try {
            double val = Double.parseDouble(text);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void clearFields() {
        txtTechFirstName.clear();
        txtTechLastName.clear();
        txtTechPhone.clear();
        txtTechAddress.clear();
        txtTechSalary.clear();
        cmbTechSpecialization.setValue(null);
        cmbTechSpecialization.getEditor().clear();
        if (!supervisorOptions.isEmpty()) {
            cmbSupervisor.setValue(supervisorOptions.get(0));
        }
        tblTechnicians.getSelectionModel().clearSelection();
        selectedTech = null;
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        UserSession.showAlert(type, title, content);
    }

    // ==================== MODEL CLASSES ====================
    public static class SupervisorOption {
        private final Integer id;
        private final String name;

        public SupervisorOption(Integer id, String name) {
            this.id = id;
            this.name = name;
        }

        public Integer getId() { return id; }

        @Override
        public String toString() { return name; }
    }

    public static class Technician {
        private final SimpleIntegerProperty id;
        private final SimpleStringProperty firstName;
        private final SimpleStringProperty lastName;
        private final SimpleStringProperty fullName;
        private final SimpleStringProperty phone;
        private final SimpleStringProperty address;
        private final SimpleDoubleProperty salary;
        private final SimpleStringProperty specialization;
        private final SimpleObjectProperty<Integer> supervisorId;
        private final SimpleStringProperty supervisorName;

        public Technician(int id, String firstName, String lastName, String phone, String address,
                          double salary, String specialization, Integer supervisorId, String supervisorName) {
            this.id = new SimpleIntegerProperty(id);
            this.firstName = new SimpleStringProperty(firstName);
            this.lastName = new SimpleStringProperty(lastName);
            this.fullName = new SimpleStringProperty(firstName + " " + lastName);
            this.phone = new SimpleStringProperty(phone);
            this.address = new SimpleStringProperty(address == null ? "" : address);
            this.salary = new SimpleDoubleProperty(salary);
            this.specialization = new SimpleStringProperty(specialization == null ? "" : specialization);
            this.supervisorId = new SimpleObjectProperty<>(supervisorId);
            this.supervisorName = new SimpleStringProperty(supervisorName);
        }

        public int getId() { return id.get(); }
        public SimpleIntegerProperty idProperty() { return id; }
        public String getFirstName() { return firstName.get(); }
        public String getLastName() { return lastName.get(); }
        public String getFullName() { return fullName.get(); }
        public SimpleStringProperty fullNameProperty() { return fullName; }
        public String getPhone() { return phone.get(); }
        public SimpleStringProperty phoneProperty() { return phone; }
        public String getAddress() { return address.get(); }
        public double getSalary() { return salary.get(); }
        public SimpleDoubleProperty salaryProperty() { return salary; }
        public String getSpecialization() { return specialization.get(); }
        public SimpleStringProperty specializationProperty() { return specialization; }
        public Integer getSupervisorId() { return supervisorId.get(); }
        public SimpleStringProperty supervisorNameProperty() { return supervisorName; }
    }
}
