module com.blinks.repair {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.prefs;
    requires java.desktop;
    requires jasperreports;


    opens com.blinks.repair to javafx.fxml;
    exports com.blinks.repair;
}