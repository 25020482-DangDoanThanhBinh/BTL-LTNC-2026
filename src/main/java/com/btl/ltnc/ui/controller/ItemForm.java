package com.btl.ltnc.ui.controller;

import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.ui.FormInput;
import com.btl.ltnc.ui.Formatters;
import java.util.Map;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;

/**
 * Bieu mau san pham o man quan ly: dien du lieu, doc du lieu nguoi dung go va nho xem
 * form dang hien phien nao, co thay doi chua luu khong.
 */
final class ItemForm {
    private static final String DEFAULT_TYPE = "ELECTRONICS";
    private static final String DEFAULT_HOURS = "2";
    private static final Map<String, String[]> ATTRS = Map.of("ELECTRONICS", new String[] {"brand", "warrantyMonths"},
            "ART", new String[] {"artist", "yearCreated"}, "VEHICLE", new String[] {"manufacturer", "mileage"});
    private static final Map<String, String[]> EXAMPLES = Map.of("ELECTRONICS", new String[] {"vd: Apple", "vd: 12"},
            "ART", new String[] {"vd: Tô Ngọc Vân", "vd: 1960"},
            "VEHICLE", new String[] {"vd: Honda", "vd: 12.000"});

    private final ComboBox<String> typeBox;
    private final TextInputControl name;
    private final TextInputControl description;
    private final TextInputControl price;
    private final TextInputControl increment;
    private final TextInputControl hours;
    private final Label attr1Label;
    private final TextInputControl attr1;
    private final Label attr2Label;
    private final TextInputControl attr2;
    private AuctionDto filled;
    private boolean dirty;
    private boolean programmatic;

    ItemForm(ComboBox<String> typeBox, TextInputControl name, TextInputControl description, TextInputControl price,
            TextInputControl increment, TextInputControl hours, Label attr1Label, TextInputControl attr1,
            Label attr2Label, TextInputControl attr2) {
        this.typeBox = typeBox;
        this.name = name;
        this.description = description;
        this.price = price;
        this.increment = increment;
        this.hours = hours;
        this.attr1Label = attr1Label;
        this.attr1 = attr1;
        this.attr2Label = attr2Label;
        this.attr2 = attr2;
        typeBox.setItems(FXCollections.observableArrayList("ELECTRONICS", "ART", "VEHICLE"));
        typeBox.setConverter(Formatters.labels(Formatters::category));
        typeBox.valueProperty().addListener((obs, old, type) -> showAttributes(type));
        typeBox.getSelectionModel().select(DEFAULT_TYPE);
        showAttributes(DEFAULT_TYPE);
        hours.setText(DEFAULT_HOURS);
        ChangeListener<String> touched = (obs, old, now) -> markDirty();
        for (TextInputControl field : new TextInputControl[] {name, description, price, increment, attr1, attr2,
                hours}) {
            field.textProperty().addListener(touched);
        }
        typeBox.valueProperty().addListener((obs, old, now) -> markDirty());
        dirty = false;
    }

    /** Phien dang hien trong form; null la dang tao moi. */
    AuctionDto filled() {
        return filled;
    }

    boolean dirty() {
        return dirty;
    }

    void setDirty(boolean value) {
        dirty = value;
    }

    /** Dien form tu du lieu cua server; sau do form coi nhu chua sua gi. */
    void load(AuctionDto a) {
        programmatic = true;
        try {
            filled = a;
            typeBox.getSelectionModel().select(a.category());
            name.setText(a.spec().name());
            description.setText(a.spec().description());
            price.setText(Formatters.amount(a.spec().startingPrice()));
            increment.setText(Formatters.amount(a.increment()));
            attr1.setText(a.attrs().get(ATTRS.get(a.category())[0]));
            attr2.setText(a.attrs().get(ATTRS.get(a.category())[1]));
        } finally {
            programmatic = false;
        }
        dirty = false;
    }

    /** Xoa trang form de tao san pham moi. */
    void clear() {
        programmatic = true;
        try {
            filled = null;
            typeBox.getSelectionModel().select(DEFAULT_TYPE);
            showAttributes(DEFAULT_TYPE);
            name.clear();
            description.clear();
            price.clear();
            increment.clear();
            hours.setText(DEFAULT_HOURS);
        } finally {
            programmatic = false;
        }
        dirty = false;
    }

    /** Thoi luong chi sua duoc khi tao moi. */
    void setEditable(boolean editable, boolean creating) {
        hours.setDisable(!editable || !creating);
        typeBox.setDisable(!editable);
        name.setDisable(!editable);
        description.setDisable(!editable);
        price.setDisable(!editable);
        increment.setDisable(!editable);
        attr1.setDisable(!editable);
        attr2.setDisable(!editable);
    }

    String type() {
        return typeBox.getValue();
    }

    ItemSpec spec() {
        String[] keys = ATTRS.get(type());
        return new ItemSpec(name.getText(), description.getText(), FormInput.money(price.getText(), "Giá khởi điểm"),
                Map.of(keys[0], text(attr1), keys[1], text(attr2)));
    }

    double increment() {
        return FormInput.money(increment.getText(), "Bước giá");
    }

    long hours() {
        return FormInput.hours(hours.getText());
    }

    /** Nguoi dung tu sua form (khong phai do chuong trinh dien) thi coi la co thay doi chua luu. */
    private void markDirty() {
        if (!programmatic) {
            dirty = true;
        }
    }

    private void showAttributes(String type) {
        attr1Label.setText(Formatters.attribute(ATTRS.get(type)[0]));
        attr2Label.setText(Formatters.attribute(ATTRS.get(type)[1]));
        attr1.setPromptText(EXAMPLES.get(type)[0]);
        attr2.setPromptText(EXAMPLES.get(type)[1]);
        attr1.clear();
        attr2.clear();
    }

    private static String text(TextInputControl field) {
        return field.getText() == null ? "" : field.getText();
    }
}
