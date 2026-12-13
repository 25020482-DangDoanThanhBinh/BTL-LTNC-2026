package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.AuctionGateway;
import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Dialogs;
import com.btl.ltnc.ui.Formatters;
import com.btl.ltnc.ui.Hints;
import com.btl.ltnc.ui.Notice;
import java.io.IOException;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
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
    private static final Map<String, String[]> EXAMPLES = Map.of("ELECTRONICS", new String[] {"vd: Apple", "vd: 12"},
            "ART", new String[] {"vd: Tô Ngọc Vân", "vd: 1960"},
            "VEHICLE", new String[] {"vd: Honda", "vd: 12.000"});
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
    private Label attr1Label;
    @FXML
    private TextField attr1Field;
    @FXML
    private Label attr2Label;
    @FXML
    private TextField attr2Field;
    @FXML
    private Label feeLabel;
    @FXML
    private Label reasonLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private Button createButton;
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
    private String selectedId;
    private AuctionDto filled;
    private boolean updating;

    @FXML
    public void initialize() {
        AuctionTables.columns(idColumn, nameColumn, priceColumn, statusColumn);
        UserDto user = Session.getInstance().user();
        typeBox.setItems(FXCollections.observableArrayList("ELECTRONICS", "ART", "VEHICLE"));
        typeBox.setConverter(Formatters.labels(Formatters::category));
        typeBox.valueProperty().addListener((obs, old, type) -> showAttributes(type));
        typeBox.getSelectionModel().select("ELECTRONICS");
        showAttributes("ELECTRONICS");
        hoursField.setText("2");
        createButton.setDisable(!"SELLER".equals(user.role()));
        table.setPlaceholder(new Label("Chưa có phiên đấu giá nào."));
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, a) -> {
            if (a != null && !updating) {
                selectedId = a.id();
                fill(a);
                updateButtons();
            }
        });
        FilteredList<AuctionDto> own = new FilteredList<>(App.store().auctions(),
                a -> "ADMIN".equals(user.role()) || a.sellerId().equals(user.id()));
        own.addListener((ListChangeListener<AuctionDto>) change -> {
            updating = true;
            Platform.runLater(this::restoreSelection);
        });
        table.setItems(own);
        updateButtons();
    }

    private void showAttributes(String type) {
        attr1Label.setText(Formatters.attribute(ATTRS.get(type)[0]));
        attr2Label.setText(Formatters.attribute(ATTRS.get(type)[1]));
        attr1Field.setPromptText(EXAMPLES.get(type)[0]);
        attr2Field.setPromptText(EXAMPLES.get(type)[1]);
    }

    private void restoreSelection() {
        updating = false;
        select(selectedId);
    }

    /** Chon lai dong theo ma phien sau khi danh sach thay doi. */
    private void select(String id) {
        for (AuctionDto a : table.getItems()) {
            if (a.id().equals(id)) {
                selectedId = id;
                table.getSelectionModel().select(a);
                fill(a);
                updateButtons();
                return;
            }
        }
        table.getSelectionModel().clearSelection();
        updateButtons();
    }

    /** Chi bat nhung nut hop voi trang thai phien dang chon. Server van kiem tra lai. */
    private void updateButtons() {
        AuctionDto a = table.getSelectionModel().getSelectedItem();
        AuctionStatus s = a == null ? null : a.status();
        editButton.setDisable(s != AuctionStatus.OPEN);
        deleteButton.setDisable(s != AuctionStatus.OPEN);
        startButton.setDisable(s != AuctionStatus.OPEN);
        finishButton.setDisable(s != AuctionStatus.RUNNING);
        payButton.setDisable(s != AuctionStatus.FINISHED || a.leader() == null);
        cancelButton.setDisable(s != AuctionStatus.OPEN && s != AuctionStatus.RUNNING);
        String reason = Hints.manage(s, a != null && a.leader() != null);
        reasonLabel.setText(createButton.isDisabled() ? reason + " Chỉ Người bán mới tạo được sản phẩm." : reason);
        feeLabel.setText(a == null ? "" : "Phí vận chuyển (tự tính): " + Formatters.money(a.shippingFee()));
    }

    /** Chi dien form khi chon phien khac hoac san pham doi, de su kien dat gia khong ghi de chu dang go. */
    private void fill(AuctionDto a) {
        if (filled != null && filled.id().equals(a.id()) && filled.spec().equals(a.spec())
                && filled.increment() == a.increment()) {
            return;
        }
        filled = a;
        typeBox.getSelectionModel().select(a.category());
        nameField.setText(a.spec().name());
        descField.setText(a.spec().description());
        priceField.setText(Formatters.amount(a.spec().startingPrice()));
        incrementField.setText(Formatters.amount(a.increment()));
        attr1Field.setText(a.attrs().get(ATTRS.get(a.category())[0]));
        attr2Field.setText(a.attrs().get(ATTRS.get(a.category())[1]));
    }

    private ItemSpec spec() {
        String[] keys = ATTRS.get(typeBox.getValue());
        return new ItemSpec(nameField.getText(), descField.getText(), money(priceField, "Giá khởi điểm"),
                Map.of(keys[0], text(attr1Field), keys[1], text(attr2Field)));
    }

    private static double money(TextField field, String label) {
        try {
            return Formatters.number(field.getText());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " phải là số nguyên, ví dụ 30.000.000");
        }
    }

    /** Thoi luong phai la so nguyen duong, khong tu lam tron 1.5 thanh 1. */
    private long durationHours() {
        String text = text(hoursField).trim();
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

    /** Goi server; tra ve ma phien can chon sau khi xong. */
    private interface Action {
        String run(AuctionGateway gateway) throws IOException;
    }

    private void perform(Action action, String done) {
        Notice.info(messageLabel, "Đang xử lý…");
        Consumer<String> succeeded = id -> {
            select(id);
            Notice.success(messageLabel, done);
        };
        Async.run(() -> action.run(Session.getInstance().gateway()), succeeded,
                error -> Notice.error(messageLabel, error));
    }

    private void onSelected(Function<String, Action> action, String done) {
        AuctionDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Notice.error(messageLabel, "Vui lòng chọn phiên đấu giá");
            return;
        }
        perform(action.apply(selected.id()), done);
    }

    private void changeStatus(AuctionStatus target, String done) {
        onSelected(id -> g -> {
            g.changeStatus(id, target);
            return id;
        }, done);
    }

    @FXML
    private void handleCreate() {
        try {
            String type = typeBox.getValue();
            ItemSpec spec = spec();
            double increment = money(incrementField, "Bước giá");
            long hours = durationHours();
            perform(g -> g.createAuction(type, spec, increment, hours), "Đã tạo phiên đấu giá");
        } catch (IllegalArgumentException ex) {
            Notice.error(messageLabel, ex.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        try {
            String type = typeBox.getValue();
            ItemSpec spec = spec();
            double increment = money(incrementField, "Bước giá");
            onSelected(id -> g -> {
                g.updateAuction(id, type, spec, increment);
                return id;
            }, "Đã cập nhật phiên đấu giá");
        } catch (IllegalArgumentException ex) {
            Notice.error(messageLabel, ex.getMessage());
        }
    }

    private boolean confirmed(String header, String content) {
        return Dialogs.confirm(table.getScene().getWindow(), header, content);
    }

    @FXML
    private void handleDelete() {
        if (confirmed("Bạn có chắc muốn xóa phiên đấu giá này?", "Thao tác này không thể hoàn tác.")) {
            onSelected(id -> g -> {
                g.deleteAuction(id);
                return null;
            }, "Đã xóa phiên đấu giá");
        }
    }

    @FXML
    private void handleStart() {
        changeStatus(AuctionStatus.RUNNING, "Phiên đấu giá đã bắt đầu");
    }

    @FXML
    private void handleFinish() {
        changeStatus(AuctionStatus.FINISHED, "Phiên đấu giá đã kết thúc");
    }

    @FXML
    private void handlePay() {
        changeStatus(AuctionStatus.PAID, "Đã xác nhận thanh toán");
    }

    @FXML
    private void handleCancel() {
        if (confirmed("Bạn có chắc muốn hủy phiên đấu giá này?", "Phiên đã hủy sẽ không thể mở lại.")) {
            changeStatus(AuctionStatus.CANCELED, "Đã hủy phiên đấu giá");
        }
    }
}
