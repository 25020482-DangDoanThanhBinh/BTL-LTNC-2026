package com.btl.ltnc.ui.controller;

import com.btl.ltnc.client.AuctionClient;
import com.btl.ltnc.client.Session;
import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.ui.App;
import com.btl.ltnc.ui.Async;
import com.btl.ltnc.ui.Formatters;
import com.btl.ltnc.ui.Notice;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

/** Danh sach phien, bo loc tim kiem/danh muc/trang thai va khung chi tiet nhung tu auction_detail.fxml. */
public class AuctionListController {

    private static final String ALL_CATEGORIES = "Tất cả danh mục";
    private static final String ALL_STATUSES = "Tất cả trạng thái";

    @FXML
    private Label userLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private Button itemsButton;
    @FXML
    private Button usersButton;
    @FXML
    private Button reloadButton;
    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> categoryComboBox;
    @FXML
    private ComboBox<String> statusComboBox;
    @FXML
    private Button resetFilterButton;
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
    private LineChart<Number, Number> priceChart;
    @FXML
    private NumberAxis xAxis;
    @FXML
    private NumberAxis yAxis;
    @FXML
    private AuctionDetailController detailController;

    private final XYChart.Series<Number, Number> series = new XYChart.Series<>();
    private FilteredList<AuctionDto> filteredAuctions;
    private String selectedId;
    private boolean updating;
    private boolean autoSelected;

    /** Khoi tao giao dien danh sach phien va cac bo loc. */
    @FXML
    public void initialize() {
        UserDto user = Session.getInstance().user();
        userLabel.setText(user.username() + " (" + Formatters.role(user.role()) + ")"
                + ("BIDDER".equals(user.role()) ? " | Số dư: " + Formatters.money(user.balance())
                + " (chỉ dùng để giới hạn mức đặt giá)" : ""));
        show(itemsButton, !"BIDDER".equals(user.role()));
        show(usersButton, "ADMIN".equals(user.role()));
        AuctionTables.columns(idColumn, nameColumn, priceColumn, statusColumn);
        setupFilters();
        setUpChart();
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (updating) {
                return;
            }
            if (selected == null) {
                selectedId = null;
                showDetail(null);
                return;
            }
            autoSelected = true;
            selectedId = selected.id();
            showDetail(selected);
        });
        filteredAuctions = new FilteredList<>(App.store().auctions(), item -> true);
        App.store().auctions().addListener((ListChangeListener<AuctionDto>) change -> {
            updating = true;
            Platform.runLater(this::restoreSelection);
        });
        table.setItems(filteredAuctions);
        App.store().offline().addListener((obs, old, lost) -> showOffline());
        show(reloadButton, false);
        load();
    }

    private void setupFilters() {
        categoryComboBox.setItems(FXCollections.observableArrayList(
                ALL_CATEGORIES, "Electronics", "Art", "Vehicle"));
        categoryComboBox.setValue(ALL_CATEGORIES);

        statusComboBox.setItems(FXCollections.observableArrayList(
                ALL_STATUSES, "RUNNING", "OPEN", "FINISHED"));
        statusComboBox.setValue(ALL_STATUSES);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        categoryComboBox.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        statusComboBox.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
    }

    private void applyFilters() {
        String keyword = searchField.getText() == null
                ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String selectedCategory = categoryComboBox.getValue();
        String selectedStatus = statusComboBox.getValue();

        updating = true;
        filteredAuctions.setPredicate(auction -> {
            if (auction == null) {
                return false;
            }
            if (!keyword.isEmpty()) {
                String itemName = auction.spec() != null && auction.spec().name() != null
                        ? auction.spec().name().toLowerCase(Locale.ROOT) : "";
                if (!itemName.contains(keyword)) {
                    return false;
                }
            }
            if (selectedCategory != null && !ALL_CATEGORIES.equals(selectedCategory)) {
                String cat = auction.category() == null ? "" : auction.category();
                if (!selectedCategory.equalsIgnoreCase(cat)) {
                    return false;
                }
            }
            if (selectedStatus != null && !ALL_STATUSES.equals(selectedStatus)) {
                String st = auction.status() == null ? "" : auction.status().name();
                if (!selectedStatus.equalsIgnoreCase(st)) {
                    return false;
                }
            }
            return true;
        });
        restoreSelection();
    }

    @FXML
    private void handleResetFilter() {
        searchField.clear();
        categoryComboBox.setValue(ALL_CATEGORIES);
        statusComboBox.setValue(ALL_STATUSES);
    }

    /** Tai danh sach phien. Neu loi thi hien nut Tai lai de thu lai ma khong can dang nhap lai. */
    private void load() {
        show(reloadButton, false);
        App.store().beginLoad();
        table.setPlaceholder(new Label("Đang tải danh sách phiên..."));
        Async.run(() -> Session.getInstance().gateway().listAuctions(), loaded -> {
            App.store().finishLoad(loaded);
            table.setPlaceholder(new Label("Không có phiên đấu giá phù hợp."));
        }, error -> {
            App.store().finishLoad(null);
            table.setPlaceholder(new Label("Không tải được danh sách phiên."));
            show(reloadButton, true);
            Notice.error(messageLabel, error);
        });
    }

    @FXML
    private void handleReload() {
        load();
    }

    private void showOffline() {
        Notice.error(messageLabel, AuctionClient.LOST);
    }

    private void restoreSelection() {
        try {
            int idx = indexInFiltered(selectedId);
            if (idx < 0 && selectedId == null && !autoSelected && !filteredAuctions.isEmpty()) {
                idx = 0;
                autoSelected = true;
                selectedId = filteredAuctions.get(0).id();
            }
            if (idx >= 0) {
                table.getSelectionModel().select(idx);
                showDetail(filteredAuctions.get(idx));
            } else {
                table.getSelectionModel().clearSelection();
                showDetail(null);
            }
        } finally {
            updating = false;
        }
    }

    private int indexInFiltered(String id) {
        if (id == null) {
            return -1;
        }
        for (int i = 0; i < filteredAuctions.size(); i++) {
            AuctionDto item = filteredAuctions.get(i);
            if (item != null && id.equals(item.id())) {
                return i;
            }
        }
        return -1;
    }

    private void showDetail(AuctionDto auction) {
        detailController.show(auction);
        drawChart(auction);
    }

    private void setUpChart() {
        priceChart.getData().add(series);
        priceChart.setAnimated(false);
        xAxis.setAutoRanging(false);
        xAxis.setMinorTickVisible(false);
        yAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                double v = value.doubleValue();
                return v >= 1_000_000
                        ? String.format(Locale.forLanguageTag("vi-VN"), "%.1f tr", v / 1_000_000)
                        : Formatters.amount(v);
            }

            @Override
            public Number fromString(String text) {
                return 0;
            }
        });
        drawChart(null);
    }

    /** Ve gia sau moi lan dat gia (diem 0 la gia luc ban bat dau theo doi). Chi dung du lieu client da nhan. */
    private void drawChart(AuctionDto auction) {
        series.getData().clear();
        if (auction == null) {
            priceChart.setTitle("Chọn một phiên để xem biểu đồ giá");
            return;
        }
        priceChart.setTitle("Giá của " + auction.id() + " theo từng lần đặt giá");
        List<Double> prices = App.store().history().prices(auction.id());
        if (prices.isEmpty()) {
            prices = List.of(auction.currentPrice());
        }
        for (int i = 0; i < prices.size(); i++) {
            series.getData().add(new XYChart.Data<>(i, prices.get(i)));
        }
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(Math.max(1, prices.size() - 1));
        xAxis.setTickUnit(Math.max(1, Math.ceil((prices.size() - 1) / 10.0)));
    }

    private static void show(Button button, boolean visible) {
        button.setVisible(visible);
        button.setManaged(visible);
    }

    @FXML
    private void handleItems() throws IOException {
        App.modal("seller_items", "Quản lý sản phẩm");
    }

    @FXML
    private void handleUsers() throws IOException {
        App.modal("admin_users", "Quản lý người dùng");
    }

    @FXML
    private void handleLogout() throws IOException {
        Session.getInstance().logout();
        App.showLogin();
    }
}
