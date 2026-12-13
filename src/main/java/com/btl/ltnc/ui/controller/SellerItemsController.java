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
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;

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
    private TextArea descField;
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
    @FXML
    private Button clearButton;
    @FXML
    private Button refreshButton;
    private String selectedId;
    private AuctionDto filled;
    private boolean updating;
    private boolean busy;
    private boolean canCreate;
    private boolean dirty;
    private boolean conflict;
    private boolean programmatic;
    private boolean resetting;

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
        canCreate = "SELLER".equals(user.role());
        table.setPlaceholder(new Label("Chưa có phiên đấu giá nào."));
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, a) -> {
            if (updating || resetting) {
                return;
            }
            boolean other = filled == null || !filled.id().equals(a == null ? null : a.id());
            if (dirty && (a == null || other)) {
                // dang co chu go chua luu: hoi truoc khi roi di (hoi sau khi su kien chon da xong)
                Platform.runLater(() -> askBeforeLeaving(a == null ? null : a.id()));
                return;
            }
            if (a == null) {
                resetForm(); // bo chon thu cong: ve han trang thai tao moi, khong giu du lieu cu
                return;
            }
            selectedId = a.id();
            fill(a);
            updateButtons();
        });
        FilteredList<AuctionDto> own = new FilteredList<>(App.store().auctions(),
                a -> "ADMIN".equals(user.role()) || a.sellerId().equals(user.id()));
        own.addListener((ListChangeListener<AuctionDto>) change -> {
            updating = true;
            Platform.runLater(this::restoreSelection);
        });
        table.setItems(own);
        ChangeListener<String> touched = (obs, old, now) -> markDirty();
        for (TextInputControl field : new TextInputControl[] {nameField, descField, priceField, incrementField,
                attr1Field, attr2Field, hoursField}) {
            field.textProperty().addListener(touched);
        }
        typeBox.valueProperty().addListener((obs, old, now) -> markDirty());
        dirty = false;
        updateButtons();
    }

    /** Nguoi dung tu sua form (khong phai do chuong trinh dien) thi coi la co thay doi chua luu. */
    private void markDirty() {
        if (!programmatic) {
            dirty = true;
        }
    }

    private AuctionDto find(String id) {
        for (AuctionDto a : table.getItems()) {
            if (a.id().equals(id)) {
                return a;
            }
        }
        return null;
    }

    private boolean askDiscard() {
        return Dialogs.confirm(table.getScene().getWindow(), "Bạn đang có thay đổi chưa lưu.",
                "Bạn có muốn bỏ các thay đổi này và tiếp tục không?", "Bỏ thay đổi", "Tiếp tục chỉnh sửa");
    }

    /** Chua co thay doi nao bi mat neu nguoi dung chon Tiep tuc chinh sua: giu nguyen dong cu. */
    private void askBeforeLeaving(String targetId) {
        if (askDiscard()) {
            dirty = false;
            AuctionDto target = find(targetId);
            if (target == null) {
                resetForm();
            } else {
                selectedId = target.id();
                fill(target);
                updateButtons();
            }
            return;
        }
        resetting = true;
        try {
            AuctionDto old = find(selectedId);
            if (old == null) {
                table.getSelectionModel().clearSelection();
            } else {
                table.getSelectionModel().select(old);
            }
        } finally {
            resetting = false;
        }
        updateButtons();
    }

    /** Dung truoc khi lam viec khac voi form: co chu chua luu thi hoi, dong y thi bo chu do. */
    private boolean discardOk() {
        if (!dirty) {
            return true;
        }
        if (!askDiscard()) {
            return false;
        }
        AuctionDto current = find(selectedId);
        if (current == null) {
            resetForm();
        } else {
            load(current);
        }
        return true;
    }

    private void showAttributes(String type) {
        attr1Label.setText(Formatters.attribute(ATTRS.get(type)[0]));
        attr2Label.setText(Formatters.attribute(ATTRS.get(type)[1]));
        attr1Field.setPromptText(EXAMPLES.get(type)[0]);
        attr2Field.setPromptText(EXAMPLES.get(type)[1]);
        attr1Field.clear();
        attr2Field.clear();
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
        if (id != null && filled != null && filled.id().equals(id)) {
            resetForm(); // phien dang hien trong form da bi xoa
            return;
        }
        table.getSelectionModel().clearSelection();
        updateButtons();
    }

    /** Dua form ve trang thai tao moi. Dung chung cho nut Lam moi, sau khi xoa va khi phien bi xoa. */
    private void resetForm() {
        resetting = true;
        programmatic = true;
        try {
            table.getSelectionModel().clearSelection();
            selectedId = null;
            filled = null;
            typeBox.getSelectionModel().select("ELECTRONICS");
            showAttributes("ELECTRONICS");
            nameField.clear();
            descField.clear();
            priceField.clear();
            incrementField.clear();
            hoursField.setText("2");
        } finally {
            programmatic = false;
            resetting = false;
        }
        dirty = false;
        conflict = false;
        updateButtons();
    }

    /** Chi bat nhung nut hop voi trang thai phien dang chon. Server van kiem tra lai. */
    private void updateButtons() {
        AuctionDto a = table.getSelectionModel().getSelectedItem();
        AuctionStatus s = a == null ? null : a.status();
        createButton.setDisable(busy || !canCreate || a != null);
        clearButton.setDisable(busy);
        refreshButton.setDisable(busy || !conflict);
        editButton.setDisable(busy || conflict || s != AuctionStatus.OPEN);
        deleteButton.setDisable(busy || conflict || s != AuctionStatus.OPEN);
        startButton.setDisable(busy || s != AuctionStatus.OPEN);
        finishButton.setDisable(busy || s != AuctionStatus.RUNNING);
        payButton.setDisable(busy || s != AuctionStatus.FINISHED || a.leader() == null);
        cancelButton.setDisable(busy || (s != AuctionStatus.OPEN && s != AuctionStatus.RUNNING));
        // O nhap chi bat khi that su sua duoc: dang tao moi (Seller) hoac dang chon phien chua bat dau.
        boolean editable = !busy && !conflict && (a == null ? canCreate : s == AuctionStatus.OPEN);
        hoursField.setDisable(!editable || a != null);
        typeBox.setDisable(!editable);
        nameField.setDisable(!editable);
        descField.setDisable(!editable);
        priceField.setDisable(!editable);
        incrementField.setDisable(!editable);
        attr1Field.setDisable(!editable);
        attr2Field.setDisable(!editable);
        table.setDisable(busy);
        String reason = Hints.manage(s, a != null && a.leader() != null);
        if (busy) {
            reason = "Đang xử lý…";
        } else if (conflict) {
            reason = "Phiên này vừa được thay đổi từ nơi khác. Bấm 'Tải dữ liệu mới' rồi hãy sửa tiếp.";
        } else if (!canCreate) {
            if (a == null) {
                reason += " Quản trị viên không tạo sản phẩm; hãy chọn một phiên có sẵn.";
            }
        } else if (a != null) {
            reason += " Muốn tạo sản phẩm mới, hãy bấm 'Làm mới biểu mẫu'.";
        }
        reasonLabel.setText(reason);
        feeLabel.setText(a == null ? "" : "Phí vận chuyển của phiên đã chọn: " + Formatters.money(a.shippingFee()));
    }

    /** Chi dien form khi chon phien khac hoac san pham doi, de su kien dat gia khong ghi de chu dang go. */
    private void fill(AuctionDto a) {
        boolean same = filled != null && filled.id().equals(a.id());
        boolean current = same && filled.revision() == a.revision();
        switch (Hints.formAction(same, current, dirty, busy)) {
            case LOAD -> load(a);
            case CONFLICT -> {
                // Noi khac vua sua phien nay trong luc ban dang go: khong ghi de, de nguoi dung tu quyet dinh.
                conflict = true;
                Notice.error(messageLabel, "Phiên này vừa được thay đổi từ nơi khác. "
                        + "Chữ bạn đang nhập chưa bị mất; bấm 'Tải dữ liệu mới' nếu muốn lấy bản mới.");
            }
            default -> {
                // giu nguyen form: chua co gi moi, hoac dang cho server tra loi
            }
        }
    }

    /** Dien form tu du lieu cua server; sau do form coi nhu chua sua gi. */
    private void load(AuctionDto a) {
        programmatic = true;
        try {
            filled = a;
            typeBox.getSelectionModel().select(a.category());
            nameField.setText(a.spec().name());
            descField.setText(a.spec().description());
            priceField.setText(Formatters.amount(a.spec().startingPrice()));
            incrementField.setText(Formatters.amount(a.increment()));
            attr1Field.setText(a.attrs().get(ATTRS.get(a.category())[0]));
            attr2Field.setText(a.attrs().get(ATTRS.get(a.category())[1]));
        } finally {
            programmatic = false;
        }
        dirty = false;
        conflict = false;
    }

    @FXML
    private void handleRefreshForm() {
        for (AuctionDto a : table.getItems()) {
            if (a.id().equals(selectedId)) {
                load(a);
                messageLabel.setText("");
                updateButtons();
                return;
            }
        }
        resetForm();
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

    private static String text(TextInputControl field) {
        return field.getText() == null ? "" : field.getText();
    }

    /** Goi server; tra ve ma phien can chon sau khi xong. */
    private interface Action {
        String run(AuctionGateway gateway) throws IOException;
    }

    /** Mot lan chi gui mot yeu cau; trong luc cho thi khoa moi nut de khong tao trung. */
    private void perform(Action action, String done, boolean savesForm) {
        if (busy) {
            return;
        }
        boolean wasDirty = dirty;
        if (savesForm) {
            dirty = false; // form dang duoc gui di; su kien do chinh minh gay ra khong tinh la xung dot
        }
        busy = true;
        updateButtons();
        Notice.info(messageLabel, "Đang xử lý…");
        Consumer<String> succeeded = id -> {
            busy = false;
            boolean stale = !savesForm && dirty; // thao tac khong luu form nhung form con chu cu
            if (id == null) {
                resetForm(); // vua xoa phien: khong de du lieu phien da xoa trong form
            } else {
                AuctionDto latest = stale ? find(id) : null;
                if (latest != null) {
                    load(latest);
                }
                select(id);
            }
            Notice.success(messageLabel, done);
        };
        Async.run(() -> action.run(Session.getInstance().gateway()), succeeded, error -> {
            busy = false;
            dirty = wasDirty;
            AuctionDto latest = find(selectedId);
            if (latest != null) {
                fill(latest); // su kien den trong luc cho: bay gio moi xet xung dot
            }
            updateButtons();
            Notice.error(messageLabel, error);
        });
    }

    private void onSelected(Function<String, Action> action, String done, boolean savesForm) {
        AuctionDto selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Notice.error(messageLabel, "Vui lòng chọn phiên đấu giá");
            return;
        }
        perform(action.apply(selected.id()), done, savesForm);
    }

    private void changeStatus(AuctionStatus target, String done) {
        if (discardOk()) {
            sendStatus(target, done);
        }
    }

    private void sendStatus(AuctionStatus target, String done) {
        AuctionDto seen = table.getSelectionModel().getSelectedItem();
        AuctionStatus expected = seen == null ? null : seen.status(); // trang thai nguoi dung dang thay
        onSelected(id -> g -> {
            g.changeStatus(id, expected, target);
            return id;
        }, done, false);
    }

    @FXML
    private void handleCreate() {
        try {
            String type = typeBox.getValue();
            ItemSpec spec = spec();
            double increment = money(incrementField, "Bước giá");
            long hours = durationHours();
            perform(g -> g.createAuction(type, spec, increment, hours), "Đã tạo phiên đấu giá", true);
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
            int revision = filled == null ? -1 : filled.revision();
            onSelected(id -> g -> {
                g.updateAuction(id, type, spec, increment, revision);
                return id;
            }, "Đã cập nhật phiên đấu giá", true);
        } catch (IllegalArgumentException ex) {
            Notice.error(messageLabel, ex.getMessage());
        }
    }

    /** Phien ban ma nguoi dung dang thay trong form; khong co thi lay ban moi nhat cua dong dang chon. */
    private int seenRevision() {
        AuctionDto selected = table.getSelectionModel().getSelectedItem();
        if (filled != null && selected != null && filled.id().equals(selected.id())) {
            return filled.revision();
        }
        return selected == null ? -1 : selected.revision();
    }

    private String unsavedNote() {
        return dirty ? "\nCác thay đổi chưa lưu trong biểu mẫu cũng sẽ bị bỏ." : "";
    }

    private boolean confirmed(String header, String content) {
        return !busy && Dialogs.confirm(table.getScene().getWindow(), header, content);
    }

    @FXML
    private void handleDelete() {
        if (confirmed("Bạn có chắc muốn xóa phiên đấu giá này?",
                "Thao tác này không thể hoàn tác." + unsavedNote())) {
            int revision = seenRevision();
            onSelected(id -> g -> {
                g.deleteAuction(id, revision);
                return null;
            }, "Đã xóa phiên đấu giá", false);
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
        if (confirmed("Xác nhận người thắng đã thanh toán?",
                "Thao tác này chỉ chuyển phiên sang trạng thái Đã thanh toán, không thực hiện giao dịch tiền thật.")) {
            changeStatus(AuctionStatus.PAID, "Đã xác nhận thanh toán");
        }
    }

    /** Dua form ve trang thai tao moi: bo chon dong, xoa cac o, bat lai o thoi luong. */
    @FXML
    private void handleClear() {
        if (busy || !discardOk()) {
            return;
        }
        resetForm();
        messageLabel.setText("");
    }

    @FXML
    private void handleCancel() {
        if (confirmed("Bạn có chắc muốn hủy phiên đấu giá này?",
                "Phiên đã hủy sẽ không thể mở lại." + unsavedNote())) {
            sendStatus(AuctionStatus.CANCELED, "Đã hủy phiên đấu giá"); // da hoi o tren
        }
    }
}
