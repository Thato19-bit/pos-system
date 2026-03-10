package com.example.pos;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ResourceBundle;

public class RegisterController implements Initializable {

    @FXML private TextField     fullNameField;
    @FXML private TextField     regUsernameField;
    @FXML private PasswordField regPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label         statusLabel;

    @Override
    public void initialize(URL location, ResourceBundle resources) {}

    @FXML
    private void handleRegister() {
        String fullName = fullNameField.getText().trim();
        String username = regUsernameField.getText().trim();
        String password = regPasswordField.getText().trim();
        String confirm  = confirmPasswordField.getText().trim();

        if (fullName.isEmpty() || username.isEmpty()
                || password.isEmpty() || confirm.isEmpty()) {
            setStatus("❌ Please fill in all fields.", "#E74C3C");
            return;
        }
        if (username.length() < 3) {
            setStatus("❌ Username must be at least 3 characters.", "#E74C3C");
            return;
        }
        if (password.length() < 4) {
            setStatus("❌ Password must be at least 4 characters.", "#E74C3C");
            return;
        }
        if (!password.equals(confirm)) {
            setStatus("❌ Passwords do not match.", "#E74C3C");
            confirmPasswordField.clear();
            return;
        }

        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) {
                setStatus("❌ Cannot connect to database.", "#E74C3C");
                return;
            }

            // Check duplicate username
            PreparedStatement check = conn.prepareStatement(
                    "SELECT id FROM users WHERE username = ?");
            check.setString(1, username);
            ResultSet rs = check.executeQuery();
            if (rs.next()) {
                setStatus("❌ Username already exists. Choose another.", "#E74C3C");
                conn.close();
                return;
            }

            // Save new user to database
            PreparedStatement insert = conn.prepareStatement(
                    "INSERT INTO users (full_name, username, password) VALUES (?, ?, ?)");
            insert.setString(1, fullName);
            insert.setString(2, username);
            insert.setString(3, password);
            insert.executeUpdate();
            conn.close();

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Registration Successful");
            alert.setHeaderText(null);
            alert.setContentText(
                    "✅ Account created for " + fullName + "!\n" +
                            "You can now log in with: " + username);
            alert.showAndWait();
            goToLogin();

        } catch (Exception e) {
            setStatus("❌ Error: " + e.getMessage(), "#E74C3C");
        }
    }

    @FXML
    private void goToLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("LoginView.fxml"));
            Scene scene = new Scene(loader.load(), 860, 580);
            Stage stage = (Stage) fullNameField.getScene().getWindow();
            stage.setTitle("Sthando Restaurant — Login");
            stage.setResizable(false);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setStatus(String message, String color) {
        statusLabel.setText(message);
        statusLabel.setStyle(
                "-fx-font-size: 11px; -fx-text-fill: " + color + ";");
    }
}