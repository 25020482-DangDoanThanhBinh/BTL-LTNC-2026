package controller;

import java.time.format.DateTimeFormatter;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import model.Art;
import model.Auction;
import model.AuctionStatus;
import model.Bidder;
import model.Electronics;
import model.Item;
import model.Seller;
import model.Vehicle;

public class ItemDetailController {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    private Label itemNameLabel;
    @FXML
    private Label auctionMetaLabel;
    @FXML
    private Label statusBadge;
    @FXML
    private Label currentPriceLabel;
    @FXML
    private Label startingPriceLabel;
    @FXML
    private Label minNextBidLabel;
    @FXML
    private Label leaderLabel;
    @FXML
    private Label sellerLabel;
    @FXML
    private Label timeWindowLabel;
    @FXML
    private Label bidCountLabel;
    @FXML
    private Label itemIdLabel;
    @FXML
    private Label categoryLabel;
    @FXML
    private Label incrementLabel;
    @FXML
    private Label shippingFeeLabel;
    @FXML
    private VBox specificAttrsBox;
    @FXML
    private Label summaryLabel;
    @FXML
    private Label descriptionLabel;

    public void setAuction(Auction auction) {
        if (auction == null) {
            return;
        }
        Item item = auction.getItem();
        String name = item != null && item.getName() != null && !item.getName().isBlank()
                ? item.getName()
                : "Phien " + auction.getAuctionId();
        itemNameLabel.setText(name);
        auctionMetaLabel.setText("Ma phien: " + auction.getAuctionId());

        AuctionStatus status = auction.getStatus();
        if (status != null) {
            statusBadge.setText(status.name());
            statusBadge.setStyle(styleForStatus(status));
        } else {
            statusBadge.setText("-");
        }

        currentPriceLabel.setText(String.format("%,.0f VND", auction.getCurrentPrice()));
        double startPrice = item != null ? item.getStartingPrice() : auction.getCurrentPrice();
        startingPriceLabel.setText("Gia khoi diem: " + String.format("%,.0f VND", startPrice));
        double minNext = auction.getCurrentPrice() + auction.getBidIncrement();
        minNextBidLabel.setText("Gia dat toi thieu tiep theo: " + String.format("%,.0f VND", minNext));

        Bidder leader = auction.getHighestBidder();
        leaderLabel.setText("Nguoi dan dau: " + (leader != null ? leader.getUsername() : "Chua co"));

        Seller seller = auction.getSeller();
        String sellerName = seller != null ? seller.getUsername() : (item != null ? item.getSellerId() : "-");
        sellerLabel.setText("Nguoi ban: " + sellerName);

        String startStr = auction.getStartTime() != null ? auction.getStartTime().format(TIME_FMT) : "-";
        String endStr = auction.getEndTime() != null ? auction.getEndTime().format(TIME_FMT) : "-";
        timeWindowLabel.setText("Thoi gian: " + startStr + " -> " + endStr);

        int bidCount = auction.getBids() != null ? auction.getBids().size() : 0;
        bidCountLabel.setText("So luot dat gia: " + bidCount);

        itemIdLabel.setText(item != null && item.getItemId() != null ? item.getItemId() : "-");
        categoryLabel.setText(item != null ? item.getCategory() : "-");
        incrementLabel.setText(String.format("%,.0f VND", auction.getBidIncrement()));

        double fee = item != null ? item.calculateShippingFee() : 0.0;
        shippingFeeLabel.setText(String.format("%,.0f VND", fee));

        summaryLabel.setText(item != null && item.getItemDetails() != null ? item.getItemDetails() : "-");
        String desc = item != null && item.getDescription() != null && !item.getDescription().isBlank()
                ? item.getDescription()
                : "Khong co mo ta chi tiet.";
        descriptionLabel.setText(desc);

        renderSpecificAttributes(item);
    }

    private void renderSpecificAttributes(Item item) {
        specificAttrsBox.getChildren().removeIf(node -> node instanceof HBox);
        if (item instanceof Electronics el) {
            addAttrRow("Thuong hieu", el.getBrand());
            addAttrRow("Bao hanh", el.getWarrantyMonths() + " thang");
        } else if (item instanceof Art art) {
            addAttrRow("Tac gia / Hoa si", art.getArtist());
            addAttrRow("Nam sang tac", String.valueOf(art.getYearCreated()));
        } else if (item instanceof Vehicle veh) {
            addAttrRow("Hang san xuat", veh.getManufacturer());
            addAttrRow("So km da di", String.format("%,.0f km", veh.getMileage()));
        } else {
            addAttrRow("Thuoc tinh mo rong", "Khong co");
        }
    }

    private void addAttrRow(String label, String value) {
        HBox row = new HBox(12);
        Label k = new Label(label + ":");
        k.setMinWidth(160);
        k.getStyleClass().add("field-label");
        Label v = new Label(value != null ? value : "-");
        v.getStyleClass().add("field-value");
        row.getChildren().addAll(k, v);
        specificAttrsBox.getChildren().add(row);
    }

    private String styleForStatus(AuctionStatus status) {
        String color = switch (status) {
            case RUNNING -> "#15803d";
            case OPEN -> "#1d4ed8";
            case PAID -> "#7e22ce";
            case CANCELED -> "#dc2626";
            case FINISHED -> "#475569";
        };
        return "-fx-text-fill: " + color + ";";
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) itemNameLabel.getScene().getWindow();
        stage.close();
    }
}
