package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.AuctionGateway;
import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Formatters;
import java.io.IOException;
import java.util.Map;
import java.util.function.Function;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/** Seller quan ly san pham cua minh; Admin quan ly moi phien. */
public class SellerItemsController {
    private static final int MAX_HOURS = 24 * 365;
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
    private Button editButton;
    @FXML
    private Button deleteButton;
    @FXML
    private Button startButton;
    @FXML
    private Button finishButton;
    @FXML
    private Button payButton;
    @FXML
    private Button cancelButton;

    @FXML
    public void initialize() {
        AuctionTables.columns(idColumn, nameColumn, priceColumn, statusColumn);
        UserDto user = Session.getInstance().user();
        table.setItems(new FilteredList<>(App.store().auctions(),
                a -> "ADMIN".equals(user.role()) || a.sellerId().equals(user.id())));
        typeBox.setItems(FXCollections.observableArrayList("ELECTRONICS", "ART", "VEHICLE"));
        typeBox.setConverter(Formatters.labels(Formatters::category));
        typeBox.valueProperty().addListener((obs, old, type) -> {
            attr1Field.setPromptText(Formatters.attribute(ATTRS.get(type)[0]));
            attr2Field.setPromptText(Formatters.attribute(ATTRS.get(type)[1]));
        });
        typeBox.getSelectionModel().select("ELECTRONICS");
        hoursField.setText("2");
        table.setPlaceholder(new Label("Chưa có phiên đấu giá nào."));
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, a) -> {
            fill(a);
            updateButtons();
        });
        table.getItems().addListener((ListChangeListener<AuctionDto>) change -> updateButtons());
        updateButtons();
    }

    /** Chi bat nhung nut hop voi trang thai phien dang chon. Server van kiem tra lai. */
    private void updateButtons() {
        int i = table.getSelectionModel().getSelectedIndex();
        AuctionDto a = i >= 0 && i < table.getItems().size() ? table.getItems().get(i) : null;
        AuctionStatus s = a == null ? null : a.status();
        editButton.setDisable(s != AuctionStatus.OPEN);
        deleteButton.setDisable(s != AuctionStatus.OPEN);
        startButton.setDisable(s != AuctionStatus.OPEN);
        finishButton.setDisable(s != AuctionStatus.RUNNING);
        payButton.setDisable(s != AuctionStatus.FINISHED || a.leader() == null);
        cancelButton.setDisable(s != AuctionStatus.OPEN && s != AuctionStatus.RUNNING);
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
                Map.of(keys[0], text(attr1Field), keys[1], text(attr2Field)));
    }

    /** Thoi luong phai la so nguyen duong, khong tu lam tron 1.5 thanh 1. */
    private long durationHours() {
        String text = hoursField.getText() == null ? "" : hoursField.getText().trim();
        if (!text.matches("[1-9]\\d*")) {
            throw new IllegalArgumentException("Thời lượng phải là số nguyên dương (giờ)");
        }
        if (text.length() > 4 || Long.parseLong(text) > MAX_HOURS) {
            throw new IllegalArgumentException("Thời lượng tối đa là " + MAX_HOURS + " giờ");
        }
        return Long.parseLong(text);
    }

    private static String text(TextField field) {
        return field.getText() == null ? "" : field.getText();
    }

    private interface Action {
        void run(AuctionGateway gateway) throws IOException;
    }

    private void perform(Action action, String done) {
        messageLabel.setText("Đang xử lý...");
        Async.run(() -> {
            action.run(Session.getInstance().gateway());
            return done;
        }, messageLabel::setText, messageLabel::setText);
    }

    private void onSelected(Function<String, Action> action, String done) {
        AuctionDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Vui lòng chọn phiên đấu giá");
            return;
        }
        perform(action.apply(selected.id()), done);
    }

    /** Hoi lai truoc thao tac khong hoan tac duoc. Chua chon phien thi de onSelected bao loi. */
    private boolean confirmed(String header, String content) {
        if (table.getSelectionModel().getSelectedItem() == null) {
            return true;
        }
        ButtonType yes = new ButtonType("Đồng ý", ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Không", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, content, yes, no);
        alert.initOwner(table.getScene().getWindow());
        alert.setTitle("Xác nhận");
        alert.setHeaderText(header);
        return alert.showAndWait().orElse(no) == yes;
    }

    @FXML
    private void handleCreate() {
        try {
            String type = typeBox.getValue();
            ItemSpec spec = spec();
            double increment = Formatters.number(incrementField.getText());
            long hours = durationHours();
            perform(g -> g.createAuction(type, spec, increment, hours), "Đã tạo phiên đấu giá");
        } catch (NumberFormatException ex) {
            messageLabel.setText("Vui lòng nhập đúng định dạng số");
        } catch (IllegalArgumentException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        try {
            String type = typeBox.getValue();
            ItemSpec spec = spec();
            double increment = Formatters.number(incrementField.getText());
            onSelected(id -> g -> g.updateAuction(id, type, spec, increment), "Đã cập nhật phiên đấu giá");
        } catch (NumberFormatException ex) {
            messageLabel.setText("Vui lòng nhập đúng định dạng số");
        }
    }

    @FXML
    private void handleDelete() {
        if (confirmed("Bạn có chắc muốn xóa phiên đấu giá này?", "Thao tác này không thể hoàn tác.")) {
            onSelected(id -> g -> g.deleteAuction(id), "Đã xóa phiên đấu giá");
        }
    }

    @FXML
    private void handleStart() {
        onSelected(id -> g -> g.changeStatus(id, AuctionStatus.RUNNING), "Phiên đấu giá đã bắt đầu");
    }

    @FXML
    private void handleFinish() {
        onSelected(id -> g -> g.changeStatus(id, AuctionStatus.FINISHED), "Phiên đấu giá đã kết thúc");
    }

    @FXML
    private void handlePay() {
        onSelected(id -> g -> g.changeStatus(id, AuctionStatus.PAID), "Đã xác nhận thanh toán");
    }

    @FXML
    private void handleCancel() {
        if (confirmed("Bạn có chắc muốn hủy phiên đấu giá này?", "Phiên đã hủy sẽ không thể mở lại.")) {
            onSelected(id -> g -> g.changeStatus(id, AuctionStatus.CANCELED), "Đã hủy phiên đấu giá");
        }
    }
}
