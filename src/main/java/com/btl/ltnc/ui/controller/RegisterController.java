package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Formatters;
import com.btl.ltnc.ui.Notice;
import java.io.IOException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/** Controller xu ly man hinh dang ky tai khoan. */
public class RegisterController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private TextField emailField;
    @FXML
    private ComboBox<String> roleBox;
    @FXML
    private TextField balanceField;
    @FXML
    private Label messageLabel;
    @FXML
    private Label roleHint;
    @FXML
    private VBox balanceBox;
    @FXML
    private Button createButton;
    @FXML
    private Button backButton;
    private boolean busy;

    private void setBusy(boolean value) {
        busy = value;
        usernameField.setDisable(value);
        passwordField.setDisable(value);
        confirmPasswordField.setDisable(value);
        emailField.setDisable(value);
        roleBox.setDisable(value);
        balanceField.setDisable(value);
        createButton.setDisable(value);
        backButton.setDisable(value);
    }

    @FXML
    public void initialize() {
        roleBox.setItems(FXCollections.observableArrayList("BIDDER", "SELLER"));
        roleBox.setConverter(Formatters.labels(Formatters::role));
        balanceField.setText("50.000.000");
        roleBox.valueProperty().addListener((obs, old, role) -> showRole(role));
        roleBox.getSelectionModel().select("BIDDER");
        showRole("BIDDER");
    }

    private void showRole(String role) {
        boolean bidder = "BIDDER".equals(role);
        balanceBox.setVisible(bidder);
        balanceBox.setManaged(bidder);
        roleHint.setText(bidder ? "Người mua: tham gia đặt giá các phiên đấu giá."
                : "Người bán: đăng sản phẩm và quản lý phiên đấu giá của mình.");
    }

    @FXML
    private void handleRegister() {
        if (busy) {
            return;
        }
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        String confirmPassword = confirmPasswordField.getText() == null ? "" : confirmPasswordField.getText();
        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        String role = roleBox.getValue();

        if (username.length() < 3) {
            Notice.error(messageLabel, "Tên đăng nhập phải có ít nhất 3 ký tự.");
            usernameField.requestFocus();
            return;
        }
        if (password.length() < 4) {
            Notice.error(messageLabel, "Mật khẩu phải có tối thiểu 4 ký tự.");
            passwordField.requestFocus();
            return;
        }
        if (!password.equals(confirmPassword)) {
            Notice.error(messageLabel, "Mật khẩu xác nhận không khớp.");
            confirmPasswordField.requestFocus();
            return;
        }
        if (email.isEmpty() || !email.contains("@") || email.startsWith("@") || email.endsWith("@")) {
            Notice.error(messageLabel, "Vui lòng nhập địa chỉ email hợp lệ.");
            emailField.requestFocus();
            return;
        }

        double balance = 0;
        if ("BIDDER".equals(role)) {
            try {
                balance = Formatters.number(balanceField.getText());
            } catch (NumberFormatException ex) {
                Notice.error(messageLabel, "Số dư phải là số nguyên, ví dụ 50.000.000");
                balanceField.requestFocus();
                return;
            }
            if (balance < 0) {
                Notice.error(messageLabel, "Số dư ban đầu không được âm.");
                balanceField.requestFocus();
                return;
            }
        }

        setBusy(true);
        Notice.info(messageLabel, "Đang xử lý…");
        final double finalBalance = balance;
        Async.run(() -> Session.getInstance().connect().register(username, password, email, role, finalBalance),
                user -> {
                    setBusy(false);
                    Notice.success(messageLabel, "Đăng ký thành công, hãy quay lại để đăng nhập");
                }, error -> {
                    setBusy(false);
                    Notice.error(messageLabel, error);
                });
    }

    @FXML
    private void handleBack() throws IOException {
        if (busy) {
            return;
        }
        App.showLogin();
    }
}
