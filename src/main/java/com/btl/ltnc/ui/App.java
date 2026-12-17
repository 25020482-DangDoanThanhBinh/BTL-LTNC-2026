package com.btl.ltnc.ui;

import com.btl.ltnc.client.Session;
import java.io.IOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;

/** Diem vao duy nhat cua GUI. */
public class App extends Application {
    private static Stage stage;
    private static AuctionStore store;
    private static Runnable onLeave = () -> { };

    @Override
    public void start(Stage primary) throws IOException {
        stage = primary;
        stage.setOnCloseRequest(e -> Session.getInstance().logout());
        showLogin();
    }

    public static AuctionStore store() {
        return store;
    }

    public static void newStore() {
        store = new AuctionStore();
    }

    /** Viec don dep (vd dung dong ho) truoc khi roi man hinh hien tai. */
    public static void onLeave(Runnable action) {
        onLeave = action;
    }

    public static void showLogin() throws IOException {
        show("login", 480, 500);
    }

    private static Parent load(String name) throws IOException {
        return new FXMLLoader(App.class.getResource("/fxml/" + name + ".fxml")).load();
    }

    public static void show(String name, int width, int height) throws IOException {
        onLeave.run();
        onLeave = () -> { };
        stage.setScene(new Scene(load(name), width, height));
        stage.setTitle("Hệ thống đấu giá trực tuyến");
        stage.centerOnScreen();
        stage.show();
    }

    public static void modal(String name, String title) throws IOException {
        Stage dialog = new Stage();
        dialog.initOwner(stage);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(title);
        dialog.setScene(new Scene(load(name), 900, 640));
        dialog.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
