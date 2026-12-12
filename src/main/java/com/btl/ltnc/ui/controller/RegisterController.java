package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Formatters;
import java.io.IOException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Man hinh dang ky. */
public class RegisterController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField emailField;
    @FXML
    private ComboBox<String> roleBox;
    @FXML
    private TextField balanceField;
    @FXML
    private Label messageLabel;

    @FXML
    public void initialize() {
        roleBox.setItems(FXCollections.observableArrayList("BIDDER", "SELLER"));
        roleBox.getSelectionModel().select("BIDDER");
        balanceField.setText("50000000");
    }

    @FXML
    private void handleRegister() {
        try {
            double balance = "BIDDER".equals(roleBox.getValue()) ? Formatters.number(balanceField.getText()) : 0;
            Session.getInstance().connect().register(usernameField.getText(), passwordField.getText(),
                    emailField.getText(), roleBox.getValue(), balance);
            messageLabel.setText("Dang ky thanh cong, hay quay lai dang nhap");
        } catch (NumberFormatException ex) {
            messageLabel.setText("So du phai la so");
        } catch (IOException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }

    @FXML
    private void handleBack() throws IOException {
        App.show("login", 480, 420);
    }
}
