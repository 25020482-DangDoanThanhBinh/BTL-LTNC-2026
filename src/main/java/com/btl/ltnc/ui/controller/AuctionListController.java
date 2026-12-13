package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.AuctionClient;
import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Formatters;
import com.btl.ltnc.ui.Notice;
import java.io.IOException;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/** Danh sach phien; khung chi tiet nhung tu auction_detail.fxml. */
public class AuctionListController {
    @FXML
    private Label userLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private Button itemsButton;
    @FXML
    private Button usersButton;
    @FXML
    private Button reloadButton;
    @FXML
    private TableView<AuctionDto> table;
    @FXML
    private TableColumn<AuctionDto, String> idColumn;
    @FXML
    private TableColumn<AuctionDto, String> nameColumn;
    @FXML
    private TableColumn<AuctionDto, String> priceColumn;
    @FXML
    private TableColumn<AuctionDto, String> statusColumn;
    @FXML
    private AuctionDetailController detailController;
    private String selectedId;
    private boolean updating;
    private boolean autoSelected;

    @FXML
    public void initialize() {
        UserDto user = Session.getInstance().user();
        userLabel.setText(user.username() + " (" + Formatters.role(user.role()) + ")"
                + ("BIDDER".equals(user.role()) ? " | Số dư: " + Formatters.money(user.balance())
                        + " (chỉ dùng để giới hạn mức đặt giá)" : ""));
        show(itemsButton, !"BIDDER".equals(user.role()));
        show(usersButton, "ADMIN".equals(user.role()));
        AuctionTables.columns(idColumn, nameColumn, priceColumn, statusColumn);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (updating) {
                return;
            }
            if (selected == null) {
                selectedId = null;
                detailController.show(null);
                return;
            }
            autoSelected = true;
            selectedId = selected.id();
            detailController.show(selected);
        });
        App.store().auctions().addListener((ListChangeListener<AuctionDto>) change -> {
            updating = true;
            Platform.runLater(this::restoreSelection);
        });
        table.setItems(App.store().auctions());
        App.store().offline().addListener((obs, old, lost) -> showOffline());
        show(reloadButton, false);
        load();
    }

    /** Tai danh sach phien. Neu loi thi hien nut Tai lai de thu lai ma khong can dang nhap lai. */
    private void load() {
        show(reloadButton, false);
        App.store().beginLoad();
        table.setPlaceholder(new Label("Đang tải danh sách phiên..."));
        Async.run(() -> Session.getInstance().gateway().listAuctions(), loaded -> {
            App.store().finishLoad(loaded);
            table.setPlaceholder(new Label("Chưa có phiên đấu giá nào."));
        }, error -> {
            App.store().finishLoad(null);
            table.setPlaceholder(new Label("Không tải được danh sách phiên."));
            show(reloadButton, true);
            Notice.error(messageLabel, error);
        });
    }

    @FXML
    private void handleReload() {
        load();
    }

    private void showOffline() {
        Notice.error(messageLabel, AuctionClient.LOST);
    }

    private void restoreSelection() {
        updating = false;
        int i = App.store().indexOf(selectedId);
        if (i < 0 && selectedId == null && !autoSelected && !App.store().auctions().isEmpty()) {
            i = 0;
            autoSelected = true;
            selectedId = App.store().auctions().get(0).id();
        }
        if (i >= 0) {
            table.getSelectionModel().select(i);
            detailController.show(App.store().auctions().get(i));
        } else {
            detailController.show(null);
        }
    }

    private static void show(Button button, boolean visible) {
        button.setVisible(visible);
        button.setManaged(visible);
    }

    @FXML
    private void handleItems() throws IOException {
        App.modal("seller_items", "Quản lý sản phẩm");
    }

    @FXML
    private void handleUsers() throws IOException {
        App.modal("admin_users", "Quản lý người dùng");
    }

    @FXML
    private void handleLogout() throws IOException {
        Session.getInstance().logout();
        App.showLogin();
    }
}
