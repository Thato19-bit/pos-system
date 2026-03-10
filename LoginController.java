package com.example.pos;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ResourceBundle;

public class LoginController implements Initializable {

    @FXML private TextField     usernameField;
    @FXML private PasswordField passwordField;
    @FXML private ImageView     logoImageView;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        try {
            URL logoUrl = getClass().getResource("sthando-logo.png");
            if (logoUrl != null) {
                logoImageView.setImage(new Image(logoUrl.toExternalForm()));
            }
        } catch (Exception e) {
            System.err.println("Logo not found: " + e.getMessage());
        }
    }

    @FXML
    private void handleLogin() {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            showError("Empty Fields",
                    "Please enter your username and password.");
            return;
        }
        try {
            Connection conn = DatabaseConnection.getConnection();

            if (conn == null) {
                showError("Database Error",
                        "Cannot connect to database.\n" +
                                "Make sure MySQL is running on port 3306.");
                return;
            }

            PreparedStatement stmt = conn.prepareStatement(
                    "SELECT full_name FROM users " +
                            "WHERE username = ? AND password = ?");
            stmt.setString(1, user);
            stmt.setString(2, pass);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {

                String fullName = rs.getString("full_name");
                rs.close();
                stmt.close();
                conn.close();

                System.out.println("✅ Login success: " + fullName);


                URL fxmlUrl = getClass().getResource("hello-view.fxml");
                if (fxmlUrl == null) {
                    showError("File Error",
                            "hello-view.fxml not found in resources.");
                    return;
                }

                FXMLLoader loader = new FXMLLoader(fxmlUrl);
                Parent root = loader.load();
                Stage stage = (Stage) usernameField.getScene().getWindow();
                stage.setTitle("Sthando Restaurant — POS  |  " + fullName);
                stage.setResizable(true);
                stage.setScene(new Scene(root, 1150, 760));
                stage.centerOnScreen();
                stage.show();

            } else {
                // ❌ wrong credentials
                rs.close();
                stmt.close();
                conn.close();

                showError("Login Failed",
                        "Wrong username or password.\nPlease try again.");
                passwordField.clear();
                usernameField.requestFocus();
            }

        } catch (Exception e) {

            showError("Login Error", e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void goToRegister() {
        try {
            URL fxmlUrl = getClass().getResource("RegisterView.fxml");
            if (fxmlUrl == null) {
                showError("File Error", "RegisterView.fxml not found.");
                return;
            }
            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setTitle("Sthando Restaurant — Register");
            stage.setScene(new Scene(loader.load(), 480, 620));
            stage.setResizable(false);
            stage.centerOnScreen();
        } catch (Exception e) {
            showError("Error", e.getMessage());
            e.printStackTrace();
        }
    }

    private void showError(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setResizable(true);
        alert.getDialogPane().setMinWidth(420);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}