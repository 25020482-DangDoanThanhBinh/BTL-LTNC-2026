package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Notice;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Controller xu ly man hinh dang nhap. */
public class LoginController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label messageLabel;
    @FXML
    private Button loginButton;
    @FXML
    private Button registerButton;

    private boolean busy;

    private void setBusy(boolean value) {
        busy = value;
        usernameField.setDisable(value);
        passwordField.setDisable(value);
        loginButton.setDisable(value);
        registerButton.setDisable(value);
    }

    @FXML
    private void handleLogin() {
        if (busy) {
            return;
        }
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        if (username.isEmpty()) {
            Notice.error(messageLabel, "Vui lòng nhập tên đăng nhập.");
            usernameField.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            Notice.error(messageLabel, "Vui lòng nhập mật khẩu.");
            passwordField.requestFocus();
            return;
        }
        setBusy(true);
        Notice.info(messageLabel, "Đang đăng nhập…");
        Async.run(() -> Session.getInstance().connect().login(username, password), this::openMain,
                error -> {
                    setBusy(false);
                    Notice.error(messageLabel, error);
                });
    }

    private void openMain(UserDto user) {
        Session.getInstance().setUser(user);
        App.newStore();
        Session.getInstance().gateway().onEvent(App.store()::receive);
        Session.getInstance().gateway().onDisconnect(App.store()::disconnected);
        try {
            App.show("auction_list", 1100, 660);
        } catch (IOException ex) {
            setBusy(false);
            Notice.error(messageLabel, "Không mở được màn hình chính. Vui lòng thử lại.");
        }
    }

    @FXML
    private void handleOpenRegister() throws IOException {
        if (busy) {
            return;
        }
        App.show("register", 500, 680);
    }
}
