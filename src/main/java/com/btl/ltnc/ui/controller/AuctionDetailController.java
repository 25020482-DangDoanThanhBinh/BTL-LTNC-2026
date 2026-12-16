package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Formatters;
import com.btl.ltnc.ui.Hints;
import com.btl.ltnc.ui.LogEntry;
import com.btl.ltnc.ui.Notice;
import java.time.Duration;
import java.time.LocalDateTime;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

/** Chi tiet san pham va dat gia truc tiep. */
public class AuctionDetailController {
    @FXML
    private Label titleLabel;
    @FXML
    private Label infoLabel;
    @FXML
    private Label countdownLabel;
    @FXML
    private Label priceNoteLabel;
    @FXML
    private Label hintLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private TextField amountField;
    @FXML
    private Button step1Button;
    @FXML
    private Button step2Button;
    @FXML
    private Button step5Button;
    @FXML
    private Button bidButton;
    @FXML
    private TextArea logArea;
    private AuctionDto auction;
    private boolean sending;
    private String suggested = "";

    @FXML
    public void initialize() {
        App.store().log().addListener((ListChangeListener<LogEntry>) change -> refreshLog());
        App.store().offline().addListener((obs, old, lost) -> updateButton());
        Timeline clock = new Timeline(new KeyFrame(javafx.util.Duration.seconds(1), event -> tick()));
        clock.setCycleCount(Animation.INDEFINITE);
        clock.play();
        App.onLeave(clock::stop);
        refreshLog();
        show(null);
    }

    /** Chi hien cap nhat cua phien dang xem. appendText tu cuon xuong dong moi nhat. */
    private void refreshLog() {
        logArea.setPromptText(auction == null ? "Chọn một phiên để xem cập nhật." : "Chưa có cập nhật nào.");
        logArea.clear();
        logArea.appendText(LogEntry.render(App.store().log(), auction == null ? null : auction.id()));
    }

    void show(AuctionDto selected) {
        boolean switched = selected == null || auction == null || !auction.id().equals(selected.id());
        auction = selected;
        updateButton();
        tick();
        if (switched) {
            messageLabel.setText("");
            priceNoteLabel.setText("");
            refreshLog();
        }
        if (selected == null) {
            titleLabel.setText("Chưa chọn phiên đấu giá");
            infoLabel.setText("");
            amountField.clear();
            suggested = "";
            return;
        }
        titleLabel.setText(selected.id() + " - " + selected.spec().name());
        infoLabel.setText(selected.details()
                + "\nNgười bán: " + selected.sellerName()
                + "\nGiá hiện tại: " + Formatters.money(selected.currentPrice())
                + leaderLine(selected)
                + "\nGiá tối thiểu tiếp theo: " + Formatters.money(selected.minNextBid())
                + "\nPhí vận chuyển: " + Formatters.money(selected.shippingFee())
                + "\nKết thúc: " + Formatters.time(selected.endTime()));
        suggest(switched);
    }

    /** Dien gia toi thieu moi, nhung khong ghi de so khach dang go. */
    private void suggest(boolean switched) {
        String next = Formatters.amount(auction.minNextBid());
        if (switched || Hints.untouched(amountField.getText(), suggested)) {
            amountField.setText(next);
            priceNoteLabel.setText("");
        } else if (!next.equals(suggested)) {
            Notice.info(priceNoteLabel, "Giá tối thiểu đã đổi thành " + Formatters.money(auction.minNextBid()));
        }
        suggested = next;
    }

    private void updateButton() {
        String reason = Hints.bidBlocked(auction == null ? null : auction.status(),
                Session.getInstance().user().role(), sending, App.store().offline().get());
        boolean blocked = reason != null;
        bidButton.setDisable(blocked);
        amountField.setDisable(blocked);
        step1Button.setDisable(blocked);
        step2Button.setDisable(blocked);
        step5Button.setDisable(blocked);
        hintLabel.setText(blocked ? reason : "");
    }

    private void tick() {
        boolean running = auction != null && auction.status() == AuctionStatus.RUNNING;
        countdownLabel.setText(running
                ? Hints.countdown(Duration.between(LocalDateTime.now(), auction.endTime())) : "");
    }

    private static String leaderLine(AuctionDto a) {
        if (a.status() == AuctionStatus.CANCELED) {
            return "\nPhiên đấu giá đã bị hủy";
        }
        boolean ended = a.status() == AuctionStatus.FINISHED || a.status() == AuctionStatus.PAID;
        return (ended ? "\nNgười thắng: " : "\nNgười dẫn đầu: ") + (a.leader() == null ? "Chưa có" : a.leader());
    }

    @FXML
    private void handleQuickStep1() {
        applyQuickStep(1);
    }

    @FXML
    private void handleQuickStep2() {
        applyQuickStep(2);
    }

    @FXML
    private void handleQuickStep5() {
        applyQuickStep(5);
    }

    private void applyQuickStep(int steps) {
        if (auction == null) {
            return;
        }
        double target = auction.currentPrice() + auction.increment() * steps;
        amountField.setText(Formatters.amount(target));
    }

    @FXML
    private void handleBid() {
        if (auction == null) {
            return;
        }
        double amount;
        try {
            amount = Formatters.number(amountField.getText());
        } catch (NumberFormatException ex) {
            Notice.error(messageLabel, "Số tiền không hợp lệ, ví dụ đúng: 30.500.000");
            return;
        }
        String id = auction.id();
        sending = true;
        updateButton();
        Notice.info(messageLabel, "Đang xử lý…");
        Async.run(() -> {
            Session.getInstance().gateway().placeBid(id, amount);
            return "Đặt giá thành công";
        }, message -> succeeded(id, message), error -> failed(id, error));
    }

    /** Neu khach da chuyen sang phien khac thi chi bao ket qua, khong dung vao o so tien cua phien do. */
    private void succeeded(String id, String message) {
        sending = false;
        if (auction != null && auction.id().equals(id)) {
            amountField.setText(suggested);
            priceNoteLabel.setText("");
        }
        updateButton();
        Notice.success(messageLabel, message + " tại phiên " + id);
    }

    private void failed(String id, String error) {
        sending = false;
        updateButton();
        Notice.error(messageLabel, "Phiên " + id + ": " + error);
    }
}
