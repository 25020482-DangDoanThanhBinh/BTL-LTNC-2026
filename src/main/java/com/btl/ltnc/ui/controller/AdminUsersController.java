package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Dialogs;
import com.btl.ltnc.ui.Formatters;
import com.btl.ltnc.ui.Notice;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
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
    private TableColumn<UserDto, String> emailColumn;
    @FXML
    private TableColumn<UserDto, String> balanceColumn;
    @FXML
    private TableColumn<UserDto, String> activeColumn;
    @FXML
    private Button banButton;
    @FXML
    private Button unbanButton;
    @FXML
    private Label reasonLabel;
    @FXML
    private Label messageLabel;
    private boolean busy;

    @FXML
    public void initialize() {
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().username()));
        roleColumn.setCellValueFactory(c -> new SimpleStringProperty(Formatters.role(c.getValue().role())));
        emailColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().email()));
        balanceColumn.setCellValueFactory(c -> new SimpleStringProperty(
                "BIDDER".equals(c.getValue().role()) ? Formatters.money(c.getValue().balance()) : "—"));
        activeColumn.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().active() ? "Hoạt động" : "Bị khóa"));
        table.setPlaceholder(new Label("Đang tải danh sách tài khoản…"));
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, user) -> updateButtons(user));
        updateButtons(null);
        reload(null);
    }

    private void updateButtons(UserDto user) {
        boolean admin = user != null && "ADMIN".equals(user.role());
        table.setDisable(busy);
        banButton.setDisable(busy || user == null || admin || !user.active());
        unbanButton.setDisable(busy || user == null || admin || user.active());
        String reason;
        if (busy) {
            reason = "Đang xử lý…";
        } else if (user == null) {
            reason = "Chọn một tài khoản để khóa hoặc mở khóa.";
        } else if (admin) {
            reason = "Không thể khóa tài khoản quản trị.";
        } else {
            reason = user.active() ? "Tài khoản đang hoạt động: có thể khóa."
                    : "Tài khoản đang bị khóa: có thể mở khóa.";
        }
        reasonLabel.setText(reason);
    }

    private void reload(String selectedId) {
        Async.run(() -> Session.getInstance().gateway().listUsers(), users -> {
            busy = false;
            table.setItems(FXCollections.observableArrayList(users));
            table.setPlaceholder(new Label("Chưa có tài khoản nào."));
            users.stream().filter(u -> u.id().equals(selectedId)).findFirst()
                    .ifPresent(u -> table.getSelectionModel().select(u));
            updateButtons(table.getSelectionModel().getSelectedItem());
        }, error -> {
            busy = false;
            table.setPlaceholder(new Label("Không tải được danh sách tài khoản."));
            updateButtons(table.getSelectionModel().getSelectedItem());
            Notice.error(messageLabel, error);
        });
    }

    private void setActive(boolean active) {
        UserDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Notice.error(messageLabel, "Vui lòng chọn tài khoản");
            return;
        }
        if (busy) {
            return;
        }
        busy = true;
        updateButtons(selected);
        Notice.info(messageLabel, "Đang xử lý…");
        Async.run(() -> {
            Session.getInstance().gateway().setUserActive(selected.id(), active);
            return active ? "Đã mở khóa tài khoản" : "Đã khóa tài khoản";
        }, message -> {
            // giu khoa bang cho den khi tai lai xong, de khong nhay ve dong cu
            Notice.success(messageLabel, message);
            reload(selected.id());
        }, error -> {
            busy = false;
            updateButtons(table.getSelectionModel().getSelectedItem());
            Notice.error(messageLabel, error);
        });
    }

    @FXML
    private void handleBan() {
        UserDto selected = table.getSelectionModel().getSelectedItem();
        if (selected != null && Dialogs.confirm(table.getScene().getWindow(),
                "Khóa tài khoản " + selected.username() + "?",
                "Người này sẽ không đăng nhập và không thao tác được cho tới khi được mở khóa.")) {
            setActive(false);
        }
    }

    @FXML
    private void handleUnban() {
        setActive(true);
    }
}
