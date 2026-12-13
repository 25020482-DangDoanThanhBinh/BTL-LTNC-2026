package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Formatters;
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
        roleColumn.setCellValueFactory(c -> new SimpleStringProperty(Formatters.role(c.getValue().role())));
        activeColumn.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().active() ? "Hoạt động" : "Bị khóa"));
        table.setPlaceholder(new Label("Chưa có tài khoản nào."));
        reload();
    }

    private void reload() {
        Async.run(() -> Session.getInstance().gateway().listUsers(),
                users -> table.setItems(FXCollections.observableArrayList(users)), messageLabel::setText);
    }

    private void setActive(boolean active) {
        UserDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Vui lòng chọn tài khoản");
            return;
        }
        Async.run(() -> {
            Session.getInstance().gateway().setUserActive(selected.id(), active);
            return active ? "Đã mở khóa tài khoản" : "Đã khóa tài khoản";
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
