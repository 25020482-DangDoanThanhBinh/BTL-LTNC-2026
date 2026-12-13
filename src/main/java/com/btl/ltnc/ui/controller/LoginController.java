package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
import java.io.IOException;
import javafx.fxml.FXML;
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

    private boolean busy;

    @FXML
    private void handleLogin() {
        if (busy) {
            return;
        }
        busy = true;
        messageLabel.setText("Đang đăng nhập...");
        String username = usernameField.getText();
        String password = passwordField.getText();
        Async.run(() -> Session.getInstance().connect().login(username, password), this::openMain,
                error -> {
                    busy = false;
                    messageLabel.setText(error);
                });
    }

    private void openMain(UserDto user) {
        Session.getInstance().setUser(user);
        App.newStore();
        Session.getInstance().gateway().onEvent(App.store()::receive);
        try {
            App.show("auction_list", 1100, 660);
        } catch (IOException ex) {
            busy = false;
            messageLabel.setText(ex.getMessage());
        }
    }

    @FXML
    private void handleOpenRegister() throws IOException {
        App.show("register", 480, 460);
    }
}
