package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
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
        roleBox.setConverter(Formatters.labels(Formatters::role));
        roleBox.getSelectionModel().select("BIDDER");
        balanceField.setText("50.000.000");
        roleBox.valueProperty().addListener((obs, old, role) -> {
            boolean bidder = "BIDDER".equals(role);
            balanceField.setVisible(bidder);
            balanceField.setManaged(bidder);
        });
    }

    @FXML
    private void handleRegister() {
        double balance;
        try {
            balance = "BIDDER".equals(roleBox.getValue()) ? Formatters.number(balanceField.getText()) : 0;
        } catch (NumberFormatException ex) {
            messageLabel.setText("Số dư phải là số hợp lệ");
            return;
        }
        String username = usernameField.getText();
        String password = passwordField.getText();
        String email = emailField.getText();
        String role = roleBox.getValue();
        messageLabel.setText("Đang xử lý...");
        Async.run(() -> Session.getInstance().connect().register(username, password, email, role, balance),
                user -> messageLabel.setText("Đăng ký thành công, hãy quay lại để đăng nhập"),
                messageLabel::setText);
    }

    @FXML
    private void handleBack() throws IOException {
        App.show("login", 480, 420);
    }
}
