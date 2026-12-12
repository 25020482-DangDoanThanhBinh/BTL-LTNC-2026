package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.AuctionGateway;
import com.btl.ltnc.client.Session;
import com.btl.ltnc.ui.App;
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

    @FXML
    private void handleLogin() {
        try {
            AuctionGateway gateway = Session.getInstance().connect();
            Session.getInstance().setUser(gateway.login(usernameField.getText(), passwordField.getText()));
            App.newStore();
            gateway.onEvent(App.store()::receive);
            App.show("auction_list", 1100, 660);
        } catch (IOException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }

    @FXML
    private void handleOpenRegister() throws IOException {
        App.show("register", 480, 460);
    }
}
