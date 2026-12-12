package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.Async;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/** Admin khoa va mo khoa tai khoan. */
public class AdminUsersController {
    @FXML
    private TableView<UserDto> table;
    @FXML
    private TableColumn<UserDto, String> nameColumn;
    @FXML
    private TableColumn<UserDto, String> roleColumn;
    @FXML
    private TableColumn<UserDto, String> activeColumn;
    @FXML
    private Label messageLabel;

    @FXML
    public void initialize() {
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().username()));
        roleColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().role()));
        activeColumn.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().active() ? "Hoat dong" : "Bi khoa"));
        reload();
    }

    private void reload() {
        Async.run(() -> Session.getInstance().gateway().listUsers(),
                users -> table.setItems(FXCollections.observableArrayList(users)), messageLabel::setText);
    }

    private void setActive(boolean active) {
        UserDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Hay chon mot tai khoan");
            return;
        }
        Async.run(() -> {
            Session.getInstance().gateway().setUserActive(selected.id(), active);
            return "Da cap nhat";
        }, message -> {
            messageLabel.setText(message);
            reload();
        }, messageLabel::setText);
    }

    @FXML
    private void handleBan() {
        setActive(false);
    }

    @FXML
    private void handleUnban() {
        setActive(true);
    }
}
