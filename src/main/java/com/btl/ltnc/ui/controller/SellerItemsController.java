package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.AuctionGateway;
import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Formatters;
import java.io.IOException;
import java.util.Map;
import java.util.function.Function;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/** Seller quan ly san pham cua minh; Admin quan ly moi phien. */
public class SellerItemsController {
    private static final Map<String, String[]> ATTRS = Map.of("ELECTRONICS", new String[] {"brand", "warrantyMonths"},
            "ART", new String[] {"artist", "yearCreated"}, "VEHICLE", new String[] {"manufacturer", "mileage"});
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
    private ComboBox<String> typeBox;
    @FXML
    private TextField nameField;
    @FXML
    private TextField descField;
    @FXML
    private TextField priceField;
    @FXML
    private TextField incrementField;
    @FXML
    private TextField hoursField;
    @FXML
    private TextField attr1Field;
    @FXML
    private TextField attr2Field;
    @FXML
    private Label messageLabel;

    @FXML
    public void initialize() {
        AuctionTables.columns(idColumn, nameColumn, priceColumn, statusColumn);
        UserDto user = Session.getInstance().user();
        table.setItems(new FilteredList<>(App.store().auctions(),
                a -> "ADMIN".equals(user.role()) || a.sellerId().equals(user.id())));
        typeBox.setItems(FXCollections.observableArrayList("ELECTRONICS", "ART", "VEHICLE"));
        typeBox.valueProperty().addListener((obs, old, type) -> {
            attr1Field.setPromptText(ATTRS.get(type)[0]);
            attr2Field.setPromptText(ATTRS.get(type)[1]);
        });
        typeBox.getSelectionModel().select("ELECTRONICS");
        hoursField.setText("2");
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, a) -> fill(a));
    }

    private void fill(AuctionDto a) {
        if (a == null) {
            return;
        }
        typeBox.getSelectionModel().select(a.category());
        nameField.setText(a.spec().name());
        descField.setText(a.spec().description());
        priceField.setText(String.format("%.0f", a.spec().startingPrice()));
        incrementField.setText(String.format("%.0f", a.increment()));
        attr1Field.setText(a.attrs().get(ATTRS.get(a.category())[0]));
        attr2Field.setText(a.attrs().get(ATTRS.get(a.category())[1]));
    }

    private ItemSpec spec() {
        String[] keys = ATTRS.get(typeBox.getValue());
        return new ItemSpec(nameField.getText(), descField.getText(), Formatters.number(priceField.getText()),
                Map.of(keys[0], attr1Field.getText(), keys[1], attr2Field.getText()));
    }

    private interface Action {
        void run(AuctionGateway gateway) throws IOException;
    }

    private void perform(Action action) {
        try {
            action.run(Session.getInstance().gateway());
            messageLabel.setText("Thanh cong");
        } catch (NumberFormatException ex) {
            messageLabel.setText("Vui long nhap dung dinh dang so");
        } catch (IOException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }

    private void onSelected(Function<String, Action> action) {
        AuctionDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Hay chon mot phien");
            return;
        }
        perform(action.apply(selected.id()));
    }

    @FXML
    private void handleCreate() {
        perform(g -> g.createAuction(typeBox.getValue(), spec(), Formatters.number(incrementField.getText()),
                (long) Formatters.number(hoursField.getText())));
    }

    @FXML
    private void handleUpdate() {
        onSelected(id -> g -> g.updateAuction(id, typeBox.getValue(), spec(),
                Formatters.number(incrementField.getText())));
    }

    @FXML
    private void handleDelete() {
        onSelected(id -> g -> g.deleteAuction(id));
    }

    @FXML
    private void handleStart() {
        onSelected(id -> g -> g.changeStatus(id, AuctionStatus.RUNNING));
    }

    @FXML
    private void handleFinish() {
        onSelected(id -> g -> g.changeStatus(id, AuctionStatus.FINISHED));
    }

    @FXML
    private void handlePay() {
        onSelected(id -> g -> g.changeStatus(id, AuctionStatus.PAID));
    }

    @FXML
    private void handleCancel() {
        onSelected(id -> g -> g.changeStatus(id, AuctionStatus.CANCELED));
    }
}
