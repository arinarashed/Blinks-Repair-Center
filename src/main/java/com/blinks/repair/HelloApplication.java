package com.blinks.repair;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("LoginView_Blinks.fxml"));
        Scene scene = new Scene(loader.load(), 840, 500);
        scene.getStylesheets().add(getClass().getResource("blinks_theme.css").toExternalForm());
        stage.setTitle("Blinks Technology — Repair Center Login");
        stage.setResizable(false);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}