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

/** Man hinh dang nhap. */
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

    /** Dang gui yeu cau thi khoa o nhap va nut, de khong sua hay chuyen man hinh giua chung. */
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
        setBusy(true);
        Notice.info(messageLabel, "Đang đăng nhập…");
        String username = usernameField.getText();
        String password = passwordField.getText();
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
        App.show("register", 480, 640);
    }
}
