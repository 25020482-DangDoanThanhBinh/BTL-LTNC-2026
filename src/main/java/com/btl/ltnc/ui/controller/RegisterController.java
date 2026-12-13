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
    private Label roleHint;
    @FXML
    private VBox balanceBox;
    @FXML
    private Button createButton;
    @FXML
    private Button backButton;
    private boolean busy;

    /** Dang gui yeu cau thi khoa o nhap va ca nut Quay lai. */
    private void setBusy(boolean value) {
        busy = value;
        usernameField.setDisable(value);
        passwordField.setDisable(value);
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
        double balance;
        try {
            balance = "BIDDER".equals(roleBox.getValue()) ? Formatters.number(balanceField.getText()) : 0;
        } catch (NumberFormatException ex) {
            Notice.error(messageLabel, "Số dư phải là số nguyên, ví dụ 50.000.000");
            return;
        }
        String username = usernameField.getText();
        String password = passwordField.getText();
        String email = emailField.getText();
        String role = roleBox.getValue();
        setBusy(true);
        Notice.info(messageLabel, "Đang xử lý…");
        Async.run(() -> Session.getInstance().connect().register(username, password, email, role, balance),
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
        App.showLogin();
    }
}
