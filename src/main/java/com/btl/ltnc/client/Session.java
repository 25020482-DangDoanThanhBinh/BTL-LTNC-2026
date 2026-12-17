package com.btl.ltnc.client;

import com.btl.ltnc.common.UserDto;
import java.io.IOException;

/** Singleton phia client: moi tien trinh chi co mot nguoi dung va mot ket noi. */
public final class Session {
    private static final Session INSTANCE = new Session();
    private AuctionGateway gateway;
    private UserDto user;

    private Session() {
    }

    public static Session getInstance() {
        return INSTANCE;
    }

    public synchronized AuctionGateway connect() throws IOException {
        if (gateway == null || !gateway.isConnected()) {
            gateway = new RemoteGateway(System.getProperty("auction.host", "localhost"), 8888);
        }
        return gateway;
    }

    public synchronized AuctionGateway gateway() {
        return gateway;
    }

    public synchronized UserDto user() {
        return user;
    }

    public synchronized void setUser(UserDto loggedIn) {
        this.user = loggedIn;
    }

    public synchronized void logout() {
        if (gateway != null) {
            gateway.close();
        }
        gateway = null;
        user = null;
    }
}
