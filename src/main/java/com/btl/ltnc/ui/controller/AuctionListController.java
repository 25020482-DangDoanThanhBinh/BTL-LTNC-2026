package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Formatters;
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

    @FXML
    public void initialize() {
        UserDto user = Session.getInstance().user();
        userLabel.setText(user.username() + " (" + user.role() + ")"
                + ("BIDDER".equals(user.role()) ? " | So du: " + Formatters.money(user.balance()) : ""));
        show(itemsButton, !"BIDDER".equals(user.role()));
        show(usersButton, "ADMIN".equals(user.role()));
        AuctionTables.columns(idColumn, nameColumn, priceColumn, statusColumn);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null && !updating) {
                selectedId = selected.id();
                detailController.show(selected);
            }
        });
        App.store().auctions().addListener((ListChangeListener<AuctionDto>) change -> {
            updating = true;
            Platform.runLater(this::restoreSelection);
        });
        table.setItems(App.store().auctions());
        App.store().beginLoad();
        Async.run(() -> Session.getInstance().gateway().listAuctions(), App.store()::finishLoad,
                error -> {
                    App.store().finishLoad(null);
                    messageLabel.setText(error);
                });
    }

    private void restoreSelection() {
        updating = false;
        int i = App.store().indexOf(selectedId);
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
        App.modal("seller_items", "Quan ly san pham");
    }

    @FXML
    private void handleUsers() throws IOException {
        App.modal("admin_users", "Quan ly nguoi dung");
    }

    @FXML
    private void handleLogout() throws IOException {
        Session.getInstance().logout();
        App.show("login", 480, 420);
    }
}
