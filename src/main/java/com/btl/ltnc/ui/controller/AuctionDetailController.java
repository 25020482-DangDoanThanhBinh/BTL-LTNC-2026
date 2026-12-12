package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Formatters;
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
    private Label messageLabel;
    @FXML
    private TextField amountField;
    @FXML
    private Button bidButton;
    @FXML
    private TextArea logArea;
    private AuctionDto auction;
    private boolean sending;

    @FXML
    public void initialize() {
        App.store().log().addListener((ListChangeListener<String>) change ->
                logArea.setText(String.join("\n", App.store().log())));
        show(null);
    }

    void show(AuctionDto selected) {
        boolean switched = selected == null || auction == null || !auction.id().equals(selected.id());
        auction = selected;
        boolean canBid = !sending && selected != null && selected.status() == AuctionStatus.RUNNING
                && "BIDDER".equals(Session.getInstance().user().role());
        bidButton.setDisable(!canBid);
        if (selected == null) {
            titleLabel.setText("Chua chon phien");
            infoLabel.setText("");
            return;
        }
        titleLabel.setText(selected.id() + " - " + selected.spec().name());
        infoLabel.setText(selected.details()
                + "\nNguoi ban: " + selected.sellerName()
                + "\nGia hien tai: " + Formatters.money(selected.currentPrice())
                + leaderLine(selected)
                + "\nGia toi thieu tiep theo: " + Formatters.money(selected.minNextBid())
                + "\nPhi van chuyen: " + Formatters.money(selected.shippingFee())
                + "\nKet thuc: " + Formatters.time(selected.endTime()));
        if (switched) {
            amountField.setText(String.format("%.0f", selected.minNextBid()));
            messageLabel.setText("");
        }
    }

    private static String leaderLine(AuctionDto a) {
        if (a.status() == AuctionStatus.CANCELED) {
            return "\nPhien da bi huy";
        }
        boolean ended = a.status() == AuctionStatus.FINISHED || a.status() == AuctionStatus.PAID;
        return (ended ? "\nNguoi thang: " : "\nDan dau: ") + (a.leader() == null ? "Chua co" : a.leader());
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
            messageLabel.setText("So tien khong hop le");
            return;
        }
        String id = auction.id();
        sending = true;
        show(auction);
        messageLabel.setText("Dang gui...");
        Async.run(() -> {
            Session.getInstance().gateway().placeBid(id, amount);
            return "Dat gia thanh cong";
        }, this::done, this::done);
    }

    private void done(String message) {
        sending = false;
        show(auction);
        messageLabel.setText(message);
    }
}
