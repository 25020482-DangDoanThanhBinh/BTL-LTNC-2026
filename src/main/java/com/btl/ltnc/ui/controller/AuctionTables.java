package com.btl.ltnc.ui.controller;

import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.ui.Formatters;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

/** Cau hinh cot dung chung cho cac bang phien. */
final class AuctionTables {
    private AuctionTables() {
    }

    static void columns(TableColumn<AuctionDto, String> id, TableColumn<AuctionDto, String> name,
            TableColumn<AuctionDto, String> price, TableColumn<AuctionDto, String> status) {
        id.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().id()));
        name.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().spec().name()));
        price.setCellValueFactory(c -> new SimpleStringProperty(Formatters.money(c.getValue().currentPrice())));
        status.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status().name()));
        status.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                boolean blank = empty || value == null;
                setText(blank ? null : Formatters.status(AuctionStatus.valueOf(value)));
                setStyle(blank ? "" : Formatters.statusStyle(AuctionStatus.valueOf(value)));
            }
        });
    }
}
