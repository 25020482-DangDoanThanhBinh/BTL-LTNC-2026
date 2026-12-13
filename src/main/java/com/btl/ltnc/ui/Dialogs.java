package com.btl.ltnc.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

/** Hop thoai xac nhan tieng Viet. */
public final class Dialogs {
    private Dialogs() {
    }

    public static boolean confirm(Window owner, String header, String content) {
        return confirm(owner, header, content, "Đồng ý", "Không");
    }

    /** Hai nut tu dat chu; dong hop thoai bang dau X tinh la chon nut thu hai (an toan hon). */
    public static boolean confirm(Window owner, String header, String content, String yesText, String noText) {
        ButtonType yes = new ButtonType(yesText, ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType(noText, ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, content, yes, no);
        alert.initOwner(owner);
        alert.setTitle("Xác nhận");
        alert.setHeaderText(header);
        return alert.showAndWait().orElse(no) == yes;
    }
}
